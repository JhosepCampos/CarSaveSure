package com.cibertec.cochera.vistas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.ui.theme.AzulPrimario
import com.cibertec.cochera.ui.theme.BordeGris
import com.cibertec.cochera.ui.theme.RojoAlerta
import com.cibertec.cochera.ui.theme.RojoAlertaFondo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarioMensualView(
    calendar: Calendar,
    movimientos: List<RegistroMovimientoModelo>,
    onMesAnterior: () -> Unit,
    onMesSiguiente: () -> Unit,
    onDiaClick: (Calendar) -> Unit
) {
    val formatoMes = SimpleDateFormat("MMMM yyyy", Locale("es", "PE"))
    val nombreMes = formatoMes.format(calendar.time).replaceFirstChar { it.uppercase() }

    val diasDelMes = remember(calendar.get(Calendar.MONTH), calendar.get(Calendar.YEAR)) {
        obtenerMatrizDiasMes(calendar)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Cabecera del Mes con flechas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onMesAnterior) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mes anterior")
                }
                Text(nombreMes, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AzulPrimario)
                IconButton(onClick = onMesSiguiente) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mes siguiente")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Días de la semana
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom").forEach { dia ->
                    Text(
                        text = dia,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Cuadrícula de días
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.fillMaxWidth().height(310.dp)
            ) {
                items(diasDelMes) { diaCal ->
                    if (diaCal == null) {
                        Box(modifier = Modifier.aspectRatio(1f))
                    } else {
                        val inicio = diaCal.clone() as Calendar
                        inicio.set(Calendar.HOUR_OF_DAY, 0)
                        inicio.set(Calendar.MINUTE, 0)
                        inicio.set(Calendar.SECOND, 0)
                        inicio.set(Calendar.MILLISECOND, 0)

                        val fin = diaCal.clone() as Calendar
                        fin.set(Calendar.HOUR_OF_DAY, 23)
                        fin.set(Calendar.MINUTE, 59)
                        fin.set(Calendar.SECOND, 59)
                        fin.set(Calendar.MILLISECOND, 999)

                        val movsDia = movimientos.filter { it.horaIngreso in inicio.timeInMillis..fin.timeInMillis }
                        val tieneNoche = movsDia.any { it.modalidad.equals("NOCHE", ignoreCase = true) }
                        val tieneDia = movsDia.any { it.modalidad.equals("DIA", ignoreCase = true) }
                        val tieneVuelta = movsDia.any { it.modalidad.equals("VUELTA", ignoreCase = true) }
                        val tieneDeuda = movsDia.any { it.estadoPago.equals("DEBE", ignoreCase = true) }

                        val esHoy = esMismoDia(diaCal, Calendar.getInstance())

                        // Si tiene deuda, el fondo o borde se pinta en ROJO ALERTA
                        val colorFondoCelda = when {
                            tieneDeuda -> RojoAlertaFondo
                            esHoy -> AzulPrimario.copy(alpha = 0.1f)
                            else -> Color.Transparent
                        }

                        val colorBordeCelda = when {
                            tieneDeuda -> RojoAlerta
                            esHoy -> AzulPrimario
                            else -> BordeGris
                        }

                        val colorNumeroDia = when {
                            tieneDeuda -> RojoAlerta
                            esHoy -> AzulPrimario
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Box(
                            modifier = Modifier
                                .padding(2.dp)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colorFondoCelda)
                                .border(
                                    width = if (tieneDeuda || esHoy) 1.5.dp else 0.5.dp,
                                    color = colorBordeCelda,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onDiaClick(diaCal) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = diaCal.get(Calendar.DAY_OF_MONTH).toString(),
                                    fontWeight = if (tieneDeuda || esHoy) FontWeight.ExtraBold else FontWeight.Normal,
                                    fontSize = 13.sp,
                                    color = colorNumeroDia
                                )

                                if (movsDia.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        if (tieneNoche) PuntoIndicador(Color(0xFF1E3A8A))
                                        if (tieneDia) PuntoIndicador(Color(0xFFF59E0B))
                                        if (tieneVuelta) PuntoIndicador(Color(0xFF10B981))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Leyenda informativa
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LeyendaItem(Color(0xFF1E3A8A), "Noche")
                LeyendaItem(Color(0xFFF59E0B), "Día")
                LeyendaItem(Color(0xFF10B981), "Vuelta")
                LeyendaItem(RojoAlerta, "Día con Deuda")
            }
        }
    }
}

@Composable
fun PuntoIndicador(color: Color) {
    Box(
        modifier = Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun LeyendaItem(color: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        Text(texto, fontSize = 10.sp, color = Color.Gray)
    }
}

fun obtenerMatrizDiasMes(calendarBase: Calendar): List<Calendar?> {
    val cal = calendarBase.clone() as Calendar
    cal.set(Calendar.DAY_OF_MONTH, 1)

    val primerDiaSemana = cal.get(Calendar.DAY_OF_WEEK)
    val espaciosEnBlanco = if (primerDiaSemana == Calendar.SUNDAY) 6 else primerDiaSemana - Calendar.MONDAY

    val maxDias = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val lista = mutableListOf<Calendar?>()

    for (i in 0 until espaciosEnBlanco) {
        lista.add(null)
    }

    for (dia in 1..maxDias) {
        val diaCal = cal.clone() as Calendar
        diaCal.set(Calendar.DAY_OF_MONTH, dia)
        lista.add(diaCal)
    }

    return lista
}

fun esMismoDia(c1: Calendar, c2: Calendar): Boolean {
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}
