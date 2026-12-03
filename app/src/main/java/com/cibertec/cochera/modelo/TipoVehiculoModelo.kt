package com.cibertec.cochera.modelo

enum class TipoVehiculoModelo(val valor: String) {
    AUTO("Auto"),
    MOTO("Moto"),
    CAMION("Camión");

    companion object {
        fun desdeString(valor: String?): TipoVehiculoModelo {
            return entries.firstOrNull { it.valor.equals(valor, ignoreCase = true) } ?: AUTO
        }
    }
}

enum class ModalidadTarifa(val etiqueta: String) {
    DIA("Día"),
    NOCHE("Noche"),
    VUELTA("Vuelta")
}

data class TarifaModelo(
    val tipoVehiculo: String = TipoVehiculoModelo.AUTO.valor,
    val precioNoche: Double = 0.0,
    val precioDia: Double = 0.0,
    val precioVuelta: Double = 0.0
)
