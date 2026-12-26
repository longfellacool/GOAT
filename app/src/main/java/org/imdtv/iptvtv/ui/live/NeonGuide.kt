package org.imdtv.iptvtv.ui.live

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import org.imdtv.iptvtv.ui.theme.ThemeColors
import java.util.Locale

internal val LocalNeonGuide = staticCompositionLocalOf { false }
internal val NeonFocus = Color(0xFF00E5FF)
internal val NeonRoyal = Color(0xFF4169E1)
internal val NeonNavy = Color(0xFF060D24)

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
