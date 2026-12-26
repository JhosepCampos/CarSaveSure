package com.cibertec.cochera.datos

import android.content.ContentValues
import android.database.Cursor
import android.database.DatabaseUtils
import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.modelo.SolicitudVinculacionModelo
import com.cibertec.cochera.modelo.VehiculoModelo

class VehiculoDao(private val dbHelper: BaseDatosLocalHelper) {

    // --- Vehículos ---
    fun insertarOActualizarVehiculo(vehiculo: VehiculoModelo, sincronizado: Boolean = false): Long {
        val db = dbHelper.writableDatabase
        val idFinal = vehiculo.id.ifBlank { vehiculo.placa.trim().uppercase() }
        val values = ContentValues().apply {
            put(BaseDatosLocalHelper.COL_VEH_ID, idFinal)
            put(BaseDatosLocalHelper.COL_VEH_PROPIETARIO, vehiculo.nombrePropietario.trim())
            put(BaseDatosLocalHelper.COL_VEH_PLACA, vehiculo.placa.trim().uppercase())
            put(BaseDatosLocalHelper.COL_VEH_TIPO, vehiculo.tipoVehiculo)
            put(BaseDatosLocalHelper.COL_VEH_USA_ESPECIAL, if (vehiculo.usaTarifaEspecial) 1 else 0)
            put(BaseDatosLocalHelper.COL_VEH_NOCHE_ESP, vehiculo.precioNocheEspecial)
            put(BaseDatosLocalHelper.COL_VEH_DIA_ESP, vehiculo.precioDiaEspecial)
            put(BaseDatosLocalHelper.COL_VEH_VUELTA_ESP, vehiculo.precioVueltaEspecial)
            put(BaseDatosLocalHelper.COL_VEH_CLIENTE_EMAIL, vehiculo.clienteEmail.trim().lowercase())
            put(BaseDatosLocalHelper.COL_VEH_ACTIVO, if (vehiculo.activo) 1 else 0)
            put(BaseDatosLocalHelper.COL_VEH_FECHA_REGISTRO, vehiculo.fechaRegistro)
            put(BaseDatosLocalHelper.COL_SYNC, if (sincronizado) 1 else 0)
        }
        return db.insertWithOnConflict(
            BaseDatosLocalHelper.TABLA_VEHICULOS,
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    /** Inserta vehículos remotos sin pisar modificaciones locales pendientes de sincronización. */
    fun insertarVehiculosDesdeNube(remotos: List<VehiculoModelo>) {
        val idsPendientes = listarVehiculosPendientesSync().map { it.id }.toSet()
        for (vehiculo in remotos) {
            val idDoc = vehiculo.id.ifBlank { vehiculo.placa.trim().uppercase() }
            if (!idsPendientes.contains(idDoc)) {
                insertarOActualizarVehiculo(vehiculo.copy(id = idDoc), sincronizado = true)
            }
        }
    }

    fun listarVehiculosPendientesSync(): List<VehiculoModelo> {
        val lista = mutableListOf<VehiculoModelo>()
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_VEHICULOS,
            null,
            "${BaseDatosLocalHelper.COL_SYNC} = 0",
            null, null, null, null
        )
        cursor.use {
            while (it.moveToNext()) {
                lista.add(cursorAVehiculo(it))
            }
        }
        return lista
    }

    fun marcarVehiculoSincronizado(id: String) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply { put(BaseDatosLocalHelper.COL_SYNC, 1) }
        db.update(
            BaseDatosLocalHelper.TABLA_VEHICULOS,
            values,
            "${BaseDatosLocalHelper.COL_VEH_ID} = ?",
            arrayOf(id)
        )
    }

