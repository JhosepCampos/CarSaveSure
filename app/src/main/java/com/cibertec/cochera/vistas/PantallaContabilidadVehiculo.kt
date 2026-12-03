package com.cibertec.cochera.vistas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cibertec.cochera.R
import com.cibertec.cochera.modelo.EstadoPago
import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.modelo.UsuarioModelo
import com.cibertec.cochera.ui.theme.*
import com.cibertec.cochera.utilidades.CalculadoraTarifaUtilidad
import com.cibertec.cochera.utilidades.ContabilidadUtilidad
import com.cibertec.cochera.utilidades.ExportadorArchivoUtilidad
import com.cibertec.cochera.utilidades.FiltroContabilidad
import com.cibertec.cochera.utilidades.ResultadoExportacion
import com.cibertec.cochera.utilidades.ResumenContabilidadVehiculo
import com.cibertec.cochera.vistamodelo.VehiculosViewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

/**
 * Pantalla de detalle contable por vehículo. Permite filtrar ingresos totales por Día, Mes o Año,
 * navegar entre períodos y descargar un reporte CSV acorde al filtro activo.
 */
@Composable
fun PantallaContabilidadVehiculo(
    vehiculoId: String,
    usuario: UsuarioModelo?,
    viewModel: VehiculosViewModel,
    alVolver: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val estado by viewModel.estadoUI.collectAsState()
    var filtroSeleccionado by remember { mutableStateOf(FiltroContabilidad.MES) }
    var fechaReferencia by remember { mutableStateOf(Calendar.getInstance()) }
    var descargandoReporte by remember { mutableStateOf(false) }

    LaunchedEffect(usuario) {
        viewModel.establecerUsuarioActual(usuario)
        viewModel.cargarDatos(usuario)
    }

    val vehiculoInfo = remember(estado.vehiculosPadron, vehiculoId) {
        estado.vehiculosPadron.firstOrNull {
            it.id == vehiculoId || (it.placa.isNotBlank() && it.placa.equals(vehiculoId, ignoreCase = true))
        }
    }

    val tituloIdentificador = vehiculoInfo?.identificadorVisible()?.ifBlank { vehiculoId } ?: vehiculoId

    val periodoTexto = remember(filtroSeleccionado, fechaReferencia.timeInMillis) {
        ContabilidadUtilidad.formatearPeriodo(filtroSeleccionado, fechaReferencia)
    }

    val resumen = remember(estado.movimientos, vehiculoInfo, vehiculoId, filtroSeleccionado, fechaReferencia.timeInMillis) {
        val filtrados = ContabilidadUtilidad.filtrarMovimientosPorPeriodo(
            movimientos = estado.movimientos,
            vehiculo = vehiculoInfo,
            vehiculoIdFallback = vehiculoId,
            filtro = filtroSeleccionado,
            fechaReferencia = fechaReferencia
        )
        ContabilidadUtilidad.calcularResumen(filtrados)
    }

    Scaffold(
        topBar = {
            TopBarPersonalizada(
                titulo = "Contabilidad: $tituloIdentificador",
                alVolver = alVolver,
                acciones = {
                    IconButton(onClick = { viewModel.cargarDatos(usuario) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sincronizar")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TarjetaCabeceraContabilidad(
                    placa = vehiculoInfo?.placa ?: "",
                    nombrePropietario = vehiculoInfo?.nombrePropietario ?: "",
                    identificadorFallback = tituloIdentificador,
                    tipoVehiculo = vehiculoInfo?.tipoVehiculo,
                    usaEspecial = vehiculoInfo?.usaTarifaEspecial == true
                )
            }

            item {
                SelectorFiltroPeriodo(
                    filtroSeleccionado = filtroSeleccionado,
                    periodoTexto = periodoTexto,
                    onSeleccionarFiltro = { filtroSeleccionado = it },
                    onPeriodoAnterior = {
                        fechaReferencia = ContabilidadUtilidad.moverPeriodo(fechaReferencia, filtroSeleccionado, -1)
                    },
                    onPeriodoSiguiente = {
                        fechaReferencia = ContabilidadUtilidad.moverPeriodo(fechaReferencia, filtroSeleccionado, 1)
                    },
                    onIrAHoy = { fechaReferencia = Calendar.getInstance() }
                )
            }

            item {
                TarjetaResumenFinanciero(resumen = resumen)
            }

            item {
                Button(
                    onClick = {
                        if (descargandoReporte) return@Button
                        descargandoReporte = true
                        scope.launch {
                            val nombreArchivo = ContabilidadUtilidad.construirNombreArchivoCsv(
                                vehiculo = vehiculoInfo,
                                identificadorFallback = tituloIdentificador,
                                filtro = filtroSeleccionado,
                                fechaReferencia = fechaReferencia
                            )
                            val contenidoCsv = ContabilidadUtilidad.generarContenidoCsv(
                                vehiculo = vehiculoInfo,
                                identificadorFallback = tituloIdentificador,
                                filtro = filtroSeleccionado,
                                periodoTexto = periodoTexto,
                                resumen = resumen
                            )
                            val resultado = ExportadorArchivoUtilidad.guardarCsvEnDescargas(
                                context = context,
                                nombreArchivo = nombreArchivo,
                                contenido = contenidoCsv
                            )
                            descargandoReporte = false
                            val mensaje = when (resultado) {
                                is ResultadoExportacion.Exito -> "Reporte guardado: ${resultado.ubicacion}"
                                is ResultadoExportacion.Error -> resultado.mensaje
                            }
                            snackbarHostState.showSnackbar(mensaje)
                        }
                    },
                    enabled = !descargandoReporte,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (descargandoReporte) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.Download, contentDescription = null)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Descargar Reporte (${filtroSeleccionado.etiqueta}) - CSV",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item {
                Text(
                    text = "Detalle del período (${resumen.cantidadRegistros})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextoOscuro
                )
            }

            if (resumen.movimientosFiltrados.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SuperficieClaro),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No hay movimientos registrados para este período.",
                                color = TextoSecundario,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                items(resumen.movimientosFiltrados, key = { it.id }) { mov ->
                    TarjetaDetalleContableMovimiento(movimiento = mov)
                }
            }
        }
    }
}

@Composable
private fun TarjetaCabeceraContabilidad(
    placa: String,
    nombrePropietario: String,
    identificadorFallback: String,
    tipoVehiculo: String?,
    usaEspecial: Boolean
) {
    val icono = iconoParaTipoVehiculo(tipoVehiculo ?: "Auto")
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = if (placa.isNotBlank()) "Placa: $placa" else "Propietario: $identificadorFallback",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (placa.isNotBlank() && nombrePropietario.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.label_propietario, nombrePropietario),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoOscuro
                    )
                }
                val prefijoPlaca = if (placa.isBlank()) "${stringResource(R.string.vehiculo_sin_placa)} • " else ""
                Text(
                    text = "$prefijoPlaca${tipoVehiculo ?: "Vehículo"} • Tarifa: ${if (usaEspecial) "Especial" else "Estándar"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
            }
        }
    }
}

