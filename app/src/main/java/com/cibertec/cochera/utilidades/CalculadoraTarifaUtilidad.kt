package com.cibertec.cochera.utilidades

import com.cibertec.cochera.modelo.ModalidadTarifa
import com.cibertec.cochera.modelo.TarifaModelo
import com.cibertec.cochera.modelo.VehiculoModelo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object CalculadoraTarifaUtilidad {

    fun formatearFechaHora(timestamp: Long?): String {
        if (timestamp == null || timestamp <= 0) return "--/--/---- --:--"
        val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        return formato.format(Date(timestamp))
    }

    /** Verifica si dos instantes de tiempo pertenecen exactamente al mismo día calendario local. */
    fun esMismoDia(timestampA: Long, timestampB: Long): Boolean {
        val calA = Calendar.getInstance().apply { timeInMillis = timestampA }
        val calB = Calendar.getInstance().apply { timeInMillis = timestampB }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
    }

    fun calcularMontoParaVehiculo(
        modalidad: String,
        vehiculo: VehiculoModelo?,
        tarifaEstandar: TarifaModelo?
    ): Double {
        // 1. Si el vehículo tiene tarifa especial activada
        if (vehiculo != null && vehiculo.usaTarifaEspecial) {
            val montoEsp = when (modalidad.uppercase()) {
                ModalidadTarifa.NOCHE.name -> vehiculo.precioNocheEspecial
                ModalidadTarifa.DIA.name -> vehiculo.precioDiaEspecial
                ModalidadTarifa.VUELTA.name -> vehiculo.precioVueltaEspecial
                else -> vehiculo.precioVueltaEspecial
            }
            if (montoEsp != null && montoEsp > 0.0) {
                return montoEsp
            }
        }

        // 2. Si no tiene tarifa especial, usa la tarifa estándar del sistema
        if (tarifaEstandar != null) {
            return when (modalidad.uppercase()) {
                ModalidadTarifa.NOCHE.name -> tarifaEstandar.precioNoche
                ModalidadTarifa.DIA.name -> tarifaEstandar.precioDia
                ModalidadTarifa.VUELTA.name -> tarifaEstandar.precioVuelta
                else -> tarifaEstandar.precioVuelta
            }
        }

        // 3. Respaldo por defecto
        return when (modalidad.uppercase()) {
            ModalidadTarifa.NOCHE.name -> 7.0
            ModalidadTarifa.DIA.name -> 3.0
            else -> 3.0
        }
    }
}
