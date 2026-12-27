package io.github.marckuku.listentime.core.designsystem

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme

/**
 * The text size the listener picked in 设置. A sheet or a dialog lives in its own window and takes its [LocalDensity] from
 * there, so this scale never reaches the text drawn in one through the density; text that must follow it reads the
 * scale here and multiplies its own size, and only there, so nothing is scaled twice.
 */
val LocalXmTextScale = staticCompositionLocalOf { 1f }

/**
 * Lets the text inside a sheet or a dialog follow the size picked in 设置. Those live in a window of their own and take
 * [LocalDensity] from it, which carries the system font scale but not the app's, so the content of one is wrapped here
 * to multiply it back in: once, and only where the density was replaced. Nothing outside a sheet needs it.
 */
@Composable
fun XmSheetTextScale(content: @Composable () -> Unit) {
    val scale = LocalXmTextScale.current
    val density = LocalDensity.current
    if (scale == 1f) {
        content()
        return
    }
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * scale),
        content = content,
    )
}

/**
 * Keeps a sheet's window in place while the text size changes. A sheet builds its window from the [LocalDensity] it is
 * called with, so a size picked inside one would otherwise tear the window down and build it again, and the sheet would
 * vanish and slide in from the bottom on every step. The window carries its own density for what it draws, so holding
 * the app's size back here changes nothing on screen; the content still follows it through [XmSheetTextScale].
 */
@Composable
fun XmSheetWindow(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, 1f),
        content = content,
    )
}

object XmColors {
    /** The default accent: a clean green in the spirit of QQ Music, on neutral white surfaces. */
    val Brand = Color(0xFF0E9F6E)

    val Light: ColorScheme = lightColorScheme(
        primary = Color(0xFF007F57),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDDF5EA),
        onPrimaryContainer = Color(0xFF00382A),
        secondary = Color(0xFF4F6B5F),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE6F0EB),
        onSecondaryContainer = Color(0xFF0F1F18),
        tertiary = Color(0xFF456179),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD8E6F2),
        onTertiaryContainer = Color(0xFF0B1D2B),
        background = Color.White,
        onBackground = Color(0xFF191C1A),
        surface = Color.White,
        onSurface = Color(0xFF191C1A),
        surfaceVariant = Color(0xFFEEF1EF),
        onSurfaceVariant = Color(0xFF5B605D),
        outline = Color(0xFF8C918E),
        outlineVariant = Color(0xFFE3E6E4),
        inverseSurface = Color(0xFF2E312F),
        inverseOnSurface = Color(0xFFF1F1F0),
        inversePrimary = Color(0xFF55DBA0),
        surfaceBright = Color.White,
        surfaceDim = Color(0xFFE6E8E6),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF8F9F8),
        surfaceContainer = Color(0xFFF3F4F3),
        surfaceContainerHigh = Color(0xFFEEEFEE),
        surfaceContainerHighest = Color(0xFFE8EAE8),
    )

    val Dark: ColorScheme = darkColorScheme(
        primary = Color(0xFF3DDC97),
        onPrimary = Color(0xFF003823),
        primaryContainer = Color(0xFF005234),
        onPrimaryContainer = Color(0xFF9CF6C6),
        secondary = Color(0xFFB4CCBF),
        onSecondary = Color(0xFF20352B),
        secondaryContainer = Color(0xFF364B41),
        onSecondaryContainer = Color(0xFFD0E8DB),
        tertiary = Color(0xFFADCAE3),
        onTertiary = Color(0xFF123349),
        tertiaryContainer = Color(0xFF2D4960),
        onTertiaryContainer = Color(0xFFD0E5FF),
        background = Color(0xFF111312),
        onBackground = Color(0xFFE1E3E0),
        surface = Color(0xFF111312),
        onSurface = Color(0xFFE1E3E0),
        surfaceVariant = Color(0xFF2A2D2B),
        onSurfaceVariant = Color(0xFFC1C7C3),
        outline = Color(0xFF8B918D),
        outlineVariant = Color(0xFF3A3E3C),
        inverseSurface = Color(0xFFE1E3E0),
        inverseOnSurface = Color(0xFF2E312F),
        inversePrimary = Brand,
        surfaceBright = Color(0xFF373938),
        surfaceDim = Color(0xFF111312),
        surfaceContainerLowest = Color(0xFF0C0E0D),
        surfaceContainerLow = Color(0xFF191B1A),
        surfaceContainer = Color(0xFF1D1F1E),
        surfaceContainerHigh = Color(0xFF282A29),
        surfaceContainerHighest = Color(0xFF323433),
    )

    /** Pure black surfaces for OLED screens. */
    val Oled: ColorScheme = Dark.withOledSurfaces()
}