@Composable
private fun SelectorFiltroPeriodo(
    filtroSeleccionado: FiltroContabilidad,
    periodoTexto: String,
    onSeleccionarFiltro: (FiltroContabilidad) -> Unit,
    onPeriodoAnterior: () -> Unit,
    onPeriodoSiguiente: () -> Unit,
    onIrAHoy: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieClaro),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FiltroContabilidad.entries.forEach { filtro ->
                    val seleccionado = filtro == filtroSeleccionado
                    FilterChip(
                        selected = seleccionado,
                        onClick = { onSeleccionarFiltro(filtro) },
                        label = {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(filtro.etiqueta, fontWeight = FontWeight.SemiBold)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPeriodoAnterior) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Período anterior")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = periodoTexto,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = AzulPrimario
                    )
                    TextButton(
                        onClick = onIrAHoy,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Text("Ir a actual", fontSize = 11.sp)
                    }
                }

                IconButton(onClick = onPeriodoSiguiente) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Período siguiente")
                }
            }
        }
    }
}

@Composable
private fun TarjetaResumenFinanciero(resumen: ResumenContabilidadVehiculo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieClaro),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total del Período",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario
                    )
                    Text(
                        text = formatearMoneda(resumen.totalGeneral),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AzulPrimario
                    )
                }
                BadgeEstado(
                    texto = "${resumen.cantidadRegistros} reg.",
                    colorFondo = BordeGris,
                    colorTexto = TextoOscuro
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BordeGris)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricaSecundaria(
                    titulo = "Pagado",
                    valor = formatearMoneda(resumen.totalPagado),
                    colorValor = VerdeExito
                )
                MetricaSecundaria(
                    titulo = "Pendiente (Debe)",
                    valor = formatearMoneda(resumen.totalPendiente),
                    colorValor = if (resumen.totalPendiente > 0.0) RojoAlerta else TextoSecundario,
                    alineacionFin = true
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BordeGris)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ResumenModalidadItem("Noche", resumen.conteoNoche, resumen.totalNoche)
                ResumenModalidadItem("Día", resumen.conteoDia, resumen.totalDia)
                ResumenModalidadItem("Vuelta", resumen.conteoVuelta, resumen.totalVuelta)
            }
        }
    }
}

@Composable
private fun MetricaSecundaria(
    titulo: String,
    valor: String,
    colorValor: Color,
    alineacionFin: Boolean = false
) {
    Column(
        horizontalAlignment = if (alineacionFin) Alignment.End else Alignment.Start
    ) {
        Text(text = titulo, fontSize = 12.sp, color = TextoSecundario)
        Text(text = valor, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorValor)
    }
}

@Composable
private fun ResumenModalidadItem(
    etiqueta: String,
    conteo: Int,
    total: Double
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "$etiqueta ($conteo)", fontSize = 11.sp, color = TextoSecundario)
        Text(
            text = formatearMoneda(total),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextoOscuro
        )
    }
}

@Composable
private fun TarjetaDetalleContableMovimiento(movimiento: RegistroMovimientoModelo) {
    val esPagado = movimiento.estadoPago.equals(EstadoPago.PAGADO.name, ignoreCase = true)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieClaro),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = "Turno: ${movimiento.modalidad}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextoOscuro
                )
                Text(
                    text = "Ingreso: ${CalculadoraTarifaUtilidad.formatearFechaHora(movimiento.horaIngreso)}",
                    fontSize = 12.sp,
                    color = TextoSecundario
                )
                if (movimiento.nota.isNotBlank()) {
                    Text(
                        text = "Nota: ${movimiento.nota}",
                        fontSize = 11.sp,
                        color = TextoSecundario
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatearMoneda(movimiento.montoCobrado),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = if (esPagado) AzulPrimario else RojoAlerta
                )
                Spacer(modifier = Modifier.height(4.dp))
                BadgeEstado(
                    texto = if (esPagado) "Pagado" else "Debe",
                    colorFondo = if (esPagado) VerdeExitoFondo else RojoAlertaFondo,
                    colorTexto = if (esPagado) VerdeExito else RojoAlerta
                )
            }
        }
    }
}

private fun formatearMoneda(monto: Double): String {
    return "S/. ${String.format(Locale.US, "%.2f", monto)}"
}
