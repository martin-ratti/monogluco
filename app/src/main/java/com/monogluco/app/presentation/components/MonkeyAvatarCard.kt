package com.monogluco.app.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.monogluco.app.domain.model.MonkeyMood
import com.monogluco.app.presentation.theme.DangerRed
import com.monogluco.app.presentation.theme.DoseRose
import com.monogluco.app.presentation.theme.MonkeyBlush
import com.monogluco.app.presentation.theme.MonkeyBrown
import com.monogluco.app.presentation.theme.MonkeyBrownDark
import com.monogluco.app.presentation.theme.MonkeyCream
import com.monogluco.app.presentation.theme.RoseOutline
import com.monogluco.app.presentation.theme.RosePrimary
import com.monogluco.app.presentation.theme.RosePrimaryDark
import com.monogluco.app.presentation.theme.RoseTextPrimary
import com.monogluco.app.presentation.theme.SafeGreen
import com.monogluco.app.presentation.theme.WarningAmber

@Composable
fun MonkeyAvatarCard(
    mood: MonkeyMood,
    message: String,
    isVoiceMuted: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
    showVoiceControl: Boolean = true
) {
    val gradientColors = when (mood) {
        MonkeyMood.IDLE -> listOf(Color(0xFFFFDCE9), Color(0xFFFFF4F8))
        MonkeyMood.HAPPY_IN_RANGE -> listOf(Color(0xFFD6F9E8), Color(0xFFF1FDF7))
        MonkeyMood.SPEAKING_DOSE -> listOf(Color(0xFFFFD4E5), Color(0xFFFFF1F6))
        MonkeyMood.HYPO_ALERT -> listOf(Color(0xFFFFD8D8), Color(0xFFFFF2F2))
        MonkeyMood.STACKING_WARNING, MonkeyMood.TYPO_BLOCKED ->
            listOf(Color(0xFFFFE9C2), Color(0xFFFFF9EB))
    }

    val accentColor = when (mood) {
        MonkeyMood.IDLE -> RosePrimary
        MonkeyMood.HAPPY_IN_RANGE -> SafeGreen
        MonkeyMood.SPEAKING_DOSE -> DoseRose
        MonkeyMood.HYPO_ALERT -> DangerRed
        MonkeyMood.STACKING_WARNING, MonkeyMood.TYPO_BLOCKED -> WarningAmber
    }

    val moodBadge = when (mood) {
        MonkeyMood.IDLE -> "Tu monito te acompaña"
        MonkeyMood.HAPPY_IN_RANGE -> "¡En tu rango!"
        MonkeyMood.SPEAKING_DOSE -> "Cálculo listo"
        MonkeyMood.HYPO_ALERT -> "Alerta hipoglucemia"
        MonkeyMood.STACKING_WARNING -> "Atención de seguridad"
        MonkeyMood.TYPO_BLOCKED -> "Revisar número"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = gradientColors))
                .padding(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.8f)
                    ) {
                        Text(
                            text = moodBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    if (showVoiceControl) {
                        Surface(
                            onClick = onToggleMute,
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, RoseOutline.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isVoiceMuted) {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    },
                                    contentDescription = "Alternar voz del monito",
                                    tint = RosePrimaryDark,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isVoiceMuted) "Sin voz" else "Voz pronto",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RosePrimaryDark
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonkeyFaceCanvas(
                        mood = mood,
                        accentColor = accentColor,
                        modifier = Modifier.size(94.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(
                            topStart = 8.dp,
                            topEnd = 20.dp,
                            bottomEnd = 20.dp,
                            bottomStart = 20.dp
                        ),
                        color = Color.White.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.14f))
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = RoseTextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonkeyFaceCanvas(
    mood: MonkeyMood,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "monkeyIdle")

    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobOffset"
    )

    val talkPulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 340, easing = FastOutSlowInEasing),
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
        animationSpec = tween(durationMillis = 200),
        label = "mouthOpenness"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.78f))
            .padding(3.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(84.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f + 3f + bobOffset

            val headRadius = w * 0.34f
            val earRadius = w * 0.14f

            // Orejas
            drawCircle(color = MonkeyBrown, radius = earRadius, center = Offset(cx - headRadius * 0.94f, cy))
            drawCircle(color = MonkeyCream, radius = earRadius * 0.62f, center = Offset(cx - headRadius * 0.94f, cy))
            drawCircle(color = MonkeyBrown, radius = earRadius, center = Offset(cx + headRadius * 0.94f, cy))
            drawCircle(color = MonkeyCream, radius = earRadius * 0.62f, center = Offset(cx + headRadius * 0.94f, cy))

            // Cabeza
            drawCircle(color = MonkeyBrown, radius = headRadius, center = Offset(cx, cy))

            // Moñito rosa arriba de la orejita izquierda
            val bowX = cx - headRadius * 0.56f
            val bowY = cy - headRadius * 0.74f
            drawCircle(color = RosePrimary, radius = headRadius * 0.19f, center = Offset(bowX - 7f, bowY))
            drawCircle(color = RosePrimary, radius = headRadius * 0.19f, center = Offset(bowX + 7f, bowY - 2f))
            drawCircle(color = Color(0xFFFFB3CE), radius = headRadius * 0.11f, center = Offset(bowX, bowY - 1f))

            // Parte superior clara de la cara
            val eyeAreaRadius = headRadius * 0.46f
            drawCircle(color = MonkeyCream, radius = eyeAreaRadius, center = Offset(cx - headRadius * 0.28f, cy - headRadius * 0.11f))
            drawCircle(color = MonkeyCream, radius = eyeAreaRadius, center = Offset(cx + headRadius * 0.28f, cy - headRadius * 0.11f))

            // Hocico
            drawOval(
                color = MonkeyCream,
                topLeft = Offset(cx - headRadius * 0.72f, cy - headRadius * 0.02f),
                size = Size(headRadius * 1.44f, headRadius * 0.96f)
            )

            // Cachetitos rosados siempre tiernos
            val blushAlpha = if (mood == MonkeyMood.HAPPY_IN_RANGE) 0.7f else 0.45f
            drawOval(
                color = MonkeyBlush.copy(alpha = blushAlpha),
                topLeft = Offset(cx - headRadius * 0.62f, cy + headRadius * 0.14f),
                size = Size(headRadius * 0.30f, headRadius * 0.18f)
            )
            drawOval(
                color = MonkeyBlush.copy(alpha = blushAlpha),
                topLeft = Offset(cx + headRadius * 0.32f, cy + headRadius * 0.14f),
                size = Size(headRadius * 0.30f, headRadius * 0.18f)
            )

            // Ojos
            val eyeOffsetX = headRadius * 0.30f
            val eyeY = cy - headRadius * 0.15f
            val eyeRadius = headRadius * 0.145f

            if (mood == MonkeyMood.HAPPY_IN_RANGE) {
                val leftArc = Path().apply {
                    moveTo(cx - eyeOffsetX - eyeRadius, eyeY + 2f)
                    quadraticTo(cx - eyeOffsetX, eyeY - eyeRadius * 1.35f, cx - eyeOffsetX + eyeRadius, eyeY + 2f)
                }
                val rightArc = Path().apply {
                    moveTo(cx + eyeOffsetX - eyeRadius, eyeY + 2f)
                    quadraticTo(cx + eyeOffsetX, eyeY - eyeRadius * 1.35f, cx + eyeOffsetX + eyeRadius, eyeY + 2f)
                }
                drawPath(leftArc, color = MonkeyBrownDark, style = Stroke(width = 4.6f, cap = StrokeCap.Round))
                drawPath(rightArc, color = MonkeyBrownDark, style = Stroke(width = 4.6f, cap = StrokeCap.Round))
            } else {
                drawCircle(color = Color(0xFF2B1520), radius = eyeRadius, center = Offset(cx - eyeOffsetX, eyeY))
                drawCircle(color = Color(0xFF2B1520), radius = eyeRadius, center = Offset(cx + eyeOffsetX, eyeY))
                // Doble brillo kawaii
                drawCircle(color = Color.White, radius = eyeRadius * 0.38f, center = Offset(cx - eyeOffsetX + 2.5f, eyeY - 2.5f))
                drawCircle(color = Color.White, radius = eyeRadius * 0.18f, center = Offset(cx - eyeOffsetX - 2f, eyeY + 2.5f))
                drawCircle(color = Color.White, radius = eyeRadius * 0.38f, center = Offset(cx + eyeOffsetX + 2.5f, eyeY - 2.5f))
                drawCircle(color = Color.White, radius = eyeRadius * 0.18f, center = Offset(cx + eyeOffsetX - 2f, eyeY + 2.5f))

                if (mood == MonkeyMood.HYPO_ALERT || mood == MonkeyMood.STACKING_WARNING) {
                    drawLine(
                        color = MonkeyBrownDark,
                        start = Offset(cx - eyeOffsetX - eyeRadius, eyeY - eyeRadius * 1.35f),
                        end = Offset(cx - eyeOffsetX + eyeRadius, eyeY - eyeRadius * 1.95f),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = MonkeyBrownDark,
                        start = Offset(cx + eyeOffsetX - eyeRadius, eyeY - eyeRadius * 1.95f),
                        end = Offset(cx + eyeOffsetX + eyeRadius, eyeY - eyeRadius * 1.35f),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Naricita
            drawCircle(color = MonkeyBrownDark, radius = 2.4f, center = Offset(cx - 4.5f, cy + headRadius * 0.14f))
            drawCircle(color = MonkeyBrownDark, radius = 2.4f, center = Offset(cx + 4.5f, cy + headRadius * 0.14f))

            // Boca
            val mouthY = cy + headRadius * 0.42f
            when (mood) {
                MonkeyMood.HYPO_ALERT -> {
                    drawOval(
                        color = Color(0xFF8C1D2E),
                        topLeft = Offset(cx - headRadius * 0.18f, mouthY - 4f),
                        size = Size(headRadius * 0.36f, headRadius * (0.14f + 0.16f * mouthOpenness))
                    )
                }
                MonkeyMood.TYPO_BLOCKED -> {
                    drawCircle(
                        color = MonkeyBrownDark,
                        radius = headRadius * 0.14f,
                        center = Offset(cx, mouthY + 2f),
                        style = Stroke(width = 4.4f)
                    )
                }
                MonkeyMood.SPEAKING_DOSE -> {
                    val openHeight = headRadius * (0.12f + 0.22f * mouthOpenness)
                    drawOval(
                        color = MonkeyBrownDark,
                        topLeft = Offset(cx - headRadius * 0.23f, mouthY - openHeight / 2f),
                        size = Size(headRadius * 0.46f, openHeight)
                    )
                }
                MonkeyMood.STACKING_WARNING -> {
                    drawLine(
                        color = MonkeyBrownDark,
                        start = Offset(cx - headRadius * 0.22f, mouthY),
                        end = Offset(cx + headRadius * 0.22f, mouthY - 2.5f),
                        strokeWidth = 4.4f,
                        cap = StrokeCap.Round
                    )
                }
                MonkeyMood.IDLE, MonkeyMood.HAPPY_IN_RANGE -> {
                    val smileDepth = if (mood == MonkeyMood.HAPPY_IN_RANGE) headRadius * 0.34f else headRadius * 0.22f
                    val smilePath = Path().apply {
                        moveTo(cx - headRadius * 0.28f, mouthY - 2f)
                        quadraticTo(cx, mouthY + smileDepth, cx + headRadius * 0.28f, mouthY - 2f)
                    }
                    drawPath(
                        path = smilePath,
                        color = MonkeyBrownDark,
                        style = Stroke(width = 4.6f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}
