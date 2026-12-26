package com.cibertec.cochera.vistas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cibertec.cochera.R
import com.cibertec.cochera.modelo.ResultadoOperacion
import com.cibertec.cochera.modelo.TipoVehiculoModelo
import com.cibertec.cochera.vistamodelo.VehiculosViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaFormularioVehiculo(
    vehiculoId: String? = null,
    viewModel: VehiculosViewModel,
    alGuardarExitoso: () -> Unit,
    alVolver: () -> Unit
) {
    val estado by viewModel.estadoUI.collectAsState()
    val esEdicion = !vehiculoId.isNullOrBlank()
    val vehiculoParaEditar = remember(estado.vehiculosPadron, vehiculoId) {
        if (esEdicion) estado.vehiculosPadron.firstOrNull { it.id == vehiculoId } else null
    }

    var nombrePropietario by remember { mutableStateOf("") }
    var placa by remember { mutableStateOf("") }
    var tipoVehiculo by remember { mutableStateOf(TipoVehiculoModelo.AUTO.valor) }
    var menuTipoExpandido by remember { mutableStateOf(false) }

    var usaTarifaEspecial by remember { mutableStateOf(false) }
    var nocheEspecial by remember { mutableStateOf("") }
    var diaEspecial by remember { mutableStateOf("") }
    var vueltaEspecial by remember { mutableStateOf("") }

    var emailCliente by remember { mutableStateOf("") }
    var intentoGuardar by remember { mutableStateOf(false) }
    var datosPrecargados by remember(vehiculoId) { mutableStateOf(false) }

    LaunchedEffect(vehiculoParaEditar) {
        if (esEdicion && vehiculoParaEditar != null && !datosPrecargados) {
            nombrePropietario = vehiculoParaEditar.nombrePropietario
            placa = vehiculoParaEditar.placa
            tipoVehiculo = vehiculoParaEditar.tipoVehiculo
            usaTarifaEspecial = vehiculoParaEditar.usaTarifaEspecial
            nocheEspecial = vehiculoParaEditar.precioNocheEspecial?.toString() ?: ""
            diaEspecial = vehiculoParaEditar.precioDiaEspecial?.toString() ?: ""
            vueltaEspecial = vehiculoParaEditar.precioVueltaEspecial?.toString() ?: ""
            emailCliente = vehiculoParaEditar.clienteEmail
            datosPrecargados = true
        }
    }

    LaunchedEffect(estado.operacionEstado, estado.estaCargando) {
        if (intentoGuardar && !estado.estaCargando) {
            if (estado.operacionEstado is ResultadoOperacion.Exito) {
                intentoGuardar = false
                viewModel.limpiarOperacionEstado()
                alGuardarExitoso()
            } else if (estado.operacionEstado is ResultadoOperacion.Error) {
                intentoGuardar = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopBarPersonalizada(
                titulo = stringResource(
                    if (esEdicion) R.string.titulo_editar_vehiculo else R.string.titulo_registrar_vehiculo
                ),
                alVolver = alVolver
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.subtitulo_padron_vehiculos),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.descripcion_padron_vehiculos),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 1. Nombre del Propietario (Obligatorio, arriba de Placa)
            OutlinedTextField(
                value = nombrePropietario,
                onValueChange = { nombrePropietario = it },
                label = { Text(stringResource(R.string.campo_nombre_propietario_obligatorio)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Placa del Vehículo (Opcional)
            OutlinedTextField(
                value = placa,
                onValueChange = { placa = it.uppercase() },
                label = { Text(stringResource(R.string.campo_placa_opcional)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Tipo de Vehículo (sin hardcodear opciones)
            ExposedDropdownMenuBox(
                expanded = menuTipoExpandido,
                onExpandedChange = { menuTipoExpandido = !menuTipoExpandido }
            ) {
                OutlinedTextField(
                    value = tipoVehiculo,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.campo_tipo_vehiculo)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuTipoExpandido) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                ExposedDropdownMenu(
                    expanded = menuTipoExpandido,
                    onDismissRequest = { menuTipoExpandido = false }
                ) {
                    TipoVehiculoModelo.entries.forEach { tipo ->
                        DropdownMenuItem(
                            text = { Text(tipo.valor) },
                            onClick = {
                                tipoVehiculo = tipo.valor
                                menuTipoExpandido = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Tarifa Estándar vs Especial
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Tipo de Tarifa", fontWeight = FontWeight.Bold)
                            Text(
                                if (usaTarifaEspecial) "Especial (Solo este vehículo)" else "Estándar (Configuración general)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Switch(
                            checked = usaTarifaEspecial,
                            onCheckedChange = { usaTarifaEspecial = it }
                        )
                    }

                    if (usaTarifaEspecial) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Personaliza los precios para este vehículo:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))

                        if (!tipoVehiculo.equals(TipoVehiculoModelo.CAMION.valor, ignoreCase = true)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = nocheEspecial,
                                    onValueChange = { nocheEspecial = it },
                                    label = { Text("Noche (S/.)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = diaEspecial,
                                    onValueChange = { diaEspecial = it },
                                    label = { Text("Día (S/.)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        OutlinedTextField(
                            value = vueltaEspecial,
                            onValueChange = { vueltaEspecial = it },
                            label = { Text("Vuelta (S/.)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Correo del cliente (opcional)
            OutlinedTextField(
                value = emailCliente,
                onValueChange = { emailCliente = it },
                label = { Text(stringResource(R.string.campo_correo_cliente_opcional)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (estado.operacionEstado is ResultadoOperacion.Error) {
                Text(
                    text = (estado.operacionEstado as ResultadoOperacion.Error).mensaje,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 12.dp),
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = {
                    intentoGuardar = true
                    if (esEdicion && vehiculoId != null) {
                        viewModel.actualizarVehiculo(
                            vehiculoId = vehiculoId,
                            nombrePropietario = nombrePropietario,
                            placa = placa,
                            tipoVehiculo = tipoVehiculo,
                            usaEspecial = usaTarifaEspecial,
                            nocheEsp = nocheEspecial.toDoubleOrNull(),
                            diaEsp = diaEspecial.toDoubleOrNull(),
                            vueltaEsp = vueltaEspecial.toDoubleOrNull(),
                            clienteEmail = emailCliente
                        )
                    } else {
                        viewModel.registrarNuevoVehiculo(
                            nombrePropietario = nombrePropietario,
                            placa = placa,
                            tipoVehiculo = tipoVehiculo,
                            usaEspecial = usaTarifaEspecial,
                            nocheEsp = nocheEspecial.toDoubleOrNull(),
                            diaEsp = diaEspecial.toDoubleOrNull(),
                            vueltaEsp = vueltaEspecial.toDoubleOrNull(),
                            clienteEmail = emailCliente
                        )
                    }
                },
                enabled = !estado.estaCargando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = stringResource(
                        if (esEdicion) R.string.boton_guardar_cambios else R.string.boton_registrar_vehiculo
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    OverlayCargandoBloqueante(visible = estado.estaCargando)
}
