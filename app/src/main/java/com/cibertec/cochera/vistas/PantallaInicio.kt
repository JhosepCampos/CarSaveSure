package com.cibertec.cochera.vistas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cibertec.cochera.modelo.UsuarioModelo

@Composable
fun PantallaInicio(
    usuario: UsuarioModelo?,
    alNavegarALista: () -> Unit,
    alNavegarARegistroIngreso: () -> Unit,
    alNavegarAContabilidad: () -> Unit,
    alNavegarATarifas: () -> Unit,
    alCerrarSesion: () -> Unit
) {
    Scaffold(
        topBar = {
            TopBarPersonalizada(
                titulo = "CarSaveSure",
                acciones = {
                    IconButton(onClick = alCerrarSesion) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar Sesión")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Bienvenido, ${usuario?.nombre ?: "Usuario"}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Rol: ${usuario?.rol ?: "CLIENTE"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (usuario != null && !usuario.esCliente()) {
                // Módulo 1: Registrar Nuevo Vehículo
                BotonDashboard(
                    titulo = "Registrar Nuevo Vehículo",
                    descripcion = "Alta de placa, tipo de vehículo y asignación de tarifas",
                    icono = Icons.Default.DirectionsCar,
                    alClick = alNavegarARegistroIngreso
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Módulo 2: Padrón de Vehículos y Calendarios
                BotonDashboard(
                    titulo = "Padrón de Vehículos & Calendarios",
                    descripcion = "Ver lista de vehículos y sus calendarios",
                    icono = Icons.Default.ListAlt,
                    alClick = alNavegarALista
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Módulo 3: Contabilidad de Vehículos
                BotonDashboard(
                    titulo = "Contabilidad de Vehículos",
                    descripcion = "Totales por día, mes o año y descarga de reportes",
                    icono = Icons.Default.Assessment,
                    alClick = alNavegarAContabilidad
                )

                // Módulo 4: Tarifas Estándar (Solo Admin)
                if (usuario.esAdmin()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    BotonDashboard(
                        titulo = "Configuración de Tarifas Estándar",
                        descripcion = "Editar precios generales por Noche, Día y Vuelta",
                        icono = Icons.Default.AttachMoney,
                        alClick = alNavegarATarifas
                    )
                }
            } else {
                // Vista Cliente: Acceso exclusivo a sus vehículos vinculados
                BotonDashboard(
                    titulo = "Mi Vehículo / Consultar Estado",
                    descripcion = "Ver mi calendario, turnos y pagos",
                    icono = Icons.Default.ListAlt,
                    alClick = alNavegarALista
                )
            }
        }
    }
}

@Composable
fun BotonDashboard(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    alClick: () -> Unit
) {
    ElevatedCard(
        onClick = alClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = descripcion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        }
    }
}
