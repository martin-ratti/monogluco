package com.monogluco.app.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.monogluco.app.domain.model.MonkeyMood
import com.monogluco.app.presentation.theme.CalmPlum
import com.monogluco.app.presentation.theme.DangerRed
import com.monogluco.app.presentation.theme.DoseRose
import com.monogluco.app.presentation.theme.LocalIsDarkTheme
import com.monogluco.app.presentation.theme.MonkeyBrown
import com.monogluco.app.presentation.theme.MonkeyBrownDark
import com.monogluco.app.presentation.theme.MonkeyCream
import com.monogluco.app.presentation.theme.RoseBright
import com.monogluco.app.presentation.theme.RoseOutline
import com.monogluco.app.presentation.theme.RosePrimary
import com.monogluco.app.presentation.theme.RosePrimaryDark
import com.monogluco.app.presentation.theme.SafeGreen
import com.monogluco.app.presentation.theme.WarningAmber

@Composable
fun MonkeyAvatarCard(
    mood: MonkeyMood,
    message: String,
    isVoiceMuted: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
    showVoiceControl: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current

    val gradientColors = if (isDark) {
        when (mood) {
            MonkeyMood.IDLE, MonkeyMood.SPEAKING_DOSE ->
                listOf(Color(0xFF3A1D2B), Color(0xFF281620))
            MonkeyMood.HAPPY_IN_RANGE ->
                listOf(Color(0xFF133B2B), Color(0xFF1A2923))
            MonkeyMood.CALM_SLIGHTLY_HIGH ->
                listOf(Color(0xFF341F3D), Color(0xFF251A2B))
            MonkeyMood.HYPO_ALERT ->
                listOf(Color(0xFF47181D), Color(0xFF2B1518))
            MonkeyMood.STACKING_WARNING, MonkeyMood.TYPO_BLOCKED ->
                listOf(Color(0xFF422C12), Color(0xFF2B2015))
        }
    } else {
        when (mood) {
            MonkeyMood.IDLE -> listOf(Color(0xFFFFDCE9), Color(0xFFFFF4F8))
            MonkeyMood.HAPPY_IN_RANGE -> listOf(Color(0xFFD6F9E8), Color(0xFFF1FDF7))
            MonkeyMood.CALM_SLIGHTLY_HIGH -> listOf(Color(0xFFF3E5F5), Color(0xFFFFF7FC))
            MonkeyMood.SPEAKING_DOSE -> listOf(Color(0xFFFFD4E5), Color(0xFFFFF1F6))
            MonkeyMood.HYPO_ALERT -> listOf(Color(0xFFFFD8D8), Color(0xFFFFF2F2))
            MonkeyMood.STACKING_WARNING, MonkeyMood.TYPO_BLOCKED ->
                listOf(Color(0xFFFFE9C2), Color(0xFFFFF9EB))
        }
    }

    val accentColor = if (isDark) {
        when (mood) {
            MonkeyMood.IDLE, MonkeyMood.SPEAKING_DOSE -> RoseBright
            MonkeyMood.HAPPY_IN_RANGE -> Color(0xFF6EE7B7)
            MonkeyMood.CALM_SLIGHTLY_HIGH -> Color(0xFFCE93D8)
            MonkeyMood.HYPO_ALERT -> Color(0xFFFF8A80)
            MonkeyMood.STACKING_WARNING, MonkeyMood.TYPO_BLOCKED -> Color(0xFFFFB74D)
        }
    } else {
        when (mood) {
            MonkeyMood.IDLE -> RosePrimary
            MonkeyMood.HAPPY_IN_RANGE -> SafeGreen
            MonkeyMood.CALM_SLIGHTLY_HIGH -> CalmPlum
            MonkeyMood.SPEAKING_DOSE -> DoseRose
            MonkeyMood.HYPO_ALERT -> DangerRed
            MonkeyMood.STACKING_WARNING, MonkeyMood.TYPO_BLOCKED -> WarningAmber
        }
    }

    val bubbleSurface = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    val badgeSurface = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)

    val moodBadge = when (mood) {
        MonkeyMood.IDLE -> "Acá estoy con vos"
        MonkeyMood.HAPPY_IN_RANGE -> "¡Estás impecable!"
        MonkeyMood.CALM_SLIGHTLY_HIGH -> "Apenitas arriba · 0 U"
        MonkeyMood.SPEAKING_DOSE -> "Esto te toca ahora"
        MonkeyMood.HYPO_ALERT -> "¡Cuidate! Glucosa baja"
        MonkeyMood.STACKING_WARNING -> "Atención con la dosis"
        MonkeyMood.TYPO_BLOCKED -> "Revisá ese número"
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
                        color = badgeSurface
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
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isVoiceMuted) "Sin voz" else "Voz pronto",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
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
                    MaleMonkeyFaceCanvas(
                        mood = mood,
                        moodDescription = moodBadge,
                        messageKey = message,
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
                        color = bubbleSurface,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.18f))
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MaleMonkeyFaceCanvas(
    mood: MonkeyMood,
    moodDescription: String,
    messageKey: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    // Animación finita de habla: solo corre ~750ms cuando cambia el mensaje y luego 0 costo en idle
    val speechMouthAnim = remember { Animatable(0f) }
    LaunchedEffect(messageKey, mood) {
        if (mood == MonkeyMood.SPEAKING_DOSE || mood == MonkeyMood.HYPO_ALERT) {
            repeat(3) {
                speechMouthAnim.animateTo(1f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
                speechMouthAnim.animateTo(0.2f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
            }
            speechMouthAnim.animateTo(0f, tween(durationMillis = 140))
        } else {
            speechMouthAnim.snapTo(0f)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "monkeyIdle")

    // Sin 'by': se lee únicamente dentro del bloque Canvas (fase Draw -> 0 recomposiciones por frame)
    val bobOffsetState = infiniteTransition.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobOffset"
    )

    Box(
        modifier = modifier
            .semantics { contentDescription = "Avatar del monito: $moodDescription" }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
            .padding(3.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(84.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f + 2f + bobOffsetState.value
            val mouthOpenness = speechMouthAnim.value
            val isSpeakingBurst = mouthOpenness > 0.02f

            val headRadius = w * 0.32f
            val earRadius = w * 0.13f

            // Hombros / cuellito deportivo de buzo masculino en la base
            drawOval(
                color = Color(0xFF3E2723),
                topLeft = Offset(cx - headRadius * 0.95f, cy + headRadius * 0.72f),
                size = Size(headRadius * 1.90f, headRadius * 0.95f)
            )
            // Detalle cuello en V suave
            val collarPath = Path().apply {
                moveTo(cx - headRadius * 0.30f, cy + headRadius * 0.78f)
                lineTo(cx, cy + headRadius * 1.12f)
                lineTo(cx + headRadius * 0.30f, cy + headRadius * 0.78f)
            }
            drawPath(
                path = collarPath,
                color = Color.White.copy(alpha = 0.75f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
            )

            // Orejas
            drawCircle(color = MonkeyBrown, radius = earRadius, center = Offset(cx - headRadius * 0.95f, cy))
            drawCircle(color = MonkeyCream, radius = earRadius * 0.60f, center = Offset(cx - headRadius * 0.95f, cy))
            drawCircle(color = MonkeyBrown, radius = earRadius, center = Offset(cx + headRadius * 0.95f, cy))
            drawCircle(color = MonkeyCream, radius = earRadius * 0.60f, center = Offset(cx + headRadius * 0.95f, cy))

            // Jopito / mechón de pelo masculino canchero arriba
            val tuftPath = Path().apply {
                moveTo(cx - headRadius * 0.28f, cy - headRadius * 0.82f)
                quadraticTo(cx - headRadius * 0.18f, cy - headRadius * 1.38f, cx + headRadius * 0.08f, cy - headRadius * 0.98f)
                quadraticTo(cx + headRadius * 0.30f, cy - headRadius * 1.30f, cx + headRadius * 0.32f, cy - headRadius * 0.78f)
                close()
            }
            drawPath(path = tuftPath, color = MonkeyBrownDark)

            // Cabeza
            drawCircle(color = MonkeyBrown, radius = headRadius, center = Offset(cx, cy))

            // Parte superior clara de la cara
            val eyeAreaRadius = headRadius * 0.45f
            drawCircle(color = MonkeyCream, radius = eyeAreaRadius, center = Offset(cx - headRadius * 0.28f, cy - headRadius * 0.11f))
            drawCircle(color = MonkeyCream, radius = eyeAreaRadius, center = Offset(cx + headRadius * 0.28f, cy - headRadius * 0.11f))

            // Hocico
            drawOval(
                color = MonkeyCream,
                topLeft = Offset(cx - headRadius * 0.72f, cy - headRadius * 0.02f),
                size = Size(headRadius * 1.44f, headRadius * 0.94f)
            )

            // Ojos + cejas masculinas expresivas
            val eyeOffsetX = headRadius * 0.30f
            val eyeY = cy - headRadius * 0.14f
            val eyeRadius = headRadius * 0.135f

            when (mood) {
                MonkeyMood.HAPPY_IN_RANGE -> {
                    // Ojos felices arqueados y cejas alegres levantadas
                    val leftArc = Path().apply {
                        moveTo(cx - eyeOffsetX - eyeRadius, eyeY + 2f)
                        quadraticTo(cx - eyeOffsetX, eyeY - eyeRadius * 1.3f, cx - eyeOffsetX + eyeRadius, eyeY + 2f)
                    }
                    val rightArc = Path().apply {
                        moveTo(cx + eyeOffsetX - eyeRadius, eyeY + 2f)
                        quadraticTo(cx + eyeOffsetX, eyeY - eyeRadius * 1.3f, cx + eyeOffsetX + eyeRadius, eyeY + 2f)
                    }
                    drawPath(leftArc, color = MonkeyBrownDark, style = Stroke(width = 4.6f, cap = StrokeCap.Round))
                    drawPath(rightArc, color = MonkeyBrownDark, style = Stroke(width = 4.6f, cap = StrokeCap.Round))
                    // Cejas alegres
                    drawLine(
                        color = MonkeyBrownDark,
                        start = Offset(cx - eyeOffsetX - eyeRadius, eyeY - eyeRadius * 1.65f),
                        end = Offset(cx - eyeOffsetX + eyeRadius, eyeY - eyeRadius * 1.9f),
                        strokeWidth = 3.8f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = MonkeyBrownDark,
                        start = Offset(cx + eyeOffsetX - eyeRadius, eyeY - eyeRadius * 1.9f),
                        end = Offset(cx + eyeOffsetX + eyeRadius, eyeY - eyeRadius * 1.65f),
                        strokeWidth = 3.8f,
                        cap = StrokeCap.Round
                    )
                }

                else -> {
                    drawCircle(color = Color(0xFF231510), radius = eyeRadius, center = Offset(cx - eyeOffsetX, eyeY))
                    drawCircle(color = Color(0xFF231510), radius = eyeRadius, center = Offset(cx + eyeOffsetX, eyeY))
                    drawCircle(color = Color.White, radius = eyeRadius * 0.34f, center = Offset(cx - eyeOffsetX + 2f, eyeY - 2f))
                    drawCircle(color = Color.White, radius = eyeRadius * 0.34f, center = Offset(cx + eyeOffsetX + 2f, eyeY - 2f))

                    when (mood) {
                        MonkeyMood.HYPO_ALERT, MonkeyMood.STACKING_WARNING -> {
                            // Cejas preocupadas
                            drawLine(
                                color = MonkeyBrownDark,
                                start = Offset(cx - eyeOffsetX - eyeRadius, eyeY - eyeRadius * 1.35f),
                                end = Offset(cx - eyeOffsetX + eyeRadius, eyeY - eyeRadius * 1.95f),
                                strokeWidth = 4.2f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = MonkeyBrownDark,
                                start = Offset(cx + eyeOffsetX - eyeRadius, eyeY - eyeRadius * 1.95f),
                                end = Offset(cx + eyeOffsetX + eyeRadius, eyeY - eyeRadius * 1.35f),
                                strokeWidth = 4.2f,
                                cap = StrokeCap.Round
                            )
                        }
                        MonkeyMood.TYPO_BLOCKED -> {
                            // Una ceja levantada de duda
                            drawLine(
                                color = MonkeyBrownDark,
                                start = Offset(cx - eyeOffsetX - eyeRadius, eyeY - eyeRadius * 1.5f),
                                end = Offset(cx - eyeOffsetX + eyeRadius, eyeY - eyeRadius * 1.5f),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = MonkeyBrownDark,
                                start = Offset(cx + eyeOffsetX - eyeRadius, eyeY - eyeRadius * 2.0f),
                                end = Offset(cx + eyeOffsetX + eyeRadius, eyeY - eyeRadius * 1.75f),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                        }
                        else -> {
                            // Cejas masculinas relajadas y seguras
                            drawLine(
                                color = MonkeyBrownDark,
                                start = Offset(cx - eyeOffsetX - eyeRadius, eyeY - eyeRadius * 1.65f),
                                end = Offset(cx - eyeOffsetX + eyeRadius, eyeY - eyeRadius * 1.75f),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = MonkeyBrownDark,
                                start = Offset(cx + eyeOffsetX - eyeRadius, eyeY - eyeRadius * 1.75f),
                                end = Offset(cx + eyeOffsetX + eyeRadius, eyeY - eyeRadius * 1.65f),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            // Naricita
            drawCircle(color = MonkeyBrownDark, radius = 2.4f, center = Offset(cx - 4.5f, cy + headRadius * 0.14f))
            drawCircle(color = MonkeyBrownDark, radius = 2.4f, center = Offset(cx + 4.5f, cy + headRadius * 0.14f))

            // Boca 100% congruente con el estado
            val mouthY = cy + headRadius * 0.43f
            when {
                isSpeakingBurst -> {
                    val openHeight = headRadius * (0.14f + 0.18f * mouthOpenness)
                    val mouthColor = if (mood == MonkeyMood.HYPO_ALERT) Color(0xFF8C1D2E) else MonkeyBrownDark
                    drawOval(
                        color = mouthColor,
                        topLeft = Offset(cx - headRadius * 0.22f, mouthY - openHeight / 2f),
                        size = Size(headRadius * 0.44f, openHeight)
                    )
                }
                mood == MonkeyMood.HYPO_ALERT -> {
                    // Gestito serio/preocupado (arco hacia abajo)
                    val frownPath = Path().apply {
                        moveTo(cx - headRadius * 0.24f, mouthY + 4f)
                        quadraticTo(cx, mouthY - headRadius * 0.16f, cx + headRadius * 0.24f, mouthY + 4f)
                    }
                    drawPath(frownPath, color = Color(0xFF8C1D2E), style = Stroke(width = 4.4f, cap = StrokeCap.Round))
                }
                mood == MonkeyMood.TYPO_BLOCKED -> {
                    drawCircle(
                        color = MonkeyBrownDark,
                        radius = headRadius * 0.13f,
                        center = Offset(cx, mouthY + 1f),
                        style = Stroke(width = 4.2f)
                    )
                }
                mood == MonkeyMood.STACKING_WARNING -> {
                    drawLine(
                        color = MonkeyBrownDark,
                        start = Offset(cx - headRadius * 0.22f, mouthY),
                        end = Offset(cx + headRadius * 0.22f, mouthY - 2f),
                        strokeWidth = 4.2f,
                        cap = StrokeCap.Round
                    )
                }
                mood == MonkeyMood.CALM_SLIGHTLY_HIGH -> {
                    // Media sonrisa tranquila
                    val calmSmile = Path().apply {
                        moveTo(cx - headRadius * 0.22f, mouthY)
                        quadraticTo(cx, mouthY + headRadius * 0.14f, cx + headRadius * 0.24f, mouthY - 2f)
                    }
                    drawPath(calmSmile, color = MonkeyBrownDark, style = Stroke(width = 4.2f, cap = StrokeCap.Round))
                }
                else -> {
                    // Sonrisa segura y cálida (IDLE, SPEAKING_DOSE tras hablar, HAPPY_IN_RANGE)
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
