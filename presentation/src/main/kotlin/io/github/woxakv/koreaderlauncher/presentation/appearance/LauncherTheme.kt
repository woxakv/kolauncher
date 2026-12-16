package io.github.woxakv.koreaderlauncher.presentation.appearance

import io.github.woxakv.koreaderlauncher.domain.appearance.DrawerText
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextSizes
import io.github.woxakv.koreaderlauncher.designsystem.theme.DrawnShadow
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.presentation.widget.WidgetPaperInk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** How app labels line up in the drawer and app pickers (the Label alignment setting). */
val LocalLabelAlignment = staticCompositionLocalOf { TextAlign.Start }

/** The app drawer's own font and text size (its Advanced Appearance). */
val LocalDrawerText = staticCompositionLocalOf { DrawerText() }

/** Whether a swipe between Pages slides (the Slide between pages setting). */
val LocalSlideBetweenPages = staticCompositionLocalOf { false }

/** Which of the stored background opacities a screen's backdrop uses; see [ScreenBackground]. */
enum class ScreenBackgroundKind {
    /** The Home screen: the Home background opacity. */
    HOME,

    /** The App drawer: the App drawer background opacity. */
    DRAWER,

    /** Settings, Stats, Vocabulary and every other screen: always fully opaque, white or black. */
    SOLID,
}

private class BackgroundOpacities(val home: Float, val drawer: Float)

private val LocalBackgroundOpacities = compositionLocalOf { BackgroundOpacities(1f, 1f) }

/**
 * Fills the screen with the theme background (white in the Light theme, black in Dark and
 * E-ink) at the opacity [kind] calls for, over the wallpaper or background picture, then draws
 * [content]. Each screen of AppNavHost wraps itself in one.
 */
@Composable
fun ScreenBackground(
    kind: ScreenBackgroundKind,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val opacities = LocalBackgroundOpacities.current
    val alpha = when (kind) {
        ScreenBackgroundKind.HOME -> opacities.home
        ScreenBackgroundKind.DRAWER -> opacities.drawer
        ScreenBackgroundKind.SOLID -> 1f
    }
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = alpha))) {
        content()
    }
}

/**
 * The launcher's theme, built from the stored appearance settings, around every screen.
 *
 * The window shows the wallpaper (see the activity's theme), covered by the background picture
 * if one is chosen. The theme background over that is drawn by each screen's [ScreenBackground]
 * at its own opacity. Draws nothing until the settings are read.
 */
@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    val viewModel: LauncherAppearanceViewModel = hiltViewModel()
    val appearance by viewModel.appearance.collectAsState()
    val current = appearance ?: return
    val settings = current.settings

    val families = rememberFontFamilies(current.fontFiles, settings.fonts)
    val fontFamily = settings.fonts.resolveDefault(families.keys)?.let(families::get)
    val roleFonts = TextRole.entries.associate { role ->
        role.toKo() to settings.fonts.resolve(role, families.keys)?.let(families::get)
    }
    val darkTheme = when (settings.theme) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.FOLLOW_SYSTEM -> isSystemInDarkTheme()
    }

    val accent = remember(settings.accentMode, settings.accentColor, settings.paper(darkTheme), settings.ink(darkTheme), darkTheme) {
        themeAccent(settings, darkTheme, viewModel.systemAccent)
    }

    // The Stats bitmaps and the widgets' drawing code read the Paper and Ink from here.
    SideEffect { WidgetPaperInk.update(settings) }

    KoTheme(
        darkTheme = darkTheme,
        fontFamily = fontFamily,
        boldText = settings.boldText,
        textScale = settings.textScale,
        reduceAnimations = settings.reduceAnimations,
        accent = accent,
        paper = settings.paper(darkTheme)?.let { Color(AccentResolver.opaque(it)) },
        ink = settings.ink(darkTheme)?.let { Color(AccentResolver.opaque(it)) },
        cornerRadius = settings.cornerRadiusDp.dp,
        outlineWidth = settings.borderWidthDp.dp,
        shadow = settings.shadowDp.dp,
        drawnShadow = settings.shadowStyle.takeUnless { it.isDefault }?.let {
            DrawnShadow(
                it.offsetXDp.dp,
                it.offsetYDp.dp,
                it.blurFor(settings.shadowDp).dp,
                it.color?.let { rgb -> Color(AccentResolver.opaque(rgb)) },
            )
        },
        cardFill = settings.cardFill(darkTheme)?.let { Color(AccentResolver.opaque(it)) },
        textSizes = settings.textSizes.let { KoTextSizes(it.screenTitle, it.sectionHeader, it.body, it.supporting, it.caption, it.quote) },
        roleFonts = roleFonts,
    ) {
        CompositionLocalProvider(
            LocalCustomFonts provides CustomFonts(settings.fonts, families),
            LocalDrawerText provides settings.drawerText,
            LocalLabelAlignment provides settings.labelAlignment.toTextAlign(),
            LocalSlideBetweenPages provides settings.slideBetweenPages,
            LocalBackgroundOpacities provides BackgroundOpacities(
                home = settings.homeBackgroundOpacity / AppearanceSettings.MAX_OPACITY.toFloat(),
                drawer = settings.drawerBackgroundOpacity / AppearanceSettings.MAX_OPACITY.toFloat(),
            ),
            // Text outside a Surface takes LocalContentColor, which is black by default.
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
        ) {
            Box(Modifier.fillMaxSize()) {
                rememberBackgroundImage(current.backgroundFile)?.let { image ->
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                content()
            }
        }
    }
}

/** [file] decoded at no more than about twice the screen's size, or null while loading or for none. */
@Composable
private fun rememberBackgroundImage(file: File?): ImageBitmap? {
    val metrics = LocalContext.current.resources.displayMetrics
    val longestSide = maxOf(metrics.widthPixels, metrics.heightPixels)
    val image by produceState<ImageBitmap?>(null, file, longestSide) {
        value = file?.let { withContext(Dispatchers.IO) { decodeSampled(it, longestSide) } }
    }
    return image
}

/** Halves the picture while it stays at least [longestSide] long, so a camera photo fits in memory. */
private fun decodeSampled(file: File, longestSide: Int): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= longestSide) sample *= 2
    return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        ?.asImageBitmap()
}

private fun TextRole.toKo(): KoTextRole = when (this) {
    TextRole.SCREEN_TITLE -> KoTextRole.ScreenTitle
    TextRole.SECTION_HEADER -> KoTextRole.SectionHeader
    TextRole.BODY -> KoTextRole.Body
    TextRole.SUPPORTING -> KoTextRole.Supporting
    TextRole.CAPTION -> KoTextRole.Caption
    TextRole.QUOTE -> KoTextRole.Quote
}

/**
 * Loads the font [files] that can be read, by id. Keyed on [fonts] too, so a new file given to a
 * listed font is loaded.
 */
@Composable
private fun rememberFontFamilies(files: Map<String, File>, fonts: FontSettings): Map<String, FontFamily> =
    remember(files, fonts.fonts) {
        files.mapNotNull { (id, file) ->
            try {
                id to FontFamily(Typeface.createFromFile(file))
            } catch (e: RuntimeException) {
                Log.e("LauncherTheme", "Couldn't load a custom font, passing it over", e)
                null
            }
        }.toMap()
    }

private fun HorizontalAlignment.toTextAlign(): TextAlign = when (this) {
    HorizontalAlignment.START -> TextAlign.Start
    HorizontalAlignment.CENTER -> TextAlign.Center
    HorizontalAlignment.END -> TextAlign.End
}
