package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AssistantState
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.FreshGreenDeep
import com.example.ui.theme.LightPurple
import com.example.ui.theme.LightPurpleDeep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun EdithOrb(
    state: AssistantState,
    rmsLevel: Float,
    assistantName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 240.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "soft_orb_transition")

    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val rippleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple"
    )

    val smoothRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 340f),
        label = "smooth_rms"
    )

    val primaryColor by animateColorAsState(
        targetValue = when (state) {
            AssistantState.IDLE -> FreshGreen
            AssistantState.LISTENING -> FreshGreenDeep
            AssistantState.THINKING -> LightPurpleDeep
            AssistantState.SPEAKING -> FreshGreen
        },
        animationSpec = tween(420),
        label = "primary_color"
    )

    val secondaryColor by animateColorAsState(
        targetValue = when (state) {
            AssistantState.IDLE -> LightPurple
            AssistantState.LISTENING -> LightPurple
            AssistantState.THINKING -> FreshGreen
            AssistantState.SPEAKING -> LightPurpleDeep
        },
        animationSpec = tween(420),
        label = "secondary_color"
    )

    val stateDesc = when (state) {
        AssistantState.IDLE -> "$assistantName is ready. Tap to talk."
        AssistantState.LISTENING -> "$assistantName is listening. Tap to stop."
        AssistantState.THINKING -> "$assistantName is thinking."
        AssistantState.SPEAKING -> "$assistantName is speaking. Tap to stop."
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(orbSize)
            .testTag("edith_orb")
            .semantics { contentDescription = stateDesc }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val minDim = size.minDimension
            val baseRadius = minDim * 0.28f

            val dynamicScale = when (state) {
                AssistantState.IDLE -> breathe
                AssistantState.LISTENING -> 1.0f + smoothRms * 0.22f + sin(phase * 2f) * 0.025f
                AssistantState.THINKING -> 0.98f + sin(phase * 3f) * 0.04f
                AssistantState.SPEAKING -> 1.02f + kotlin.math.abs(sin(phase * 4f)) * 0.12f
            }

            val coreRadius = baseRadius * dynamicScale

            // 1. Soft pastel green + light purple halo glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryColor.copy(alpha = 0.34f),
                        primaryColor.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = minDim * 0.50f
                ),
                radius = minDim * 0.50f,
                center = center
            )

            // 2. Soft state-driven rings
            when (state) {
                AssistantState.LISTENING, AssistantState.SPEAKING -> {
                    for (i in 0..1) {
                        val p = (rippleProgress + i * 0.5f) % 1f
                        val ringRadius = coreRadius * (1.14f + p * 0.65f)
                        val alpha = (1f - p) * 0.42f
                        drawCircle(
                            color = (if (i == 0) primaryColor else secondaryColor).copy(alpha = alpha),
                            radius = ringRadius,
                            center = center,
                            style = Stroke(width = (3f - p * 1.6f).dp.toPx())
                        )
                    }
                }
                AssistantState.THINKING -> {
                    val arcRadius = coreRadius * 1.32f
                    rotate(degrees = orbitAngle, pivot = center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    secondaryColor.copy(alpha = 0.85f),
                                    primaryColor.copy(alpha = 0.85f),
                                    Color.Transparent
                                ),
                                center = center
                            ),
                            startAngle = 0f,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                            size = Size(arcRadius * 2f, arcRadius * 2f),
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                AssistantState.IDLE -> {
                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.22f),
                        radius = coreRadius * 1.24f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            // 3. Organic soft-edge gradient sphere
            val waveAmplitude = when (state) {
                AssistantState.IDLE -> 2.0f
                AssistantState.LISTENING -> 4f + smoothRms * 10f
                AssistantState.THINKING -> 5f
                AssistantState.SPEAKING -> 7f + kotlin.math.abs(sin(phase * 3f)) * 5f
            }
            val path = Path()
            val segments = 64
            for (i in 0..segments) {
                val theta = (i.toFloat() / segments) * (2f * PI).toFloat()
                val wobble = sin(theta * 3f + phase * 2f) * waveAmplitude +
                    cos(theta * 2f - phase * 1.5f) * (waveAmplitude * 0.5f)
                val r = coreRadius + wobble
                val x = center.x + r * cos(theta)
                val y = center.y + r * sin(theta)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()

            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.92f),
                        Color(0xFF86EFAC).copy(alpha = 0.90f),
                        secondaryColor.copy(alpha = 0.92f)
                    ),
                    start = Offset(center.x - coreRadius, center.y - coreRadius),
                    end = Offset(center.x + coreRadius, center.y + coreRadius)
                )
            )

            // 4. Translucent pearl inner sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.72f),
                        Color.White.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(center.x - coreRadius * 0.30f, center.y - coreRadius * 0.30f),
                    radius = coreRadius * 0.75f
                ),
                radius = coreRadius * 0.75f,
                center = Offset(center.x - coreRadius * 0.30f, center.y - coreRadius * 0.30f)
            )
        }
    }
}
