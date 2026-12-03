package com.cibertec.cochera.datos

import android.content.ContentValues
import android.database.Cursor
import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.modelo.SolicitudVinculacionModelo
import com.cibertec.cochera.modelo.VehiculoModelo

class VehiculoDao(private val dbHelper: BaseDatosLocalHelper) {

    // --- Vehículos ---
    fun insertarOActualizarVehiculo(vehiculo: VehiculoModelo): Long {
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
            put(BaseDatosLocalHelper.COL_VEH_FECHA_REGISTRO, vehiculo.fechaRegistro)
        }
        return db.insertWithOnConflict(
            BaseDatosLocalHelper.TABLA_VEHICULOS,
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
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
            fechaRegistro = cursor.getLong(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_VEH_FECHA_REGISTRO))
        )
    }

    // --- Solicitudes de Vinculación ---
    fun insertarOActualizarSolicitud(sol: SolicitudVinculacionModelo): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(BaseDatosLocalHelper.COL_SOL_ID, sol.id)
            put(BaseDatosLocalHelper.COL_SOL_PLACA, sol.placa.trim().uppercase())
            put(BaseDatosLocalHelper.COL_SOL_EMAIL, sol.clienteEmail.trim().lowercase())
            put(BaseDatosLocalHelper.COL_SOL_NOMBRE, sol.clienteNombre)
            put(BaseDatosLocalHelper.COL_SOL_ESTADO, sol.estado)
            put(BaseDatosLocalHelper.COL_SOL_FECHA, sol.fechaSolicitud)
        }
        return db.insertWithOnConflict(
            BaseDatosLocalHelper.TABLA_SOLICITUDES,
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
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
                lista.add(
                    SolicitudVinculacionModelo(
                        id = it.getString(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_ID)),
                        placa = it.getString(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_PLACA)),
                        clienteEmail = it.getString(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_EMAIL)),
                        clienteNombre = it.getString(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_NOMBRE)) ?: "",
                        estado = it.getString(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_ESTADO)),
                        fechaSolicitud = it.getLong(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SOL_FECHA))
                    )
                )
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

    // --- Movimientos ---
    fun insertarOActualizarMovimiento(mov: RegistroMovimientoModelo): Long {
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
        }
        return db.insertWithOnConflict(
            BaseDatosLocalHelper.TABLA_MOVIMIENTOS,
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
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
}
