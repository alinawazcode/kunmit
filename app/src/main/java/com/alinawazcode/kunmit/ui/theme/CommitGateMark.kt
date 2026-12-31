package com.alinawazcode.kunmit.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The approved branching-K mark, adapted from docs/design/approved-commit-gate.svg. */
@Composable
fun CommitGateMark(size: Dp = 40.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val unit = this.size.minDimension / 48f
        scale(unit, unit, pivot = Offset.Zero) {
            val post = Path().apply {
                moveTo(8f, 3f); lineTo(17f, 3f); lineTo(17f, 17f)
                lineTo(23f, 17f); lineTo(23f, 3f); lineTo(32f, 3f)
                lineTo(32f, 37f); lineTo(23f, 37f); lineTo(23f, 25f)
                lineTo(17f, 25f); lineTo(17f, 37f); lineTo(8f, 37f); close()
            }
            val branches = Path().apply {
                moveTo(21f, 20f); lineTo(36f, 3f); lineTo(47f, 3f)
                lineTo(30f, 21f); lineTo(48f, 37f); lineTo(36f, 37f); close()
            }
            drawPath(post, Daymark.logoInk)
            drawPath(branches, Daymark.logoInk)
            drawRect(Daymark.logoBlue, topLeft = Offset(18f, 18f), size = androidx.compose.ui.geometry.Size(11f, 5f))
        }
    }
}
