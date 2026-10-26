package shuzuko.home.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import shuzuko.home.ui.theme.CyanNeon

@Composable
fun HeaderSyncButton(
    isSyncing: Boolean,
    onSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val textPrimary = MaterialTheme.colorScheme.onBackground

    val infiniteTransition = rememberInfiniteTransition(label = "header_sync_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "header_spin_angle"
    )

    IconButton(
        onClick = {
            if (!isSyncing) {
                onSync()
            }
        },
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(surfaceColor)
            .border(1.dp, borderColor, CircleShape)
    ) {
        Icon(
            imageVector = Icons.Rounded.Sync,
            contentDescription = "Cập nhật dữ liệu",
            tint = if (isSyncing) CyanNeon else textPrimary,
            modifier = Modifier
                .size(20.dp)
                .then(if (isSyncing) Modifier.rotate(spinAngle) else Modifier)
        )
    }
}
