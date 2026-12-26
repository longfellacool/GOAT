package org.imdtv.iptvtv.ui.sports

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import org.imdtv.iptvtv.R
import org.imdtv.iptvtv.data.sports.Sport
import org.imdtv.iptvtv.data.sports.smallLogo
import coil.compose.SubcomposeAsyncImage
import androidx.compose.ui.layout.ContentScale
import org.imdtv.iptvtv.ui.FocusBox

/** A stable quick-access order; all enabled sports remain reachable, including less common ones. */
internal fun neonSportOrder(enabled: Set<String>): List<Sport?> {
    val primary = listOf(Sport.AMERICAN_FOOTBALL, Sport.BASKETBALL, Sport.BASEBALL, Sport.HOCKEY,
        Sport.FOOTBALL, Sport.MMA, Sport.BOXING, Sport.F1)
    return primary.filter { it.key in enabled } + listOf(null) + Sport.entries.filter { it !in primary && it.key in enabled }
}

internal fun sportAccent(sport: Sport?): Color = when (sport) {
    Sport.AMERICAN_FOOTBALL -> Color(0xFF20AEFF)
    Sport.BASKETBALL -> Color(0xFF637DFF)
    Sport.BASEBALL -> Color(0xFF7568FF)
    Sport.HOCKEY -> Color(0xFFBCE5F9)
    Sport.FOOTBALL -> Color(0xFF32E96A)
    Sport.MMA -> Color(0xFFFF405A)
    Sport.BOXING -> Color(0xFFC45CFF)
    Sport.F1, Sport.NASCAR, Sport.MOTORSPORT -> Color(0xFFFFA52F)
    null -> Color(0xFFF14DFF)
    else -> Color(0xFF43D9C8)
}

/** Brighter outline and a restrained scale-up on remote focus, within the tile's reserved bounds. */
@Composable
internal fun Modifier.neonSurface(accent: Color, focused: Boolean, selected: Boolean = false, radius: Int = 12): Modifier {
    val emphasis by animateFloatAsState(if (focused) 1f else if (selected) .75f else .43f, tween(150), label = "neon emphasis")
    val scale by animateFloatAsState(if (focused) 1f else .96f, tween(150), label = "remote focus")
    val shape = RoundedCornerShape(radius.dp)
    return graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(shape)
        .background(Brush.verticalGradient(listOf(accent.copy(alpha = .24f + .22f * emphasis), Color(0xFF11182A), Color(0xFF080D19))))
        .border(if (focused) 2.dp else 1.dp, accent.copy(alpha = emphasis), shape)
        .border(if (focused) 1.dp else 0.dp, if (focused) Color.White.copy(alpha = .85f) else Color.Transparent, shape)
}

@Composable
internal fun NeonSportRail(enabled: Set<String>, current: String, modifier: Modifier = Modifier, leagueArtwork: Map<Sport, String> = emptyMap(), onSelect: (String) -> Unit) {
    val options = neonSportOrder(enabled)
    val initialIndex = options.indexOfFirst { (it?.key ?: ALL_SPORTS) == current }.coerceAtLeast(0)
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (initialIndex - 4).coerceAtLeast(0))
    LazyRow(modifier.fillMaxWidth(), state = state, contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        items(options, key = { it?.key ?: ALL_SPORTS }) { sport ->
            val key = sport?.key ?: ALL_SPORTS
            val isSelected = key == current
            val accent = sportAccent(sport)
            val label = when (sport) {
                Sport.AMERICAN_FOOTBALL -> "NFL+"
                Sport.BASKETBALL -> "NBA+"
                Sport.BASEBALL -> "MLB+"
                Sport.HOCKEY -> "NHL+"
                Sport.MMA -> "UFC+"
                Sport.F1 -> "F1"
                null -> stringResource(R.string.sports_all)
                else -> sportName(sport)
            }
            val accessibilityLabel = if (sport == null) label else sportName(sport)
            FocusBox({ onSelect(key) }, Modifier.size(88.dp, 62.dp).semantics { selected = isSelected; contentDescription = accessibilityLabel }) { f ->
                Column(Modifier.matchParentSize().neonSurface(accent, f, isSelected).padding(4.dp),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    val logo = sport?.let(leagueArtwork::get)
                    if (logo == null) SportGlyph(sport, accent)
                    else SubcomposeAsyncImage(model = smallLogo(logo, 144), contentDescription = null,
                        modifier = Modifier.size(34.dp), contentScale = ContentScale.Fit,
                        loading = { SportGlyph(sport, accent) }, error = { SportGlyph(sport, accent) })
                    Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(2.dp))
                    Box(Modifier.width(18.dp).height(2.dp).clip(CircleShape).background(if (isSelected) accent else Color.Transparent))
                }
            }
        }
    }
}

