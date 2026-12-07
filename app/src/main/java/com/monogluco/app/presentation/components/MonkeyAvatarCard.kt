package com.monogluco.app.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.monogluco.app.domain.model.MonkeyMood
import com.monogluco.app.presentation.theme.BananaAmberLight
import com.monogluco.app.presentation.theme.DangerRed
import com.monogluco.app.presentation.theme.DangerRedContainer
import com.monogluco.app.presentation.theme.DoseBlue
import com.monogluco.app.presentation.theme.DoseBlueContainer
import com.monogluco.app.presentation.theme.MonkeyBrown
import com.monogluco.app.presentation.theme.MonkeyBrownDark
import com.monogluco.app.presentation.theme.MonkeyCream
import com.monogluco.app.presentation.theme.SafeGreen
import com.monogluco.app.presentation.theme.SafeGreenContainer
import com.monogluco.app.presentation.theme.WarningAmber
import com.monogluco.app.presentation.theme.WarningAmberContainer

@Composable
fun MonkeyAvatarCard(
    mood: MonkeyMood,
    message: String,
    isVoiceMuted: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when (mood) {
        MonkeyMood.IDLE -> BananaAmberLight
        MonkeyMood.HAPPY_IN_RANGE -> SafeGreenContainer
        MonkeyMood.SPEAKING_DOSE -> DoseBlueContainer
        MonkeyMood.HYPO_ALERT -> DangerRedContainer
        MonkeyMood.STACKING_WARNING -> WarningAmberContainer
        MonkeyMood.TYPO_BLOCKED -> WarningAmberContainer
    }

    val accentColor = when (mood) {
        MonkeyMood.IDLE -> MonkeyBrown
        MonkeyMood.HAPPY_IN_RANGE -> SafeGreen
        MonkeyMood.SPEAKING_DOSE -> DoseBlue
        MonkeyMood.HYPO_ALERT -> DangerRed
        MonkeyMood.STACKING_WARNING -> WarningAmber
        MonkeyMood.TYPO_BLOCKED -> WarningAmber
    }

    val moodBadge = when (mood) {
        MonkeyMood.IDLE -> "Listo para ayudar"
        MonkeyMood.HAPPY_IN_RANGE -> "¡En rango!"
        MonkeyMood.SPEAKING_DOSE -> "Cálculo listo"
        MonkeyMood.HYPO_ALERT -> "Alerta hipoglucemia"
        MonkeyMood.STACKING_WARNING -> "Atención de seguridad"
        MonkeyMood.TYPO_BLOCKED -> "Revisar número"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accentColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = moodBadge,
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor
                    )
                }

                AssistChip(
                    onClick = onToggleMute,
                    label = {
                        Text(
                            text = if (isVoiceMuted) "Voz silenciada" else "Voz (próximamente)",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isVoiceMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = "Alternar voz del monito",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = Color.White.copy(alpha = 0.7f),
                        labelColor = MonkeyBrownDark,
                        leadingIconContentColor = MonkeyBrownDark
                    ),
                    border = null
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonkeyFaceCanvas(
                    mood = mood,
                    modifier = Modifier.size(92.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp))
                        .background(Color.White.copy(alpha = 0.92f))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color(0xFF231A12)
                    )
                }
            }
        }
    }
}

