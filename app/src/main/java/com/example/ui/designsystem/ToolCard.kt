package com.example.ui.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AeroDeenThemeTokens

/**
 * Shared tool grid card used by both the Home dashboard and the Spiritual Tools hub
 * so spacing, icon containers, touch feedback, and text hierarchy stay identical.
 */
@Composable
fun AeroDeenToolCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentIcon: Boolean = false,
    testTag: String? = null
) {
    val tokens = AeroDeenThemeTokens.colors
    val iconContainerColor by animateColorAsState(
        targetValue = if (accentIcon) tokens.signalRedContainer else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(200),
        label = "toolIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (accentIcon) tokens.signalRed else MaterialTheme.colorScheme.onBackground,
        animationSpec = tween(200),
        label = "toolIconTint"
    )

    AeroDeenCard(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 108.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        onClick = onClick,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconContainerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
