package com.cibertec.cochera.datos

import android.content.ContentValues
import android.database.Cursor
import com.cibertec.cochera.modelo.TarifaModelo

class TarifaDao(private val dbHelper: BaseDatosLocalHelper) {

    fun guardarOActualizar(tarifa: TarifaModelo, sincronizado: Boolean = false): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(BaseDatosLocalHelper.COL_TARIFA_TIPO, tarifa.tipoVehiculo)
            put(BaseDatosLocalHelper.COL_TARIFA_NOCHE, tarifa.precioNoche)
            put(BaseDatosLocalHelper.COL_TARIFA_DIA, tarifa.precioDia)
            put(BaseDatosLocalHelper.COL_TARIFA_VUELTA, tarifa.precioVuelta)
            put(BaseDatosLocalHelper.COL_SYNC, if (sincronizado) 1 else 0)
        }
        return db.insertWithOnConflict(
            BaseDatosLocalHelper.TABLA_TARIFAS,
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    /** Mezcla tarifas descargadas de Firestore sin sobrescribir cambios locales pendientes de subir. */
    fun guardarDesdeNube(remotas: List<TarifaModelo>) {
        val pendientesTipos = listarPendientesSync().map { it.tipoVehiculo.lowercase() }.toSet()
        for (tarifa in remotas) {
            if (!pendientesTipos.contains(tarifa.tipoVehiculo.lowercase())) {
                guardarOActualizar(tarifa, sincronizado = true)
            }
        }
    }

    fun listarPendientesSync(): List<TarifaModelo> {
        val lista = mutableListOf<TarifaModelo>()
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_TARIFAS,
            null,
            "${BaseDatosLocalHelper.COL_SYNC} = 0",
            null, null, null, null
        )
        cursor.use {
            while (it.moveToNext()) {
                lista.add(cursorATarifa(it))
            }
        }
        return lista
    }

    fun marcarSincronizadas(tipos: List<String>) {
        if (tipos.isEmpty()) return
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(BaseDatosLocalHelper.COL_SYNC, 1)
        }
        for (tipo in tipos) {
            db.update(
                BaseDatosLocalHelper.TABLA_TARIFAS,
                values,
                "LOWER(${BaseDatosLocalHelper.COL_TARIFA_TIPO}) = LOWER(?)",
                arrayOf(tipo)
            )
        }
    }

    fun obtenerTarifas(): List<TarifaModelo> {
        val lista = mutableListOf<TarifaModelo>()
        val db = dbHelper.readableDatabase
        val cursor: Cursor = db.query(BaseDatosLocalHelper.TABLA_TARIFAS, null, null, null, null, null, null)
        cursor.use {
            while (it.moveToNext()) {
                lista.add(cursorATarifa(it))
            }
        }
        return lista
    }

    fun obtenerPorTipo(tipo: String): TarifaModelo? {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_TARIFAS,
            null,
            "LOWER(${BaseDatosLocalHelper.COL_TARIFA_TIPO}) = LOWER(?)",
            arrayOf(tipo.trim()),
            null, null, null
        )
        return cursor.use {
            if (it.moveToNext()) cursorATarifa(it) else null
        }
    }

    private fun cursorATarifa(cursor: Cursor): TarifaModelo {
        return TarifaModelo(
            tipoVehiculo = cursor.getString(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_TIPO)),
            precioNoche = cursor.getDouble(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_NOCHE)),
            precioDia = cursor.getDouble(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_DIA)),
            precioVuelta = cursor.getDouble(cursor.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_VUELTA))
        )
    }
}
