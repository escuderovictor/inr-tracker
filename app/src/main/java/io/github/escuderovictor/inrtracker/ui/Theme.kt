package io.github.escuderovictor.inrtracker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.escuderovictor.inrtracker.R

/*
 * Tema CLARO cálido y sencillo inspirado en Claude: fondo marfil, tarjetas blancas, texto casi
 * negro muy legible y botones oscuros. Un rojizo suave como pequeño toque de color. Los colores
 * de estado (verde en rango / rojo fuera) son más oscuros que en un tema oscuro para que se lean
 * bien sobre blanco (contraste de texto ≥ 4,5:1).
 */

/** Fondo principal de la app. */
val AppBackground = Color(0xFFFAF9F5)

/** Acento rojizo. Se usa con moderación, solo como toque de color (iconos de cabecera). */
val Accent = Color(0xFFCF6F66)

/** Rojo de la gota del logo; también en los iconos de cabecera de Comidas y Datos. */
val LogoRed = Color(0xFFE5484D)

/** Texto principal: casi negro cálido. */
private val Ink = Color(0xFF1F1E1D)

/** Colores de estado del INR, comunes a toda la app (legibles como texto sobre blanco). */
object InrColors {
    /** Dentro del rango objetivo. */
    val InRange = Color(0xFF2E7D4F)
    /** Fuera del rango hasta 1,0: rojizo suave. */
    val Mild = Color(0xFFC0504D)
    /** Fuera del rango más de 1,0: rojo intenso. */
    val Severe = Color(0xFFA61B1B)

    fun forSeverity(s: Severity): Color = when (s) {
        Severity.IN_RANGE -> InRange
        Severity.MILD -> Mild
        Severity.SEVERE -> Severe
    }
}

/**
 * Estilos comunes de la interfaz (tarjetas planas con borde fino, esquinas y "tarjetas principales").
 * Los pinceles son constantes: no se crean objetos nuevos en cada dibujado.
 */
object Ui {
    /** Tarjetas grandes (resumen, gráfica, secciones). */
    val CardShape = RoundedCornerShape(24.dp)
    /** Tarjetas de la lista (registros, días). */
    val ItemShape = RoundedCornerShape(20.dp)

    // Mismo aspecto que el resto de tarjetas: blanco plano y el mismo borde fino (sin degradado)
    private val heroBrush = SolidColor(Color.White)
    private val heroEdge = SolidColor(Color(0xFFDEDBD3).copy(alpha = 0.55f))

    /** Borde fino de las tarjetas (sustituye a las sombras: más limpio y más barato de dibujar). */
    @Composable
    fun border(): BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

    /** Fondo de las tarjetas principales: igual que las demás (blanco y borde fino), para un criterio único. */
    fun Modifier.heroSurface(shape: Shape = CardShape): Modifier =
        clip(shape).background(heroBrush).border(1.dp, heroEdge, shape)
}

/** Código de color de la influencia en el INR (siempre acompañado de su texto). */
object InfluenceColors {
    val Low = Color(0xFF3A9A5B)     // verde
    val Medium = Color(0xFFD69A1E)  // ámbar
    val High = Color(0xFFD23B36)    // rojo

    fun of(level: io.github.escuderovictor.inrtracker.food.Influence): Color = when (level) {
        io.github.escuderovictor.inrtracker.food.Influence.LOW -> Low
        io.github.escuderovictor.inrtracker.food.Influence.MEDIUM -> Medium
        io.github.escuderovictor.inrtracker.food.Influence.HIGH -> High
    }
}

private val ClaudeLightColorScheme = lightColorScheme(
    primary = Ink,                              // botones, foco y selecciones en casi negro
    onPrimary = Color(0xFFFAF9F5),              // texto marfil sobre botones oscuros
    primaryContainer = Color(0xFFF0EEE6),
    onPrimaryContainer = Ink,
    secondary = Color(0xFF5E5D59),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECEAE3),
    onSecondaryContainer = Ink,
    tertiary = Accent,
    onTertiary = Color.White,
    background = AppBackground,                 // marfil
    onBackground = Ink,
    surface = Color.White,                      // tarjetas
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0EEE6),
    onSurfaceVariant = Color(0xFF5E5D59),       // texto secundario: gris cálido (contraste ~6:1 sobre blanco)
    // Contenedores usados por diálogos, menús y campos
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F5F0),    // fondo de los campos de texto
    surfaceContainer = Color(0xFFF2F0EA),
    surfaceContainerHigh = Color.White,         // diálogos
    surfaceContainerHighest = Color(0xFFECEAE3),// chips seleccionados, barra de selección
    outline = Color(0xFF8A8880),
    outlineVariant = Color(0xFFDEDBD3),         // bordes de tarjetas, campos y selector
    // Avisos inferiores (snackbar): oscuros con texto marfil
    inverseSurface = Color(0xFF2B2A28),
    inverseOnSurface = Color(0xFFFAF9F5),
    error = Color(0xFFB42318),
    onError = Color.White
)

/**
 * Google Sans (licencia SIL OFL 1.1, ver assets/licenses/google_sans_OFL.txt).
 * Recortada a los caracteres latinos/españoles y a los 4 grosores que usa la app (~58 KB cada uno
 * en lugar de 4,9 MB de la fuente completa). Si apareciera un carácter que no está incluido
 * (p. ej. un emoji en las notas), Android lo dibuja con la fuente del sistema.
 */
private val GoogleSans = FontFamily(
    Font(R.font.google_sans_400, FontWeight.Normal),
    Font(R.font.google_sans_500, FontWeight.Medium),
    Font(R.font.google_sans_600, FontWeight.SemiBold),
    Font(R.font.google_sans_700, FontWeight.Bold)
)

/**
 * Toda la tipografía de la app en Google Sans, con una escala común para las tres pestañas.
 * Los textos pequeños son algo mayores que los de Android por defecto para que se lean con comodidad.
 */
private val AppTypography = Typography().let { b ->
    fun TextStyle.gs() = copy(fontFamily = GoogleSans)
    fun TextStyle.size(sp: Int, line: Int) = copy(fontSize = sp.sp, lineHeight = line.sp)
    b.copy(
        displayLarge = b.displayLarge.gs(), displayMedium = b.displayMedium.gs(), displaySmall = b.displaySmall.gs(),
        headlineLarge = b.headlineLarge.gs(), headlineMedium = b.headlineMedium.gs(), headlineSmall = b.headlineSmall.gs(),
        titleLarge = b.titleLarge.gs(), titleMedium = b.titleMedium.gs().size(17, 24), titleSmall = b.titleSmall.gs().size(15, 21),
        bodyLarge = b.bodyLarge.gs(), bodyMedium = b.bodyMedium.gs().size(15, 21), bodySmall = b.bodySmall.gs().size(14, 19),
        labelLarge = b.labelLarge.gs(), labelMedium = b.labelMedium.gs().size(13, 17), labelSmall = b.labelSmall.gs().size(12, 16)
    )
}

@Composable
fun InrTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ClaudeLightColorScheme,
        typography = AppTypography,
        content = content
    )
}
