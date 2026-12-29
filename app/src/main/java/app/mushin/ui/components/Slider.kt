package app.mushin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** The prototype's range input: 44 tall, 14px track (white .12), 34px white thumb. */
@Composable
fun MuSlider(value: Int, onChange: (Int) -> Unit, label: String, modifier: Modifier = Modifier, min: Int = 1, max: Int = 100) {
    val cb = rememberUpdatedState(onChange)
    BoxWithConstraints(
        modifier.fillMaxWidth().height(44.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), min.toFloat()..max.toFloat())
                setProgress { v -> cb.value(v.roundToInt().coerceIn(min, max)); true }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val thumb = 34.dp
        val travel = maxWidth - thumb
        val density = androidx.compose.ui.platform.LocalDensity.current.density
        val notch = androidx.compose.runtime.remember { intArrayOf((value - min) * 10 / (max - min).coerceAtLeast(1)) }
        fun pick(x: Float, w: Float) {
            val t = ((x - thumb.value * density / 2) / (w - thumb.value * density)).coerceIn(0f, 1f)
            val v = (min + t * (max - min)).roundToInt()
            // tick every tenth of the range, so dragging feels like notches without buzzing
            val n = (v - min) * 10 / (max - min).coerceAtLeast(1)
            if (n != notch[0]) { notch[0] = n; Haptics.tick() }
            cb.value(v)
        }
        Box(
            Modifier.fillMaxWidth().height(44.dp)
                .pointerInput(Unit) { detectTapGestures { pick(it.x, size.width.toFloat()) } }
                .pointerInput(Unit) { detectDragGestures { ch, _ -> pick(ch.position.x, size.width.toFloat()) } },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(Color.White.copy(alpha = .12f)))
            val f = (value - min).toFloat() / (max - min)
            Box(
                Modifier.offset(x = travel * f).size(thumb)
                    .dropShadow(CircleShape, Shadow(14.dp, offset = DpOffset(0.dp, 4.dp), color = Color.Black.copy(alpha = .5f)))
                    .clip(CircleShape).background(Color.White),
            )
        }
    }
}
