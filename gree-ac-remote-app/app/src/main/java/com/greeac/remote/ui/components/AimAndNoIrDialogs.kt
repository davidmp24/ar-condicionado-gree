package com.greeac.remote.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.greeac.remote.cycle.CycleConfig
import com.greeac.remote.cycle.CustomCyclePreset
import com.greeac.remote.ui.icons.FluentAcIcons
import com.greeac.remote.ui.theme.FluentColors
import com.greeac.remote.ui.theme.FluentGeometry

@Composable
fun NoIrEmitterDialog(
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        FluentAcrylicSurface(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(FluentGeometry.RadiusControl))
                            .background(FluentColors.SemanticAgainBg)
                            .border(
                                1.dp,
                                FluentColors.SemanticAgain.copy(alpha = 0.4f),
                                RoundedCornerShape(FluentGeometry.RadiusControl)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = FluentAcIcons.Warning,
                            contentDescription = "Aviso de Hardware IR",
                            tint = FluentColors.SemanticAgain,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Emissor IR não detectado",
                        color = FluentColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Este aparelho não reportou um emissor infravermelho (ConsumerIrManager) ativo. " +
                        "No Redmi Note 13 Pro o emissor fica na borda superior do aparelho. " +
                        "Você ainda pode explorar a interface e testar a codificação de frames em modo simulação.",
                    color = FluentColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                FluentAccentButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Continuar em Modo Simulação",
                        color = FluentColors.AccentTextOnFill,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun AimGuideDialog(
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        FluentAcrylicSurface(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = FluentAcIcons.TargetAim,
                        contentDescription = null,
                        tint = FluentColors.AccentDefault,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Guia de Apontamento IR",
                        color = FluentColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Vector illustration: Redmi Note 13 Pro top IR blaster -> Gree AC receiver
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(FluentGeometry.RadiusCard))
                        .background(FluentColors.MicaAlt)
                        .border(1.dp, FluentColors.StrokeCard, RoundedCornerShape(FluentGeometry.RadiusCard))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                        val w = size.width
                        val h = size.height
                        val accent = FluentColors.AccentDefault

                        // AC split unit on the right
                        val acLeft = w * 0.62f
                        val acTop = h * 0.22f
                        val acW = w * 0.32f
                        val acH = h * 0.36f
                        drawRoundRect(
                            color = Color(0xFF2C2C2C),
                            topLeft = Offset(acLeft, acTop),
                            size = Size(acW, acH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = accent.copy(alpha = 0.7f),
                            topLeft = Offset(acLeft, acTop),
                            size = Size(acW, acH),
                            cornerRadius = CornerRadius(10f, 10f),
                            style = Stroke(width = 3f)
                        )
                        // AC IR receiver LED
                        drawCircle(
                            color = FluentColors.SemanticEasy,
                            radius = 5f,
                            center = Offset(acLeft + acW * 0.2f, acTop + acH * 0.35f)
                        )
                        // AC vent line
                        drawLine(
                            color = Color.White.copy(alpha = 0.75f),
                            start = Offset(acLeft + 12f, acTop + acH * 0.76f),
                            end = Offset(acLeft + acW - 12f, acTop + acH * 0.76f),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )

                        // Smartphone (Redmi Note 13 Pro) on the left pointing top edge toward AC
                        val phoneLeft = w * 0.08f
                        val phoneTop = h * 0.32f
                        val phoneW = w * 0.22f
                        val phoneH = h * 0.44f
                        drawRoundRect(
                            color = Color(0xFF282828),
                            topLeft = Offset(phoneLeft, phoneTop),
                            size = Size(phoneW, phoneH),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.55f),
                            topLeft = Offset(phoneLeft, phoneTop),
                            size = Size(phoneW, phoneH),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(width = 3f)
                        )
                        // Top IR diode on right-facing edge of phone
                        val emitterPos = Offset(phoneLeft + phoneW, phoneTop + phoneH * 0.45f)
                        drawCircle(
                            color = accent,
                            radius = 6f,
                            center = emitterPos
                        )

                        // Dashed IR beam from phone to AC receiver
                        val receiverPos = Offset(acLeft, acTop + acH * 0.42f)
                        drawLine(
                            color = accent,
                            start = Offset(emitterPos.x + 10f, emitterPos.y),
                            end = Offset(receiverPos.x - 10f, receiverPos.y),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AimBulletRow("1", "Aponte a borda superior do Redmi Note 13 Pro diretamente para o visor do ar-condicionado.")
                    AimBulletRow("2", "Mantenha distância de até 6 metros sem obstáculos físicos.")
                    AimBulletRow("3", "Perfil exclusivo Gree YAN1F1 ativo (38 kHz). Mantenha o visor do aparelho desobstruído.")
                }

                Spacer(modifier = Modifier.height(18.dp))

                FluentAccentButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Entendi",
                        color = FluentColors.AccentTextOnFill,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AimBulletRow(step: String, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        FluentKeycapBadge(text = step, textColor = FluentColors.AccentDefault)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = FluentColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun LineOfSightWarningDialog(
    onCancel: () -> Unit,
    onConfirmStart: () -> Unit
) {
    Dialog(onDismissRequest = onCancel) {
        FluentAcrylicSurface(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(FluentGeometry.RadiusControl))
                            .background(FluentColors.AccentSubtleBg)
                            .border(
                                1.dp,
                                FluentColors.AccentDefault.copy(alpha = 0.4f),
                                RoundedCornerShape(FluentGeometry.RadiusControl)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = FluentAcIcons.TargetAim,
                            contentDescription = "Aviso de linha de visada IR",
                            tint = FluentColors.AccentDefault,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Posicione o Smartphone",
                        color = FluentColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "O Ciclo Inteligente alterna automaticamente entre Frio e Ventilação usando o emissor infravermelho (IR) com a tela bloqueada.",
                    color = FluentColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AimBulletRow("1", "Mantenha a borda superior do Redmi Note 13 Pro apontada para o ar-condicionado Gree (YAN1F1).")
                    AimBulletRow("2", "Evite cobrir o topo do celular durante a noite e conecte ao carregador se desejar ciclos longos.")
                    AimBulletRow("3", "Cada troca envia o comando IR 2x para máxima confiabilidade de recepção.")
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FluentPushButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Cancelar",
                            color = FluentColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    FluentAccentButton(
                        onClick = onConfirmStart,
                        modifier = Modifier.weight(1.25f)
                    ) {
                        Icon(
                            imageVector = FluentAcIcons.Play,
                            contentDescription = null,
                            tint = FluentColors.AccentTextOnFill,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Iniciar Ciclo",
                            color = FluentColors.AccentTextOnFill,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CreateCustomPresetDialog(
    currentConfig: CycleConfig,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var presetName by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val previewSummary = CustomCyclePreset(id = "preview", name = "", config = currentConfig).summaryLabel()
    val inputShape = RoundedCornerShape(FluentGeometry.RadiusControl)

    Dialog(onDismissRequest = onDismiss) {
        FluentAcrylicSurface(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(FluentGeometry.RadiusControl))
                            .background(FluentColors.AccentSubtleBg)
                            .border(
                                1.dp,
                                FluentColors.AccentDefault.copy(alpha = 0.4f),
                                RoundedCornerShape(FluentGeometry.RadiusControl)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = FluentAcIcons.BookmarkPlus,
                            contentDescription = "Salvar preset personalizado",
                            tint = FluentColors.AccentDefault,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Salvar Preset Personalizado",
                        color = FluentColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Nome do Preset",
                    color = FluentColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(inputShape)
                        .background(FluentColors.MicaAlt, inputShape)
                        .border(
                            width = 1.dp,
                            color = if (showError) FluentColors.SemanticAgain else FluentColors.StrokeControlBottom,
                            shape = inputShape
                        )
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (presetName.isEmpty()) {
                        Text(
                            text = "Ex: Noite Fria Crianças, Verão Suave...",
                            color = FluentColors.TextDisabled,
                            fontSize = 12.sp
                        )
                    }
                    BasicTextField(
                        value = presetName,
                        onValueChange = { raw ->
                            presetName = raw.take(32)
                            if (showError && presetName.isNotBlank()) showError = false
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 13.sp,
                            color = FluentColors.TextPrimary
                        ),
                        cursorBrush = SolidColor(FluentColors.AccentDefault),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (showError) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Digite um nome curto para identificar o preset.",
                        color = FluentColors.SemanticAgain,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(FluentGeometry.RadiusControl))
                        .background(FluentColors.ControlFillRest)
                        .border(1.dp, FluentColors.StrokeCard, RoundedCornerShape(FluentGeometry.RadiusControl))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "CONFIGURAÇÃO A SER SALVA",
                        color = FluentColors.TextTertiary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = previewSummary,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = FluentColors.AccentDefault,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Text(
                        text = if (currentConfig.dimAcLedAtNight) "LED do AC apagado à noite" else "LED do AC mantido aceso",
                        color = FluentColors.TextTertiary,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FluentPushButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Cancelar",
                            color = FluentColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    FluentAccentButton(
                        onClick = {
                            val trimmed = presetName.trim()
                            if (trimmed.isEmpty()) {
                                showError = true
                            } else {
                                onSave(trimmed)
                            }
                        },
                        modifier = Modifier.weight(1.25f)
                    ) {
                        Text(
                            text = "Salvar Preset",
                            color = FluentColors.AccentTextOnFill,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
