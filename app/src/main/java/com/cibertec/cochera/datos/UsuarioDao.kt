package com.cibertec.cochera.datos

import android.content.ContentValues
import com.cibertec.cochera.modelo.UsuarioModelo

/** DAO encargado de persistir localmente la sesión del usuario ya autenticado para uso offline. */
class UsuarioDao(private val dbHelper: BaseDatosLocalHelper) {

    fun guardarSesion(usuario: UsuarioModelo) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete(BaseDatosLocalHelper.TABLA_SESION, null, null)
            val values = ContentValues().apply {
                put(BaseDatosLocalHelper.COL_SES_UID, usuario.uid)
                put(BaseDatosLocalHelper.COL_SES_NOMBRE, usuario.nombre)
                put(BaseDatosLocalHelper.COL_SES_EMAIL, usuario.email.trim().lowercase())
                put(BaseDatosLocalHelper.COL_SES_ROL, usuario.rol)
            }
            db.insert(BaseDatosLocalHelper.TABLA_SESION, null, values)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun obtenerSesionGuardada(): UsuarioModelo? {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            BaseDatosLocalHelper.TABLA_SESION,
            null, null, null, null, null, null, "1"
        )
        return cursor.use {
            if (it.moveToNext()) {
                UsuarioModelo(
                    uid = it.getString(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SES_UID)),
                    nombre = it.getString(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SES_NOMBRE)),
                    email = it.getString(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SES_EMAIL)),
                    rol = it.getString(it.getColumnIndexOrThrow(BaseDatosLocalHelper.COL_SES_ROL))
                )
            } else null
        }
    }

    fun limpiarSesion() {
        val db = dbHelper.writableDatabase
        db.delete(BaseDatosLocalHelper.TABLA_SESION, null, null)
    }
}
