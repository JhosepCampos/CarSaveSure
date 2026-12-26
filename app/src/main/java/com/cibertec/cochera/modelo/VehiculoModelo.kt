package com.cibertec.cochera.modelo

data class VehiculoModelo(
    val id: String = "",
    val nombrePropietario: String = "",
    val placa: String = "",
    val tipoVehiculo: String = TipoVehiculoModelo.AUTO.valor,
    val usaTarifaEspecial: Boolean = false,
    val precioNocheEspecial: Double? = null,
    val precioDiaEspecial: Double? = null,
    val precioVueltaEspecial: Double? = null,
    val clienteEmail: String = "",
    val activo: Boolean = true,
    val fechaRegistro: Long = System.currentTimeMillis()
) {
    /** Texto principal para mostrar en listas y títulos (prioriza placa si existe, si no propietario). */
    fun identificadorVisible(): String {
        return placa.trim().uppercase().ifBlank { nombrePropietario.trim() }
    }

    /** Determina si un movimiento pertenece a este vehículo por ID o, en registros antiguos, por placa. */
    fun perteneceMovimiento(movimiento: RegistroMovimientoModelo): Boolean {
        if (movimiento.vehiculoId.isNotBlank() && id.isNotBlank()) {
            return movimiento.vehiculoId == id
        }
        return placa.isNotBlank() && movimiento.placa.equals(placa, ignoreCase = true)
    }

    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "nombrePropietario" to nombrePropietario.trim(),
        "placa" to placa.trim().uppercase(),
        "tipoVehiculo" to tipoVehiculo,
        "usaTarifaEspecial" to usaTarifaEspecial,
        "precioNocheEspecial" to precioNocheEspecial,
        "precioDiaEspecial" to precioDiaEspecial,
        "precioVueltaEspecial" to precioVueltaEspecial,
        "clienteEmail" to clienteEmail.trim().lowercase(),
        "activo" to activo,
        "fechaRegistro" to fechaRegistro
    )
}
