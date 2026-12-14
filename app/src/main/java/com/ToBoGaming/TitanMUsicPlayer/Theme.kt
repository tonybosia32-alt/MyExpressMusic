package com.ToBoGaming.TitanMUsicPlayer

import androidx.compose.animation.core.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.graphics.SweepGradient as NativeSweepGradient
import android.graphics.Matrix as NativeMatrix
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.floor

// Neon Colors
var NeonCyan = Color(0xFF00FFFF)
var NeonPink = Color(0xFFFF00FF)
var NeonGreen = Color(0xFF39FF14)
var NeonWhite = Color(0xFFFFFFFF)
var DarkBg = Color(0xFF0A0A0A)
var LcdDark = Color(0xFF2C3639)
val Gold = Color(0xFFFFD700)

fun Modifier.neonBorder(
    width: Dp = 2.dp,
    shape: Shape = RectangleShape,
    animationDuration: Int = 3000
): Modifier = composed {
    val infiniteTransition = rememberInfiniteTransition(label = "neonBorder")
    
    // Continuous rotation for the "chasing" effect
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(animationDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    drawWithContent {
        drawContent()
        val strokeWidth = width.toPx()
        val outline = shape.createOutline(size, layoutDirection, this)
        
        // Vibrant Prismatic Spectrum (Repeating start color at end for seamless loop)
        val colors = intArrayOf(
            Color(0xFFFF0000).toArgb(), Color(0xFFFF7F00).toArgb(), Color(0xFFFFFF00).toArgb(),
            Color(0xFF00FF00).toArgb(), Color(0xFF00FFFF).toArgb(), Color(0xFF0000FF).toArgb(),
            Color(0xFF8B00FF).toArgb(), Color(0xFFFF00FF).toArgb(), Color(0xFFFF0000).toArgb()
        )
        
        val shader = NativeSweepGradient(
            size.width / 2f,
            size.height / 2f,
            colors,
            null
        )
        
        val matrix = NativeMatrix()
        // Rotate the gradient around the center of the shape
        matrix.postRotate(rotation, size.width / 2f, size.height / 2f)
        shader.setLocalMatrix(matrix)
        val brush = ShaderBrush(shader)
        
        // Layered steady glow (removed all pulsing/blinking alpha logic)
        drawOutline(
            outline = outline,
            brush = brush,
            style = Stroke(width = strokeWidth * 6f),
            alpha = 0.25f // Solid, steady background glow
        )
        drawOutline(
            outline = outline,
            brush = brush,
            style = Stroke(width = strokeWidth * 3f),
            alpha = 0.4f
        )
        
        // Main vibrant core border
        drawOutline(
            outline = outline,
            brush = brush,
            style = Stroke(width = strokeWidth)
        )
        
        // Steady white inner highlight for "glass" effect (non-blinking)
        drawOutline(
            outline = outline,
            color = Color.White.copy(alpha = 0.5f),
            style = Stroke(width = strokeWidth * 0.3f)
        )
    }
}

data class AppTheme(
    val name: String,
    val mainColor: Color,
    val accentColor: Color,
    val backgroundColor: Color,
    val surfaceColor: Color
)

val Themes = listOf(
    AppTheme("Neon Titan", Color(0xFF00FFFF), Color(0xFFFF00FF), Color(0xFF0A0A0A), Color(0xFF1A1A1A)),
    AppTheme("Sunset Gold", Color(0xFFFFD700), Color(0xFFFF4500), Color(0xFF1A0F00), Color(0xFF2E1C00)),
    AppTheme("Deep Sea", Color(0xFF00BFFF), Color(0xFF00FF7F), Color(0xFF000814), Color(0xFF001D3D)),
    AppTheme("Cyberpunk", Color(0xFF39FF14), Color(0xFFFF00FF), Color(0xFF0D0221), Color(0xFF261447)),
    AppTheme("Ruby Night", Color(0xFFFF0000), Color(0xFF8B0000), Color(0xFF0F0000), Color(0xFF250000)),
    AppTheme("Forest Mist", Color(0xFF90EE90), Color(0xFF228B22), Color(0xFF000F00), Color(0xFF001F00)),
    AppTheme("Solar Flare", Color(0xFFFFA500), Color(0xFFFFD700), Color(0xFF140700), Color(0xFF261000)),
    AppTheme("Midnight", Color(0xFF8A2BE2), Color(0xFF4B0082), Color(0xFF05000A), Color(0xFF120021)),
    AppTheme("Matrix", Color(0xFF00FF41), Color(0xFF003B00), Color(0xFF000000), Color(0xFF0D0D0D))
)
