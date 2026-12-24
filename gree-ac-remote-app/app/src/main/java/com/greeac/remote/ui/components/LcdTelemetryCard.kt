package com.greeac.remote.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.greeac.remote.domain.model.AcMode
import com.greeac.remote.domain.model.AcState
import com.greeac.remote.domain.model.FanSpeed
import com.greeac.remote.ui.icons.FluentAcIcons
import com.greeac.remote.ui.theme.FluentColors
import com.greeac.remote.ui.theme.FluentGeometry
import com.greeac.remote.ui.theme.FluentMotion

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LcdTelemetryCard(
    acState: AcState,
    isTransmittingIr: Boolean,
    lastFrameHex: String,
    modifier: Modifier = Modifier
) {
    val irTint by animateColorAsState(
        targetValue = if (isTransmittingIr) FluentColors.AccentDefault else FluentColors.TextDisabled,
        animationSpec = tween(durationMillis = FluentMotion.DurationMs),
        label = "IrWaveTint"
    )
    val irBadgeBg by animateColorAsState(
        targetValue = if (isTransmittingIr) FluentColors.AccentSubtleBg else FluentColors.ControlFillRest,
        animationSpec = tween(durationMillis = FluentMotion.DurationMs),
        label = "IrBadgeBg"
    )
    val powerDotColor = if (acState.power) FluentColors.SemanticEasy else FluentColors.SemanticAgain
    val powerLabel = if (acState.power) "LIGADO" else "DESLIGADO"

    FluentCard(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = FluentColors.CardDefault,
        borderColor = if (acState.power) {
            FluentColors.AccentDefault.copy(alpha = 0.24f)
        } else {
            FluentColors.StrokeCard
        },
        contentPadding = PaddingValues(16.dp)
    ) {
        // Top telemetry header: Power status + IR transmission indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(FluentGeometry.RadiusPill))
                        .background(powerDotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = powerLabel,
                    color = if (acState.power) FluentColors.TextPrimary else FluentColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(FluentGeometry.RadiusControl))
                    .background(irBadgeBg)
                    .border(
                        width = 1.dp,
                        color = if (isTransmittingIr) {
                            FluentColors.AccentDefault.copy(alpha = 0.55f)
                        } else {
                            FluentColors.StrokeCard
                        },
                        shape = RoundedCornerShape(FluentGeometry.RadiusControl)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = FluentAcIcons.IrWave,
                    contentDescription = "Emissão Infravermelho",
                    tint = irTint,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isTransmittingIr) "EMITINDO IR" else "38 kHz",
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isTransmittingIr) FluentColors.AccentDefault else FluentColors.TextTertiary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Main temperature readout + Mode + Fan Level Bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = "${acState.clampedTemperatureC}",
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 58.sp,
                        lineHeight = 62.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (acState.power) FluentColors.TextPrimary else FluentColors.TextTertiary,
                        fontFeatureSettings = "tnum"
                    )
                )
                Text(
                    text = "°C",
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (acState.power) FluentColors.AccentDefault else FluentColors.TextDisabled
                    ),
                    modifier = Modifier.padding(top = 8.dp, start = 2.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(FluentGeometry.RadiusControl))
                        .background(FluentColors.ControlFillRest)
                        .border(1.dp, FluentColors.StrokeCard, RoundedCornerShape(FluentGeometry.RadiusControl))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = acState.mode.toFluentIcon(),
                        contentDescription = acState.mode.label,
                        tint = if (acState.power) FluentColors.AccentDefault else FluentColors.TextTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = acState.mode.label.uppercase(),
                        color = if (acState.power) FluentColors.TextPrimary else FluentColors.TextTertiary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    )
                }

                FanLevelIndicator(
                    fanSpeed = acState.fanSpeed,
                    isPowerOn = acState.power
                )
            }
        }

        // Active feature indicators
        val activeFlags = buildList {
            if (acState.swingVertical) add("SWING")
            if (acState.fanSpeed == FanSpeed.TURBO) add("TURBO")
            if (acState.sleep) add("SLEEP")
            if (acState.light) add("LED")
            if (acState.xFan) add("X-FAN")
            if (acState.econo) add("ECONO")
        }

        if (activeFlags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                activeFlags.forEach { flag ->
                    FluentKeycapBadge(
                        text = flag,
                        textColor = if (acState.power) FluentColors.AccentDefault else FluentColors.TextTertiary,
                        backgroundColor = if (acState.power) FluentColors.AccentSubtleBg else FluentColors.ControlFillRest,
                        borderColor = if (acState.power) {
                            FluentColors.AccentDefault.copy(alpha = 0.35f)
                        } else {
                            FluentColors.StrokeKeycap
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = FluentColors.StrokeDivider, thickness = 1.dp)
        Spacer(modifier = Modifier.height(10.dp))

        // Bottom telemetry row: Profile keycap + 64-bit Gree hex frame
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FluentKeycapBadge(text = acState.profile.displayName)
            Text(
                text = lastFrameHex,
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = FluentColors.TextTertiary,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FanLevelIndicator(
    fanSpeed: FanSpeed,
    isPowerOn: Boolean
) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "VENT: ${fanSpeed.label.uppercase()}",
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = FluentColors.TextTertiary,
                fontFeatureSettings = "tnum"
            ),
            modifier = Modifier.padding(end = 4.dp)
        )

        val activeBars = when (fanSpeed) {
            FanSpeed.AUTO -> 2
            FanSpeed.LOW -> 1
            FanSpeed.MEDIUM -> 2
            FanSpeed.HIGH -> 3
            FanSpeed.TURBO -> 4
        }

        for (bar in 1..4) {
            val isLit = isPowerOn && bar <= activeBars
            val barColor = when {
                !isLit -> FluentColors.StrokeKeycap
                fanSpeed == FanSpeed.TURBO -> FluentColors.SemanticHard
                else -> FluentColors.AccentDefault
            }
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height((6 + bar * 3).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor)
            )
        }
    }
}

fun AcMode.toFluentIcon(): ImageVector = when (this) {
    AcMode.AUTO -> FluentAcIcons.AutoSpark
    AcMode.COOL -> FluentAcIcons.Snowflake
    AcMode.DRY -> FluentAcIcons.Drop
    AcMode.FAN -> FluentAcIcons.Fan
    AcMode.HEAT -> FluentAcIcons.Sun
}
