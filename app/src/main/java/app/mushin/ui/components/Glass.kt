package app.mushin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import app.mushin.ui.theme.Mu

/** The screen's haze source, provided by each screen scaffold. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

private val GlassStyle: HazeStyle = HazeDefaults.style(
    backgroundColor = Mu.Black,
    tint = HazeTint(Color.White.copy(alpha = .07f)),
    blurRadius = 18.dp, // was 24: a little softer, his ask
    noiseFactor = 0f,
).copy(fallbackTint = HazeTint(Color(0xFF1C1C1E).copy(alpha = .92f)))

/**
 * The prototype's `.g` liquid glass:
 * background rgba(255,255,255,.07); backdrop-filter blur(24px) saturate(160%);
 * border 1px rgba(255,255,255,.14); inset 0 1px 0 rgba(255,255,255,.2); shadow 0 10px 30px rgba(0,0,0,.45).
 */
fun Modifier.glass(shape: Shape, haze: HazeState?, shadow: Boolean = true): Modifier {
    var m = this
    if (shadow) m = m.dropShadow(shape, Shadow(radius = 30.dp, offset = DpOffset(0.dp, 10.dp), color = Color.Black.copy(alpha = .45f)))
    m = m.clip(shape)
    m = if (haze != null) m.hazeEffect(haze, GlassStyle) { inputScale = dev.chrisbanes.haze.HazeInputScale.Auto } else m.background(Color.White.copy(alpha = .07f))
    return m
        .border(1.dp, Color.White.copy(alpha = .14f), shape)
        .drawWithCache {
            // inset 0 1px 0 rgba(255,255,255,.2): a light line just inside the top edge
            val outline = shape.createOutline(size, layoutDirection, this)
            val clip = Path().apply { addOutline(outline) }
            val light = Brush.verticalGradient(listOf(Color.White.copy(alpha = .2f), Color.Transparent), 0f, 3.dp.toPx())
            val stroke = Stroke(1.dp.toPx())
            onDrawWithContent {
            drawContent()
            clipPath(clip) {
                translate(0f, 1.dp.toPx()) {
                    drawOutline(outline, light, style = stroke)
                }
            }
            }
        }
}

@Composable
fun Glass(shape: Shape, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.glass(shape, LocalHaze.current), content = content)
}
