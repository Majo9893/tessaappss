package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay

/**
 * Animated startup splash screen adapted from the user's Škoda Octavia circular wireframe logo.
 * Auto-dismisses after ~1.8 seconds or immediately on tap.
 */
@Composable
fun OctaviaSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        delay(1850L)
        onFinished()
    }

    val infinite = rememberInfiniteTransition(label = "octavia_splash")
    val ringAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_angle"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_pulse"
    )

    val bgDeep = Color(0xFF040B16)
    val cyan = Color(0xFF28E0FF)
    val electricBlue = Color(0xFF1E88E5)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF09223B), bgDeep),
                    radius = 900f
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("octavia_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(214.dp)
                    .scale(pulse),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeOuter = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                    val strokeInner = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(cyan.copy(alpha = 0.28f), Color.Transparent)
                        ),
                        radius = size.minDimension * 0.56f
                    )
                    drawCircle(
                        color = cyan.copy(alpha = 0.22f),
                        radius = size.minDimension * 0.485f,
                        style = strokeInner
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(Color.Transparent, electricBlue, cyan, Color.White.copy(alpha = 0.85f), Color.Transparent)
                        ),
                        startAngle = ringAngle,
                        sweepAngle = 210f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.02f, size.height * 0.02f),
                        size = Size(size.width * 0.96f, size.height * 0.96f),
                        style = strokeOuter
                    )
                    drawArc(
                        color = cyan.copy(alpha = 0.55f),
                        startAngle = -ringAngle * 0.8f,
                        sweepAngle = 95f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.055f, size.height * 0.055f),
                        size = Size(size.width * 0.89f, size.height * 0.89f),
                        style = strokeInner
                    )
                }

                // Clip in a tight CircleShape to hide any outer 1px edge near the bottom
                Image(
                    painter = painterResource(id = R.drawable.octavia_splash_clean),
                    contentDescription = "Octavia HUD spouštěcí logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(182.dp)
                        .clip(CircleShape)
                        .background(bgDeep)
                )
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = "OCTAVIA HUD",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                ),
                color = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "ŠKODA OCTAVIA MK1 · PODOFO SMART LAUNCHER",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = cyan.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Inicializace GPS · DSP · offline mapy Česka…",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.52f),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
