package com.example.ui.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.AeroDeenColors
import com.example.ui.theme.AeroDeenThemeTokens

enum class AeroDeenButtonStyle {
    PRIMARY,
    OUTLINED,
    ACCENT_RED
}

@Composable
fun AeroDeenButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AeroDeenButtonStyle = AeroDeenButtonStyle.PRIMARY,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "btnScale"
    )
    val tokens = AeroDeenThemeTokens.colors

    val containerColor = when (style) {
        AeroDeenButtonStyle.PRIMARY -> MaterialTheme.colorScheme.primary
        AeroDeenButtonStyle.ACCENT_RED -> tokens.signalRed
        AeroDeenButtonStyle.OUTLINED -> Color.Transparent
    }
    val contentColor = when (style) {
        AeroDeenButtonStyle.PRIMARY -> MaterialTheme.colorScheme.onPrimary
        AeroDeenButtonStyle.ACCENT_RED -> AeroDeenColors.PureWhite
        AeroDeenButtonStyle.OUTLINED -> MaterialTheme.colorScheme.onBackground
    }
    val border = when (style) {
        AeroDeenButtonStyle.OUTLINED -> BorderStroke(1.dp, tokens.borderStrong)
        else -> null
    }

    val appliedModifier = modifier
        .scale(scale)
        .defaultMinSize(minHeight = 48.dp)
        .let { if (testTag != null) it.testTag(testTag) else it }

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = appliedModifier,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = border,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AeroDeenCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    highlighted: Boolean = false,
    accentBorder: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = AeroDeenThemeTokens.colors
    val borderColor = when {
        accentBorder -> tokens.signalRed
        highlighted -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
        else -> tokens.borderSubtle
    }
    val shape = RoundedCornerShape(cornerRadius)

    val interactiveModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.985f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "cardScale"
        )
        modifier
            .scale(scale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
    } else {
        modifier.clip(shape)
    }

    Surface(
        modifier = interactiveModifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun AeroDeenTopBar(
    title: String,
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val tokens = AeroDeenThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                AnimatedVisibility(
                    visible = onBackClick != null,
                    enter = fadeIn(tween(200)) + expandHorizontally(tween(220, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(150)) + shrinkHorizontally(tween(180, easing = FastOutSlowInEasing))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(12.dp))
                                .clickable(onClick = { onBackClick?.invoke() })
                                .testTag("topbar_back_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AeroDeenIcons.Back,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                }
                AnimatedContent(
                    targetState = title to subtitle,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 5 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 5 })
                    },
                    label = "topBarTitleTransition",
                    modifier = Modifier.weight(1f)
                ) { (currentTitle, currentSubtitle) ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (!currentSubtitle.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(tokens.signalRed)
                                )
                                Text(
                                    text = currentSubtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        Text(
                            text = currentTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (trailingAction != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingAction()
            }
        }
        DotMatrixDivider()
    }
}

data class AeroDeenNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun AeroDeenBottomBar(
    items: List<AeroDeenNavItem>,
    selectedRoute: String,
    onSelect: (String) -> Unit
) {
    val tokens = AeroDeenThemeTokens.colors
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = tokens.borderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = selectedRoute == item.route
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(
                                selected = isSelected,
                                onClick = { onSelect(item.route) },
                                role = Role.Tab
                            )
                            .padding(horizontal = 2.dp, vertical = 6.dp)
                            .testTag(item.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        AeroDeenNavItemContent(item = item, isSelected = isSelected)
                    }
                }
            }
        }
    }
}

@Composable
fun AeroDeenNavigationRail(
    items: List<AeroDeenNavItem>,
    selectedRoute: String,
    onSelect: (String) -> Unit
) {
    val tokens = AeroDeenThemeTokens.colors
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxHeight()
    ) {
        Row(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .width(88.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(vertical = 16.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AeroDeenLogoMark(modifier = Modifier.size(34.dp))
                Spacer(modifier = Modifier.height(12.dp))
                items.forEach { item ->
                    val isSelected = selectedRoute == item.route
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                        animationSpec = tween(180),
                        label = "railItemBg"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(pillColor)
                            .selectable(
                                selected = isSelected,
                                onClick = { onSelect(item.route) },
                                role = Role.Tab
                            )
                            .padding(vertical = 8.dp)
                            .testTag(item.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        AeroDeenNavItemContent(item = item, isSelected = isSelected)
                    }
                }
            }
            VerticalDivider(thickness = 1.dp, color = tokens.borderSubtle)
        }
    }
}

