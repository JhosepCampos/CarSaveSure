package com.cibertec.cochera.vistas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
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
import com.cibertec.cochera.modelo.UsuarioModelo
import com.cibertec.cochera.modelo.VehiculoModelo
import com.cibertec.cochera.ui.theme.AzulPrimario
import com.cibertec.cochera.ui.theme.SuperficieClaro
import com.cibertec.cochera.ui.theme.TextoOscuro
import com.cibertec.cochera.ui.theme.TextoSecundario
import com.cibertec.cochera.vistamodelo.VehiculosViewModel
import java.util.Locale

/**
 * Pantalla inicial del módulo de Contabilidad que lista todas las placas registradas
 * para consultar el detalle financiero individual de cada vehículo.
 */
@Composable
fun PantallaContabilidadLista(
    usuario: UsuarioModelo?,
    viewModel: VehiculosViewModel,
    alSeleccionarVehiculo: (String) -> Unit,
    alVolver: () -> Unit
) {
    val estado by viewModel.estadoUI.collectAsState()
    var busquedaPlaca by remember { mutableStateOf("") }

    LaunchedEffect(usuario) {
        viewModel.establecerUsuarioActual(usuario)
        viewModel.cargarDatos(usuario)
    }

    val vehiculosVisibles = remember(estado.vehiculosPadron, busquedaPlaca) {
        val query = busquedaPlaca.trim()
        if (query.isBlank()) {
            estado.vehiculosPadron
        } else {
            estado.vehiculosPadron.filter {
                it.placa.contains(query, ignoreCase = true) ||
                    it.nombrePropietario.contains(query, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            TopBarPersonalizada(
                titulo = "Contabilidad de Vehículos",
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
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = busquedaPlaca,
                onValueChange = { busquedaPlaca = it },
                label = { Text(stringResource(R.string.buscar_vehiculo_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (estado.estaCargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (estado.estaCargando && vehiculosVisibles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (vehiculosVisibles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No se encontraron vehículos registrados.",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            } else {
                Text(
                    text = "Selecciona una placa para ver su reporte contable:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(
                        vehiculosVisibles,
                        key = { it.id.ifBlank { "${it.placa}_${it.fechaRegistro}" } }
                    ) { vehiculo ->
                        val totalHistorico = remember(estado.movimientos, vehiculo) {
                            estado.movimientos
                                .filter { vehiculo.perteneceMovimiento(it) }
                                .sumOf { it.montoCobrado }
                        }
                        val claveVehiculo = vehiculo.id.ifBlank { vehiculo.placa }
                        TarjetaVehiculoContabilidad(
                            vehiculo = vehiculo,
                            totalHistorico = totalHistorico,
                            onClick = { alSeleccionarVehiculo(claveVehiculo) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaVehiculoContabilidad(
    vehiculo: VehiculoModelo,
    totalHistorico: Double,
    onClick: () -> Unit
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
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 12.dp)
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = vehiculo.tipoVehiculo,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = vehiculo.identificadorVisible(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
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
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Acumulado",
                        fontSize = 11.sp,
                        color = TextoSecundario
                    )
                    Text(
                        text = "S/. ${String.format(Locale.US, "%.2f", totalHistorico)}",
                        fontWeight = FontWeight.Bold,
                        color = AzulPrimario,
                        fontSize = 14.sp
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Ver contabilidad",
                    tint = TextoSecundario
                )
            }
        }
    }
}
