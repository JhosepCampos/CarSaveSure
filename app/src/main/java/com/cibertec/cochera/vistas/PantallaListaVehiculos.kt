package com.cibertec.cochera.vistas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cibertec.cochera.R
import com.cibertec.cochera.modelo.SolicitudVinculacionModelo
import com.cibertec.cochera.modelo.UsuarioModelo
import com.cibertec.cochera.modelo.VehiculoModelo
import com.cibertec.cochera.ui.theme.*
import com.cibertec.cochera.vistamodelo.VehiculosViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaListaVehiculos(
    usuario: UsuarioModelo?,
    viewModel: VehiculosViewModel,
    alIrACalendarioVehiculo: (String) -> Unit,
    alEditarVehiculo: (String) -> Unit = {},
    alVolver: () -> Unit
) {
    val estado by viewModel.estadoUI.collectAsState()
    var dialogoAsociarVisible by remember { mutableStateOf(false) }
    var placaParaAsociar by remember { mutableStateOf("") }
    var mensajeAsociacion by remember { mutableStateOf<String?>(null) }
    var vehiculoParaCambiarEstado by remember { mutableStateOf<VehiculoModelo?>(null) }

    LaunchedEffect(usuario) {
        viewModel.establecerUsuarioActual(usuario)
        viewModel.cargarDatos(usuario)
    }

    Scaffold(
        topBar = {
            TopBarPersonalizada(
                titulo = if (usuario?.esCliente() == true) "Mis Vehículos" else "Padrón de Vehículos",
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
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // --- SECCIÓN EXCLUSIVA PARA EL CLIENTE ---
            if (usuario != null && usuario.esCliente()) {
                Button(
                    onClick = {
                        placaParaAsociar = ""
                        mensajeAsociacion = null
                        dialogoAsociarVisible = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Link, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (estado.vehiculosPadron.isEmpty()) "+ Vincular mi Placa" else "+ Vincular otra Placa")
                }

                if (estado.misSolicitudesPendientesCliente.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    estado.misSolicitudesPendientesCliente.forEach { sol ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            colors = CardDefaults.cardColors(containerColor = NaranjaPendienteFondo),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.HourglassTop, contentDescription = null, tint = NaranjaPendiente)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Placa ${sol.placa}: Esperando confirmación del trabajador.",
                                    fontSize = 12.sp,
                                    color = TextoOscuro,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // --- BANDEJA DE SOLICITUDES PENDIENTES (PARA EL TRABAJADOR / ADMIN) ---
            if (usuario != null && !usuario.esCliente() && estado.solicitudesPendientes.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = AzulPrimario.copy(alpha = 0.08f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Solicitudes de Clientes Pendientes (${estado.solicitudesPendientes.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AzulPrimario
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        estado.solicitudesPendientes.forEach { sol ->
                            TarjetaSolicitudTrabajador(
                                solicitud = sol,
                                onAceptar = { viewModel.responderSolicitudVinculacion(sol, true, usuario) },
                                onRechazar = { viewModel.responderSolicitudVinculacion(sol, false, usuario) }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Buscador por placa o propietario
            if (usuario != null && !usuario.esCliente()) {
                OutlinedTextField(
                    value = estado.busquedaPlaca,
                    onValueChange = { viewModel.buscarPorPlaca(it) },
                    label = { Text(stringResource(R.string.buscar_vehiculo_placeholder)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Listado de Vehículos (el bloqueo visual lo maneja OverlayCargandoBloqueante)
            if (estado.vehiculosFiltrados.isEmpty() && !estado.estaCargando) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(bottom = 60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (usuario?.esCliente() == true) {
                                if (estado.misSolicitudesPendientesCliente.isNotEmpty())
                                    "Tu solicitud está siendo revisada por el trabajador.\nUna vez aprobada, aquí podrás ver tu calendario."
                                else
                                    "No tienes vehículos vinculados.\nPulsa el botón de arriba para registrar tu placa."
                            } else {
                                "No se encontraron vehículos registrados en la cochera."
                            },
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                Text(
                    text = if (usuario?.esCliente() == true) "Tus vehículos confirmados:" else "Padrón general de vehículos:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(
                        estado.vehiculosFiltrados,
                        key = { it.id.ifBlank { "${it.placa}_${it.fechaRegistro}" } }
                    ) { vehiculo ->
                        val claveVehiculo = vehiculo.id.ifBlank { vehiculo.placa }
                        TarjetaVehiculoPadron(
                            vehiculo = vehiculo,
                            usuario = usuario,
                            onClick = { alIrACalendarioVehiculo(claveVehiculo) },
                            onEditar = { alEditarVehiculo(claveVehiculo) },
                            onCambiarEstadoActivo = { vehiculoParaCambiarEstado = vehiculo },
                            onDesvincular = {
                                if (usuario?.email != null) {
                                    viewModel.desasociarVehiculo(claveVehiculo, usuario.email)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Modal de Asociar Placa para el Cliente
    if (dialogoAsociarVisible) {
        AlertDialog(
            onDismissRequest = { dialogoAsociarVisible = false },
            title = { Text("Vincular Placa") },
            text = {
                Column {
                    Text(
                        "Introduce el número de placa de tu vehículo. El trabajador de la cochera recibirá tu solicitud y la confirmará para que puedas ver tu historial.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = placaParaAsociar,
                        onValueChange = { placaParaAsociar = it.uppercase() },
                        label = { Text("Número de Placa (Ej: X1X2X3)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (mensajeAsociacion != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = mensajeAsociacion!!,
                            color = if (mensajeAsociacion!!.contains("enviada", ignoreCase = true)) VerdeExito else RojoAlerta,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (placaParaAsociar.isNotBlank() && usuario != null) {
                            viewModel.solicitarVinculacionPlaca(
                                placa = placaParaAsociar,
                                usuario = usuario
                            ) { exito, mensaje ->
                                mensajeAsociacion = mensaje
                                if (exito) {
                                    dialogoAsociarVisible = false
                                }
                            }
                        }
                    }
                ) {
                    Text("Enviar Solicitud")
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogoAsociarVisible = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Confirmación para desactivar o reactivar vehículo (solo Admin)
    if (vehiculoParaCambiarEstado != null) {
        val veh = vehiculoParaCambiarEstado!!
        val seVaADesactivar = veh.activo
        AlertDialog(
            onDismissRequest = { vehiculoParaCambiarEstado = null },
            title = {
                Text(
                    text = if (seVaADesactivar) "Desactivar Vehículo" else "Reactivar Vehículo",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (seVaADesactivar) {
                        "¿Deseas desactivar a ${veh.identificadorVisible()}? Seguirá visible en el padrón con ícono rojo y no permitirá registrar nuevos turnos hasta reactivarlo."
                    } else {
                        "¿Deseas reactivar a ${veh.identificadorVisible()}? Volverá a mostrarse con ícono verde y permitirá nuevos registros."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cambiarEstadoActivoVehiculo(
                            vehiculoId = veh.id.ifBlank { veh.placa },
                            nuevoEstado = !veh.activo,
                            usuario = usuario
                        )
                        vehiculoParaCambiarEstado = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (seVaADesactivar) RojoAlerta else VerdeExito
                    )
                ) {
                    Text(if (seVaADesactivar) "Desactivar" else "Reactivar")
                }
            },
            dismissButton = {
                TextButton(onClick = { vehiculoParaCambiarEstado = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    OverlayCargandoBloqueante(visible = estado.estaCargando)
}

@Composable
fun TarjetaSolicitudTrabajador(
    solicitud: SolicitudVinculacionModelo,
    onAceptar: () -> Unit,
    onRechazar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Placa: ${solicitud.placa}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Cliente: ${solicitud.clienteNombre}", fontSize = 11.sp, color = TextoSecundario)
                Text(solicitud.clienteEmail, fontSize = 11.sp, color = TextoSecundario)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(
                    onClick = onAceptar,
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = VerdeExitoFondo, contentColor = VerdeExito),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Aceptar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                FilledTonalButton(
                    onClick = onRechazar,
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = RojoAlertaFondo, contentColor = RojoAlerta),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rechazar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TarjetaVehiculoPadron(
    vehiculo: VehiculoModelo,
    usuario: UsuarioModelo?,
    onClick: () -> Unit,
    onEditar: () -> Unit = {},
    onCambiarEstadoActivo: () -> Unit = {},
    onDesvincular: () -> Unit
) {
    val icono = iconoParaTipoVehiculo(vehiculo.tipoVehiculo)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieClaro),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = if (vehiculo.activo) MaterialTheme.colorScheme.primary else RojoAlerta,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = vehiculo.identificadorVisible(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (vehiculo.activo) Icons.Default.CheckCircle else Icons.Default.Cancel,
                            contentDescription = stringResource(
                                if (vehiculo.activo) R.string.estado_activo else R.string.estado_inactivo
                            ),
                            tint = if (vehiculo.activo) VerdeExito else RojoAlerta,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (vehiculo.placa.isNotBlank() && vehiculo.nombrePropietario.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.label_propietario, vehiculo.nombrePropietario),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoOscuro
                        )
                    }
                    val prefijoPlaca = if (vehiculo.placa.isBlank()) "${stringResource(R.string.vehiculo_sin_placa)} • " else ""
                    Text(
                        text = "$prefijoPlaca${vehiculo.tipoVehiculo} • Tarifa: " +
                            if (vehiculo.usaTarifaEspecial) "Especial" else "Estándar",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClick) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = "Ver Calendario",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                if (usuario != null && usuario.esAdmin()) {
                    IconButton(onClick = onEditar) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar vehículo",
                            tint = AzulSecundario
                        )
                    }
                    IconButton(onClick = onCambiarEstadoActivo) {
                        Icon(
                            imageVector = if (vehiculo.activo) Icons.Default.Block else Icons.Default.Restore,
                            contentDescription = if (vehiculo.activo) "Desactivar vehículo" else "Reactivar vehículo",
                            tint = if (vehiculo.activo) RojoAlerta else VerdeExito
                        )
                    }
                }

                if (usuario != null && usuario.esCliente()) {
                    IconButton(onClick = onDesvincular) {
                        Icon(
                            imageVector = Icons.Default.LinkOff,
                            contentDescription = "Desvincular placa",
                            tint = RojoAlerta
                        )
                    }
                }
            }
        }
    }
}
