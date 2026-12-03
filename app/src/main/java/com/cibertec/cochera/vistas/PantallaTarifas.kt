package com.cibertec.cochera.vistas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cibertec.cochera.modelo.TarifaModelo
import com.cibertec.cochera.modelo.UsuarioModelo
import com.cibertec.cochera.vistamodelo.TarifasViewModel

@Composable
fun PantallaTarifas(
    usuario: UsuarioModelo?,
    viewModel: TarifasViewModel,
    alVolver: () -> Unit
) {
    val estado by viewModel.estadoUI.collectAsState()

    // Auto
    var autoNoche by remember { mutableStateOf("7.0") }
    var autoDia by remember { mutableStateOf("3.0") }
    var autoVuelta by remember { mutableStateOf("3.0") }

    // Moto
    var motoNoche by remember { mutableStateOf("5.0") }
    var motoDia by remember { mutableStateOf("3.0") }
    var motoVuelta by remember { mutableStateOf("3.0") }

    // Camión
    var camionVuelta by remember { mutableStateOf("3.0") }

    LaunchedEffect(estado.tarifas) {
        val tAuto = estado.tarifas.firstOrNull { it.tipoVehiculo.equals("Auto", ignoreCase = true) }
        if (tAuto != null) {
            autoNoche = tAuto.precioNoche.toString()
            autoDia = tAuto.precioDia.toString()
            autoVuelta = tAuto.precioVuelta.toString()
        }

        val tMoto = estado.tarifas.firstOrNull { it.tipoVehiculo.equals("Moto", ignoreCase = true) }
        if (tMoto != null) {
            motoNoche = tMoto.precioNoche.toString()
            motoDia = tMoto.precioDia.toString()
            motoVuelta = tMoto.precioVuelta.toString()
        }

        val tCamion = estado.tarifas.firstOrNull { it.tipoVehiculo.equals("Camión", ignoreCase = true) }
        if (tCamion != null) {
            camionVuelta = tCamion.precioVuelta.toString()
        }
    }

    Scaffold(
        topBar = { TopBarPersonalizada("Configuración de Tarifas", alVolver = alVolver) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Sección Auto
            TarjetaTarifaEdicion(
                titulo = "🚗 Tarifas Auto",
                noche = autoNoche,
                onNocheChange = { autoNoche = it },
                dia = autoDia,
                onDiaChange = { autoDia = it },
                vuelta = autoVuelta,
                onVueltaChange = { autoVuelta = it },
                mostrarNocheYDia = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Sección Moto
            TarjetaTarifaEdicion(
                titulo = "🏍️ Tarifas Moto",
                noche = motoNoche,
                onNocheChange = { motoNoche = it },
                dia = motoDia,
                onDiaChange = { motoDia = it },
                vuelta = motoVuelta,
                onVueltaChange = { motoVuelta = it },
                mostrarNocheYDia = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Sección Camión
            TarjetaTarifaEdicion(
                titulo = "🚚 Tarifas Camión",
                noche = "0.0",
                onNocheChange = {},
                dia = "0.0",
                onDiaChange = {},
                vuelta = camionVuelta,
                onVueltaChange = { camionVuelta = it },
                mostrarNocheYDia = false
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    viewModel.actualizarTarifa(
                        tipoVehiculo = "Auto",
                        precioNoche = autoNoche.toDoubleOrNull() ?: 7.0,
                        precioDia = autoDia.toDoubleOrNull() ?: 3.0,
                        precioVuelta = autoVuelta.toDoubleOrNull() ?: 3.0
                    )
                    viewModel.actualizarTarifa(
                        tipoVehiculo = "Moto",
                        precioNoche = motoNoche.toDoubleOrNull() ?: 5.0,
                        precioDia = motoDia.toDoubleOrNull() ?: 3.0,
                        precioVuelta = motoVuelta.toDoubleOrNull() ?: 3.0
                    )
                    viewModel.actualizarTarifa(
                        tipoVehiculo = "Camión",
                        precioNoche = 0.0,
                        precioDia = 0.0,
                        precioVuelta = camionVuelta.toDoubleOrNull() ?: 3.0
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Guardar Todas las Tarifas", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun TarjetaTarifaEdicion(
    titulo: String,
    noche: String,
    onNocheChange: (String) -> Unit,
    dia: String,
    onDiaChange: (String) -> Unit,
    vuelta: String,
    onVueltaChange: (String) -> Unit,
    mostrarNocheYDia: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            if (mostrarNocheYDia) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = noche,
                        onValueChange = onNocheChange,
                        label = { Text("Noche (S/.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dia,
                        onValueChange = onDiaChange,
                        label = { Text("Día (S/.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            OutlinedTextField(
                value = vuelta,
                onValueChange = onVueltaChange,
                label = { Text("Vuelta (S/.)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
