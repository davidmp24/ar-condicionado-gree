package com.greeac.remote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.greeac.remote.cycle.CycleConfig
import com.greeac.remote.cycle.CyclePreset
import com.greeac.remote.cycle.CustomCyclePreset
import com.greeac.remote.domain.model.AcMode
import com.greeac.remote.domain.model.AcState
import com.greeac.remote.domain.model.FanSpeed
import com.greeac.remote.ui.components.AimGuideDialog
import com.greeac.remote.ui.components.CreateCustomPresetDialog
import com.greeac.remote.ui.components.FluentAccentButton
import com.greeac.remote.ui.components.FluentCard
import com.greeac.remote.ui.components.FluentExpanderCard
import com.greeac.remote.ui.components.FluentIconButton
import com.greeac.remote.ui.components.FluentKeycapBadge
import com.greeac.remote.ui.components.FluentProfilePillItem
import com.greeac.remote.ui.components.FluentPushButton
import com.greeac.remote.ui.components.LcdTelemetryCard
import com.greeac.remote.ui.components.LineOfSightWarningDialog
import com.greeac.remote.ui.components.NoIrEmitterDialog
import com.greeac.remote.ui.components.SmartCycleTab
import com.greeac.remote.ui.components.toFluentIcon
import com.greeac.remote.ui.icons.FluentAcIcons
import com.greeac.remote.ui.theme.FluentColors
import com.greeac.remote.ui.theme.FluentGeometry
import com.greeac.remote.ui.theme.MicaAmbientBackground

