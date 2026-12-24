package com.greeac.remote.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.greeac.remote.cycle.AutoComfortProfile
import com.greeac.remote.cycle.AutoSleepStage
import com.greeac.remote.cycle.AutoSleepStrategy
import com.greeac.remote.cycle.CycleConfig
import com.greeac.remote.cycle.CycleOperationMode
import com.greeac.remote.cycle.CyclePhase
import com.greeac.remote.cycle.CyclePreset
import com.greeac.remote.cycle.CycleStatus
import com.greeac.remote.cycle.CustomCyclePreset
import com.greeac.remote.domain.model.AcState
import com.greeac.remote.domain.model.FanSpeed
import com.greeac.remote.sensor.DeviceThermalDiagnostics
import com.greeac.remote.ui.icons.FluentAcIcons
import com.greeac.remote.ui.theme.FluentColors
import com.greeac.remote.ui.theme.FluentGeometry
import com.greeac.remote.ui.theme.FluentMotion

@Composable
fun SmartCycleTab(
    cycleStatus: CycleStatus,
    cycleConfig: CycleConfig,
    customPresets: List<CustomCyclePreset>,
    thermalDiagnostics: DeviceThermalDiagnostics,
    onApplyPreset: (CyclePreset) -> Unit,
    onApplyCustomPreset: (CustomCyclePreset) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onOpenCreatePresetDialog: () -> Unit,
    onUpdateConfig: ((CycleConfig) -> CycleConfig) -> Unit,
    onRequestStart: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onStopCycle: (Boolean) -> Unit
) {
    val isRunning = cycleStatus.isRunning

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 0. Mode Selector: Automático (Anti-Pico Eco) vs Manual
        OperationModeSelectorCard(
            selectedMode = cycleConfig.operationMode,
            enabled = !isRunning,
            onSelectMode = { mode ->
                onUpdateConfig { it.copy(operationMode = mode) }
            }
        )

        // 1. Live Telemetry Card
        CycleLiveTelemetryCard(
            status = cycleStatus,
            config = cycleConfig
        )

        // 2. Execution Controls (RF02)
        CycleControlsCard(
            status = cycleStatus,
            onRequestStart = onRequestStart,
            onTogglePauseResume = onTogglePauseResume,
            onStopCycle = onStopCycle
        )

        // 3. Sensor Diagnostics & Ceiling-to-Bed Height Compensation
        SensorAndHeightCompensationCard(
            config = cycleConfig,
            diagnostics = thermalDiagnostics,
            enabled = !isRunning,
            onSelectOffset = { offset ->
                onUpdateConfig { it.copy(ceilingToBedOffsetC = offset) }
            }
        )

        // 4. Custom User Presets
        CustomPresetsCard(
            presets = customPresets,
            enabled = !isRunning,
            onOpenCreateDialog = onOpenCreatePresetDialog,
            onApplyPreset = onApplyCustomPreset,
            onDeletePreset = onDeleteCustomPreset
        )

        if (cycleConfig.operationMode == CycleOperationMode.AUTO_ECO_SLEEP) {
            // 5A. Auto Comfort Profile Selector (Frientos >= 22°C)
            AutoComfortProfileCard(
                selectedProfile = cycleConfig.autoProfile,
                enabled = !isRunning,
                onSelectProfile = { profile ->
                    onUpdateConfig { it.copy(autoProfile = profile) }
                }
            )

            // 6A. 4-Stage Anti-Peak Night Curve Card
            AutoNightCurveCard(
                config = cycleConfig,
                status = cycleStatus
            )

            // 7A. Night Duration & LED Dimming Card
            AutoNightSettingsCard(
                config = cycleConfig,
                enabled = !isRunning,
                onUpdateConfig = onUpdateConfig
            )
        } else {
            // 5B. Manual Quick Presets (RF04)
            CyclePresetsCard(
                activeConfig = cycleConfig,
                enabled = !isRunning,
                onApplyPreset = onApplyPreset
            )

            // 6B. Manual Configuration Panel (RF01 + RNF01)
            CycleConfigurationCard(
                config = cycleConfig,
                enabled = !isRunning,
                onUpdateConfig = onUpdateConfig
            )
        }
    }
}

