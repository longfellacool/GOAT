package org.imdtv.iptvtv.ui

import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.imdtv.iptvtv.R
import kotlin.math.roundToInt

/** The GOAT TV cold-start animation. A key or a tap skips it. */
class Opening(play: Boolean) {
    enum class Phase { PLAYING, COVERING, GONE }
    var phase by mutableStateOf(if (play) Phase.PLAYING else Phase.GONE)
    val playing get() = phase == Phase.PLAYING
    fun end() { if (playing) phase = Phase.COVERING }
    fun skip() { if (playing) phase = Phase.GONE }
}

/** Don't put the intro in front of a channel playing immediately at startup. */
internal fun opensWithLogo(start: List<Screen>) = start.lastOrNull() !is Screen.Player

/** Build the app under the finished splash, then fade smoothly into it. */
fun ComponentActivity.setContentAfterLogo(opening: Opening, content: @Composable () -> Unit) = setContent {
    Box(Modifier.fillMaxSize()) {
        if (!opening.playing) content()
        if (opening.phase != Opening.Phase.GONE) OpeningLogo(opening)
    }
}

internal const val OPENING_MS = 2_350

internal data class OpeningFrame(val reveal: Float, val scale: Float, val glow: Float)

internal fun openingFrame(ms: Float): OpeningFrame {
    val t = (ms / 950f).coerceIn(0f, 1f)
    val remaining = 1f - t
    val eased = 1f - remaining * remaining * remaining
    return OpeningFrame(
        reveal = eased,
        scale = .88f + .12f * eased,
        glow = (.15f + .85f * eased).coerceIn(0f, 1f),
    )
}

/** Fit both wide and narrow screens, while retaining the artwork's aspect ratio. */
internal fun openingSize(viewport: Size, imageWidth: Int, imageHeight: Int): Size {
    val ratio = imageWidth.toFloat() / imageHeight
    val width = minOf(viewport.width * .47f, viewport.height * .63f * ratio)
    return Size(width, width / ratio)
}

@Composable
private fun OpeningLogo(opening: Opening) {
    val context = LocalContext.current
    var logo by remember { mutableStateOf<ImageBitmap?>(null) }
    val ms = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        logo = withContext(Dispatchers.IO) {
            runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.goat_intro_lockup,
                    BitmapFactory.Options().apply { inScaled = false })?.asImageBitmap()
            }.getOrNull()
        }
        // A failed decode must never prevent the user from entering the app.
        if (logo != null && opening.playing) {
            ms.animateTo(OPENING_MS.toFloat(), tween(OPENING_MS, easing = LinearEasing))
        }
        opening.end()
    }
    LaunchedEffect(opening.phase) {
        if (opening.phase != Opening.Phase.COVERING) return@LaunchedEffect
        ms.snapTo(OPENING_MS.toFloat())
        withFrameNanos { }; withFrameNanos { }
        fade.animateTo(0f, tween(250))
        opening.phase = Opening.Phase.GONE
    }
    Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }) {
        drawGoatOpening(logo, openingFrame(ms.value))
    }
}

internal fun DrawScope.drawGoatOpening(logo: ImageBitmap?, frame: OpeningFrame) {
    val center = Offset(size.width * .5f, size.height * .46f)
    drawRect(Color(0xFF090A0D))
    val radius = maxOf(size.width * .60f, size.height * .70f, 1f)
    drawRect(Brush.radialGradient(
        colors = listOf(Color(0xFF594224).copy(alpha = .39f * frame.glow),
            Color(0xFF2A2116).copy(alpha = .17f * frame.glow), Color.Transparent),
        center = center, radius = radius,
    ))
    if (logo == null || frame.reveal <= 0f) return

    val fitted = openingSize(size, logo.width, logo.height)
    val width = fitted.width * frame.scale
    val height = fitted.height * frame.scale
    val top = (size.height - height) / 2f + (1f - frame.reveal) * size.height * .018f
    drawImage(logo,
        dstOffset = IntOffset(((size.width - width) / 2f).roundToInt(), top.roundToInt()),
        dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1)),
        alpha = frame.reveal,
        filterQuality = FilterQuality.High)
}
