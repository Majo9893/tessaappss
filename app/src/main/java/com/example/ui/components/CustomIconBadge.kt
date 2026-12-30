package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.data.IconShapePreset
import com.example.ui.theme.LocalHudPalette

fun iconShapeFor(preset: IconShapePreset): Shape = when (preset) {
    IconShapePreset.HEX_HUD -> CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 4.dp, bottomStart = 4.dp)
    IconShapePreset.ROUNDED -> RoundedCornerShape(16.dp)
    IconShapePreset.CIRCLE -> CircleShape
}

@Composable
fun CustomHudIconContainer(
    shapePreset: IconShapePreset,
    selected: Boolean = false,
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalHudPalette.current
    Surface(
        modifier = modifier,
        shape = iconShapeFor(shapePreset),
        color = backgroundColor ?: palette.panelBg,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = borderColor ?: if (selected) palette.accent else palette.panelBorder
        ),
        content = content
    )
}
