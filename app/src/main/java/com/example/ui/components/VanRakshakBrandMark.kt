package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VanRakshakThemeExtras

/**
 * Original vector emblem combining a protective shield and a forest leaf.
 * Contains no government seals or official emblems.
 */
@Composable
fun VanRakshakBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    shieldColor: Color = MaterialTheme.colorScheme.primary,
    leafColor: Color = VanRakshakThemeExtras.colors.secondaryGreen,
    accentColor: Color = Color.White
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "VanRakshak shield and leaf brand mark" }
    ) {
        val w = this.size.width
        val h = this.size.height

        // Protective shield outer silhouette
        val shieldPath = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            lineTo(w * 0.88f, h * 0.20f)
            lineTo(w * 0.86f, h * 0.54f)
            cubicTo(
                w * 0.84f, h * 0.74f,
                w * 0.67f, h * 0.88f,
                w * 0.50f, h * 0.95f
            )
            cubicTo(
                w * 0.33f, h * 0.88f,
                w * 0.16f, h * 0.74f,
                w * 0.14f, h * 0.54f
            )
            lineTo(w * 0.12f, h * 0.20f)
            close()
        }
        drawPath(path = shieldPath, color = shieldColor)

        // Subtle inner shield border
        drawPath(
            path = shieldPath,
            color = accentColor.copy(alpha = 0.28f),
            style = Stroke(width = w * 0.04f, join = StrokeJoin.Round)
        )

        // Stylized forest leaf nested inside shield
        val leafPath = Path().apply {
            moveTo(w * 0.50f, h * 0.23f)
            cubicTo(
                w * 0.70f, h * 0.30f,
                w * 0.73f, h * 0.56f,
                w * 0.50f, h * 0.73f
            )
            cubicTo(
                w * 0.27f, h * 0.56f,
                w * 0.30f, h * 0.30f,
                w * 0.50f, h * 0.23f
            )
            close()
        }
        drawPath(path = leafPath, color = leafColor)

        // Leaf midrib & veins
        drawLine(
            color = accentColor,
            start = Offset(w * 0.50f, h * 0.31f),
            end = Offset(w * 0.50f, h * 0.77f),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accentColor.copy(alpha = 0.85f),
            start = Offset(w * 0.50f, h * 0.48f),
            end = Offset(w * 0.61f, h * 0.40f),
            strokeWidth = w * 0.032f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accentColor.copy(alpha = 0.85f),
            start = Offset(w * 0.50f, h * 0.57f),
            end = Offset(w * 0.39f, h * 0.49f),
            strokeWidth = w * 0.032f,
            cap = StrokeCap.Round
        )
    }
}
