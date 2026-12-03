package com.cibertec.cochera.utilidades

import com.cibertec.cochera.modelo.EstadoPago
import com.cibertec.cochera.modelo.ModalidadTarifa
import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.modelo.VehiculoModelo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Criterios temporales soportados en el módulo de contabilidad por vehículo. */
enum class FiltroContabilidad(val etiqueta: String) {
    DIA("Día"),
    MES("Mes"),
    ANIO("Año")
}

/** Resumen contable calculado para un vehículo y período específico. */
data class ResumenContabilidadVehiculo(
    val movimientosFiltrados: List<RegistroMovimientoModelo>,
    val totalGeneral: Double,
    val totalPagado: Double,
    val totalPendiente: Double,
    val cantidadRegistros: Int,
    val conteoNoche: Int,
    val totalNoche: Double,
    val conteoDia: Int,
    val totalDia: Double,
    val conteoVuelta: Int,
    val totalVuelta: Double
)

/** Funciones puras para filtrar movimientos, calcular totales contables y construir reportes CSV. */
object ContabilidadUtilidad {

    private val localePeru = Locale("es", "PE")

    /** Calcula el rango [inicioMs, finMs] inclusivo correspondiente al filtro y fecha de referencia. */
    fun calcularRangoPeriodo(
        filtro: FiltroContabilidad,
        fechaReferencia: Calendar
    ): Pair<Long, Long> {
        val inicio = (fechaReferencia.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            when (filtro) {
                FiltroContabilidad.DIA -> Unit
                FiltroContabilidad.MES -> set(Calendar.DAY_OF_MONTH, 1)
                FiltroContabilidad.ANIO -> set(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val fin = (fechaReferencia.clone() as Calendar).apply {
            when (filtro) {
                FiltroContabilidad.DIA -> Unit
                FiltroContabilidad.MES -> set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                FiltroContabilidad.ANIO -> {
                    set(Calendar.MONTH, Calendar.DECEMBER)
                    set(Calendar.DAY_OF_MONTH, 31)
                }
            }
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }

        return inicio.timeInMillis to fin.timeInMillis
    }

    /** Filtra los movimientos de un vehículo (por ID o placa) dentro del período seleccionado. */
    fun filtrarMovimientosPorPeriodo(
        movimientos: List<RegistroMovimientoModelo>,
        vehiculo: VehiculoModelo?,
        vehiculoIdFallback: String,
        filtro: FiltroContabilidad,
        fechaReferencia: Calendar
    ): List<RegistroMovimientoModelo> {
        val (inicioMs, finMs) = calcularRangoPeriodo(filtro, fechaReferencia)
        return movimientos
            .filter { mov ->
                val coincideVehiculo = vehiculo?.perteneceMovimiento(mov)
                    ?: (mov.vehiculoId == vehiculoIdFallback ||
                        (mov.placa.isNotBlank() && mov.placa.equals(vehiculoIdFallback, ignoreCase = true)))
                coincideVehiculo && mov.horaIngreso in inicioMs..finMs
            }
            .sortedByDescending { it.horaIngreso }
    }

    /** Calcula totales generales, pagados, pendientes y desglose por modalidad. */
    fun calcularResumen(movimientosFiltrados: List<RegistroMovimientoModelo>): ResumenContabilidadVehiculo {
        var totalGeneral = 0.0
        var totalPagado = 0.0
        var totalPendiente = 0.0
        var conteoNoche = 0
        var totalNoche = 0.0
        var conteoDia = 0
        var totalDia = 0.0
        var conteoVuelta = 0
        var totalVuelta = 0.0

        for (mov in movimientosFiltrados) {
            totalGeneral += mov.montoCobrado
            if (mov.estadoPago.equals(EstadoPago.PAGADO.name, ignoreCase = true)) {
                totalPagado += mov.montoCobrado
            } else {
                totalPendiente += mov.montoCobrado
            }

            when (mov.modalidad.uppercase()) {
                ModalidadTarifa.NOCHE.name -> {
                    conteoNoche++
                    totalNoche += mov.montoCobrado
                }
                ModalidadTarifa.DIA.name -> {
                    conteoDia++
                    totalDia += mov.montoCobrado
                }
                else -> {
                    conteoVuelta++
                    totalVuelta += mov.montoCobrado
                }
            }
        }

        return ResumenContabilidadVehiculo(
            movimientosFiltrados = movimientosFiltrados,
            totalGeneral = totalGeneral,
            totalPagado = totalPagado,
            totalPendiente = totalPendiente,
            cantidadRegistros = movimientosFiltrados.size,
            conteoNoche = conteoNoche,
            totalNoche = totalNoche,
            conteoDia = conteoDia,
            totalDia = totalDia,
            conteoVuelta = conteoVuelta,
            totalVuelta = totalVuelta
        )
    }

    /** Desplaza la fecha de referencia hacia adelante o atrás según el filtro activo. */
    fun moverPeriodo(
        fechaReferencia: Calendar,
        filtro: FiltroContabilidad,
        delta: Int
    ): Calendar {
        return (fechaReferencia.clone() as Calendar).apply {
            val campo = when (filtro) {
                FiltroContabilidad.DIA -> Calendar.DAY_OF_MONTH
                FiltroContabilidad.MES -> Calendar.MONTH
                FiltroContabilidad.ANIO -> Calendar.YEAR
            }
            add(campo, delta)
        }
    }

    /** Devuelve el texto legible del período para mostrar en UI y encabezados de reporte. */
    fun formatearPeriodo(
        filtro: FiltroContabilidad,
        fechaReferencia: Calendar
    ): String {
        return when (filtro) {
            FiltroContabilidad.DIA -> {
                SimpleDateFormat("dd 'de' MMMM, yyyy", localePeru).format(fechaReferencia.time)
            }
            FiltroContabilidad.MES -> {
                SimpleDateFormat("MMMM yyyy", localePeru)
                    .format(fechaReferencia.time)
                    .replaceFirstChar { it.uppercase() }
            }
            FiltroContabilidad.ANIO -> {
                "Año ${fechaReferencia.get(Calendar.YEAR)}"
            }
        }
    }

    /** Construye un nombre de archivo descriptivo y seguro para guardar el reporte CSV. */
    fun construirNombreArchivoCsv(
        vehiculo: VehiculoModelo?,
        identificadorFallback: String,
        filtro: FiltroContabilidad,
        fechaReferencia: Calendar
    ): String {
        val etiquetaBase = (vehiculo?.identificadorVisible()?.ifBlank { identificadorFallback } ?: identificadorFallback)
            .trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9_-]"), "_")
        val sufijoFecha = when (filtro) {
            FiltroContabilidad.DIA -> SimpleDateFormat("yyyy_MM_dd", Locale.US).format(fechaReferencia.time)
            FiltroContabilidad.MES -> SimpleDateFormat("yyyy_MM", Locale.US).format(fechaReferencia.time)
            FiltroContabilidad.ANIO -> fechaReferencia.get(Calendar.YEAR).toString()
        }
        return "Contabilidad_${etiquetaBase}_${filtro.name}_$sufijoFecha.csv"
    }

    /** Genera el contenido CSV con BOM UTF-8, resumen contable y detalle de movimientos del período. */
    fun generarContenidoCsv(
        vehiculo: VehiculoModelo?,
        identificadorFallback: String,
        filtro: FiltroContabilidad,
        periodoTexto: String,
        resumen: ResumenContabilidadVehiculo
    ): String {
        val sb = StringBuilder()
        // BOM UTF-8 para compatibilidad directa con Microsoft Excel en Windows/Android
        sb.append('\uFEFF')

        val propietario = vehiculo?.nombrePropietario?.ifBlank { "No registrado" } ?: "No registrado"
        val placaTexto = vehiculo?.placa?.trim()?.uppercase()?.ifBlank { "Sin placa" }
            ?: identificadorFallback.ifBlank { "Sin placa" }
        val tipoVehiculo = vehiculo?.tipoVehiculo ?: "Vehículo"
        val tipoTarifa = if (vehiculo?.usaTarifaEspecial == true) "Especial" else "Estándar"

        sb.appendLine("REPORTE CONTABLE DE VEHICULO")
        sb.appendLine("Propietario,${escaparCsv(propietario)}")
        sb.appendLine("Placa,${escaparCsv(placaTexto)}")
        sb.appendLine("Tipo Vehiculo,${escaparCsv(tipoVehiculo)}")
        sb.appendLine("Tarifa,${escaparCsv(tipoTarifa)}")
        sb.appendLine("Filtro,${escaparCsv(filtro.etiqueta)}")
        sb.appendLine("Periodo,${escaparCsv(periodoTexto)}")
        sb.appendLine("Cantidad Registros,${resumen.cantidadRegistros}")
        sb.appendLine("Total Generado (S/.),${formatearDecimalCsv(resumen.totalGeneral)}")
        sb.appendLine("Total Pagado (S/.),${formatearDecimalCsv(resumen.totalPagado)}")
        sb.appendLine("Saldo Pendiente (S/.),${formatearDecimalCsv(resumen.totalPendiente)}")
        sb.appendLine()
        sb.appendLine("DETALLE DE MOVIMIENTOS")
        sb.appendLine("Fecha Ingreso,Fecha Salida,Turno,Estado Pago,Estado Registro,Monto (S/.),Nota")

        for (mov in resumen.movimientosFiltrados) {
            val ingreso = CalculadoraTarifaUtilidad.formatearFechaHora(mov.horaIngreso)
            val salida = if (mov.horaSalida != null) {
                CalculadoraTarifaUtilidad.formatearFechaHora(mov.horaSalida)
            } else {
                "En cochera"
            }
            sb.appendLine(
                listOf(
                    escaparCsv(ingreso),
                    escaparCsv(salida),
                    escaparCsv(mov.modalidad),
                    escaparCsv(mov.estadoPago),
                    escaparCsv(mov.estadoRegistro),
                    formatearDecimalCsv(mov.montoCobrado),
                    escaparCsv(mov.nota)
                ).joinToString(",")
            )
        }

        return sb.toString()
    }

    private fun formatearDecimalCsv(monto: Double): String {
        return String.format(Locale.US, "%.2f", monto)
    }

    private fun escaparCsv(valor: String): String {
        val limpio = valor.replace("\"", "\"\"")
        return if (limpio.contains(',') || limpio.contains('"') || limpio.contains('\n')) {
            "\"$limpio\""
        } else {
            limpio
        }
    }
}
