package com.cibertec.cochera.utilidades

import com.cibertec.cochera.modelo.EstadoPago
import com.cibertec.cochera.modelo.ModalidadTarifa
import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.modelo.VehiculoModelo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ContabilidadUtilidadTest {

    private fun crearFecha(anio: Int, mesZeroBased: Int, dia: Int, hora: Int = 12): Calendar {
        return Calendar.getInstance().apply {
            set(anio, mesZeroBased, dia, hora, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    @Test
    fun filtrarPorDiaMesYAnio_separaCorrectamenteLosPeriodos() {
        val vehiculo = VehiculoModelo(
            id = "veh-1",
            nombrePropietario = "Juan Pérez",
            placa = "ABC-123"
        )
        val movMismoDia = RegistroMovimientoModelo(
            id = "1",
            vehiculoId = "veh-1",
            placa = vehiculo.placa,
            modalidad = ModalidadTarifa.NOCHE.name,
            horaIngreso = crearFecha(2026, Calendar.NOVEMBER, 22, 20).timeInMillis,
            montoCobrado = 7.0,
            estadoPago = EstadoPago.PAGADO.name
        )
        val movMismoMesOtroDia = RegistroMovimientoModelo(
            id = "2",
            vehiculoId = "veh-1",
            placa = vehiculo.placa,
            modalidad = ModalidadTarifa.DIA.name,
            horaIngreso = crearFecha(2026, Calendar.NOVEMBER, 10, 9).timeInMillis,
            montoCobrado = 3.0,
            estadoPago = EstadoPago.DEBE.name
        )
        val movMismoAnioOtroMes = RegistroMovimientoModelo(
            id = "3",
            vehiculoId = "veh-1",
            placa = vehiculo.placa,
            modalidad = ModalidadTarifa.VUELTA.name,
            horaIngreso = crearFecha(2026, Calendar.OCTOBER, 5, 14).timeInMillis,
            montoCobrado = 2.0,
            estadoPago = EstadoPago.PAGADO.name
        )
        val movOtroVehiculo = RegistroMovimientoModelo(
            id = "4",
            vehiculoId = "veh-2",
            placa = "XYZ-999",
            modalidad = ModalidadTarifa.NOCHE.name,
            horaIngreso = crearFecha(2026, Calendar.NOVEMBER, 22, 21).timeInMillis,
            montoCobrado = 10.0,
            estadoPago = EstadoPago.PAGADO.name
        )

        val todos = listOf(movMismoDia, movMismoMesOtroDia, movMismoAnioOtroMes, movOtroVehiculo)
        val fechaRef = crearFecha(2026, Calendar.NOVEMBER, 22)

        val delDia = ContabilidadUtilidad.filtrarMovimientosPorPeriodo(todos, vehiculo, vehiculo.id, FiltroContabilidad.DIA, fechaRef)
        assertEquals(1, delDia.size)
        assertEquals(7.0, ContabilidadUtilidad.calcularResumen(delDia).totalGeneral, 0.001)

        val delMes = ContabilidadUtilidad.filtrarMovimientosPorPeriodo(todos, vehiculo, vehiculo.id, FiltroContabilidad.MES, fechaRef)
        assertEquals(2, delMes.size)
        val resumenMes = ContabilidadUtilidad.calcularResumen(delMes)
        assertEquals(10.0, resumenMes.totalGeneral, 0.001)
        assertEquals(7.0, resumenMes.totalPagado, 0.001)
        assertEquals(3.0, resumenMes.totalPendiente, 0.001)

        val delAnio = ContabilidadUtilidad.filtrarMovimientosPorPeriodo(todos, vehiculo, vehiculo.id, FiltroContabilidad.ANIO, fechaRef)
        assertEquals(3, delAnio.size)
        assertEquals(12.0, ContabilidadUtilidad.calcularResumen(delAnio).totalGeneral, 0.001)
    }

    @Test
    fun generarContenidoCsv_incluyePropietarioTotalesYEscapado() {
        val vehiculo = VehiculoModelo(
            id = "veh-5gg",
            nombrePropietario = "María Gómez",
            placa = "5GG4GG4G",
            tipoVehiculo = "Auto",
            usaTarifaEspecial = true
        )
        val mov = RegistroMovimientoModelo(
            id = "10",
            vehiculoId = vehiculo.id,
            placa = vehiculo.placa,
            modalidad = ModalidadTarifa.NOCHE.name,
            horaIngreso = crearFecha(2026, Calendar.NOVEMBER, 22, 18).timeInMillis,
            montoCobrado = 7.5,
            estadoPago = EstadoPago.DEBE.name,
            nota = "Cliente habitual, turno noche"
        )
        val resumen = ContabilidadUtilidad.calcularResumen(listOf(mov))

        val csv = ContabilidadUtilidad.generarContenidoCsv(
            vehiculo = vehiculo,
            identificadorFallback = vehiculo.id,
            filtro = FiltroContabilidad.DIA,
            periodoTexto = "22 de noviembre, 2026",
            resumen = resumen
        )

        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("Propietario,María Gómez"))
        assertTrue(csv.contains("Total Generado (S/.),7.50"))
        assertTrue(csv.contains("\"Cliente habitual, turno noche\""))
    }
}