@Composable
fun AcRemoteScreen(
    uiState: AcRemoteUiState,
    onHapticTick: () -> Unit,
    onSelectTab: (RemoteTab) -> Unit,
    onTogglePower: () -> Unit,
    onIncrementTemp: () -> Unit,
    onDecrementTemp: () -> Unit,
    onSelectMode: (AcMode) -> Unit,
    onSelectFanSpeed: (FanSpeed) -> Unit,
    onToggleSwing: () -> Unit,
    onToggleSleep: () -> Unit,
    onToggleLight: () -> Unit,
    onToggleXFan: () -> Unit,
    onToggleEcono: () -> Unit,
    onToggleHaptics: () -> Unit,
    onUpdateProntoHex: (String) -> Unit,
    onTransmitProntoHex: () -> Unit,
    onApplyCyclePreset: (CyclePreset) -> Unit,
    onApplyCustomPreset: (CustomCyclePreset) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onOpenCreatePresetDialog: () -> Unit,
    onDismissCreatePresetDialog: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onUpdateCycleConfig: ((CycleConfig) -> CycleConfig) -> Unit,
    onRequestStartSmartCycle: () -> Unit,
    onConfirmStartSmartCycle: () -> Unit,
    onDismissLineOfSightDialog: () -> Unit,
    onTogglePauseSmartCycle: () -> Unit,
    onStopSmartCycle: (Boolean) -> Unit,
    onOpenAimGuide: () -> Unit,
    onDismissAimGuide: () -> Unit,
    onDismissNoIrDialog: () -> Unit
) {
    var advancedExpanded by rememberSaveable { mutableStateOf(true) }
    var prontoExpanded by rememberSaveable { mutableStateOf(false) }

    fun withHaptics(action: () -> Unit): () -> Unit = {
        if (uiState.acState.hapticsEnabled) {
            onHapticTick()
        }
        action()
    }

    MicaAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Acrylic Top Bar (exclusively Gree YAN1F1)
            TopAcrylicHeader(
                hasIrEmitter = uiState.hasIrEmitter,
                hapticsEnabled = uiState.acState.hapticsEnabled,
                onOpenAimGuide = withHaptics(onOpenAimGuide),
                onToggleHaptics = {
                    onHapticTick()
                    onToggleHaptics()
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Win11 2-Tab Navigation Bar with Left Active Pill
                NavigationTabBar(
                    selectedTab = uiState.selectedTab,
                    isSmartCycleActive = uiState.cycleStatus.isRunning,
                    onSelectTab = { tab ->
                        if (uiState.acState.hapticsEnabled) onHapticTick()
                        onSelectTab(tab)
                    }
                )

                when (uiState.selectedTab) {
                    RemoteTab.CONTROL -> {
                        // Digital Telemetry LCD Card
                        LcdTelemetryCard(
                            acState = uiState.acState,
                            isTransmittingIr = uiState.isTransmittingIr,
                            lastFrameHex = uiState.lastFrameHex
                        )

                        // Primary Power + Temperature Control Block
                        PrimaryControlCard(
                            acState = uiState.acState,
                            onTogglePower = withHaptics(onTogglePower),
                            onDecrementTemp = withHaptics(onDecrementTemp),
                            onIncrementTemp = withHaptics(onIncrementTemp)
                        )

                        // Operation Mode Selector
                        ModeSelectorCard(
                            selectedMode = uiState.acState.mode,
                            isPowerOn = uiState.acState.power,
                            onSelectMode = { mode ->
                                if (uiState.acState.hapticsEnabled) onHapticTick()
                                onSelectMode(mode)
                            }
                        )

                        // Fan Speed Selector
                        FanSpeedCard(
                            selectedSpeed = uiState.acState.fanSpeed,
                            isPowerOn = uiState.acState.power,
                            onSelectSpeed = { speed ->
                                if (uiState.acState.hapticsEnabled) onHapticTick()
                                onSelectFanSpeed(speed)
                            }
                        )

                        // Win11 Expander: Advanced Functions
                        FluentExpanderCard(
                            title = "Funções Avançadas",
                            subtitle = "Swing, Sleep, LED, X-Fan e Econo",
                            icon = FluentAcIcons.SwingVertical,
                            expanded = advancedExpanded,
                            onToggle = { advancedExpanded = !advancedExpanded }
                        ) {
                            AdvancedFunctionsGrid(
                                acState = uiState.acState,
                                onToggleSwing = withHaptics(onToggleSwing),
                                onToggleSleep = withHaptics(onToggleSleep),
                                onToggleLight = withHaptics(onToggleLight),
                                onToggleXFan = withHaptics(onToggleXFan),
                                onToggleEcono = withHaptics(onToggleEcono)
                            )
                        }

                        // Win11 Expander: Diagnostics & Pronto Hex Tester
                        FluentExpanderCard(
                            title = "Diagnóstico & Pronto Hex",
                            subtitle = "Teste direto de códigos raw 0000 no IR Blaster",
                            icon = FluentAcIcons.CodeTerminal,
                            expanded = prontoExpanded,
                            onToggle = { prontoExpanded = !prontoExpanded }
                        ) {
                            ProntoHexDiagnosticsPanel(
                                prontoInput = uiState.prontoHexInput,
                                prontoError = uiState.prontoError,
                                prontoSummary = uiState.prontoSummary,
                                onValueChange = onUpdateProntoHex,
                                onTransmit = withHaptics(onTransmitProntoHex)
                            )
                        }
                    }

                    RemoteTab.SMART_CYCLE -> {
                        SmartCycleTab(
                            cycleStatus = uiState.cycleStatus,
                            cycleConfig = uiState.cycleConfig,
                            customPresets = uiState.customPresets,
                            thermalDiagnostics = uiState.thermalDiagnostics,
                            onApplyPreset = { preset ->
                                if (uiState.acState.hapticsEnabled) onHapticTick()
                                onApplyCyclePreset(preset)
                            },
                            onApplyCustomPreset = { preset ->
                                if (uiState.acState.hapticsEnabled) onHapticTick()
                                onApplyCustomPreset(preset)
                            },
                            onDeleteCustomPreset = { id ->
                                if (uiState.acState.hapticsEnabled) onHapticTick()
                                onDeleteCustomPreset(id)
                            },
                            onOpenCreatePresetDialog = withHaptics(onOpenCreatePresetDialog),
                            onUpdateConfig = { transform ->
                                if (uiState.acState.hapticsEnabled) onHapticTick()
                                onUpdateCycleConfig(transform)
                            },
                            onRequestStart = withHaptics(onRequestStartSmartCycle),
                            onTogglePauseResume = withHaptics(onTogglePauseSmartCycle),
                            onStopCycle = { turnOff ->
                                if (uiState.acState.hapticsEnabled) onHapticTick()
                                onStopSmartCycle(turnOff)
                            }
                        )
                    }
                }

                // Footer Status Line (ellipsis protected for small widths)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.lastStatusMessage,
                        color = FluentColors.TextTertiary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    FluentKeycapBadge(text = "YAN1F1 • OFFLINE")
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (uiState.showNoIrDialog) {
        NoIrEmitterDialog(onDismiss = onDismissNoIrDialog)
    }

    if (uiState.showAimGuideDialog) {
        AimGuideDialog(onDismiss = onDismissAimGuide)
    }

    if (uiState.showLineOfSightDialog) {
        LineOfSightWarningDialog(
            onCancel = onDismissLineOfSightDialog,
            onConfirmStart = withHaptics(onConfirmStartSmartCycle)
        )
    }

    if (uiState.showCreatePresetDialog) {
        CreateCustomPresetDialog(
            currentConfig = uiState.cycleConfig,
            onDismiss = onDismissCreatePresetDialog,
            onSave = { name ->
                if (uiState.acState.hapticsEnabled) onHapticTick()
                onSaveCustomPreset(name)
            }
        )
    }
}

@Composable
private fun TopAcrylicHeader(
    hasIrEmitter: Boolean,
    hapticsEnabled: Boolean,
    onOpenAimGuide: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(FluentColors.AcrylicSurface)
            .border(width = 1.dp, color = FluentColors.StrokeDivider)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Gree AC Remote",
                    color = FluentColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                FluentKeycapBadge(
                    text = "YAN1F1",
                    textColor = FluentColors.AccentDefault,
                    backgroundColor = FluentColors.AccentSubtleBg,
                    borderColor = FluentColors.AccentDefault.copy(alpha = 0.4f)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(FluentGeometry.RadiusPill))
                        .background(if (hasIrEmitter) FluentColors.SemanticEasy else FluentColors.SemanticAgain)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (hasIrEmitter) "IR PRONTO • REDMI BLASTER" else "SEM EMISSOR IR",
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (hasIrEmitter) FluentColors.TextSecondary else FluentColors.SemanticAgain
                    )
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FluentIconButton(
                icon = FluentAcIcons.TargetAim,
                contentDescription = "Guia de apontamento IR",
                onClick = onOpenAimGuide
            )
            FluentIconButton(
                icon = FluentAcIcons.Vibrate,
                contentDescription = "Alternar vibração tátil",
                active = hapticsEnabled,
                onClick = onToggleHaptics
            )
        }
    }
}

