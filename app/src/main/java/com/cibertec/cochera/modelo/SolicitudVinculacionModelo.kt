package com.cibertec.cochera.modelo

enum class EstadoSolicitud {
    PENDIENTE,
    APROBADA,
    RECHAZADA
}

data class SolicitudVinculacionModelo(
    val id: String = "",
    val placa: String = "",
    val clienteEmail: String = "",
    val clienteNombre: String = "",
    val estado: String = EstadoSolicitud.PENDIENTE.name,
    val fechaSolicitud: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "placa" to placa.trim().uppercase(),
        "clienteEmail" to clienteEmail.trim().lowercase(),
        "clienteNombre" to clienteNombre,
        "estado" to estado,
        "fechaSolicitud" to fechaSolicitud
    )
}

