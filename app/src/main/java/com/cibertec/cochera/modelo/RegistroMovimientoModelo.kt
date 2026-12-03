package com.cibertec.cochera.modelo

enum class EstadoPago {
    PAGADO,
    DEBE
}

enum class EstadoRegistro {
    ACTIVO,
    INACTIVO
}

data class RegistroMovimientoModelo(
    val id: String = "",
    val vehiculoId: String = "",
    val placa: String = "",
    val tipoVehiculo: String = TipoVehiculoModelo.AUTO.valor,
    val modalidad: String = ModalidadTarifa.NOCHE.name,
    val horaIngreso: Long = System.currentTimeMillis(),
    val horaSalida: Long? = null,
    val montoCobrado: Double = 0.0,
    val estadoPago: String = EstadoPago.DEBE.name,
    val estadoRegistro: String = EstadoRegistro.ACTIVO.name,
    val nota: String = "",
    val clienteEmail: String = ""
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "vehiculoId" to vehiculoId,
        "placa" to placa.trim().uppercase(),
        "tipoVehiculo" to tipoVehiculo,
        "modalidad" to modalidad,
        "horaIngreso" to horaIngreso,
        "horaSalida" to horaSalida,
        "montoCobrado" to montoCobrado,
        "estadoPago" to estadoPago,
        "estadoRegistro" to estadoRegistro,
        "nota" to nota,
        "clienteEmail" to clienteEmail.trim().lowercase()
    )
}
