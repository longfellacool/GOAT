package org.imdtv.iptvtv.ui.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.imdtv.iptvtv.data.settings.ThemeColour
import org.imdtv.iptvtv.data.settings.ThemeId
import org.imdtv.iptvtv.ui.theme.LocalTheme
import androidx.compose.ui.graphics.Color
import org.imdtv.iptvtv.ui.theme.ThemeColors
import java.util.Locale

internal val LocalNeonGuide = staticCompositionLocalOf { false }
internal val NeonFocus = Color(0xFF00E5FF)
internal val NeonRoyal = Color(0xFF4169E1)
internal val NeonNavy = Color(0xFF060D24)
internal val NeonMenuBlue = Color(0xFF299BFF)

internal fun royalNeonEnabled(theme: ThemeId, colour: ThemeColour): Boolean =
    theme == ThemeId.CELESTIAL_GLASS && colour == ThemeColour.ROYAL_NEON

/** Same palette and cached backdrop in Live TV and all Sports Hub pages; other surfaces keep their existing colours. */
@Composable
internal fun RoyalNeonSurface(enabled: Boolean, content: @Composable () -> Unit) {
    val theme = LocalTheme.current
    CompositionLocalProvider(LocalNeonGuide provides enabled,
        LocalTheme provides if (enabled) theme.copy(colors = neonColors(theme.colors)) else theme,
        content = content)
}

/** Three lightweight strokes mimic a soft neon halo without blur layers or extra layout/focus nodes. */
internal fun Modifier.neonOutline(color: Color, radius: Dp, strength: Float = 1f): Modifier = drawWithCache {
    val inset = 1.dp.toPx()
    val inner = Size((size.width - 2 * inset).coerceAtLeast(0f), (size.height - 2 * inset).coerceAtLeast(0f))
    val corner = CornerRadius((radius.toPx() - inset).coerceAtLeast(0f))
    val top = Offset(inset, inset)
    onDrawWithContent {
        drawContent()
        if (inner.width > 0f && inner.height > 0f) {
            drawRoundRect(color.copy(alpha = .10f * strength), topLeft = top, size = inner, cornerRadius = corner, style = Stroke(7.dp.toPx()))
            drawRoundRect(color.copy(alpha = .24f * strength), topLeft = top, size = inner, cornerRadius = corner, style = Stroke(3.5.dp.toPx()))
            drawRoundRect(color.copy(alpha = .94f * strength), topLeft = top, size = inner, cornerRadius = corner, style = Stroke(1.4.dp.toPx()))
        }
    }
}

internal fun neonColors(base: ThemeColors): ThemeColors = base.copy(
    bg = listOf(Color(0xFF03071A), Color(0xFF071335), Color(0xFF102B70)),
    panel = Color(0xF006102B), cell = Color(0xFF101C37), cellDim = Color(0xFF101B36),
    focus = NeonFocus, onFocus = NeonNavy, accent = NeonFocus,
    text = Color.White, muted = Color(0xFFBBC9E7),
)

// Preserve the supplied channel artwork; tint its backplate, not the artwork. Unknown stations get a stable accent.
internal fun neonChannelAccent(name: String): Color {
    val s = name.uppercase(Locale.ROOT)
    return when {
        "ESPN" in s || Regex("\\bCNN\\b").containsMatchIn(s) -> Color(0xFFFF315D)
        "FOX" in s -> Color(0xFF398CFF)
        Regex("\\bNBC\\b").containsMatchIn(s) -> Color(0xFFFFCA48)
        "DISCOVERY" in s -> Color(0xFF16D8E7)
        Regex("\\bTNT\\b").containsMatchIn(s) -> Color(0xFFD14FFF)
        else -> listOf(Color(0xFF459DFF), Color(0xFF18D9E7), Color(0xFFB27BFF), Color(0xFFFFBD52), Color(0xFF56DEAA))[(s.hashCode() and Int.MAX_VALUE) % 5]
    }
}
