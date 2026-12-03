package com.cibertec.cochera.datos

import android.content.ContentValues
import android.database.Cursor
import com.cibertec.cochera.modelo.TarifaModelo

class TarifaDao(private val dbHelper: BaseDatosLocalHelper) {

    fun guardarOActualizar(tarifa: TarifaModelo): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(BaseDatosLocalHelper.COL_TARIFA_TIPO, tarifa.tipoVehiculo)
            put(BaseDatosLocalHelper.COL_TARIFA_NOCHE, tarifa.precioNoche)
            put(BaseDatosLocalHelper.COL_TARIFA_DIA, tarifa.precioDia)
            put(BaseDatosLocalHelper.COL_TARIFA_VUELTA, tarifa.precioVuelta)
        }
        return db.insertWithOnConflict(
            BaseDatosLocalHelper.TABLA_TARIFAS,
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun obtenerTarifas(): List<TarifaModelo> {
        val lista = mutableListOf<TarifaModelo>()
        val db = dbHelper.readableDatabase
        val cursor: Cursor = db.query(BaseDatosLocalHelper.TABLA_TARIFAS, null, null, null, null, null, null)
        cursor.use {
            while (it.moveToNext()) {
                lista.add(
                    TarifaModelo(
                        tipoVehiculo = it.getString(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_TIPO)),
                        precioNoche = it.getDouble(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_NOCHE)),
                        precioDia = it.getDouble(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_DIA)),
                        precioVuelta = it.getDouble(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_VUELTA))
                    )
                )
            }
        }
        return lista
    }

    fun obtenerPorTipo(tipo: String): TarifaModelo? {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_TARIFAS,
            null,
            "${BaseDatosLocalHelper.COL_TARIFA_TIPO} = ?",
            arrayOf(tipo),
            null, null, null
        )
        return cursor.use {
            if (it.moveToNext()) {
                TarifaModelo(
                    tipoVehiculo = it.getString(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_TIPO)),
                    precioNoche = it.getDouble(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_NOCHE)),
                    precioDia = it.getDouble(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_DIA)),
                    precioVuelta = it.getDouble(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_TARIFA_VUELTA))
                )
            } else null
        }
    }
}