/** Original, vector-drawn category symbols (not league trademarks or copied assets). */
@Composable
private fun SportGlyph(sport: Sport?, accent: Color) {
    Canvas(Modifier.size(34.dp)) {
        val u = size.minDimension / 32f
        fun pt(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x: Float, y: Float, x2: Float, y2: Float, w: Float = 1.7f) =
            drawLine(Color.White, pt(x, y), pt(x2, y2), w * u, StrokeCap.Round)
        fun circle(x: Float, y: Float, r: Float) = drawCircle(Color.White, r * u, pt(x, y), style = Stroke(1.8f * u))
        fun oval(x: Float, y: Float, w: Float, h: Float) = drawOval(Color.White, pt(x, y), Size(w * u, h * u), style = Stroke(1.8f * u))
        drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .6f), Color.Transparent), center = center, radius = 16f * u))
        when (sport) {
            null -> for (x in listOf(6f, 18f)) for (y in listOf(6f, 18f))
                drawRoundRect(Color.White, pt(x, y), Size(8f * u, 8f * u), androidx.compose.ui.geometry.CornerRadius(2f * u))
            Sport.AMERICAN_FOOTBALL, Sport.RUGBY, Sport.RUGBY_LEAGUE, Sport.AUSSIE_RULES -> {
                val ball = Path().apply { moveTo(4f*u, 16f*u); quadraticBezierTo(16f*u, -1f*u, 28f*u, 16f*u); quadraticBezierTo(16f*u, 33f*u, 4f*u, 16f*u); close() }
                drawPath(ball, Color.White, style = Stroke(1.8f*u))
                line(11f,16f,21f,16f); for (x in listOf(13f,16f,19f)) line(x,13f,x,19f)
            }
            Sport.BASKETBALL -> { circle(16f,16f,12f); line(4f,16f,28f,16f); line(16f,4f,16f,28f); oval(10f,4f,12f,24f) }
            Sport.BASEBALL, Sport.CRICKET -> { circle(16f,16f,12f); line(8f,8f,12f,16f); line(12f,16f,8f,24f); line(24f,8f,20f,16f); line(20f,16f,24f,24f); line(9f,13f,13f,11f); line(19f,20f,23f,22f) }
            Sport.HOCKEY -> { line(8f,4f,20f,23f,3f); line(20f,23f,28f,23f,3f); oval(4f,22f,9f,5f) }
            Sport.FOOTBALL -> {
                circle(16f,16f,12f)
                val points = listOf(pt(16f,10f),pt(22f,14f),pt(20f,21f),pt(12f,21f),pt(10f,14f))
                val pentagon = Path().apply { moveTo(points[0].x, points[0].y); points.drop(1).forEach { lineTo(it.x,it.y) }; close() }
                drawPath(pentagon, Color.White)
                line(16f,10f,16f,4f); line(22f,14f,27f,12f); line(20f,21f,23f,25f); line(12f,21f,9f,25f); line(10f,14f,5f,12f)
            }
            Sport.MMA, Sport.BOXING, Sport.WRESTLING -> {
                oval(5f,5f,22f,17f); drawRoundRect(Color.White, pt(11f,21f), Size(12f*u,6f*u), androidx.compose.ui.geometry.CornerRadius(2f*u)); line(8f,16f,14f,19f)
            }
            Sport.F1, Sport.NASCAR, Sport.MOTORSPORT -> {
                line(6f,25f,6f,5f,2f); for (y in 0..2) for (x in 0..3)
                    if ((x+y)%2 == 0) drawRect(Color.White, pt(8f+x*5f,5f+y*5f), Size(5f*u,5f*u))
                line(8f,20f,28f,20f)
            }
            Sport.TENNIS, Sport.LACROSSE -> { oval(7f,4f,18f,19f); line(16f,23f,16f,29f); line(9f,11f,23f,11f); line(9f,16f,23f,16f); line(13f,5f,13f,22f); line(19f,5f,19f,22f) }
            Sport.GOLF -> { circle(11f,24f,3f); line(23f,25f,23f,5f); line(23f,5f,12f,10f); line(12f,10f,23f,15f) }
            else -> { circle(16f,16f,12f); circle(16f,16f,7f); circle(16f,16f,2f) }
        }
    }
}

@Composable
internal fun LiveEventBadge(modifier: Modifier = Modifier) {
    Row(modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFFBE1839)).padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(Color.White))
        Text(stringResource(R.string.sports_live_now), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
