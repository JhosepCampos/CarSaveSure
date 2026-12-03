package com.cibertec.cochera.vistas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cibertec.cochera.R
import com.cibertec.cochera.modelo.ModalidadTarifa
import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.modelo.TipoVehiculoModelo
import com.cibertec.cochera.modelo.UsuarioModelo
import com.cibertec.cochera.ui.theme.*
import com.cibertec.cochera.utilidades.CalculadoraTarifaUtilidad
import com.cibertec.cochera.vistamodelo.VehiculosViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaCalendarioVehiculo(
    vehiculoId: String,
    usuario: UsuarioModelo?,
    viewModel: VehiculosViewModel,
    alVolver: () -> Unit
) {
    val estado by viewModel.estadoUI.collectAsState()
    var calendarMesActual by remember { mutableStateOf(Calendar.getInstance()) }

    var diaSeleccionadoCal by remember { mutableStateOf<Calendar?>(null) }
    var mostrarModalDia by remember { mutableStateOf(false) }

    var movimientoParaCobrar by remember { mutableStateOf<RegistroMovimientoModelo?>(null) }
    var dialogoCobroVisible by remember { mutableStateOf(false) }

    // Estado para el modal de edición de tarifa especial
    var dialogoTarifaEspecialVisible by remember { mutableStateOf(false) }
    var mensajeTarifaEspecial by remember { mutableStateOf<String?>(null) }

    val vehiculoInfo = remember(estado.vehiculosPadron, vehiculoId) {
        estado.vehiculosPadron.firstOrNull {
            it.id == vehiculoId || (it.placa.isNotBlank() && it.placa.equals(vehiculoId, ignoreCase = true))
        }
    }

    val movimientosDeEsteVehiculo = remember(estado.movimientos, vehiculoInfo, vehiculoId) {
        estado.movimientos.filter { mov ->
            vehiculoInfo?.perteneceMovimiento(mov)
                ?: (mov.vehiculoId == vehiculoId || (mov.placa.isNotBlank() && mov.placa.equals(vehiculoId, ignoreCase = true)))
        }
    }

    val tituloIdentificador = vehiculoInfo?.identificadorVisible()?.ifBlank { vehiculoId } ?: vehiculoId

    val totalDeuda = remember(movimientosDeEsteVehiculo) {
        movimientosDeEsteVehiculo
            .filter { it.estadoPago.equals("DEBE", ignoreCase = true) }
            .sumOf { it.montoCobrado }
    }

    Scaffold(
        topBar = {
            TopBarPersonalizada(
                titulo = "Calendario: $tituloIdentificador",
                alVolver = alVolver,
                acciones = {
                    IconButton(onClick = { viewModel.cargarDatos(usuario) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sincronizar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = if (vehiculoInfo?.placa?.isNotBlank() == true) {
                                "Placa: ${vehiculoInfo.placa}"
                            } else {
                                "Propietario: $tituloIdentificador"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (vehiculoInfo?.placa?.isNotBlank() == true && vehiculoInfo.nombrePropietario.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.label_propietario, vehiculoInfo.nombrePropietario),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoOscuro
                            )
                        }
                        if (vehiculoInfo?.usaTarifaEspecial == true && usuario?.esCliente() == false) {
                            // Tarifa especial: clickeable para admin/trabajador
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { dialogoTarifaEspecialVisible = true }
                            ) {
                                Text(
                                    text = "Especial (N: ${vehiculoInfo.precioNocheEspecial ?: "-"}, D: ${vehiculoInfo.precioDiaEspecial ?: "-"}, V: ${vehiculoInfo.precioVueltaEspecial ?: "-"})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Editar tarifa especial",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "${vehiculoInfo?.tipoVehiculo ?: "Vehículo"} • Tarifa: " +
                                        if (vehiculoInfo?.usaTarifaEspecial == true) "Especial (N: ${vehiculoInfo.precioNocheEspecial ?: "-"}, D: ${vehiculoInfo.precioDiaEspecial ?: "-"}, V: ${vehiculoInfo.precioVueltaEspecial ?: "-"})"
                                        else "Estándar",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario
                            )
                        }
                    }
                    if (totalDeuda > 0.0) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Saldo Pendiente", fontSize = 11.sp, color = RojoAlerta, fontWeight = FontWeight.SemiBold)
                            Text("S/. ${String.format("%.2f", totalDeuda)}", color = RojoAlerta, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                    } else {
                        BadgeEstado("Al Día", VerdeExitoFondo, VerdeExito)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            CalendarioMensualView(
                calendar = calendarMesActual,
                movimientos = movimientosDeEsteVehiculo,
                onMesAnterior = {
                    val c = calendarMesActual.clone() as Calendar
                    c.add(Calendar.MONTH, -1)
                    calendarMesActual = c
                },
                onMesSiguiente = {
                    val c = calendarMesActual.clone() as Calendar
                    c.add(Calendar.MONTH, 1)
                    calendarMesActual = c
                },
                onDiaClick = { diaCal ->
                    diaSeleccionadoCal = diaCal
                    mostrarModalDia = true
                }
            )
        }
    }

    // Modal del Día seleccionado para ESTE vehículo
    if (mostrarModalDia && diaSeleccionadoCal != null) {
        val diaCal = diaSeleccionadoCal!!
        val inicioDia = diaCal.clone() as Calendar
        inicioDia.set(Calendar.HOUR_OF_DAY, 0)
        inicioDia.set(Calendar.MINUTE, 0)
        inicioDia.set(Calendar.SECOND, 0)
        inicioDia.set(Calendar.MILLISECOND, 0)

        val finDia = diaCal.clone() as Calendar
        finDia.set(Calendar.HOUR_OF_DAY, 23)
        finDia.set(Calendar.MINUTE, 59)
        finDia.set(Calendar.SECOND, 59)
        finDia.set(Calendar.MILLISECOND, 999)

        val movimientosDelDia = movimientosDeEsteVehiculo.filter {
            it.horaIngreso in inicioDia.timeInMillis..finDia.timeInMillis
        }

        val formatoDiaLargo = SimpleDateFormat("EEEE dd 'de' MMMM, yyyy", Locale("es", "PE"))
        val tituloFecha = formatoDiaLargo.format(diaCal.time).replaceFirstChar { it.uppercase() }

        var modoRegistroRapido by remember { mutableStateOf(false) }
        var modalidadRapida by remember { mutableStateOf(ModalidadTarifa.NOCHE.name) }

        // Previsualización de precio para el turno seleccionado
        val precioPrevisualizado = remember(modalidadRapida, vehiculoInfo) {
            CalculadoraTarifaUtilidad.calcularMontoParaVehiculo(modalidadRapida, vehiculoInfo, null)
        }

        AlertDialog(
            onDismissRequest = { mostrarModalDia = false },
            title = {
                Column {
                    Text(tituloFecha, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (vehiculoInfo?.placa?.isNotBlank() == true) "Placa: ${vehiculoInfo.placa}" else tituloIdentificador,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                ) {
                    if (usuario != null && !usuario.esCliente()) {
                        if (!modoRegistroRapido) {
                            OutlinedButton(
                                onClick = { modoRegistroRapido = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("+ Registrar turno en este día")
                            }
                        } else {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Selecciona el servicio para hoy:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (!vehiculoInfo?.tipoVehiculo.equals(TipoVehiculoModelo.CAMION.valor, ignoreCase = true)) {
                                            FilterChip(
                                                selected = modalidadRapida == ModalidadTarifa.NOCHE.name,
                                                onClick = { modalidadRapida = ModalidadTarifa.NOCHE.name },
                                                label = { Text("Noche") }
                                            )
                                            FilterChip(
                                                selected = modalidadRapida == ModalidadTarifa.DIA.name,
                                                onClick = { modalidadRapida = ModalidadTarifa.DIA.name },
                                                label = { Text("Día") }
                                            )
                                        }
                                        FilterChip(
                                            selected = modalidadRapida == ModalidadTarifa.VUELTA.name,
                                            onClick = { modalidadRapida = ModalidadTarifa.VUELTA.name },
                                            label = { Text("Vuelta") }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Tarifa a aplicar: S/. ${String.format("%.2f", precioPrevisualizado)} " +
                                                if (vehiculoInfo?.usaTarifaEspecial == true) "(Precio Especial de este auto)" else "(Tarifa Estándar)",
                                        fontSize = 11.sp,
                                        color = AzulPrimario,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            viewModel.registrarTurnoEnFecha(
                                                vehiculoId = vehiculoInfo?.id?.ifBlank { vehiculoId } ?: vehiculoId,
                                                modalidad = modalidadRapida,
                                                fechaTimestamp = diaCal.timeInMillis
                                            )
                                            modoRegistroRapido = false
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Guardar Servicio")
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (movimientosDelDia.isEmpty()) {
                        Text(
                            "Este vehículo no tuvo registros de noche, día ni vuelta en esta fecha.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxWidth()) {
                            items(movimientosDelDia) { mov ->
                                TarjetaMovimiento(
                                    movimiento = mov,
                                    usuario = usuario,
                                    alCobrarOSalida = {
                                        movimientoParaCobrar = mov
                                        dialogoCobroVisible = true
                                    },
                                    alEliminar = { viewModel.eliminarMovimiento(mov.id) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarModalDia = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    // Modal de Cobro / Actualizar Pago
    if (dialogoCobroVisible && movimientoParaCobrar != null) {
        val mov = movimientoParaCobrar!!
        var estadoPagoSeleccionado by remember { mutableStateOf(mov.estadoPago) }
        var montoAjustado by remember { mutableStateOf(mov.montoCobrado.toString()) }

        AlertDialog(
            onDismissRequest = { dialogoCobroVisible = false },
            title = { Text("Actualizar Estado de Pago: ${mov.placa.ifBlank { tituloIdentificador }}") },
            text = {
                Column {
                    Text("Servicio: ${mov.modalidad} | Tipo: ${mov.tipoVehiculo}", fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = montoAjustado,
                        onValueChange = { montoAjustado = it },
                        label = { Text("Monto a Cobrar (S/.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Estado del Pago:")
                    Row {
                        RadioButton(
                            selected = estadoPagoSeleccionado == "PAGADO",
                            onClick = { estadoPagoSeleccionado = "PAGADO" }
                        )
                        Text("Pagado", modifier = Modifier.padding(top = 12.dp))

                        Spacer(modifier = Modifier.width(16.dp))

                        RadioButton(
                            selected = estadoPagoSeleccionado == "DEBE",
                            onClick = { estadoPagoSeleccionado = "DEBE" }
                        )
                        Text("Debe", modifier = Modifier.padding(top = 12.dp))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val montoNum = montoAjustado.toDoubleOrNull() ?: mov.montoCobrado
                    viewModel.procesarSalida(mov, estadoPagoSeleccionado, montoNum)
                    dialogoCobroVisible = false
                }) {
                    Text("Actualizar")
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogoCobroVisible = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // ===== MODAL EDICIÓN TARIFA ESPECIAL =====
    if (dialogoTarifaEspecialVisible && vehiculoInfo?.usaTarifaEspecial == true) {
        var campoNoche by remember { mutableStateOf((vehiculoInfo.precioNocheEspecial ?: 0.0).toString()) }
        var campoDia by remember { mutableStateOf((vehiculoInfo.precioDiaEspecial ?: 0.0).toString()) }
        var campoVuelta by remember { mutableStateOf((vehiculoInfo.precioVueltaEspecial ?: 0.0).toString()) }

        AlertDialog(
            onDismissRequest = {
                dialogoTarifaEspecialVisible = false
                mensajeTarifaEspecial = null
            },
            title = {
                Text(
                    text = "Editar Tarifa Especial",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = if (vehiculoInfo.placa.isNotBlank()) "Placa: ${vehiculoInfo.placa}" else tituloIdentificador,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Solo afecta nuevos registros. Los movimientos anteriores mantienen su monto original.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = campoNoche,
                        onValueChange = { campoNoche = it },
                        label = { Text("Precio Noche (S/.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = campoDia,
                        onValueChange = { campoDia = it },
                        label = { Text("Precio Día (S/.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = campoVuelta,
                        onValueChange = { campoVuelta = it },
                        label = { Text("Precio Vuelta (S/.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (mensajeTarifaEspecial != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = mensajeTarifaEspecial!!,
                            color = if (mensajeTarifaEspecial!!.contains("correctamente")) VerdeExito else RojoAlerta,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val n = campoNoche.toDoubleOrNull()
                        val d = campoDia.toDoubleOrNull()
                        val v = campoVuelta.toDoubleOrNull()
                        if (n == null || d == null || v == null || n < 0 || d < 0 || v < 0) {
                            mensajeTarifaEspecial = "Ingresa valores numéricos válidos (≥ 0)"
                            return@Button
                        }
                        viewModel.actualizarTarifaEspecial(
                            vehiculoId = vehiculoInfo.id.ifBlank { vehiculoId },
                            nocheEsp = n,
                            diaEsp = d,
                            vueltaEsp = v,
                            usuario = usuario
                        ) { exito, mensaje ->
                            mensajeTarifaEspecial = mensaje
                            if (exito) {
                                dialogoTarifaEspecialVisible = false
                                mensajeTarifaEspecial = null
                            }
                        }
                    }
                ) {
                    Text("Guardar Cambios")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    dialogoTarifaEspecialVisible = false
                    mensajeTarifaEspecial = null
                }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
