package com.example.ui.neumorphic

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.theme.LocalNeuColors

enum class NeuButtonVariant {
    DEFAULT,
    ACCENT,
    SECONDARY
}

/**
 * Reusable Neumorphic tactile button supporting three visual states:
 * Raised (default), Pressed (smoothly animated inset + spring scale), and Selected (active inset + accent ring).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NeuButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    variant: NeuButtonVariant = NeuButtonVariant.DEFAULT,
    cornerRadius: Dp = 16.dp,
    elevation: Dp = 4.dp,
    contentDescription: String? = null,
    content: @Composable BoxScope.(contentColor: Color) -> Unit
) {
    val neu = LocalNeuColors.current
    val feedback = LocalFeedbackController.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val targetProgress = when {
        !enabled -> 0.55f
        isPressed -> 1f
        selected -> 0.9f
        else -> 0f
    }

    val pressProgressState = animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "neu_button_press"
    )
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.962f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "neu_button_scale"
    )

    val (raisedColor, insetColor, contentColor) = when (variant) {
        NeuButtonVariant.ACCENT -> Triple(
            neu.accent,
            neu.accentPressed,
            neu.accentText
        )
        NeuButtonVariant.SECONDARY -> Triple(
            neu.surfaceElevated,
            neu.surfaceInset,
            neu.accentSecondary
        )
        NeuButtonVariant.DEFAULT -> Triple(
            neu.surfaceElevated,
            neu.surfaceInset,
            if (selected) neu.accent else neu.textPrimary
        )
    }

    val effectiveContentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.28f)
    val effectiveElevation = if (enabled) elevation else 1.5.dp
    val accentBorder = if (selected && variant != NeuButtonVariant.ACCENT) {
        neu.accent.copy(alpha = 0.65f)
    } else {
        null
    }

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
            .neuInteractive(
                cornerRadius = cornerRadius,
                elevation = effectiveElevation,
                pressProgress = pressProgressState::value,
                raisedColor = raisedColor,
                insetColor = insetColor,
                accentBorderColor = accentBorder
            )
            .clip(shape)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    feedback?.tap()
                    onClick()
                },
                onLongClick = onLongClick?.let { longAction ->
                    {
                        feedback?.confirm()
                        longAction()
                    }
                }
            )
    ) {
        content(effectiveContentColor)
    }
}

/**
 * Embossed Neumorphic card container.
 */
@Composable
fun NeuCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    elevation: Dp = 5.dp,
    contentPadding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val neu = LocalNeuColors.current
    val feedback = LocalFeedbackController.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val interactionModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val pressProgressState = animateFloatAsState(
            targetValue = if (isPressed) 0.85f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "neu_card_press"
        )
        Modifier
            .neuInteractive(
                cornerRadius = cornerRadius,
                elevation = elevation,
                pressProgress = pressProgressState::value,
                raisedColor = neu.surfaceElevated,
                insetColor = neu.surfaceInset
            )
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    feedback?.tap()
                    onClick()
                }
            )
    } else {
        Modifier
            .neuRaised(
                cornerRadius = cornerRadius,
                elevation = elevation
            )
            .clip(shape)
    }

    Column(
        modifier = modifier
            .then(interactionModifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Debossed (carved) Neumorphic inset field for calculator displays, inputs, and readouts.
 */
@Composable
fun NeuInsetField(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    depth: Dp = 5.dp,
    contentPadding: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .neuInset(cornerRadius = cornerRadius, depth = depth)
            .clip(shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Tactile Neumorphic pill toggle switch with inset track and sliding raised thumb.
 */
@Composable
fun NeuToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val neu = LocalNeuColors.current
    val feedback = LocalFeedbackController.current
    val thumbOffsetState = animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "neu_toggle_offset"
    )

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
            .semantics {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = {
                    feedback?.tap()
                    onCheckedChange(!checked)
                }
            )
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .width(54.dp)
                .height(30.dp)
                .neuInset(
                    cornerRadius = 15.dp,
                    depth = 3.dp,
                    surfaceColor = if (checked) neu.accent.copy(alpha = 0.28f) else neu.surfaceInset
                )
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffsetState.value.roundToPx(), 0) }
                    .size(22.dp)
                    .neuRaised(
                        cornerRadius = 11.dp,
                        elevation = 3.dp,
                        surfaceColor = if (checked) neu.accent else neu.surfaceElevated
                    )
            )
        }
    }
}

/**
 * Circular or rounded-square Neumorphic icon button meeting 48dp minimum touch targets.
 */
@Composable
fun NeuIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    selected: Boolean = false,
    tint: Color? = null
) {
    NeuButton(
        onClick = onClick,
        selected = selected,
        cornerRadius = size / 2f,
        elevation = 4.dp,
        contentDescription = contentDescription,
        modifier = modifier.size(size)
    ) { defaultColor ->
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: defaultColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Navigation drawer item that displays flat/subtle when inactive and carved/inset when active.
 */
@Composable
fun NeuDrawerItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null
) {
    val neu = LocalNeuColors.current
    val feedback = LocalFeedbackController.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val targetProgress = when {
        selected -> 1f
        isPressed -> 0.85f
        else -> 0f
    }
    val progressState = animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "neu_drawer_item"
    )

    val itemModifier = if (selected || isPressed) {
        Modifier.neuInteractive(
            cornerRadius = 16.dp,
            elevation = 4.dp,
            pressProgress = progressState::value,
            raisedColor = neu.base,
            insetColor = neu.surfaceInset,
            accentBorderColor = if (selected) neu.accent.copy(alpha = 0.45f) else null
        )
    } else {
        Modifier.background(Color.Transparent, RoundedCornerShape(16.dp))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .then(itemModifier)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = {
                    feedback?.tap()
                    onClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) neu.accent else neu.textSecondary,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) neu.accent else neu.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(neu.accent.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = neu.accent
                )
            }
        }
    }
}