    fun obtenerVehiculoPorId(id: String): VehiculoModelo? {
        if (id.isBlank()) return null
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_VEHICULOS,
            null,
            "${BaseDatosLocalHelper.COL_VEH_ID} = ?",
            arrayOf(id.trim()),
            null, null, null
        )
        return cursor.use {
            if (it.moveToNext()) cursorAVehiculo(it) else null
        }
    }

    fun obtenerVehiculoPorPlaca(placa: String): VehiculoModelo? {
        val placaLimpia = placa.trim().uppercase()
        if (placaLimpia.isBlank()) return null
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_VEHICULOS,
            null,
            "${BaseDatosLocalHelper.COL_VEH_PLACA} = ?",
            arrayOf(placaLimpia),
            null, null, null
        )
        return cursor.use {
            if (it.moveToNext()) cursorAVehiculo(it) else null
        }
    }

    fun listarTodosLosVehiculos(): List<VehiculoModelo> {
        val lista = mutableListOf<VehiculoModelo>()
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_VEHICULOS,
            null, null, null, null, null,
            "${BaseDatosLocalHelper.COL_VEH_FECHA_REGISTRO} DESC"
        )
        cursor.use {
            while (it.moveToNext()) {
                lista.add(cursorAVehiculo(it))
            }
        }
        return lista
    }

    private fun cursorAVehiculo(cursor: Cursor): VehiculoModelo {
        val espIdx = cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_VEH_USA_ESPECIAL)
        val usaEspecial = cursor.getInt(espIdx) == 1

        val nocheIdx = cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_VEH_NOCHE_ESP)
        val nocheEsp = if (cursor.isNull(nocheIdx)) null else cursor.getDouble(nocheIdx)

        val diaIdx = cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_VEH_DIA_ESP)
        val diaEsp = if (cursor.isNull(diaIdx)) null else cursor.getDouble(diaIdx)

        val vueltaIdx = cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_VEH_VUELTA_ESP)
        val vueltaEsp = if (cursor.isNull(vueltaIdx)) null else cursor.getDouble(vueltaIdx)

        val activoIdx = cursor.getColumnIndex(BaseDatosLocalHelper.COL_VEH_ACTIVO)
        val activo = if (activoIdx >= 0) cursor.getInt(activoIdx) == 1 else true

        return VehiculoModelo(
            id = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_VEH_ID)),
            nombrePropietario = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_VEH_PROPIETARIO)) ?: "",
            placa = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_VEH_PLACA)) ?: "",
            tipoVehiculo = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_VEH_TIPO)),
            usaTarifaEspecial = usaEspecial,
            precioNocheEspecial = nocheEsp,
            precioDiaEspecial = diaEsp,
            precioVueltaEspecial = vueltaEsp,
            clienteEmail = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_VEH_CLIENTE_EMAIL)) ?: "",
            activo = activo,
            fechaRegistro = cursor.getLong(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_VEH_FECHA_REGISTRO))
        )
    }

    // --- Solicitudes de Vinculación ---
    fun insertarOActualizarSolicitud(sol: SolicitudVinculacionModelo, sincronizado: Boolean = false): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(BaseDatosLocalHelper.COL_SOL_ID, sol.id)
            put(BaseDatosLocalHelper.COL_SOL_PLACA, sol.placa.trim().uppercase())
            put(BaseDatosLocalHelper.COL_SOL_EMAIL, sol.clienteEmail.trim().lowercase())
            put(BaseDatosLocalHelper.COL_SOL_NOMBRE, sol.clienteNombre)
            put(BaseDatosLocalHelper.COL_SOL_ESTADO, sol.estado)
            put(BaseDatosLocalHelper.COL_SOL_FECHA, sol.fechaSolicitud)
            put(BaseDatosLocalHelper.COL_SYNC, if (sincronizado) 1 else 0)
        }
        return db.insertWithOnConflict(
            BaseDatosLocalHelper.TABLA_SOLICITUDES,
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun insertarSolicitudesDesdeNube(remotas: List<SolicitudVinculacionModelo>) {
        val pendientes = listarSolicitudesPendientesSync().map { it.id }.toSet()
        val eliminadas = listarEliminacionesPendientes(COLECCION_SOLICITUDES).toSet()
        for (sol in remotas) {
            if (!pendientes.contains(sol.id) && !eliminadas.contains(sol.id)) {
                insertarOActualizarSolicitud(sol, sincronizado = true)
            }
        }
    }

    fun listarSolicitudesPendientesSync(): List<SolicitudVinculacionModelo> {
        val lista = mutableListOf<SolicitudVinculacionModelo>()
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_SOLICITUDES,
            null,
            "${BaseDatosLocalHelper.COL_SYNC} = 0",
            null, null, null, null
        )
        cursor.use {
            while (it.moveToNext()) {
                lista.add(cursorASolicitud(it))
            }
        }
        return lista
    }

    fun marcarSolicitudSincronizada(id: String) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply { put(BaseDatosLocalHelper.COL_SYNC, 1) }
        db.update(
            BaseDatosLocalHelper.TABLA_SOLICITUDES,
            values,
            "${BaseDatosLocalHelper.COL_SOL_ID} = ?",
            arrayOf(id)
        )
    }

    fun listarSolicitudes(): List<SolicitudVinculacionModelo> {
        val lista = mutableListOf<SolicitudVinculacionModelo>()
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_SOLICITUDES,
            null, null, null, null, null,
            "${BaseDatosLocalHelper.COL_SOL_FECHA} DESC"
        )
        cursor.use {
            while (it.moveToNext()) {
                lista.add(cursorASolicitud(it))
            }
        }
        return lista
    }

    fun eliminarSolicitud(id: String): Int {
        val db = dbHelper.writableDatabase
        return db.delete(
            BaseDatosLocalHelper.TABLA_SOLICITUDES,
            "${BaseDatosLocalHelper.COL_SOL_ID} = ?",
            arrayOf(id)
        )
    }

    private fun cursorASolicitud(cursor: Cursor): SolicitudVinculacionModelo {
        return SolicitudVinculacionModelo(
            id = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_ID)),
            placa = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_PLACA)),
            clienteEmail = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_EMAIL)),
            clienteNombre = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_NOMBRE)) ?: "",
            estado = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_ESTADO)),
            fechaSolicitud = cursor.getLong(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_FECHA))
        )
    }

    // --- Movimientos ---
    fun insertarOActualizarMovimiento(mov: RegistroMovimientoModelo, sincronizado: Boolean = false): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(BaseDatosLocalHelper.COL_MOV_ID, mov.id)
            put(BaseDatosLocalHelper.COL_MOV_VEHICULO_ID, mov.vehiculoId)
            put(BaseDatosLocalHelper.COL_MOV_PLACA, mov.placa.trim().uppercase())
            put(BaseDatosLocalHelper.COL_MOV_TIPO, mov.tipoVehiculo)
            put(BaseDatosLocalHelper.COL_MOV_MODALIDAD, mov.modalidad)
            put(BaseDatosLocalHelper.COL_MOV_INGRESO, mov.horaIngreso)
            put(BaseDatosLocalHelper.COL_MOV_SALIDA, mov.horaSalida)
            put(BaseDatosLocalHelper.COL_MOV_MONTO, mov.montoCobrado)
            put(BaseDatosLocalHelper.COL_MOV_ESTADO_PAGO, mov.estadoPago)
            put(BaseDatosLocalHelper.COL_MOV_ESTADO_REGISTRO, mov.estadoRegistro)
            put(BaseDatosLocalHelper.COL_MOV_NOTA, mov.nota)
            put(BaseDatosLocalHelper.COL_MOV_CLIENTE_EMAIL, mov.clienteEmail)
            put(BaseDatosLocalHelper.COL_SYNC, if (sincronizado) 1 else 0)
        }
        return db.insertWithOnConflict(
            BaseDatosLocalHelper.TABLA_MOVIMIENTOS,
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun insertarMovimientosDesdeNube(remotos: List<RegistroMovimientoModelo>) {
        val pendientes = listarMovimientosPendientesSync().map { it.id }.toSet()
        val eliminados = listarEliminacionesPendientes(COLECCION_MOVIMIENTOS).toSet()
        for (mov in remotos) {
            if (!pendientes.contains(mov.id) && !eliminados.contains(mov.id)) {
                insertarOActualizarMovimiento(mov, sincronizado = true)
            }
        }
    }

    fun listarMovimientosPendientesSync(): List<RegistroMovimientoModelo> {
        val lista = mutableListOf<RegistroMovimientoModelo>()
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_MOVIMIENTOS,
            null,
            "${BaseDatosLocalHelper.COL_SYNC} = 0",
            null, null, null, null
        )
        cursor.use {
            while (it.moveToNext()) {
                lista.add(cursorAMovimiento(it))
            }
        }
        return lista
    }

    fun marcarMovimientoSincronizado(id: String) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply { put(BaseDatosLocalHelper.COL_SYNC, 1) }
        db.update(
            BaseDatosLocalHelper.TABLA_MOVIMIENTOS,
            values,
            "${BaseDatosLocalHelper.COL_MOV_ID} = ?",
            arrayOf(id)
        )
    }

    fun listarMovimientos(): List<RegistroMovimientoModelo> {
        val lista = mutableListOf<RegistroMovimientoModelo>()
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_MOVIMIENTOS,
            null, null, null, null, null,
            "${BaseDatosLocalHelper.COL_MOV_INGRESO} DESC"
        )
        cursor.use {
            while (it.moveToNext()) {
                lista.add(cursorAMovimiento(it))
            }
        }
        return lista
    }

    fun listarMovimientosPorPlaca(placa: String): List<RegistroMovimientoModelo> {
        val lista = mutableListOf<RegistroMovimientoModelo>()
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_MOVIMIENTOS,
            null,
            "${BaseDatosLocalHelper.COL_MOV_PLACA} = ?",
            arrayOf(placa.trim().uppercase()),
            null, null,
            "${BaseDatosLocalHelper.COL_MOV_INGRESO} DESC"
        )
        cursor.use {
            while (it.moveToNext()) {
                lista.add(cursorAMovimiento(it))
            }
        }
        return lista
    }

    fun eliminarMovimiento(id: String): Int {
        val db = dbHelper.writableDatabase
        return db.delete(
            BaseDatosLocalHelper.TABLA_MOVIMIENTOS,
            "${BaseDatosLocalHelper.COL_MOV_ID} = ?",
            arrayOf(id)
        )
    }

    // --- Cola de Eliminaciones y Conteo ---
    fun encolarEliminacion(id: String, coleccion: String) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(BaseDatosLocalHelper.COL_DEL_ID, id)
            put(BaseDatosLocalHelper.COL_DEL_COLECCION, coleccion)
        }
        db.insertWithOnConflict(
            BaseDatosLocalHelper.TABLA_COLA_ELIMINACIONES,
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun listarEliminacionesPendientes(coleccion: String): List<String> {
        val ids = mutableListOf<String>()
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_COLA_ELIMINACIONES,
            arrayOf(BaseDatosLocalHelper.COL_DEL_ID),
            "${BaseDatosLocalHelper.COL_DEL_COLECCION} = ?",
            arrayOf(coleccion),
            null, null, null
        )
        cursor.use {
            while (it.moveToNext()) {
                ids.add(it.getString(0))
            }
        }
        return ids
    }

    fun confirmarEliminacionSincronizada(id: String, coleccion: String) {
        val db = dbHelper.writableDatabase
        db.delete(
            BaseDatosLocalHelper.TABLA_COLA_ELIMINACIONES,
            "${BaseDatosLocalHelper.COL_DEL_ID} = ? AND ${BaseDatosLocalHelper.COL_DEL_COLECCION} = ?",
            arrayOf(id, coleccion)
        )
    }

    fun contarPendientesSync(): Int {
        val db = dbHelper.readableDatabase
        val veh = DatabaseUtils.queryNumEntries(db, BaseDatosLocalHelper.TABLA_VEHICULOS, "${BaseDatosLocalHelper.COL_SYNC} = 0")
        val mov = DatabaseUtils.queryNumEntries(db, BaseDatosLocalHelper.TABLA_MOVIMIENTOS, "${BaseDatosLocalHelper.COL_SYNC} = 0")
        val sol = DatabaseUtils.queryNumEntries(db, BaseDatosLocalHelper.TABLA_SOLICITUDES, "${BaseDatosLocalHelper.COL_SYNC} = 0")
        val tar = DatabaseUtils.queryNumEntries(db, BaseDatosLocalHelper.TABLA_TARIFAS, "${BaseDatosLocalHelper.COL_SYNC} = 0")
        val del = DatabaseUtils.queryNumEntries(db, BaseDatosLocalHelper.TABLA_COLA_ELIMINACIONES)
        return (veh + mov + sol + tar + del).toInt()
    }

    private fun cursorAMovimiento(cursor: Cursor): RegistroMovimientoModelo {
        val salidaIdx = cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_MOV_SALIDA)
        val horaSalida = if (cursor.isNull(salidaIdx)) null else cursor.getLong(salidaIdx)
        val vehiculoIdIdx = cursor.getColumnIndex(BaseDatosLocalHelper.COL_MOV_VEHICULO_ID)
        val vehiculoId = if (vehiculoIdIdx >= 0) cursor.getString(vehiculoIdIdx) ?: "" else ""

        return RegistroMovimientoModelo(
            id = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_MOV_ID)),
            vehiculoId = vehiculoId,
            placa = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_MOV_PLACA)),
            tipoVehiculo = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_MOV_TIPO)),
            modalidad = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_MOV_MODALIDAD)),
            horaIngreso = cursor.getLong(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_MOV_INGRESO)),
            horaSalida = horaSalida,
            montoCobrado = cursor.getDouble(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_MOV_MONTO)),
            estadoPago = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_MOV_ESTADO_PAGO)),
            estadoRegistro = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_MOV_ESTADO_REGISTRO)),
            nota = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_MOV_NOTA)) ?: "",
            clienteEmail = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_MOV_CLIENTE_EMAIL)) ?: ""
        )
    }

    companion object {
        const val COLECCION_MOVIMIENTOS = "movimientos"
        const val COLECCION_SOLICITUDES = "solicitudes_vinculacion"
    }
}
