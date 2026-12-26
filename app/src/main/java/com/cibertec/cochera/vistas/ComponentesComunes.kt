package com.cibertec.cochera.vistas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cibertec.cochera.R
import com.cibertec.cochera.modelo.EstadoPago
import com.cibertec.cochera.modelo.EstadoRegistro
import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.modelo.UsuarioModelo
import com.cibertec.cochera.ui.theme.*
import com.cibertec.cochera.utilidades.CalculadoraTarifaUtilidad

/** Devuelve el ícono representativo según el tipo de vehículo. */
fun iconoParaTipoVehiculo(tipoVehiculo: String): ImageVector {
    return when (tipoVehiculo.lowercase()) {
        "auto" -> Icons.Default.DirectionsCar
        "moto" -> Icons.Default.TwoWheeler
        else -> Icons.Default.LocalShipping
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBarPersonalizada(
    titulo: String,
    alVolver: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = { Text(titulo, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            if (alVolver != null) {
                IconButton(onClick = alVolver) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
                }
            }
        },
        actions = acciones,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
fun TarjetaMovimiento(
    movimiento: RegistroMovimientoModelo,
    usuario: UsuarioModelo?,
    alCobrarOSalida: () -> Unit,
    alEditarEntrada: (() -> Unit)? = null,
    alEliminar: () -> Unit
) {
    val esActivo = movimiento.estadoRegistro.equals(EstadoRegistro.ACTIVO.name, ignoreCase = true)
    val esPagado = movimiento.estadoPago.equals(EstadoPago.PAGADO.name, ignoreCase = true)

    val iconoVehiculo = iconoParaTipoVehiculo(movimiento.tipoVehiculo)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieClaro),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = iconoVehiculo,
                        contentDescription = movimiento.tipoVehiculo,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = movimiento.placa.ifBlank { stringResource(R.string.vehiculo_sin_placa) },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${movimiento.tipoVehiculo} • Turno: ${movimiento.modalidad}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BadgeEstado(
                        texto = if (esActivo) "En Cochera" else "Salida",
                        colorFondo = if (esActivo) VerdeExitoFondo else BordeGris,
                        colorTexto = if (esActivo) VerdeExito else TextoSecundario
                    )
                    BadgeEstado(
                        texto = if (esPagado) "Pagado" else "Debe",
                        colorFondo = if (esPagado) VerdeExitoFondo else RojoAlertaFondo,
                        colorTexto = if (esPagado) VerdeExito else RojoAlerta
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = BordeGris)
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Ingreso: ${CalculadoraTarifaUtilidad.formatearFechaHora(movimiento.horaIngreso)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextoSecundario
            )

            if (movimiento.horaSalida != null) {
                Text(
                    text = "Salida: ${CalculadoraTarifaUtilidad.formatearFechaHora(movimiento.horaSalida)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoSecundario
                )
            }

            Text(
                text = "Monto: S/. ${String.format("%.2f", movimiento.montoCobrado)}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = if (esPagado) AzulPrimario else RojoAlerta
            )

            if (movimiento.nota.isNotBlank()) {
                Text(
                    text = "Nota: ${movimiento.nota}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
            }

            // Botones de acción para el Trabajador o Administrador
            if (usuario != null && !usuario.esCliente()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Siempre se puede cambiar de estado (si aún no salió, da salida y cobra; si ya salió pero debía, permite cobrarlo y pasarlo a Pagado)
                    Button(
                        onClick = alCobrarOSalida,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (esActivo) MaterialTheme.colorScheme.secondary else if (!esPagado) VerdeExito else AzulPrimario
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachMoney,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (esActivo) "Salida / Cobro" else if (!esPagado) "Pagar Deuda" else "Modificar Pago"
                        )
                    }

                    if (alEditarEntrada != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(onClick = alEditarEntrada) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar entrada",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (usuario.esAdmin()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(onClick = alEliminar) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = RojoAlerta)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Overlay modal de carga que bloquea interacciones táctiles y botón atrás en toda la app
 * mientras una operación asincrónica está en curso.
 */
@Composable
fun OverlayCargandoBloqueante(
    visible: Boolean,
    mensaje: String = stringResource(R.string.cargando_procesando)
) {
    if (!visible) return

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SuperficieClaro),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = mensaje,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextoOscuro
                    )
                }
            }
        }
    }
}

@Composable
fun BadgeEstado(texto: String, colorFondo: Color, colorTexto: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colorFondo)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = texto,
            color = colorTexto,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            softWrap = false
        )
    }
}
