package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object PosIcons {
    val ModernCartOutlined: ImageVector by lazy {
        ImageVector.Builder(
            name = "ModernCartOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = true,
        ).apply {
            val strokeColor = SolidColor(Color.Black)
            // Sleek handle, stem, and rounded open basket contour
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(2.3f, 4.2f)
                lineTo(4.7f, 4.2f)
                quadTo(5.9f, 4.2f, 6.3f, 5.4f)
                lineTo(8.1f, 13.7f)
                quadTo(8.5f, 15.3f, 10.2f, 15.3f)
                lineTo(18.0f, 15.3f)
                quadTo(19.5f, 15.3f, 20.0f, 13.9f)
                lineTo(21.4f, 8.6f)
                quadTo(21.7f, 7.2f, 20.3f, 7.2f)
                lineTo(6.7f, 7.2f)
            }
            // Minimalist inner accent line for refined depth
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(10.6f, 11.1f)
                lineTo(17.4f, 11.1f)
            }
            // Two crisp floating wheels
            path(fill = strokeColor) {
                moveTo(10.3f, 17.65f)
                arcTo(1.65f, 1.65f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10.29f, 17.65f)
                close()
                moveTo(17.7f, 17.65f)
                arcTo(1.65f, 1.65f, 0f, isMoreThanHalf = true, isPositiveArc = true, 17.69f, 17.65f)
                close()
            }
        }.build()
    }

    val ModernCartFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "ModernCartFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = true,
        ).apply {
            val fillBrush = SolidColor(Color.Black)
            // Sleek ergonomic handle + cradle rail
            path(
                stroke = fillBrush,
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(2.3f, 4.2f)
                lineTo(4.7f, 4.2f)
                quadTo(5.9f, 4.2f, 6.3f, 5.4f)
                lineTo(8.1f, 14.1f)
                quadTo(8.5f, 15.7f, 10.2f, 15.7f)
                lineTo(18.2f, 15.7f)
            }
            // Solid rounded basket body with two sleek negative-space capsule cutouts
            path(
                fill = fillBrush,
                pathFillType = PathFillType.EvenOdd,
            ) {
                moveTo(6.4f, 6.8f)
                lineTo(20.5f, 6.8f)
                quadTo(21.9f, 6.8f, 21.5f, 8.2f)
                lineTo(20.0f, 13.1f)
                quadTo(19.6f, 14.3f, 18.3f, 14.3f)
                lineTo(9.8f, 14.3f)
                quadTo(8.7f, 14.3f, 8.3f, 13.1f)
                close()

                // Left sleek capsule cutout
                moveTo(11.65f, 8.8f)
                quadTo(12.35f, 8.8f, 12.35f, 9.5f)
                lineTo(12.55f, 11.6f)
                quadTo(12.55f, 12.3f, 11.85f, 12.3f)
                quadTo(11.15f, 12.3f, 11.15f, 11.6f)
                lineTo(10.95f, 9.5f)
                quadTo(10.95f, 8.8f, 11.65f, 8.8f)
                close()

                // Right sleek capsule cutout
                moveTo(16.15f, 8.8f)
                quadTo(16.85f, 8.8f, 16.85f, 9.5f)
                lineTo(16.65f, 11.6f)
                quadTo(16.65f, 12.3f, 15.95f, 12.3f)
                quadTo(15.25f, 12.3f, 15.25f, 11.6f)
                lineTo(15.45f, 9.5f)
                quadTo(15.45f, 8.8f, 16.15f, 8.8f)
                close()
            }
            // Two bold modern wheels
            path(fill = fillBrush) {
                moveTo(10.3f, 17.6f)
                arcTo(1.75f, 1.75f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10.29f, 17.6f)
                close()
                moveTo(17.7f, 17.6f)
                arcTo(1.75f, 1.75f, 0f, isMoreThanHalf = true, isPositiveArc = true, 17.69f, 17.6f)
                close()
            }
        }.build()
    }
}
