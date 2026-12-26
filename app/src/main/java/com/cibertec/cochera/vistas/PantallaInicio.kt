package com.cibertec.cochera.vistas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cibertec.cochera.R
import com.cibertec.cochera.modelo.UsuarioModelo
import com.cibertec.cochera.ui.theme.NaranjaPendiente
import com.cibertec.cochera.ui.theme.NaranjaPendienteFondo
import com.cibertec.cochera.ui.theme.TextoOscuro

@Composable
fun PantallaInicio(
    usuario: UsuarioModelo?,
    estaCargando: Boolean = false,
    pendientesSync: Int = 0,
    snackbarHostState: SnackbarHostState = SnackbarHostState(),
    alSincronizar: () -> Unit = {},
    alNavegarALista: () -> Unit,
    alNavegarARegistroIngreso: () -> Unit,
    alNavegarAContabilidad: () -> Unit,
    alNavegarATarifas: () -> Unit,
    alCerrarSesion: () -> Unit
) {
    Scaffold(
        topBar = {
            TopBarPersonalizada(
                titulo = stringResource(R.string.app_name),
                acciones = {
                    IconButton(onClick = alSincronizar) {
                        if (pendientesSync > 0) {
                            BadgedBox(
                                badge = {
                                    Badge {
                                        Text(text = pendientesSync.toString())
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = stringResource(R.string.accion_sincronizar)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = stringResource(R.string.accion_sincronizar)
                            )
                        }
                    }
                    IconButton(onClick = alCerrarSesion) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar Sesión")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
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

            if (pendientesSync > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = NaranjaPendienteFondo),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = NaranjaPendiente,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.banner_pendientes_sync, pendientesSync),
                            fontSize = 12.sp,
                            color = TextoOscuro,
                            fontWeight = FontWeight.Medium
                        )
                    }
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

    OverlayCargandoBloqueante(visible = estaCargando)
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
