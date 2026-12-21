package com.daveg27.fold.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object C {
    val bg = Color(0xFF06070C)
    val card = Color(0xFF0D1220)
    val card2 = Color(0xFF10172A)
    val text = Color(0xFFE8F6FF)
    val dim = Color(0xFF9FB3C8)
    val cyan = Color(0xFF00E5FF)
    val magenta = Color(0xFFFF3DCB)
    val green = Color(0xFF2BE38C)
    val amber = Color(0xFFFFC400)
    val violet = Color(0xFF8C7BFF)
    val vaultBg = Color(0xFF07060E)
    val accents = listOf(cyan, magenta, green, amber)
}

val Headline = FontFamily.SansSerif

@Composable
fun Label(text: String, color: Color = C.dim) =
    Text(text.uppercase(), color = color, style = TextStyle(fontSize = 12.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Medium))

/** A glowing outlined card. */
@Composable
fun Card(
    edge: Color,
    modifier: Modifier = Modifier,
    fill: Color = C.card,
    radius: Dp = 22.dp,
    pad: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, edge.copy(alpha = 0.38f), shape)
            .padding(pad),
        content = content
    )
}