@Composable
private fun NavigationTabBar(
    selectedTab: RemoteTab,
    isSmartCycleActive: Boolean,
    onSelectTab: (RemoteTab) -> Unit
) {
    FluentCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FluentProfilePillItem(
                label = RemoteTab.CONTROL.label,
                selected = selectedTab == RemoteTab.CONTROL,
                onClick = { onSelectTab(RemoteTab.CONTROL) },
                modifier = Modifier.weight(1f)
            )

            Box(modifier = Modifier.weight(1.15f)) {
                FluentProfilePillItem(
                    label = RemoteTab.SMART_CYCLE.label,
                    selected = selectedTab == RemoteTab.SMART_CYCLE,
                    onClick = { onSelectTab(RemoteTab.SMART_CYCLE) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (isSmartCycleActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 10.dp)
                            .size(8.dp)
                            .clip(RoundedCornerShape(FluentGeometry.RadiusPill))
                            .background(FluentColors.SemanticEasy)
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryControlCard(
    acState: AcState,
    onTogglePower: () -> Unit,
    onDecrementTemp: () -> Unit,
    onIncrementTemp: () -> Unit
) {
    FluentCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (acState.power) {
                FluentAccentButton(
                    onClick = onTogglePower,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(58.dp)
                ) {
                    Icon(
                        imageVector = FluentAcIcons.Power,
                        contentDescription = "Desligar ar-condicionado",
                        tint = FluentColors.AccentTextOnFill,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "LIGADO",
                        color = FluentColors.AccentTextOnFill,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                FluentPushButton(
                    onClick = onTogglePower,
                    selected = true,
                    accentColor = FluentColors.SemanticAgain,
                    selectedBgColor = FluentColors.SemanticAgainBg,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(58.dp)
                ) {
                    Icon(
                        imageVector = FluentAcIcons.Power,
                        contentDescription = "Ligar ar-condicionado",
                        tint = FluentColors.SemanticAgain,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "LIGAR",
                        color = FluentColors.SemanticAgain,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            FluentPushButton(
                onClick = onDecrementTemp,
                enabled = acState.clampedTemperatureC > AcState.MIN_TEMP_C,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = FluentAcIcons.Minus,
                    contentDescription = "Diminuir temperatura",
                    tint = FluentColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            FluentPushButton(
                onClick = onIncrementTemp,
                enabled = acState.clampedTemperatureC < AcState.MAX_TEMP_C,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = FluentAcIcons.Plus,
                    contentDescription = "Aumentar temperatura",
                    tint = FluentColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun ModeSelectorCard(
    selectedMode: AcMode,
    isPowerOn: Boolean,
    onSelectMode: (AcMode) -> Unit
) {
    FluentCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = "MODO DE OPERAÇÃO",
            color = FluentColors.TextTertiary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AcMode.entries.forEach { mode ->
                val isSelected = isPowerOn && mode == selectedMode
                FluentPushButton(
                    onClick = { onSelectMode(mode) },
                    selected = isSelected,
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp),
                    contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = mode.toFluentIcon(),
                            contentDescription = mode.label,
                            tint = if (isSelected) FluentColors.AccentDefault else FluentColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = mode.label,
                            color = if (isSelected) FluentColors.TextPrimary else FluentColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FanSpeedCard(
    selectedSpeed: FanSpeed,
    isPowerOn: Boolean,
    onSelectSpeed: (FanSpeed) -> Unit
) {
    FluentCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = "VELOCIDADE DO VENTILADOR",
            color = FluentColors.TextTertiary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FanSpeed.entries.forEach { speed ->
                val isSelected = isPowerOn && speed == selectedSpeed
                val isTurbo = speed == FanSpeed.TURBO
                FluentPushButton(
                    onClick = { onSelectSpeed(speed) },
                    selected = isSelected,
                    accentColor = if (isTurbo) FluentColors.SemanticHard else FluentColors.AccentDefault,
                    selectedBgColor = if (isTurbo) FluentColors.SemanticHardBg else FluentColors.AccentSubtleBg,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    if (isTurbo) {
                        Icon(
                            imageVector = FluentAcIcons.TurboBolt,
                            contentDescription = "Turbo",
                            tint = if (isSelected) FluentColors.SemanticHard else FluentColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = speed.label,
                        color = when {
                            isSelected && isTurbo -> FluentColors.SemanticHard
                            isSelected -> FluentColors.TextPrimary
                            else -> FluentColors.TextSecondary
                        },
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun AdvancedFunctionsGrid(
    acState: AcState,
    onToggleSwing: () -> Unit,
    onToggleSleep: () -> Unit,
    onToggleLight: () -> Unit,
    onToggleXFan: () -> Unit,
    onToggleEcono: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeatureToggleButton(
                label = "Swing",
                icon = FluentAcIcons.SwingVertical,
                active = acState.swingVertical,
                onClick = onToggleSwing,
                modifier = Modifier.weight(1f)
            )
            FeatureToggleButton(
                label = "Sleep",
                icon = FluentAcIcons.MoonSleep,
                active = acState.sleep,
                onClick = onToggleSleep,
                modifier = Modifier.weight(1f)
            )
            FeatureToggleButton(
                label = "LED",
                icon = FluentAcIcons.LightBulb,
                active = acState.light,
                onClick = onToggleLight,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeatureToggleButton(
                label = "X-Fan",
                icon = FluentAcIcons.XFanWind,
                active = acState.xFan,
                onClick = onToggleXFan,
                modifier = Modifier.weight(1f)
            )
            FeatureToggleButton(
                label = "Econo",
                icon = FluentAcIcons.LeafEcono,
                active = acState.econo,
                accentColor = FluentColors.SemanticEasy,
                selectedBgColor = FluentColors.SemanticEasyBg,
                onClick = onToggleEcono,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FeatureToggleButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = FluentColors.AccentDefault,
    selectedBgColor: Color = FluentColors.AccentSubtleBg
) {
    FluentPushButton(
        onClick = onClick,
        selected = active,
        accentColor = accentColor,
        selectedBgColor = selectedBgColor,
        modifier = modifier.height(46.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accentColor else FluentColors.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (active) FluentColors.TextPrimary else FluentColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun ProntoHexDiagnosticsPanel(
    prontoInput: String,
    prontoError: String?,
    prontoSummary: String?,
    onValueChange: (String) -> Unit,
    onTransmit: () -> Unit
) {
    val inputShape = RoundedCornerShape(FluentGeometry.RadiusControl)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Cole um código Pronto Hex iniciado por 0000 para decodificar frequência e pulsos e disparar diretamente pelo IR Blaster.",
            color = FluentColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .clip(inputShape)
                .background(FluentColors.MicaAlt, inputShape)
                .border(
                    width = 1.dp,
                    color = if (prontoError != null) FluentColors.SemanticAgain else FluentColors.StrokeControlBottom,
                    shape = inputShape
                )
                .padding(10.dp)
        ) {
            if (prontoInput.isEmpty()) {
                Text(
                    text = "0000 006C 0003 0000 0157 00AB 0018 0016 0018 0040",
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = FluentColors.TextDisabled
                    )
                )
            }
            BasicTextField(
                value = prontoInput,
                onValueChange = onValueChange,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = FluentColors.TextPrimary,
                    fontFeatureSettings = "tnum"
                ),
                cursorBrush = SolidColor(FluentColors.AccentDefault),
                modifier = Modifier.fillMaxSize()
            )
        }

        if (prontoError != null) {
            Text(
                text = prontoError,
                color = FluentColors.SemanticAgain,
                fontSize = 12.sp
            )
        }

        if (prontoSummary != null) {
            FluentKeycapBadge(
                text = prontoSummary,
                textColor = FluentColors.SemanticEasy,
                backgroundColor = FluentColors.SemanticEasyBg,
                borderColor = FluentColors.SemanticEasy.copy(alpha = 0.4f)
            )
        }

        FluentAccentButton(
            onClick = onTransmit,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = FluentAcIcons.IrWave,
                contentDescription = null,
                tint = FluentColors.AccentTextOnFill,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Transmitir Pronto Hex",
                color = FluentColors.AccentTextOnFill,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