@Composable
private fun MonkeyFaceCanvas(
    mood: MonkeyMood,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "monkeyIdle")

    // Movimiento suave de respiración / rebote
    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobOffset"
    )

    // Animación de boca hablando cuando comunica dosis o alerta
    val talkPulse by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "talkPulse"
    )

    val mouthOpenness by animateFloatAsState(
        targetValue = when (mood) {
            MonkeyMood.SPEAKING_DOSE, MonkeyMood.HYPO_ALERT -> talkPulse
            MonkeyMood.TYPO_BLOCKED -> 0.85f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 220),
        label = "mouthOpenness"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(84.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f + bobOffset

            val headRadius = w * 0.34f
            val earRadius = w * 0.14f

            // Orejas
            drawCircle(color = MonkeyBrown, radius = earRadius, center = Offset(cx - headRadius * 0.95f, cy))
            drawCircle(color = MonkeyCream, radius = earRadius * 0.62f, center = Offset(cx - headRadius * 0.95f, cy))
            drawCircle(color = MonkeyBrown, radius = earRadius, center = Offset(cx + headRadius * 0.95f, cy))
            drawCircle(color = MonkeyCream, radius = earRadius * 0.62f, center = Offset(cx + headRadius * 0.95f, cy))

            // Cabeza
            drawCircle(color = MonkeyBrown, radius = headRadius, center = Offset(cx, cy))

            // Parte superior clara de la cara (dos óvalos solapados)
            val eyeAreaRadius = headRadius * 0.45f
            drawCircle(color = MonkeyCream, radius = eyeAreaRadius, center = Offset(cx - headRadius * 0.28f, cy - headRadius * 0.12f))
            drawCircle(color = MonkeyCream, radius = eyeAreaRadius, center = Offset(cx + headRadius * 0.28f, cy - headRadius * 0.12f))

            // Hocico
            drawOval(
                color = MonkeyCream,
                topLeft = Offset(cx - headRadius * 0.72f, cy - headRadius * 0.02f),
                size = Size(headRadius * 1.44f, headRadius * 0.96f)
            )

            // Mejillas sonrojadas si está feliz
            if (mood == MonkeyMood.HAPPY_IN_RANGE) {
                drawCircle(
                    color = Color(0xFFFF8A80).copy(alpha = 0.45f),
                    radius = headRadius * 0.18f,
                    center = Offset(cx - headRadius * 0.48f, cy + headRadius * 0.24f)
                )
                drawCircle(
                    color = Color(0xFFFF8A80).copy(alpha = 0.45f),
                    radius = headRadius * 0.18f,
                    center = Offset(cx + headRadius * 0.48f, cy + headRadius * 0.24f)
                )
            }

            // Ojos
            val eyeOffsetX = headRadius * 0.30f
            val eyeY = cy - headRadius * 0.16f
            val eyeRadius = headRadius * 0.13f

            if (mood == MonkeyMood.HAPPY_IN_RANGE) {
                // Ojos felices en arco ^ ^
                val leftArc = Path().apply {
                    moveTo(cx - eyeOffsetX - eyeRadius, eyeY + 2f)
                    quadraticTo(cx - eyeOffsetX, eyeY - eyeRadius * 1.3f, cx - eyeOffsetX + eyeRadius, eyeY + 2f)
                }
                val rightArc = Path().apply {
                    moveTo(cx + eyeOffsetX - eyeRadius, eyeY + 2f)
                    quadraticTo(cx + eyeOffsetX, eyeY - eyeRadius * 1.3f, cx + eyeOffsetX + eyeRadius, eyeY + 2f)
                }
                drawPath(leftArc, color = MonkeyBrownDark, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                drawPath(rightArc, color = MonkeyBrownDark, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
            } else {
                drawCircle(color = Color(0xFF23160C), radius = eyeRadius, center = Offset(cx - eyeOffsetX, eyeY))
                drawCircle(color = Color(0xFF23160C), radius = eyeRadius, center = Offset(cx + eyeOffsetX, eyeY))
                // Brillo
                drawCircle(color = Color.White, radius = eyeRadius * 0.35f, center = Offset(cx - eyeOffsetX + 2f, eyeY - 2f))
                drawCircle(color = Color.White, radius = eyeRadius * 0.35f, center = Offset(cx + eyeOffsetX + 2f, eyeY - 2f))

                // Cejas de preocupación si hay alerta
                if (mood == MonkeyMood.HYPO_ALERT || mood == MonkeyMood.STACKING_WARNING) {
                    drawLine(
                        color = MonkeyBrownDark,
                        start = Offset(cx - eyeOffsetX - eyeRadius, eyeY - eyeRadius * 1.4f),
                        end = Offset(cx - eyeOffsetX + eyeRadius, eyeY - eyeRadius * 2.0f),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = MonkeyBrownDark,
                        start = Offset(cx + eyeOffsetX - eyeRadius, eyeY - eyeRadius * 2.0f),
                        end = Offset(cx + eyeOffsetX + eyeRadius, eyeY - eyeRadius * 1.4f),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Naricita (dos puntitos)
            drawCircle(color = MonkeyBrownDark, radius = 2.6f, center = Offset(cx - 5f, cy + headRadius * 0.14f))
            drawCircle(color = MonkeyBrownDark, radius = 2.6f, center = Offset(cx + 5f, cy + headRadius * 0.14f))

            // Boca según estado
            val mouthY = cy + headRadius * 0.42f
            when (mood) {
                MonkeyMood.HYPO_ALERT -> {
                    // Boca preocupada abierta / ondulada
                    drawOval(
                        color = Color(0xFF7A2020),
                        topLeft = Offset(cx - headRadius * 0.18f, mouthY - 4f),
                        size = Size(headRadius * 0.36f, headRadius * (0.14f + 0.16f * mouthOpenness))
                    )
                }
                MonkeyMood.TYPO_BLOCKED -> {
                    // Boca en "O" de sorpresa
                    drawCircle(
                        color = MonkeyBrownDark,
                        radius = headRadius * 0.14f,
                        center = Offset(cx, mouthY + 2f),
                        style = Stroke(width = 4.5f)
                    )
                }
                MonkeyMood.SPEAKING_DOSE -> {
                    // Boca hablando animada
                    val openHeight = headRadius * (0.12f + 0.22f * mouthOpenness)
                    drawOval(
                        color = MonkeyBrownDark,
                        topLeft = Offset(cx - headRadius * 0.24f, mouthY - openHeight / 2f),
                        size = Size(headRadius * 0.48f, openHeight)
                    )
                }
                MonkeyMood.STACKING_WARNING -> {
                    // Línea pensativa / neutra
                    drawLine(
                        color = MonkeyBrownDark,
                        start = Offset(cx - headRadius * 0.24f, mouthY),
                        end = Offset(cx + headRadius * 0.24f, mouthY - 3f),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                }
                MonkeyMood.IDLE, MonkeyMood.HAPPY_IN_RANGE -> {
                    val smileDepth = if (mood == MonkeyMood.HAPPY_IN_RANGE) headRadius * 0.34f else headRadius * 0.22f
                    val smilePath = Path().apply {
                        moveTo(cx - headRadius * 0.30f, mouthY - 2f)
                        quadraticTo(cx, mouthY + smileDepth, cx + headRadius * 0.30f, mouthY - 2f)
                    }
                    drawPath(
                        path = smilePath,
                        color = MonkeyBrownDark,
                        style = Stroke(width = 4.8f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}
