package com.basqueteac.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.basqueteac.app.R

// Mesma regra do web: claro = cores da Antônio Carlos Farmers,
// escuro = grafite com o vermelho FARMERS de destaque.

object Farmers {
    val Verde = Color(0xFF0F3D23)
    val VerdeMedio = Color(0xFF17502C)
    val VerdeEscuro = Color(0xFF082714)
    val Folha = Color(0xFF1F8A3A)
    val Creme = Color(0xFFF4EAD2)
    val CremeClaro = Color(0xFFFAF6EF)
    val Vermelho = Color(0xFFC8102E)
    val Caramelo = Color(0xFFBC7B3D)
    val Texto = Color(0xFF13201A)
    val TextoSuave = Color(0xFF4D5A52)
    val Borda = Color(0xFFDDD3C0)
}

object Basquete {
    val Fundo = Color(0xFF111111)
    val Superficie = Color(0xFF1C1C1E)
    val Superficie2 = Color(0xFF2C2C2E)
    val Borda = Color(0xFF3A3A3C)
    val Laranja = Color(0xFFE0283F) // vermelho FARMERS clareado para fundo escuro
    val LaranjaClaro = Color(0xFFF2667A)
    val Texto = Color(0xFFF5F5F5)
    val TextoSuave = Color(0xFFC7C7CC)
}

private val Claro = lightColorScheme(
    primary = Farmers.Verde,
    onPrimary = Farmers.Creme,
    primaryContainer = Farmers.VerdeMedio,
    onPrimaryContainer = Farmers.Creme,
    secondary = Farmers.Vermelho,
    onSecondary = Color.White,
    tertiary = Farmers.Caramelo,
    background = Farmers.CremeClaro,
    onBackground = Farmers.Texto,
    surface = Color.White,
    onSurface = Farmers.Texto,
    surfaceVariant = Farmers.Creme,
    onSurfaceVariant = Farmers.TextoSuave,
    outline = Farmers.Borda,
    error = Farmers.Vermelho,
)

private val Escuro = darkColorScheme(
    primary = Basquete.Laranja,
    onPrimary = Color.White,
    primaryContainer = Basquete.Superficie2,
    onPrimaryContainer = Basquete.Texto,
    secondary = Basquete.LaranjaClaro,
    onSecondary = Color.White,
    tertiary = Basquete.LaranjaClaro,
    background = Basquete.Fundo,
    onBackground = Basquete.Texto,
    surface = Basquete.Superficie,
    onSurface = Basquete.Texto,
    surfaceVariant = Basquete.Superficie2,
    onSurfaceVariant = Basquete.TextoSuave,
    outline = Basquete.Borda,
    error = Color(0xFFFF453A),
)

// Títulos na fonte da identidade FARMERS (Big Shoulders Display, licença OFL),
// a mesma do site. É variável: cada peso usa o eixo wght.
private fun peso(w: FontWeight) =
    Font(R.font.big_shoulders_display, w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))

private val Titulos = FontFamily(peso(FontWeight.Bold), peso(FontWeight.ExtraBold), peso(FontWeight.Black))

private val Tipografia = Typography(
    displaySmall = TextStyle(fontFamily = Titulos, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp, lineHeight = 42.sp, letterSpacing = 0.sp),
    headlineMedium = TextStyle(fontFamily = Titulos, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = Titulos, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 0.1.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 0.2.sp),
)

@Composable
fun BasqueteTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) Escuro else Claro,
        typography = Tipografia,
        content = content,
    )
}
