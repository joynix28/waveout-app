// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.ui

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.joynix28.waveout.app
import io.github.joynix28.waveout.data.Look
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** Les animations du téléphone sont coupées, ou celles de l'application : rien ne bouge tout seul. */
val LocalMotion = staticCompositionLocalOf { true }
val LocalDark = staticCompositionLocalOf { false }

/** Les ressorts de Material 3 Expressive : ce qui se déplace rebondit un peu, ce qui change de couleur jamais. */
object Springs {
    fun <T> move() = spring<T>(dampingRatio = 0.75f, stiffness = 380f)
    fun <T> fast() = spring<T>(dampingRatio = 0.6f, stiffness = 800f)
    fun <T> fade() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1600f)
}

/** Une couleur d'après sa clarté perçue (OKLCH) : à clarté égale, le contraste est le même quelle que soit la teinte. */
fun tone(l: Float, chroma: Float, hue: Float): Color {
    var c = chroma
    repeat(24) {
        val a = c * cos(hue * PI / 180); val b = c * sin(hue * PI / 180)
        val x = (l + 0.3963377774 * a + 0.2158037573 * b).pow(3.0); val y = (l - 0.1055613458 * a - 0.0638541728 * b).pow(3.0); val z = (l - 0.0894841775 * a - 1.2914855480 * b).pow(3.0)
        val rgb = listOf(4.0767416621 * x - 3.3077115913 * y + 0.2309699292 * z, -1.2684380046 * x + 2.6097574011 * y - 0.3413193965 * z, -0.0041960863 * x - 0.7034186147 * y + 1.7076147010 * z)
        // Trop vive pour un écran : un peu moins de couleur, la même clarté.
        if (rgb.all { it in -0.001..1.001 }) { val s = rgb.map { v -> val k = v.coerceIn(0.0, 1.0); (if (k <= 0.0031308) 12.92 * k else 1.055 * k.pow(1 / 2.4) - 0.055).toFloat() }; return Color(s[0], s[1], s[2]) }
        c *= 0.9f
    }
    return Color(l, l, l)
}

fun scheme(hue: Float, dark: Boolean): ColorScheme {
    fun p(l: Float) = tone(l, 0.13f, hue)
    fun s(l: Float) = tone(l, 0.045f, hue)
    fun t(l: Float) = tone(l, 0.11f, (hue + 70) % 360)
    fun n(l: Float) = tone(l, 0.012f, hue)
    val err = tone(if (dark) 0.8f else 0.52f, 0.17f, 27f)
    return if (dark) darkColorScheme(
        primary = p(0.83f), onPrimary = p(0.27f), primaryContainer = p(0.4f), onPrimaryContainer = p(0.94f), inversePrimary = p(0.5f),
        secondary = s(0.83f), onSecondary = s(0.28f), secondaryContainer = s(0.38f), onSecondaryContainer = s(0.94f),
        tertiary = t(0.83f), onTertiary = t(0.28f), tertiaryContainer = t(0.4f), onTertiaryContainer = t(0.94f),
        background = n(0.17f), onBackground = n(0.94f), surface = n(0.17f), onSurface = n(0.94f), surfaceVariant = n(0.33f), onSurfaceVariant = n(0.83f), surfaceTint = p(0.83f),
        surfaceBright = n(0.33f), surfaceDim = n(0.17f), surfaceContainerLowest = n(0.14f), surfaceContainerLow = n(0.21f), surfaceContainer = n(0.235f), surfaceContainerHigh = n(0.27f), surfaceContainerHighest = n(0.31f),
        inverseSurface = n(0.94f), inverseOnSurface = n(0.25f), outline = n(0.65f), outlineVariant = n(0.38f), error = err, onError = tone(0.28f, 0.1f, 27f), errorContainer = tone(0.4f, 0.14f, 27f), onErrorContainer = tone(0.93f, 0.04f, 27f),
    ) else lightColorScheme(
        primary = p(0.48f), onPrimary = Color.White, primaryContainer = p(0.91f), onPrimaryContainer = p(0.28f), inversePrimary = p(0.83f),
        secondary = s(0.48f), onSecondary = Color.White, secondaryContainer = s(0.92f), onSecondaryContainer = s(0.28f),
        tertiary = t(0.48f), onTertiary = Color.White, tertiaryContainer = t(0.92f), onTertiaryContainer = t(0.28f),
        background = n(0.975f), onBackground = n(0.2f), surface = n(0.975f), onSurface = n(0.2f), surfaceVariant = n(0.91f), onSurfaceVariant = n(0.42f), surfaceTint = p(0.48f),
        surfaceBright = n(0.985f), surfaceDim = n(0.89f), surfaceContainerLowest = Color.White, surfaceContainerLow = n(0.96f), surfaceContainer = n(0.945f), surfaceContainerHigh = n(0.93f), surfaceContainerHighest = n(0.91f),
        inverseSurface = n(0.3f), inverseOnSurface = n(0.96f), outline = n(0.58f), outlineVariant = n(0.84f), error = err, onError = Color.White, errorContainer = tone(0.93f, 0.04f, 27f), onErrorContainer = tone(0.32f, 0.12f, 27f),
    )
}

private val type = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", letterSpacing = (-1.5).sp),
        displayMedium = t.displayMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", letterSpacing = (-1).sp),
        headlineLarge = t.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp), headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold), headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold), titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}
private val shapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(36.dp))

@Composable
fun WaveOutTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current; val s = ctx.app.settings
    val look by s.look.flow.collectAsStateWithLifecycle(); val dynamic by s.dynamic.flow.collectAsStateWithLifecycle(); val hue by s.hue.flow.collectAsStateWithLifecycle()
    val dark = when (look) { Look.SYSTEM -> isSystemInDarkTheme(); Look.LIGHT -> false; else -> true }
    val colors = remember(look, dynamic, hue, dark, ctx) {
        val base = if (dynamic && Build.VERSION.SDK_INT >= 31) { if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx) } else scheme(hue, dark)
        if (look == Look.BLACK) base.copy(background = Color.Black, surface = Color.Black, surfaceDim = Color.Black, surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF0C0F10), surfaceContainer = Color(0xFF121617)) else base
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalDark provides dark) { MaterialTheme(colorScheme = colors, typography = type, shapes = shapes, content = content) }
}
