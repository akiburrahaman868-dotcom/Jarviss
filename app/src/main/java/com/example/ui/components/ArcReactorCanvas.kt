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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AssistantStatus
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberPanel
import com.example.ui.theme.CyberPanelElevated
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HudBorder
import com.example.ui.theme.MintOnline
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ReactorCyanSoft
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun ArcReactorOrb(
    status: AssistantStatus,
    audioLevel: Float,
    isLiveMode: Boolean,
    contentDescriptionText: String,
    modifier: Modifier = Modifier,
    size: Dp = 196.dp,
    onClick: (() -> Unit)? = null
) {
    val infinite = rememberInfiniteTransition(label = "arc_reactor")
    val outerAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (status == AssistantStatus.THINKING) 3200 else 14000,
                easing = LinearEasing
            )
        ),
        label = "outer_spin"
    )
    val innerAngle by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING) 4200 else 9500,
                easing = LinearEasing
            )
        ),
        label = "inner_spin"
    )
    val breath by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING) 620 else 1900,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val smoothLevel by animateFloatAsState(
        targetValue = when (status) {
            AssistantStatus.LISTENING -> audioLevel.coerceIn(0.12f, 1f)
            AssistantStatus.SPEAKING -> ((breath - 0.92f) / 0.16f).coerceIn(0.2f, 0.95f)
            AssistantStatus.THINKING -> 0.45f
            else -> 0f
        },
        animationSpec = spring(stiffness = 400f),
        label = "audio_level"
    )

    val accentColor by animateColorAsState(
        targetValue = when {
            status == AssistantStatus.ERROR -> CoralAlert
            status == AssistantStatus.LISTENING -> MintOnline
            status == AssistantStatus.THINKING -> ElectricBlue
            isLiveMode -> MintOnline
            else -> ReactorCyan
        },
        animationSpec = tween(260),
        label = "accent_color"
    )

    val clickModifier = if (onClick != null) {
        Modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
            .then(clickModifier)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Ambient radial glow
            val glowRadius = radius * (0.98f + smoothLevel * 0.12f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.28f + smoothLevel * 0.22f),
                        accentColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = center
            )

            // Main outer ring
            val mainRingRadius = radius * 0.84f
            drawCircle(
                color = CyberPanel.copy(alpha = 0.85f),
                radius = mainRingRadius,
                center = center
            )
            drawCircle(
                color = accentColor,
                radius = mainRingRadius,
                center = center,
                style = Stroke(width = radius * 0.028f)
            )

            // Rotating outer dashed orbital ring
            rotate(degrees = outerAngle, pivot = center) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.72f),
                    radius = radius * 0.74f,
                    center = center,
                    style = Stroke(
                        width = radius * 0.018f,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(radius * 0.14f, radius * 0.09f),
                            0f
                        )
                    )
                )
            }

            // Counter-rotating segmented inner arc ring
            rotate(degrees = innerAngle, pivot = center) {
                val arcRadius = radius * 0.62f
                val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                for (i in 0 until 4) {
                    drawArc(
                        color = if (i % 2 == 0) accentColor else ElectricBlue,
                        startAngle = i * 90f + 10f,
                        sweepAngle = 56f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(
                            width = radius * 0.036f,
                            cap = StrokeCap.Round
                        )
                    )
                }
            }

            // Core glowing disc
            val coreRadius = radius * 0.45f * (0.96f + smoothLevel * 0.09f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.40f),
                        CyberPanelElevated,
                        CyberPanel
                    ),
                    center = center,
                    radius = coreRadius
                ),
                radius = coreRadius,
                center = center
            )
            drawCircle(
                color = ReactorCyanSoft.copy(alpha = 0.55f),
                radius = coreRadius,
                center = center,
                style = Stroke(width = radius * 0.015f)
            )

            // Dynamic voice reactive ring pulse when listening or speaking
            if (smoothLevel > 0.05f) {
                val pulseR = mainRingRadius + (radius - mainRingRadius) * smoothLevel * 0.9f
                drawCircle(
                    color = accentColor.copy(alpha = (0.5f * (1f - smoothLevel)).coerceIn(0.08f, 0.45f)),
                    radius = pulseR,
                    center = center,
                    style = Stroke(width = radius * 0.02f)
                )
            }
        }

        if (status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING) {
            LiveWaveformStrip(
                audioLevel = smoothLevel,
                color = accentColor,
                barCount = 5,
                modifier = Modifier
                    .width(size * 0.34f)
                    .height(size * 0.22f)
            )
        } else {
            Text(
                text = "J",
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.24f).sp,
                color = ReactorCyanSoft
            )
        }
    }
}

@Composable
fun LiveWaveformStrip(
    audioLevel: Float,
    color: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 7
) {
    val infinite = rememberInfiniteTransition(label = "waveform")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = LinearEasing)
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier) {
        val barWidth = (size.width / (barCount * 1.85f)).coerceAtLeast(3f)
        val gap = (size.width - barWidth * barCount) / (barCount - 1).coerceAtLeast(1)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val weight = 1f - kotlin.math.abs(i - (barCount - 1) / 2f) / ((barCount + 1) / 2f)
            val wave = ((sin(phase + i * 0.9f) + 1f) / 2f)
            val amplitude = (0.22f + (audioLevel.coerceIn(0.15f, 1f) * 0.78f * (0.4f + 0.6f * wave))) * weight.coerceIn(0.45f, 1f)
            val barHeight = (size.height * amplitude).coerceAtLeast(barWidth)
            val left = i * (barWidth + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun HudPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = HudBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            CyberPanelElevated.copy(alpha = 0.92f),
                            CyberPanel.copy(alpha = 0.94f)
                        )
                    )
                )
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun StatusPill(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = dotColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = dotColor
            )
        }
    }
}