@Composable
private fun OperationModeSelectorCard(
    selectedMode: CycleOperationMode,
    enabled: Boolean,
    onSelectMode: (CycleOperationMode) -> Unit
) {
    FluentCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.65f),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CycleOperationMode.entries.forEach { mode ->
                FluentProfilePillItem(
                    label = if (mode == CycleOperationMode.AUTO_ECO_SLEEP) {
                        "Automático (Eco)"
                    } else {
                        "Manual"
                    },
                    selected = mode == selectedMode,
                    onClick = { if (enabled) onSelectMode(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CycleLiveTelemetryCard(
    status: CycleStatus,
    config: CycleConfig
) {
    val effectiveConfig = status.activeConfig ?: config
    val isAutoMode = effectiveConfig.operationMode == CycleOperationMode.AUTO_ECO_SLEEP
    val bedTemp = if (status.isRunning) {
        status.bedTargetTemperatureC
    } else if (isAutoMode) {
        effectiveConfig.autoProfile.baseTempC
    } else {
        effectiveConfig.coolTemp
    }
    val acSetpointTemp = if (status.isRunning) {
        status.activeTemperatureC
    } else {
        effectiveConfig.effectiveAcSetpointC(bedTemp)
    }

    val phaseBadgeLabel: String
    val phaseColor: Color
    val phaseBgColor: Color

    when {
        !status.isRunning -> {
            phaseBadgeLabel = if (isAutoMode) "AUTO • ANTI-PICO" else "MANUAL • INATIVO"
            phaseColor = FluentColors.TextTertiary
            phaseBgColor = FluentColors.ControlFillRest
        }
        status.isPaused -> {
            phaseBadgeLabel = "PAUSADO"
            phaseColor = FluentColors.SemanticHard
            phaseBgColor = FluentColors.SemanticHardBg
        }
        status.phase == CyclePhase.COOLING -> {
            phaseBadgeLabel = "GELANDO AC ${acSetpointTemp}°C"
            phaseColor = FluentColors.AccentDefault
            phaseBgColor = FluentColors.AccentSubtleBg
        }
        else -> {
            phaseBadgeLabel = "VENTILANDO"
            phaseColor = FluentColors.SemanticEasy
            phaseBgColor = FluentColors.SemanticEasyBg
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = if (status.isRunning) status.phaseProgress else 0f,
        animationSpec = tween(durationMillis = FluentMotion.DurationMs, easing = FluentMotion.FastSpringEasing),
        label = "CyclePhaseProgress"
    )

    val countdownText = when {
        status.isRunning -> formatMmSs(status.secondsRemainingInPhase)
        isAutoMode -> "30:00"
        else -> "%02d:00".format(effectiveConfig.coolDurationMinutes)
    }

    val totalRemainingBadge = when {
        status.isRunning && status.totalSecondsRemaining != null ->
            "TOTAL ${formatHhMmSs(status.totalSecondsRemaining)}"
        status.isRunning && status.totalSecondsRemaining == null ->
            "CONTÍNUO"
        effectiveConfig.totalDurationMinutes != null ->
            "NOITE ${effectiveConfig.totalDurationMinutes / 60}H"
        else ->
            "CONTÍNUO"
    }

    FluentCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (status.isRunning) phaseColor.copy(alpha = 0.35f) else FluentColors.StrokeCard,
        contentPadding = PaddingValues(16.dp)
    ) {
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
                        .background(phaseColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                FluentKeycapBadge(
                    text = phaseBadgeLabel,
                    textColor = phaseColor,
                    backgroundColor = phaseBgColor,
                    borderColor = phaseColor.copy(alpha = 0.45f)
                )
            }

            FluentKeycapBadge(text = totalRemainingBadge)
        }

        if (status.isRunning && isAutoMode && status.stageIndex > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            FluentKeycapBadge(
                text = "ESTÁGIO ${status.stageIndex}/${status.stageCount} • ${status.stageLabel.uppercase()}",
                textColor = FluentColors.AccentDefault,
                backgroundColor = FluentColors.AccentSubtleBg,
                borderColor = FluentColors.AccentDefault.copy(alpha = 0.35f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = when {
                        status.isRunning -> "PRÓXIMA TROCA EM"
                        isAutoMode -> "ESTÁGIO 1 • CARGA TÉRMICA"
                        else -> "FASE INICIAL (FRIO)"
                    },
                    color = FluentColors.TextTertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = countdownText,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 42.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (status.isRunning) FluentColors.TextPrimary else FluentColors.TextSecondary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                FluentKeycapBadge(
                    text = if (effectiveConfig.ceilingToBedOffsetC > 0) {
                        "CAMA ~${bedTemp}°C → AC ${acSetpointTemp}°C"
                    } else {
                        "AC ${acSetpointTemp}°C • YAN1F1"
                    },
                    textColor = FluentColors.AccentDefault
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isAutoMode) {
                        "~${effectiveConfig.autoProfile.estimatedStartsIn8h} partidas/8h • ${effectiveConfig.autoProfile.badge}"
                    } else {
                        "${effectiveConfig.coolDurationMinutes}m Frio / ${effectiveConfig.fanDurationMinutes}m Vent."
                    },
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = FluentColors.TextTertiary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(FluentGeometry.RadiusPill))
                .background(FluentColors.ControlFillRest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(FluentGeometry.RadiusPill))
                    .background(phaseColor)
            )
        }
    }
}

@Composable
private fun SensorAndHeightCompensationCard(
    config: CycleConfig,
    diagnostics: DeviceThermalDiagnostics,
    enabled: Boolean,
    onSelectOffset: (Int) -> Unit
) {
    val bedRefTemp = if (config.operationMode == CycleOperationMode.AUTO_ECO_SLEEP) {
        config.autoProfile.baseTempC
    } else {
        config.coolTemp
    }
    val acAdjustedTemp = config.effectiveAcSetpointC(bedRefTemp)

    FluentCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.65f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = FluentAcIcons.Thermometer,
                    contentDescription = null,
                    tint = FluentColors.AccentDefault,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "SENSOR & COMPENSAÇÃO TETO → CAMA",
                    color = FluentColors.TextTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp
                )
            }
            FluentKeycapBadge(
                text = if (diagnostics.hasDedicatedAmbientSensor) "SENSOR OK" else "SEM SENSOR AR",
                textColor = if (diagnostics.hasDedicatedAmbientSensor) FluentColors.SemanticEasy else FluentColors.TextTertiary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        val sensorText = if (diagnostics.hasDedicatedAmbientSensor && diagnostics.ambientTempC != null) {
            "Sensor ambiente detectado: %.1f°C no nível do aparelho.".format(diagnostics.ambientTempC)
        } else {
            val batInfo = diagnostics.batteryTempC?.let { "Bateria: %.1f°C".format(it) } ?: "Bateria indisponível"
            val chargeWarn = if (diagnostics.isCharging) " (carregando)" else ""
            "O Redmi Note 13 Pro não possui termômetro de ar ambiente ($batInfo$chargeWarn — referência interna, não usada como termostato)."
        }

        Text(
            text = sensorText,
            color = FluentColors.TextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Como o ar quente sobe até o teto (onde fica o sensor do AC), some um ajuste para manter a cama confortável:",
            color = FluentColors.TextTertiary,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (0..3).forEach { offset ->
                val isSelected = config.ceilingToBedOffsetC == offset
                FluentPushButton(
                    onClick = { onSelectOffset(offset) },
                    enabled = enabled,
                    selected = isSelected,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (offset == 0) "0°C" else "+${offset}°C",
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) FluentColors.AccentDefault else FluentColors.TextSecondary,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        FluentKeycapBadge(
            text = if (config.ceilingToBedOffsetC > 0) {
                "Cama ~${bedRefTemp}°C → AC no teto ajustado para ${acAdjustedTemp}°C"
            } else {
                "Sem compensação: AC enviado exatamente em ${acAdjustedTemp}°C"
            },
            textColor = FluentColors.AccentDefault,
            backgroundColor = FluentColors.AccentSubtleBg,
            borderColor = FluentColors.AccentDefault.copy(alpha = 0.35f)
        )
    }
}

@Composable
private fun CustomPresetsCard(
    presets: List<CustomCyclePreset>,
    enabled: Boolean,
    onOpenCreateDialog: () -> Unit,
    onApplyPreset: (CustomCyclePreset) -> Unit,
    onDeletePreset: (String) -> Unit
) {
    FluentCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.65f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MEUS PRESETS PERSONALIZADOS",
                color = FluentColors.TextTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )

            FluentPushButton(
                onClick = onOpenCreateDialog,
                enabled = enabled,
                selected = true,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = FluentAcIcons.BookmarkPlus,
                    contentDescription = "Salvar preset atual",
                    tint = FluentColors.AccentDefault,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Salvar Atual",
                    color = FluentColors.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (presets.isEmpty()) {
            Text(
                text = "Nenhum preset salvo ainda. Ajuste sua configuração preferida e toque em \"Salvar Atual\" para reutilizar em 1 toque.",
                color = FluentColors.TextTertiary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { preset ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FluentPushButton(
                            onClick = { onApplyPreset(preset) },
                            enabled = enabled,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.name,
                                        color = FluentColors.TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = preset.summaryLabel(),
                                        style = TextStyle(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            color = FluentColors.TextTertiary,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                FluentKeycapBadge(
                                    text = if (preset.config.operationMode == CycleOperationMode.AUTO_ECO_SLEEP) {
                                        "AUTO"
                                    } else {
                                        "MANUAL"
                                    },
                                    textColor = FluentColors.AccentDefault
                                )
                            }
                        }

                        FluentPushButton(
                            onClick = { onDeletePreset(preset.id) },
                            enabled = enabled,
                            modifier = Modifier.size(44.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                imageVector = FluentAcIcons.Trash,
                                contentDescription = "Excluir preset ${preset.name}",
                                tint = FluentColors.SemanticAgain,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CycleControlsCard(
    status: CycleStatus,
    onRequestStart: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onStopCycle: (Boolean) -> Unit
) {
    FluentCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        if (!status.isRunning) {
            FluentAccentButton(
                onClick = onRequestStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = FluentAcIcons.Play,
                    contentDescription = null,
                    tint = FluentColors.AccentTextOnFill,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Iniciar Ciclo Inteligente",
                    color = FluentColors.AccentTextOnFill,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FluentPushButton(
                        onClick = onTogglePauseResume,
                        selected = status.isPaused,
                        accentColor = FluentColors.SemanticHard,
                        selectedBgColor = FluentColors.SemanticHardBg,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = if (status.isPaused) FluentAcIcons.Play else FluentAcIcons.Pause,
                            contentDescription = null,
                            tint = if (status.isPaused) FluentColors.SemanticHard else FluentColors.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (status.isPaused) "Retomar" else "Pausar",
                            color = if (status.isPaused) FluentColors.SemanticHard else FluentColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    FluentPushButton(
                        onClick = { onStopCycle(false) },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = FluentAcIcons.StopSquare,
                            contentDescription = null,
                            tint = FluentColors.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Parar",
                            color = FluentColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                FluentPushButton(
                    onClick = { onStopCycle(true) },
                    selected = true,
                    accentColor = FluentColors.SemanticAgain,
                    selectedBgColor = FluentColors.SemanticAgainBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(
                        imageVector = FluentAcIcons.Power,
                        contentDescription = null,
                        tint = FluentColors.SemanticAgain,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Parar & Desligar AC",
                        color = FluentColors.SemanticAgain,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AutoComfortProfileCard(
    selectedProfile: AutoComfortProfile,
    enabled: Boolean,
    onSelectProfile: (AutoComfortProfile) -> Unit
) {
    FluentCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.6f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PERFIL TÉRMICO (FRIENTOS ≥ 22°C)",
                color = FluentColors.TextTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            if (!enabled) {
                FluentKeycapBadge(text = "PARE P/ EDITAR", textColor = FluentColors.SemanticHard)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AutoComfortProfile.entries.forEach { profile ->
                val isSelected = profile == selectedProfile
                FluentPushButton(
                    onClick = { onSelectProfile(profile) },
                    enabled = enabled,
                    selected = isSelected,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.label,
                                color = if (isSelected) FluentColors.TextPrimary else FluentColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = profile.description,
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 11.sp,
                                    color = FluentColors.TextTertiary,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        FluentKeycapBadge(
                            text = profile.badge,
                            textColor = if (isSelected) FluentColors.SemanticEasy else FluentColors.TextSecondary,
                            backgroundColor = if (isSelected) FluentColors.SemanticEasyBg else FluentColors.ControlFillRest,
                            borderColor = if (isSelected) {
                                FluentColors.SemanticEasy.copy(alpha = 0.45f)
                            } else {
                                FluentColors.StrokeKeycap
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoNightCurveCard(
    config: CycleConfig,
    status: CycleStatus
) {
    val hasPreWake = config.totalDurationMinutes != null &&
        config.totalDurationMinutes >= AutoSleepStrategy.MIN_TOTAL_FOR_PRE_WAKE_MINUTES
    val stages = AutoSleepStrategy.buildStages(config.autoProfile, hasTotalDuration = hasPreWake)

    FluentCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CURVA ANTI-PICO (${stages.size} ESTÁGIOS)",
                color = FluentColors.TextTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            FluentKeycapBadge(
                text = "~${AutoSleepStrategy.ESTIMATED_STARTS_IN_8H} PARTIDAS / 8H",
                textColor = FluentColors.SemanticEasy
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            stages.forEach { stage ->
                val isCurrentStage = status.isRunning &&
                    status.activeConfig?.operationMode == CycleOperationMode.AUTO_ECO_SLEEP &&
                    status.stageIndex == stage.index

                AutoStageRow(
                    stage = stage,
                    ceilingOffsetC = config.ceilingToBedOffsetC,
                    isCurrentStage = isCurrentStage
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(FluentGeometry.RadiusControl))
                .background(FluentColors.SemanticEasyBg)
                .border(
                    1.dp,
                    FluentColors.SemanticEasy.copy(alpha = 0.3f),
                    RoundedCornerShape(FluentGeometry.RadiusControl)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = FluentAcIcons.ShieldCheck,
                contentDescription = null,
                tint = FluentColors.SemanticEasy,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Inércia térmica longa reduz picos de partida do compressor não-inverter em ~65%",
                color = FluentColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun AutoStageRow(
    stage: AutoSleepStage,
    ceilingOffsetC: Int,
    isCurrentStage: Boolean
) {
    val shape = RoundedCornerShape(FluentGeometry.RadiusControl)
    val bgColor = if (isCurrentStage) FluentColors.AccentSubtleBg else FluentColors.ControlFillRest
    val borderColor = if (isCurrentStage) FluentColors.AccentDefault else FluentColors.StrokeCard
    val acSetpoint = (stage.temperatureC + ceilingOffsetC).coerceIn(AcState.MIN_TEMP_C, AcState.MAX_TEMP_C)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor, shape)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${stage.index}. ${stage.label}",
                    color = if (isCurrentStage) FluentColors.TextPrimary else FluentColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stage.windowLabel,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = FluentColors.TextTertiary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (stage.fanOnlyStage) {
                    "Somente ventilação suave → desliga com X-Fan"
                } else {
                    "${stage.coolMinutes}m Frio / ${stage.fanMinutes}m Ventilação"
                },
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = if (isCurrentStage) FluentColors.AccentDefault else FluentColors.TextTertiary,
                    fontFeatureSettings = "tnum"
                )
            )
        }

        FluentKeycapBadge(
            text = when {
                stage.fanOnlyStage -> "VENTO"
                ceilingOffsetC > 0 -> "${stage.temperatureC}°C→AC ${acSetpoint}°C"
                else -> "${stage.temperatureC}°C"
            },
            textColor = if (isCurrentStage) FluentColors.AccentDefault else FluentColors.TextPrimary
        )
    }
}

@Composable
private fun AutoNightSettingsCard(
    config: CycleConfig,
    enabled: Boolean,
    onUpdateConfig: ((CycleConfig) -> CycleConfig) -> Unit
) {
    FluentCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.6f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = "DURAÇÃO DA NOITE (DESLIGAMENTO AUTOMÁTICO)",
            color = FluentColors.TextTertiary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        val nightOptions: List<Pair<String, Int?>> = listOf(
            "Contínuo" to null,
            "6h" to 360,
            "7h" to 420,
            "8h" to 480,
            "9h" to 540,
            "10h" to 600
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            nightOptions.chunked(3).forEach { rowOptions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowOptions.forEach { (label, minutes) ->
                        val isSelected = config.totalDurationMinutes == minutes
                        FluentPushButton(
                            onClick = { onUpdateConfig { it.copy(totalDurationMinutes = minutes) } },
                            enabled = enabled,
                            selected = isSelected,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) FluentColors.TextPrimary else FluentColors.TextSecondary,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = FluentColors.StrokeDivider, thickness = 1.dp)
        Spacer(modifier = Modifier.height(12.dp))

        NightLedToggleRow(
            dimAcLedAtNight = config.dimAcLedAtNight,
            enabled = enabled,
            onToggle = { onUpdateConfig { it.copy(dimAcLedAtNight = !it.dimAcLedAtNight) } }
        )
    }
}

@Composable
private fun NightLedToggleRow(
    dimAcLedAtNight: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    FluentPushButton(
        onClick = onToggle,
        enabled = enabled,
        selected = dimAcLedAtNight,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = FluentAcIcons.LightBulb,
                    contentDescription = null,
                    tint = if (dimAcLedAtNight) FluentColors.AccentDefault else FluentColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Apagar LED do ar-condicionado à noite",
                        color = FluentColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Evita claridade no quarto durante o sono",
                        color = FluentColors.TextTertiary,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            FluentKeycapBadge(
                text = if (dimAcLedAtNight) "ATIVO" else "OFF",
                textColor = if (dimAcLedAtNight) FluentColors.AccentDefault else FluentColors.TextTertiary
            )
        }
    }
}

@Composable
private fun CyclePresetsCard(
    activeConfig: CycleConfig,
    enabled: Boolean,
    onApplyPreset: (CyclePreset) -> Unit
) {
    FluentCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.6f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = "PRESETS RÁPIDOS",
            color = FluentColors.TextTertiary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        val presets = CyclePreset.entries
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.chunked(2).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPresets.forEach { preset ->
                        val isSelected = activeConfig.coolDurationMinutes == preset.config.coolDurationMinutes &&
                            activeConfig.fanDurationMinutes == preset.config.fanDurationMinutes &&
                            activeConfig.coolTemp == preset.config.coolTemp

                        FluentPushButton(
                            onClick = { onApplyPreset(preset) },
                            enabled = enabled,
                            selected = isSelected,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = preset.label,
                                    color = if (isSelected) FluentColors.TextPrimary else FluentColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = preset.subtitle,
                                    style = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = if (isSelected) FluentColors.AccentDefault else FluentColors.TextTertiary,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CycleConfigurationCard(
    config: CycleConfig,
    enabled: Boolean,
    onUpdateConfig: ((CycleConfig) -> CycleConfig) -> Unit
) {
    FluentCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.6f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CONFIGURAÇÃO MANUAL DO CICLO",
                color = FluentColors.TextTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            if (!enabled) {
                FluentKeycapBadge(text = "PARE P/ EDITAR", textColor = FluentColors.SemanticHard)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        StepperRow(
            label = "Tempo no Frio (Cool)",
            valueText = "${config.coolDurationMinutes} min",
            enabled = enabled,
            canDecrement = config.coolDurationMinutes > CycleConfig.MIN_PHASE_MINUTES,
            canIncrement = config.coolDurationMinutes < CycleConfig.MAX_PHASE_MINUTES,
            onDecrement = {
                onUpdateConfig { current ->
                    val next = (current.coolDurationMinutes - 5).coerceAtLeast(CycleConfig.MIN_PHASE_MINUTES)
                    current.copy(coolDurationMinutes = next)
                }
            },
            onIncrement = {
                onUpdateConfig { current ->
                    val next = (current.coolDurationMinutes + 5).coerceAtMost(CycleConfig.MAX_PHASE_MINUTES)
                    current.copy(coolDurationMinutes = next)
                }
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        StepperRow(
            label = "Tempo na Ventilação (Fan)",
            valueText = "${config.fanDurationMinutes} min",
            enabled = enabled,
            canDecrement = config.fanDurationMinutes > CycleConfig.MIN_PHASE_MINUTES,
            canIncrement = config.fanDurationMinutes < CycleConfig.MAX_PHASE_MINUTES,
            onDecrement = {
                onUpdateConfig { current ->
                    val next = (current.fanDurationMinutes - 5).coerceAtLeast(CycleConfig.MIN_PHASE_MINUTES)
                    current.copy(fanDurationMinutes = next)
                }
            },
            onIncrement = {
                onUpdateConfig { current ->
                    val next = (current.fanDurationMinutes + 5).coerceAtMost(CycleConfig.MAX_PHASE_MINUTES)
                    current.copy(fanDurationMinutes = next)
                }
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(FluentGeometry.RadiusControl))
                .background(FluentColors.SemanticEasyBg)
                .border(
                    1.dp,
                    FluentColors.SemanticEasy.copy(alpha = 0.3f),
                    RoundedCornerShape(FluentGeometry.RadiusControl)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = FluentAcIcons.ShieldCheck,
                contentDescription = null,
                tint = FluentColors.SemanticEasy,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Proteção do compressor: mínimo de 5 min por fase",
                color = FluentColors.TextSecondary,
                fontSize = 11.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = FluentColors.StrokeDivider, thickness = 1.dp)
        Spacer(modifier = Modifier.height(12.dp))

        StepperRow(
            label = "Temperatura (Alvo na Cama)",
            valueText = "${config.coolTemp}°C",
            enabled = enabled,
            canDecrement = config.coolTemp > AcState.MIN_TEMP_C,
            canIncrement = config.coolTemp < AcState.MAX_TEMP_C,
            onDecrement = {
                onUpdateConfig { current ->
                    current.copy(coolTemp = (current.coolTemp - 1).coerceAtLeast(AcState.MIN_TEMP_C))
                }
            },
            onIncrement = {
                onUpdateConfig { current ->
                    current.copy(coolTemp = (current.coolTemp + 1).coerceAtMost(AcState.MAX_TEMP_C))
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Ventilador na fase Frio",
            color = FluentColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        val coolFanOptions = listOf(FanSpeed.AUTO, FanSpeed.LOW, FanSpeed.MEDIUM, FanSpeed.HIGH)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            coolFanOptions.forEach { speed ->
                FluentPushButton(
                    onClick = { onUpdateConfig { it.copy(coolFanSpeed = speed) } },
                    enabled = enabled,
                    selected = config.coolFanSpeed == speed,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = speed.label,
                        color = if (config.coolFanSpeed == speed) FluentColors.TextPrimary else FluentColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (config.coolFanSpeed == speed) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Ventilador na fase Ventilação",
            color = FluentColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        val fanOnlyOptions = listOf(FanSpeed.LOW, FanSpeed.MEDIUM, FanSpeed.HIGH)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            fanOnlyOptions.forEach { speed ->
                FluentPushButton(
                    onClick = { onUpdateConfig { it.copy(fanOnlySpeed = speed) } },
                    enabled = enabled,
                    selected = config.fanOnlySpeed == speed,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = speed.label,
                        color = if (config.fanOnlySpeed == speed) FluentColors.TextPrimary else FluentColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (config.fanOnlySpeed == speed) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = FluentColors.StrokeDivider, thickness = 1.dp)
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Desligamento automático total",
            color = FluentColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        val durationOptions: List<Pair<String, Int?>> = listOf(
            "Contínuo" to null,
            "2h" to 120,
            "4h" to 240,
            "6h" to 360,
            "8h" to 480,
            "10h" to 600
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            durationOptions.chunked(3).forEach { rowOptions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowOptions.forEach { (label, minutes) ->
                        val isSelected = config.totalDurationMinutes == minutes
                        FluentPushButton(
                            onClick = { onUpdateConfig { it.copy(totalDurationMinutes = minutes) } },
                            enabled = enabled,
                            selected = isSelected,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) FluentColors.TextPrimary else FluentColors.TextSecondary,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = FluentColors.StrokeDivider, thickness = 1.dp)
        Spacer(modifier = Modifier.height(12.dp))

        NightLedToggleRow(
            dimAcLedAtNight = config.dimAcLedAtNight,
            enabled = enabled,
            onToggle = { onUpdateConfig { it.copy(dimAcLedAtNight = !it.dimAcLedAtNight) } }
        )
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    enabled: Boolean,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = FluentColors.TextSecondary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FluentPushButton(
                onClick = onDecrement,
                enabled = enabled && canDecrement,
                modifier = Modifier.size(36.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = FluentAcIcons.Minus,
                    contentDescription = "Diminuir $label",
                    tint = if (enabled && canDecrement) FluentColors.TextPrimary else FluentColors.TextDisabled,
                    modifier = Modifier.size(16.dp)
                )
            }

            FluentKeycapBadge(
                text = valueText,
                textColor = FluentColors.TextPrimary,
                modifier = Modifier.width(68.dp)
            )

            FluentPushButton(
                onClick = onIncrement,
                enabled = enabled && canIncrement,
                modifier = Modifier.size(36.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = FluentAcIcons.Plus,
                    contentDescription = "Aumentar $label",
                    tint = if (enabled && canIncrement) FluentColors.TextPrimary else FluentColors.TextDisabled,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun formatMmSs(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val minutes = safe / 60L
    val seconds = safe % 60L
    return "%02d:%02d".format(minutes, seconds)
}

private fun formatHhMmSs(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}