/**
 * The same scheme with pure black surfaces: every background tone that fills the screen becomes black, and the raised
 * tones above it keep their steps so cards and sheets still read as above the page.
 */
fun ColorScheme.withOledSurfaces(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0B0A),
    surfaceContainer = Color(0xFF111211),
    surfaceContainerHigh = Color(0xFF1A1C1B),
    surfaceContainerHighest = Color(0xFF242625),
)

/**
 * The accents of this scheme on the backgrounds of [base]: pages stay white (or the dark theme's own tone) and only the
 * colors that carry emphasis — buttons, chips, selection, dividers — come from the accent.
 */
fun ColorScheme.withAccentsOf(base: ColorScheme): ColorScheme = copy(
    background = base.background,
    onBackground = base.onBackground,
    surface = base.surface,
    onSurface = base.onSurface,
    surfaceVariant = base.surfaceVariant,
    onSurfaceVariant = base.onSurfaceVariant,
    surfaceBright = base.surfaceBright,
    surfaceDim = base.surfaceDim,
    surfaceContainerLowest = base.surfaceContainerLowest,
    surfaceContainerLow = base.surfaceContainerLow,
    surfaceContainer = base.surfaceContainer,
    surfaceContainerHigh = base.surfaceContainerHigh,
    surfaceContainerHighest = base.surfaceContainerHighest,
    outline = base.outline,
    outlineVariant = base.outlineVariant,
    inverseSurface = base.inverseSurface,
    inverseOnSurface = base.inverseOnSurface,
    error = base.error,
    onError = base.onError,
    errorContainer = base.errorContainer,
    onErrorContainer = base.onErrorContainer,
    scrim = base.scrim,
)

/** The wallpaper's colors, on the versions that offer them. */
@Composable
private fun wallpaperScheme(darkTheme: Boolean): ColorScheme? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

/**
 * Calm, critically-damped motion scheme: preserves gesture velocity continuity on spatial transitions
 * while completely eliminating underdamped spring overshoot and visual wobble across phones and tablets.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Suppress("UNCHECKED_CAST")
object XmMotionScheme : MotionScheme {
    private val fastSpatial = spring<Any>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 900f,
    )
    private val defaultSpatial = spring<Any>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 520f,
    )
    private val slowSpatial = spring<Any>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 320f,
    )
    private val fastEffects = tween<Any>(durationMillis = 150, easing = FastOutSlowInEasing)
    private val defaultEffects = tween<Any>(durationMillis = 220, easing = FastOutSlowInEasing)
    private val slowEffects = tween<Any>(durationMillis = 300, easing = FastOutSlowInEasing)

    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = defaultSpatial as FiniteAnimationSpec<T>
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = fastSpatial as FiniteAnimationSpec<T>
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = slowSpatial as FiniteAnimationSpec<T>
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = defaultEffects as FiniteAnimationSpec<T>
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = fastEffects as FiniteAnimationSpec<T>
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = slowEffects as FiniteAnimationSpec<T>
}

/**
 * The app theme. The wallpaper decides the accent when [dynamicColor] is on and the system offers them; otherwise a
 * [seedColor] does, and without one the neutral scheme above is used. Either way the pages keep the neutral
 * backgrounds: an accent never tints the white of the light theme. [oledBlack] makes the dark theme's surfaces pure
 * black, and [textScale] multiplies the system font scale so accessibility sizing still applies.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun XmTheme(
    seedColor: Color? = null,
    darkTheme: Boolean = isSystemInDarkTheme(),
    oledBlack: Boolean = false,
    dynamicColor: Boolean = false,
    textScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val base = when {
        darkTheme -> if (oledBlack) XmColors.Oled else XmColors.Dark
        else -> XmColors.Light
    }
    val wallpaper = if (dynamicColor) wallpaperScheme(darkTheme) else null
    val accented = wallpaper ?: seedColor?.let {
        rememberDynamicColorScheme(seedColor = it, isDark = darkTheme, style = PaletteStyle.TonalSpot)
    }
    val colorScheme = if (accented == null) base else accented.withAccentsOf(base)
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * textScale),
        LocalXmTextScale provides textScale,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = XmMotionScheme,
            shapes = Shapes(
                extraSmall = RoundedCornerShape(4.dp), small = RoundedCornerShape(8.dp),
                medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp),
                extraLarge = RoundedCornerShape(24.dp),
            ),
            content = content,
        )
    }
}
