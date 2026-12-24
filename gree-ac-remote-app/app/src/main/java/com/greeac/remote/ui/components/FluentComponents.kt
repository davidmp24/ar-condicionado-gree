package com.greeac.remote.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.greeac.remote.ui.icons.FluentAcIcons
import com.greeac.remote.ui.theme.FluentColors
import com.greeac.remote.ui.theme.FluentGeometry
import com.greeac.remote.ui.theme.FluentMotion

@Composable
fun FluentCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = FluentColors.CardDefault,
    borderColor: Color = FluentColors.StrokeCard,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(FluentGeometry.RadiusCard)
    Column(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor, shape)
            .border(1.dp, borderColor, shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun FluentPushButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    accentColor: Color = FluentColors.AccentDefault,
    selectedBgColor: Color = FluentColors.AccentSubtleBg,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) FluentMotion.PressScale else 1f,
        animationSpec = tween(
            durationMillis = FluentMotion.DurationMs,
            easing = FluentMotion.FastSpringEasing
        ),
        label = "FluentPushButtonScale"
    )

    val shape = RoundedCornerShape(FluentGeometry.RadiusControl)
    val fillColor = when {
        !enabled -> FluentColors.CardSecondary
        isPressed -> FluentColors.CardPressed
        selected -> selectedBgColor
        else -> FluentColors.ControlFillRest
    }
    val outerBorderColor = if (selected && enabled) {
        accentColor.copy(alpha = 0.45f)
    } else {
        FluentColors.StrokeControl
    }
    val bottomKeyLightColor = when {
        !enabled -> FluentColors.StrokeControl
        isPressed -> FluentColors.StrokeControlBottomPressed
        selected -> accentColor.copy(alpha = 0.70f)
        else -> FluentColors.StrokeControlBottom
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fillColor, shape)
            .border(1.dp, outerBorderColor, shape)
            .drawWithContent {
                drawContent()
                val strokePx = 1.dp.toPx()
                val insetPx = 3.dp.toPx()
                drawLine(
                    color = bottomKeyLightColor,
                    start = Offset(insetPx, size.height - strokePx / 2f),
                    end = Offset(size.width - insetPx, size.height - strokePx / 2f),
                    strokeWidth = strokePx
                )
            }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun FluentAccentButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillColor: Color = FluentColors.AccentDefault,
    pressedFillColor: Color = FluentColors.AccentPressed,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) FluentMotion.PressScale else 1f,
        animationSpec = tween(
            durationMillis = FluentMotion.DurationMs,
            easing = FluentMotion.FastSpringEasing
        ),
        label = "FluentAccentButtonScale"
    )

    val shape = RoundedCornerShape(FluentGeometry.RadiusControl)
    val activeFill = when {
        !enabled -> FluentColors.CardSecondary
        isPressed -> pressedFillColor
        else -> fillColor
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(activeFill, shape)
            .drawWithContent {
                drawContent()
                val strokePx = 1.dp.toPx()
                drawLine(
                    color = FluentColors.StrokeAccentBottom,
                    start = Offset(2.dp.toPx(), size.height - strokePx / 2f),
                    end = Offset(size.width - 2.dp.toPx(), size.height - strokePx / 2f),
                    strokeWidth = strokePx
                )
            }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun FluentProfilePillItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) FluentMotion.PressScale else 1f,
        animationSpec = tween(FluentMotion.DurationMs, easing = FluentMotion.FastSpringEasing),
        label = "ProfilePillScale"
    )
    val pillHeight: Dp by animateDpAsState(
        targetValue = if (selected) 16.dp else 0.dp,
        animationSpec = tween(FluentMotion.DurationMs, easing = FluentMotion.FastSpringEasing),
        label = "ProfilePillHeight"
    )

    val shape = RoundedCornerShape(FluentGeometry.RadiusControl)
    val bgColor = when {
        isPressed -> FluentColors.CardPressed
        selected -> FluentColors.ControlFillActive
        else -> Color.Transparent
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor, shape)
            .border(
                width = 1.dp,
                color = if (selected) FluentColors.StrokeCard else Color.Transparent,
                shape = shape
            )
            .clickable(
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(pillHeight)
                .clip(RoundedCornerShape(FluentGeometry.RadiusPill))
                .background(FluentColors.AccentDefault)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = if (selected) FluentColors.TextPrimary else FluentColors.TextSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun FluentKeycapBadge(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = FluentColors.TextSecondary,
    backgroundColor: Color = FluentColors.ControlFillRest,
    borderColor: Color = FluentColors.StrokeKeycap
) {
    val shape = RoundedCornerShape(FluentGeometry.RadiusControl)
    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor, shape)
            .border(1.dp, borderColor, shape)
            .drawWithContent {
                drawContent()
                val bottomPx = 2.dp.toPx()
                drawLine(
                    color = borderColor,
                    start = Offset(1.dp.toPx(), size.height - bottomPx / 2f),
                    end = Offset(size.width - 1.dp.toPx(), size.height - bottomPx / 2f),
                    strokeWidth = bottomPx
                )
            }
            .padding(horizontal = 6.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = textColor,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
fun FluentExpanderCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(FluentMotion.DurationMs, easing = FluentMotion.FastSpringEasing),
        label = "ExpanderChevronRotation"
    )
    val shape = RoundedCornerShape(FluentGeometry.RadiusCard)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(FluentColors.CardDefault, shape)
            .border(1.dp, FluentColors.StrokeCard, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = FluentColors.AccentDefault,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = FluentColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = FluentColors.TextTertiary,
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = FluentAcIcons.ChevronDown,
                contentDescription = if (expanded) "Recolher" else "Expandir",
                tint = FluentColors.TextSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = tween(FluentMotion.DurationMs, easing = FluentMotion.FastSpringEasing)
            ) + fadeIn(animationSpec = tween(FluentMotion.DurationMs)),
            exit = shrinkVertically(
                animationSpec = tween(FluentMotion.DurationMs, easing = FluentMotion.FastSpringEasing)
            ) + fadeOut(animationSpec = tween(FluentMotion.DurationMs))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = FluentColors.StrokeDivider, thickness = 1.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun FluentIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    tint: Color = if (active) FluentColors.AccentDefault else FluentColors.TextSecondary
) {
    FluentPushButton(
        onClick = onClick,
        modifier = modifier.size(38.dp),
        selected = active,
        contentPadding = PaddingValues(0.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun FluentAcrylicSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(FluentGeometry.RadiusWindow)
    Box(
        modifier = modifier
            .clip(shape)
            .background(FluentColors.AcrylicFlyout, shape)
            .border(1.dp, FluentColors.StrokeDivider, shape),
        content = content
    )
}
