package com.cibertec.cochera.datos

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class BaseDatosLocalHelper(context: Context) :
    SQLiteOpenHelper(context, NOMBRE_BASE_DATOS, null, VERSION_BASE_DATOS) {

    companion object {
        const val NOMBRE_BASE_DATOS = "cochera.db"
        const val VERSION_BASE_DATOS = 8

        // Columna común para sincronización offline -> nube (1 = sincronizado, 0 = pendiente)
        const val COL_SYNC = "sincronizado"

        // Tabla Sesión Local (solo se persiste cuando el usuario ya inició sesión)
        const val TABLA_SESION = "sesion_usuario"
        const val COL_SES_UID = "uid"
        const val COL_SES_NOMBRE = "nombre"
        const val COL_SES_EMAIL = "email"
        const val COL_SES_ROL = "rol"

        // Tabla Cola de Eliminaciones pendientes
        const val TABLA_COLA_ELIMINACIONES = "cola_eliminaciones"
        const val COL_DEL_ID = "id"
        const val COL_DEL_COLECCION = "coleccion"

        // Tabla Vehículos
        const val TABLA_VEHICULOS = "vehiculos"
        const val COL_VEH_ID = "id"
        const val COL_VEH_PROPIETARIO = "nombre_propietario"
        const val COL_VEH_PLACA = "placa"
        const val COL_VEH_TIPO = "tipo_vehiculo"
        const val COL_VEH_USA_ESPECIAL = "usa_tarifa_especial"
        const val COL_VEH_NOCHE_ESP = "precio_noche_esp"
        const val COL_VEH_DIA_ESP = "precio_dia_esp"
        const val COL_VEH_VUELTA_ESP = "precio_vuelta_esp"
        const val COL_VEH_CLIENTE_EMAIL = "cliente_email"
        const val COL_VEH_ACTIVO = "activo"
        const val COL_VEH_FECHA_REGISTRO = "fecha_registro"

        // Tabla Movimientos
        const val TABLA_MOVIMIENTOS = "movimientos"
        const val COL_MOV_ID = "id"
        const val COL_MOV_VEHICULO_ID = "vehiculo_id"
        const val COL_MOV_PLACA = "placa"
        const val COL_MOV_TIPO = "tipo_vehiculo"
        const val COL_MOV_MODALIDAD = "modalidad"
        const val COL_MOV_INGRESO = "hora_ingreso"
        const val COL_MOV_SALIDA = "hora_salida"
        const val COL_MOV_MONTO = "monto_cobrado"
        const val COL_MOV_ESTADO_PAGO = "estado_pago"
        const val COL_MOV_ESTADO_REGISTRO = "estado_registro"
        const val COL_MOV_NOTA = "nota"
        const val COL_MOV_CLIENTE_EMAIL = "cliente_email"

        // Tabla Tarifas Estándar
        const val TABLA_TARIFAS = "tarifas"
        const val COL_TARIFA_TIPO = "tipo_vehiculo"
        const val COL_TARIFA_NOCHE = "precio_noche"
        const val COL_TARIFA_DIA = "precio_dia"
        const val COL_TARIFA_VUELTA = "precio_vuelta"

        // Tabla Solicitudes de Vinculación
        const val TABLA_SOLICITUDES = "solicitudes_vinculacion"
        const val COL_SOL_ID = "id"
        const val COL_SOL_PLACA = "placa"
        const val COL_SOL_EMAIL = "cliente_email"
        const val COL_SOL_NOMBRE = "cliente_nombre"
        const val COL_SOL_ESTADO = "estado"
        const val COL_SOL_FECHA = "fecha_solicitud"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val crearTablaSesion = """
            CREATE TABLE $TABLA_SESION (
                $COL_SES_UID TEXT PRIMARY KEY,
                $COL_SES_NOMBRE TEXT NOT NULL,
                $COL_SES_EMAIL TEXT NOT NULL,
                $COL_SES_ROL TEXT NOT NULL
            )
        """.trimIndent()

        val crearTablaEliminaciones = """
            CREATE TABLE $TABLA_COLA_ELIMINACIONES (
                $COL_DEL_ID TEXT NOT NULL,
                $COL_DEL_COLECCION TEXT NOT NULL,
                PRIMARY KEY ($COL_DEL_ID, $COL_DEL_COLECCION)
            )
        """.trimIndent()

        val crearTablaVehiculos = """
            CREATE TABLE $TABLA_VEHICULOS (
                $COL_VEH_ID TEXT PRIMARY KEY,
                $COL_VEH_PROPIETARIO TEXT NOT NULL DEFAULT '',
                $COL_VEH_PLACA TEXT DEFAULT '',
                $COL_VEH_TIPO TEXT NOT NULL,
                $COL_VEH_USA_ESPECIAL INTEGER DEFAULT 0,
                $COL_VEH_NOCHE_ESP REAL,
                $COL_VEH_DIA_ESP REAL,
                $COL_VEH_VUELTA_ESP REAL,
                $COL_VEH_CLIENTE_EMAIL TEXT,
                $COL_VEH_ACTIVO INTEGER NOT NULL DEFAULT 1,
                $COL_VEH_FECHA_REGISTRO INTEGER NOT NULL,
                $COL_SYNC INTEGER NOT NULL DEFAULT 1
            )
        """.trimIndent()

        val crearTablaMovimientos = """
            CREATE TABLE $TABLA_MOVIMIENTOS (
                $COL_MOV_ID TEXT PRIMARY KEY,
                $COL_MOV_VEHICULO_ID TEXT DEFAULT '',
                $COL_MOV_PLACA TEXT NOT NULL,
                $COL_MOV_TIPO TEXT NOT NULL,
                $COL_MOV_MODALIDAD TEXT NOT NULL,
                $COL_MOV_INGRESO INTEGER NOT NULL,
                $COL_MOV_SALIDA INTEGER,
                $COL_MOV_MONTO REAL DEFAULT 0.0,
                $COL_MOV_ESTADO_PAGO TEXT NOT NULL,
                $COL_MOV_ESTADO_REGISTRO TEXT NOT NULL,
                $COL_MOV_NOTA TEXT,
                $COL_MOV_CLIENTE_EMAIL TEXT,
                $COL_SYNC INTEGER NOT NULL DEFAULT 1
            )
        """.trimIndent()

        val crearTablaTarifas = """
            CREATE TABLE $TABLA_TARIFAS (
                $COL_TARIFA_TIPO TEXT PRIMARY KEY,
                $COL_TARIFA_NOCHE REAL NOT NULL,
                $COL_TARIFA_DIA REAL NOT NULL,
                $COL_TARIFA_VUELTA REAL NOT NULL,
                $COL_SYNC INTEGER NOT NULL DEFAULT 1
            )
        """.trimIndent()

        val crearTablaSolicitudes = """
            CREATE TABLE $TABLA_SOLICITUDES (
                $COL_SOL_ID TEXT PRIMARY KEY,
                $COL_SOL_PLACA TEXT NOT NULL,
                $COL_SOL_EMAIL TEXT NOT NULL,
                $COL_SOL_NOMBRE TEXT,
                $COL_SOL_ESTADO TEXT NOT NULL,
                $COL_SOL_FECHA INTEGER NOT NULL,
                $COL_SYNC INTEGER NOT NULL DEFAULT 1
            )
        """.trimIndent()

        db.execSQL(crearTablaSesion)
        db.execSQL(crearTablaEliminaciones)
        db.execSQL(crearTablaVehiculos)
        db.execSQL(crearTablaMovimientos)
        db.execSQL(crearTablaTarifas)
        db.execSQL(crearTablaSolicitudes)

        db.execSQL("INSERT INTO $TABLA_TARIFAS VALUES ('Auto', 7.0, 3.0, 3.0, 1)")
        db.execSQL("INSERT INTO $TABLA_TARIFAS VALUES ('Moto', 5.0, 3.0, 3.0, 1)")
        db.execSQL("INSERT INTO $TABLA_TARIFAS VALUES ('Camión', 0.0, 0.0, 3.0, 1)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLA_SESION")
        db.execSQL("DROP TABLE IF EXISTS $TABLA_COLA_ELIMINACIONES")
        db.execSQL("DROP TABLE IF EXISTS $TABLA_VEHICULOS")
        db.execSQL("DROP TABLE IF EXISTS $TABLA_MOVIMIENTOS")
        db.execSQL("DROP TABLE IF EXISTS $TABLA_TARIFAS")
        db.execSQL("DROP TABLE IF EXISTS $TABLA_SOLICITUDES")
        onCreate(db)
    }
}
