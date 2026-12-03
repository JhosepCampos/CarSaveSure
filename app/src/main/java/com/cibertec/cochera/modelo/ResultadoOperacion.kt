package com.cibertec.cochera.modelo

sealed class ResultadoOperacion<out T> {
    object Cargando : ResultadoOperacion<Nothing>()
    data class Exito<out T>(val datos: T) : ResultadoOperacion<T>()
    data class Error(val mensaje: String, val excepcion: Throwable? = null) : ResultadoOperacion<Nothing>()
}

