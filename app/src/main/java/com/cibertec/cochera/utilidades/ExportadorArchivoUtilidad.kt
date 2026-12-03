package com.cibertec.cochera.utilidades

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** Resultado tipado de la exportación de reportes locales. */
sealed class ResultadoExportacion {
    data class Exito(val nombreArchivo: String, val ubicacion: String) : ResultadoExportacion()
    data class Error(val mensaje: String) : ResultadoExportacion()
}

/** Utilidad encargada de guardar archivos CSV en la carpeta Descargas sin permisos intrusivos. */
object ExportadorArchivoUtilidad {

    /**
     * Guarda el contenido CSV en la carpeta pública de Descargas (Android 10+)
     * o en el directorio de descargas de la aplicación (Android 7-9).
     */
    suspend fun guardarCsvEnDescargas(
        context: Context,
        nombreArchivo: String,
        contenido: String
    ): ResultadoExportacion = withContext(Dispatchers.IO) {
        try {
            val bytes = contenido.toByteArray(Charsets.UTF_8)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val valores = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, nombreArchivo)
                    put(MediaStore.Downloads.MIME_TYPE, "text/csv")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }

                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores)
                    ?: return@withContext ResultadoExportacion.Error("No se pudo crear el archivo en Descargas.")

                try {
                    val stream = resolver.openOutputStream(uri)
                        ?: throw IllegalStateException("No se pudo abrir el flujo de escritura.")
                    stream.use { it.write(bytes) }

                    valores.clear()
                    valores.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, valores, null, null)

                    ResultadoExportacion.Exito(
                        nombreArchivo = nombreArchivo,
                        ubicacion = "Descargas/$nombreArchivo"
                    )
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
            } else {
                val carpetaDescargas = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: context.filesDir
                if (!carpetaDescargas.exists()) {
                    carpetaDescargas.mkdirs()
                }
                val archivo = File(carpetaDescargas, nombreArchivo)
                FileOutputStream(archivo).use { it.write(bytes) }

                ResultadoExportacion.Exito(
                    nombreArchivo = nombreArchivo,
                    ubicacion = archivo.absolutePath
                )
            }
        } catch (e: Exception) {
            ResultadoExportacion.Error("No se pudo descargar el reporte: ${e.localizedMessage ?: "Error desconocido"}")
        }
    }
}
