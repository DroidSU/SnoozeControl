package com.snoozecontrol.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snoozecontrol.ui.theme.SuccessGreen
import kotlin.math.sin

private val WaveContainerShape = RoundedCornerShape(32.dp)

@Composable
fun LiquidProgressWave(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 260.dp,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary
) {
    val animatedProgressState = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "liquidProgress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "waveTransition")
    val wavePhase1State = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase1"
    )

    val wavePhase2State = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase2"
    )

    val bubbleOffset1State = infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bubble1"
    )

    val bubbleOffset2State = infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bubble2"
    )

    val borderBrush = remember(primaryColor, secondaryColor) {
        Brush.verticalGradient(
            colors = listOf(
                primaryColor.copy(alpha = 0.6f),
                secondaryColor.copy(alpha = 0.3f)
            )
        )
    }

    Box(
        modifier = modifier
            .height(height)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    12.dp,
                    shape = WaveContainerShape,
                    ambientColor = primaryColor.copy(alpha = 0.3f)
                )
                .clip(WaveContainerShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .border(
                    width = 2.dp,
                    brush = borderBrush,
                    shape = WaveContainerShape
                )
                .drawWithCache {
                    val width = size.width
                    val canvasHeight = size.height
                    val cornerRadiusPx = 32.dp.toPx()
                    val stepPx = 8.dp.toPx()
                    val fullAmplitude = 12.dp.toPx()
                    val smallAmplitude = 4.dp.toPx()
                    val bubbleRadius1 = 6.dp.toPx()
                    val bubbleRadius2 = 4.dp.toPx()
                    val bubbleRadius3 = 8.dp.toPx()
                    val waveFrequency = 1.5f
                    val twoPiFreqOverWidth = (2.0 * Math.PI * waveFrequency / width).toFloat()

                    val containerPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(0f, 0f, width, canvasHeight),
                                cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                            )
                        )
                    }
                    val backWavePath = Path()
                    val frontWavePath = Path()

                    val backWaveColors = listOf(
                        secondaryColor.copy(alpha = 0.7f),
                        secondaryColor.copy(alpha = 0.4f)
                    )
                    val activeWaveColors = listOf(
                        primaryColor.copy(alpha = 0.95f),
                        secondaryColor.copy(alpha = 0.85f),
                        primaryColor.copy(alpha = 0.6f)
                    )
                    val completeWaveColors = listOf(
                        SuccessGreen.copy(alpha = 0.95f),
                        secondaryColor.copy(alpha = 0.85f),
                        SuccessGreen.copy(alpha = 0.6f)
                    )
                    val bubbleColor1 = primaryColor.copy(alpha = 0.4f)
                    val bubbleColor2 = primaryColor.copy(alpha = 0.3f)
                    val bubbleColor3 = primaryColor.copy(alpha = 0.25f)

                    onDrawBehind {
                        val animatedProgress = animatedProgressState.value
                        val wavePhase1 = wavePhase1State.value
                        val wavePhase2 = wavePhase2State.value
                        val bubbleOffset1 = bubbleOffset1State.value
                        val bubbleOffset2 = bubbleOffset2State.value

                        clipPath(containerPath) {
                            val liquidY = canvasHeight * (1f - animatedProgress)
                            val waveAmplitude =
                                if (animatedProgress in 0.02f..0.98f) fullAmplitude else smallAmplitude

                            backWavePath.rewind()
                            backWavePath.moveTo(0f, canvasHeight)
                            backWavePath.lineTo(0f, liquidY)
                            var x = 0f
                            while (x <= width) {
                                val y =
                                    liquidY + sin(x * twoPiFreqOverWidth + wavePhase2) * (waveAmplitude * 0.7f)
                                backWavePath.lineTo(x, y)
                                x += stepPx
                            }
                            backWavePath.lineTo(width, canvasHeight)
                            backWavePath.close()

                            drawPath(
                                path = backWavePath,
                                brush = Brush.verticalGradient(
                                    colors = backWaveColors,
                                    startY = liquidY - waveAmplitude,
                                    endY = canvasHeight
                                )
                            )

                            frontWavePath.rewind()
                            frontWavePath.moveTo(0f, canvasHeight)
                            frontWavePath.lineTo(0f, liquidY)
                            x = 0f
                            while (x <= width) {
                                val y =
                                    liquidY + sin(x * twoPiFreqOverWidth + wavePhase1) * waveAmplitude
                                frontWavePath.lineTo(x, y)
                                x += stepPx
                            }
                            frontWavePath.lineTo(width, canvasHeight)
                            frontWavePath.close()

                            drawPath(
                                path = frontWavePath,
                                brush = Brush.verticalGradient(
                                    colors = if (animatedProgress >= 0.99f) completeWaveColors else activeWaveColors,
                                    startY = liquidY - waveAmplitude,
                                    endY = canvasHeight
                                )
                            )

                            if (animatedProgress > 0.05f) {
                                val bubbleY1 = liquidY + (canvasHeight - liquidY) * bubbleOffset1
                                val bubbleY2 = liquidY + (canvasHeight - liquidY) * bubbleOffset2

                                drawCircle(
                                    color = bubbleColor1,
                                    radius = bubbleRadius1,
                                    center = Offset(width * 0.3f, bubbleY1)
                                )
                                drawCircle(
                                    color = bubbleColor2,
                                    radius = bubbleRadius2,
                                    center = Offset(width * 0.7f, bubbleY2)
                                )
                                drawCircle(
                                    color = bubbleColor3,
                                    radius = bubbleRadius3,
                                    center = Offset(width * 0.5f, (bubbleY1 + bubbleY2) / 2f)
                                )
                            }
                        }
                    }
                }
        )

        LiquidTankOverlay(
            progressState = animatedProgressState,
            primaryColor = primaryColor
        )
    }
}

@Composable
private fun LiquidTankOverlay(
    progressState: State<Float>,
    primaryColor: Color
) {
    val percentage by remember(progressState) {
        derivedStateOf { (progressState.value * 100).toInt() }
    }
    val isComplete = percentage >= 100

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            shadowElevation = 6.dp
        ) {
            Box(
                modifier = Modifier.padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Vibration,
                    contentDescription = "Shake Phone",
                    tint = if (isComplete) SuccessGreen else primaryColor,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "$percentage%",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 48.sp
        )

        Text(
            text = if (isComplete) "TANK FILLED!" else "LIQUID TANK LEVEL",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (isComplete) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.sp
        )
    }
}
