package pw.shitcode.convmd

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

fun <T> bouncy() = spring<T>(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)

fun Modifier.pressScale(source: MutableInteractionSource) = composed {
    val pressed by source.collectIsPressedAsState()
    val k by animateFloatAsState(if (pressed) 0.93f else 1f, bouncy())
    graphicsLayer { scaleX = k; scaleY = k }
}

fun Modifier.appear() = composed {
    var shown by rememberSaveable { mutableStateOf(false) }
    val p = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(Unit) { shown = true; p.animateTo(1f, bouncy()) }
    graphicsLayer {
        alpha = p.value.coerceIn(0f, 1f)
        translationY = (1f - p.value) * 18.dp.toPx()
        val k = 0.9f + 0.1f * p.value
        scaleX = k; scaleY = k
    }
}

@Composable
fun stateEffects(state: St): Pair<Modifier, Modifier> {
    var seen by rememberSaveable { mutableStateOf(state.ordinal) }
    val shake = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(state) {
        if (seen == state.ordinal) {
            shake.snapTo(0f); pop.snapTo(1f)
            return@LaunchedEffect
        }
        seen = state.ordinal
        if (state == St.Fail) {
            for (x in listOf(-9f, 7f, -4f, 2f, 0f)) shake.animateTo(x, tween(80))
        } else if (state == St.Done) {
            pop.snapTo(0.55f); pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
        }
    }
    return Modifier.graphicsLayer { translationX = shake.value.dp.toPx() } to
        Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value; rotationZ = (pop.value - 1f) * 30f }
}

@Composable
fun WavyProgress(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val phase by rememberInfiniteTransition().animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(900, easing = LinearEasing)),
    )
    Canvas(modifier.fillMaxWidth().height(14.dp)) {
        val length = 26.dp.toPx()
        val amp = 3.dp.toPx()
        val start = 2.dp.toPx()
        val end = size.width - start
        fun y(x: Float) = size.height / 2 + amp * sin(x / length * 2 * PI.toFloat() - phase)
        val path = Path().apply {
            moveTo(start, y(start))
            var x = start
            while (x < end) { x = minOf(x + 2.dp.toPx(), end); lineTo(x, y(x)) }
        }
        drawPath(path, color, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
fun animated(target: ColorScheme): ColorScheme {
    @Composable
    fun fade(c: Color) = animateColorAsState(c, tween(350)).value
    return target.copy(
        primary = fade(target.primary), onPrimary = fade(target.onPrimary),
        primaryContainer = fade(target.primaryContainer), onPrimaryContainer = fade(target.onPrimaryContainer),
        secondaryContainer = fade(target.secondaryContainer), onSecondaryContainer = fade(target.onSecondaryContainer),
        surface = fade(target.surface), background = fade(target.background),
        surfaceContainer = fade(target.surfaceContainer), surfaceContainerHigh = fade(target.surfaceContainerHigh),
        outline = fade(target.outline), outlineVariant = fade(target.outlineVariant),
        onSurface = fade(target.onSurface), onSurfaceVariant = fade(target.onSurfaceVariant),
        error = fade(target.error), tertiary = fade(target.tertiary),
    )
}
