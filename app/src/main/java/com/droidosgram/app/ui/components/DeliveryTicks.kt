package com.droidosgram.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.droidosgram.app.core.model.DeliveryState

@Composable
fun DeliveryTicks(
    delivery: DeliveryState,
    tint: Color,
    modifier: Modifier = Modifier,
    readTint: Color = tint,
    size: Dp = 16.dp,
) {
    val (icon, color) = when (delivery) {
        DeliveryState.Sending -> Icons.Rounded.Schedule to tint
        DeliveryState.Sent -> Icons.Rounded.Done to tint
        DeliveryState.Read -> Icons.Rounded.DoneAll to readTint
        DeliveryState.Failed -> Icons.Rounded.ErrorOutline to Color(0xFFFF453A)
    }
    Icon(
        imageVector = icon,
        contentDescription = when (delivery) {
            DeliveryState.Sending -> "Sending"
            DeliveryState.Sent -> "Sent"
            DeliveryState.Read -> "Read"
            DeliveryState.Failed -> "Failed to send"
        },
        tint = color,
        modifier = modifier.size(size),
    )
}
