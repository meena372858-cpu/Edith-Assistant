package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CharcoalText
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.LightPurple
import com.example.ui.theme.LightPurpleSoft
import com.example.ui.theme.SoftGrayText

@Composable
fun EdithLogo(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    cornerRadius: Dp = size * 0.28f
) {
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Edith Logo" }
    ) {
        // Subtle ambient glow behind the rounded square
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FreshGreen.copy(alpha = 0.28f),
                        LightPurple.copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = this.size.minDimension * 0.68f
                ),
                radius = this.size.minDimension * 0.68f,
                center = center
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 10.dp,
                    shape = shape,
                    ambientColor = LightPurple.copy(alpha = 0.35f),
                    spotColor = FreshGreen.copy(alpha = 0.30f)
                )
                .clip(shape)
        ) {
            val w = this.size.width
            val h = this.size.height
            val cr = cornerRadius.toPx()

            // Fresh green to light purple diagonal gradient
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        FreshGreen,
                        Color(0xFF4ADE80),
                        LightPurple
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                ),
                cornerRadius = CornerRadius(cr, cr)
            )

            // Soft top-left sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.24f, h * 0.22f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.24f, h * 0.22f)
            )

            // Stylized white "E" normalized on 108x108 coordinate space
            fun sx(v: Float) = (v / 108f) * w
            fun sy(v: Float) = (v / 108f) * h

            val ePath = Path().apply {
                moveTo(sx(44f), sy(29f))
                lineTo(sx(68f), sy(29f))
                arcTo(
                    rect = Rect(sx(64f), sy(29f), sx(73f), sy(38f)),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false
                )
                lineTo(sx(44f), sy(38f))
                lineTo(sx(44f), sy(49.5f))
                lineTo(sx(62f), sy(49.5f))
                arcTo(
                    rect = Rect(sx(57.5f), sy(49.5f), sx(66.5f), sy(58.5f)),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false
                )
                lineTo(sx(44f), sy(58.5f))
                lineTo(sx(44f), sy(70f))
                lineTo(sx(68f), sy(70f))
                arcTo(
                    rect = Rect(sx(64f), sy(70f), sx(73f), sy(79f)),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false
                )
                lineTo(sx(44f), sy(79f))
                arcTo(
                    rect = Rect(sx(35f), sy(63f), sx(51f), sy(79f)),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(sx(35f), sy(37f))
                arcTo(
                    rect = Rect(sx(35f), sy(29f), sx(51f), sy(45f)),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                close()
            }

            // Subtle white glow stroke
            drawPath(
                path = ePath,
                color = Color.White.copy(alpha = 0.34f),
                style = Stroke(
                    width = w * 0.055f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Crisp white stylized E
            drawPath(
                path = ePath,
                color = Color.White
            )
        }
    }
}

@Composable
fun EdithLoadingScreen(
    assistantName: String = "Edith",
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "splash_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )

    EdithSoftBackground(modifier = modifier) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EdithLogo(
                    size = 88.dp,
                    modifier = Modifier.scale(scale)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = assistantName.ifBlank { "Edith" },
                    style = MaterialTheme.typography.displaySmall,
                    color = CharcoalText,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Edith Assistant",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftGrayText
                )

                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    color = FreshGreen,
                    trackColor = LightPurpleSoft,
                    modifier = Modifier
                        .size(width = 140.dp, height = 4.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}
