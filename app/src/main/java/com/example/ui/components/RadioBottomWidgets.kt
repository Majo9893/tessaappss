package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AudioSourceType
import com.example.data.IconShapePreset
import com.example.data.MediaState
import com.example.data.RadioWidgetType
import com.example.ui.theme.LocalHudPalette

/**
 * Minimalist icon-only holographic radio dock at the bottom of the Home screen.
 * Keeps driving focus crisp with clean glowing icons, active indicator bars, and >= 48.dp touch targets.
 */
@Composable
fun RadioBottomWidgetsRow(
    widgets: List<RadioWidgetType>,
    mediaState: MediaState,
    iconShape: IconShapePreset,
    onWidgetClick: (RadioWidgetType) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        widgets.forEach { widget ->
            val meta = radioHoloMeta(widget, mediaState, palette.accent)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                if (meta.isActive) meta.tint.copy(alpha = 0.24f) else palette.panelBg.copy(alpha = 0.62f),
                                palette.bgDeep.copy(alpha = 0.48f)
                            )
                        )
                    )
                    .border(
                        width = if (meta.isActive) 1.2.dp else 0.7.dp,
                        color = if (meta.isActive) meta.tint.copy(alpha = 0.85f) else palette.panelBorder.copy(alpha = 0.55f),
                        shape = shape
                    )
                    .clickable { onWidgetClick(widget) }
                    .testTag("radio_widget_${widget.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (meta.isActive) 0.72f else 0.28f)
                        .height(2.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    meta.tint.copy(alpha = if (meta.isActive) 1f else 0.50f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Icon(
                    imageVector = meta.icon,
                    contentDescription = widget.labelCs,
                    tint = if (meta.isActive) meta.tint else palette.textPrimary.copy(alpha = 0.86f),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

private data class RadioHoloMeta(
    val isActive: Boolean,
    val tint: Color,
    val icon: ImageVector
)

private fun radioHoloMeta(
    widget: RadioWidgetType,
    media: MediaState,
    defaultAccent: Color
): RadioHoloMeta = when (widget) {
    RadioWidgetType.FM_TUNER -> RadioHoloMeta(
        isActive = media.source == AudioSourceType.FM_RADIO,
        tint = defaultAccent,
        icon = Icons.Default.Radio
    )
    RadioWidgetType.USB_DISK -> RadioHoloMeta(
        isActive = media.source == AudioSourceType.USB_MP3,
        tint = Color(0xFF4CF0D0),
        icon = Icons.Default.Usb
    )
    RadioWidgetType.BLUETOOTH -> RadioHoloMeta(
        isActive = media.source == AudioSourceType.BLUETOOTH,
        tint = Color(0xFF4F9CFF),
        icon = Icons.Default.BluetoothAudio
    )
    RadioWidgetType.YOUTUBE -> RadioHoloMeta(
        isActive = media.source == AudioSourceType.YOUTUBE,
        tint = Color(0xFFFF4D6D),
        icon = Icons.Default.PlayCircle
    )
    RadioWidgetType.NAVIGATION -> RadioHoloMeta(
        isActive = false,
        tint = Color(0xFF3BF08A),
        icon = Icons.Default.Navigation
    )
    RadioWidgetType.DSP_EQ -> RadioHoloMeta(
        isActive = false,
        tint = Color(0xFFC58AFF),
        icon = Icons.Default.Equalizer
    )
    RadioWidgetType.VOLUME_CTRL -> RadioHoloMeta(
        isActive = !media.isMuted,
        tint = Color(0xFFFFB833),
        icon = Icons.AutoMirrored.Filled.VolumeUp
    )
    RadioWidgetType.APPS_DRAWER -> RadioHoloMeta(
        isActive = false,
        tint = defaultAccent,
        icon = Icons.Default.Apps
    )
}
