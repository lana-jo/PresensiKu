package com.presensiku.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.presensiku.app.ui.theme.presensiColors

/**
 * Garis perforasi dekoratif (putus 5dp/5dp, tebal 1dp) dengan dua lubang
 * setengah lingkaran di kiri dan kanan. Tanpa semantics karena murni hiasan.
 * Dipakai di atas permukaan kartu hero (lubang berwarna surface).
 */
@Composable
fun PerforatedDivider(modifier: Modifier = Modifier) {
    val lineColor = presensiColors().outlineVariant
    val holeColor = presensiColors().surface
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .clipToBounds()
            .clearAndSetSemantics {},
    ) {
        val centerY = size.height / 2f
        val holeRadius = 7.dp.toPx()
        val dashWidth = 5.dp.toPx()
        val gapWidth = 5.dp.toPx()
        drawLine(
            color = lineColor,
            start = Offset(holeRadius, centerY),
            end = Offset(size.width - holeRadius, centerY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashWidth, gapWidth), 0f),
        )
        drawCircle(color = holeColor, radius = holeRadius, center = Offset(0f, centerY))
        drawCircle(color = holeColor, radius = holeRadius, center = Offset(size.width, centerY))
    }
}
