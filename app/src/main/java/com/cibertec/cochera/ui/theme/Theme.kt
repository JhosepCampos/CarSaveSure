package com.cibertec.cochera.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = AzulPrimario,
    onPrimary = Color.White,
    secondary = AzulSecundario,
    onSecondary = Color.White,
    tertiary = AzulAcento,
    background = FondoClaro,
    surface = SuperficieClaro,
    onBackground = TextoOscuro,
    onSurface = TextoOscuro,
    outline = BordeGris
)

@Composable
fun CocheraAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}