@Composable
private fun AeroDeenNavItemContent(
    item: AeroDeenNavItem,
    isSelected: Boolean
) {
    val tokens = AeroDeenThemeTokens.colors
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onBackground else tokens.textMuted,
        animationSpec = tween(180),
        label = "navContentColor"
    )
    val dotScale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navDotScale"
    )
    Box(contentAlignment = Alignment.TopEnd) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        if (dotScale > 0.01f) {
            Box(
                modifier = Modifier
                    .offset(x = 4.dp, y = (-2).dp)
                    .size(6.dp)
                    .scale(dotScale)
                    .clip(CircleShape)
                    .background(tokens.signalRed)
            )
        }
    }
    Text(
        text = item.label,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        ),
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun AeroDeenDialog(
    title: String,
    subtitle: String? = null,
    onDismissRequest: () -> Unit,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    confirmStyle: AeroDeenButtonStyle = AeroDeenButtonStyle.ACCENT_RED,
    dismissText: String = "Close",
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = AeroDeenThemeTokens.colors
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (!subtitle.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(tokens.signalRed)
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = AeroDeenIcons.Close,
                            contentDescription = "Close dialog",
                            tint = tokens.textMuted
                        )
                    }
                }
                DotMatrixDivider()
                content()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    AeroDeenButton(
                        text = dismissText,
                        onClick = onDismissRequest,
                        style = AeroDeenButtonStyle.OUTLINED
                    )
                    if (confirmText != null && onConfirm != null) {
                        AeroDeenButton(
                            text = confirmText,
                            onClick = onConfirm,
                            style = confirmStyle
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DotMatrixDivider(
    modifier: Modifier = Modifier,
    dotSpacingDp: Dp = 6.dp
) {
    val dotColor = AeroDeenThemeTokens.colors.borderSubtle
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        val step = dotSpacingDp.toPx()
        var x = 0f
        val y = size.height / 2f
        while (x < size.width) {
            drawCircle(
                color = dotColor,
                radius = 0.85.dp.toPx(),
                center = Offset(x, y)
            )
            x += step
        }
    }
}

@Composable
fun DotMatrixBadge(
    text: String,
    modifier: Modifier = Modifier,
    accentRed: Boolean = false
) {
    val tokens = AeroDeenThemeTokens.colors
    val containerColor = if (accentRed) tokens.signalRedContainer else MaterialTheme.colorScheme.surfaceVariant
    val strokeColor = if (accentRed) tokens.signalRed.copy(alpha = 0.65f) else tokens.borderSubtle
    val dotColor = if (accentRed) tokens.signalRed else MaterialTheme.colorScheme.onSurface
    val textColor = if (accentRed) tokens.signalRed else MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, strokeColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DotMatrixProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    segments: Int = 20
) {
    val tokens = AeroDeenThemeTokens.colors
    val activeColor = tokens.signalRed
    val inactiveColor = tokens.borderSubtle
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        if (segments <= 0) return@Canvas
        val gap = 4.dp.toPx()
        val segWidth = (size.width - gap * (segments - 1)) / segments
        val activeCount = (clamped * segments).toInt()
        val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        val segSize = Size(segWidth, size.height - 4.dp.toPx())
        for (i in 0 until segments) {
            val left = i * (segWidth + gap)
            drawRoundRect(
                color = if (i < activeCount) activeColor else inactiveColor,
                topLeft = Offset(left, 2.dp.toPx()),
                size = segSize,
                cornerRadius = corner
            )
        }
    }
}

@Composable
fun AeroDeenLoadingIndicator(
    modifier: Modifier = Modifier,
    label: String = "Loading"
) {
    val tokens = AeroDeenThemeTokens.colors
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(
            color = tokens.signalRed,
            trackColor = tokens.borderSubtle,
            strokeWidth = 2.dp,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tokens.textMuted
        )
    }
}

@Composable
fun AeroDeenTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    testTag: String? = null
) {
    val tokens = AeroDeenThemeTokens.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it },
        label = label?.let { { Text(it, style = MaterialTheme.typography.labelMedium) } },
        placeholder = { Text(placeholder, color = tokens.textMuted) },
        leadingIcon = leadingIcon?.let {
            { Icon(imageVector = it, contentDescription = null, tint = tokens.textMuted) }
        },
        trailingIcon = trailingIcon,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.onBackground,
            unfocusedBorderColor = tokens.borderSubtle,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            cursorColor = tokens.signalRed
        )
    )
}
