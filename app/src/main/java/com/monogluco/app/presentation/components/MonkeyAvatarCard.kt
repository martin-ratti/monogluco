package com.monogluco.app.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.monogluco.app.R
import com.monogluco.app.domain.model.MonkeyMood
import com.monogluco.app.presentation.theme.CalmPlum
import com.monogluco.app.presentation.theme.DangerRed
import com.monogluco.app.presentation.theme.DoseRose
import com.monogluco.app.presentation.theme.LocalIsDarkTheme
import com.monogluco.app.presentation.theme.RoseBright
import com.monogluco.app.presentation.theme.RosePrimary
import com.monogluco.app.presentation.theme.SafeGreen
import com.monogluco.app.presentation.theme.WarningAmber

@Composable
fun MonkeyMiniAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Image(
        painter = painterResource(id = R.drawable.ic_monkey_topbar),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                shape = CircleShape
            )
    )
}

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
            MonkeyMood.VERY_HIGH_WORRIED ->
                listOf(Color(0xFF4C1C1B), Color(0xFF2D1617))
            MonkeyMood.HYPO_ALERT ->
                listOf(Color(0xFF47181D), Color(0xFF2B1518))
            MonkeyMood.HIGH_WORRIED, MonkeyMood.STACKING_WARNING, MonkeyMood.TYPO_BLOCKED ->
                listOf(Color(0xFF422C12), Color(0xFF2B2015))
        }
    } else {
        when (mood) {
            MonkeyMood.IDLE -> listOf(Color(0xFFFFDCE9), Color(0xFFFFF4F8))
            MonkeyMood.HAPPY_IN_RANGE -> listOf(Color(0xFFD6F9E8), Color(0xFFF1FDF7))
            MonkeyMood.CALM_SLIGHTLY_HIGH -> listOf(Color(0xFFF3E5F5), Color(0xFFFFF7FC))
            MonkeyMood.SPEAKING_DOSE -> listOf(Color(0xFFFFD4E5), Color(0xFFFFF1F6))
            MonkeyMood.VERY_HIGH_WORRIED -> listOf(Color(0xFFFFD8D4), Color(0xFFFFF2F0))
            MonkeyMood.HYPO_ALERT -> listOf(Color(0xFFFFD8D8), Color(0xFFFFF2F2))
            MonkeyMood.HIGH_WORRIED, MonkeyMood.STACKING_WARNING, MonkeyMood.TYPO_BLOCKED ->
                listOf(Color(0xFFFFE9C2), Color(0xFFFFF9EB))
        }
    }

    val accentColor = if (isDark) {
        when (mood) {
            MonkeyMood.IDLE, MonkeyMood.SPEAKING_DOSE -> RoseBright
            MonkeyMood.HAPPY_IN_RANGE -> Color(0xFF6EE7B7)
            MonkeyMood.CALM_SLIGHTLY_HIGH -> Color(0xFFCE93D8)
            MonkeyMood.VERY_HIGH_WORRIED, MonkeyMood.HYPO_ALERT -> Color(0xFFFF8A80)
            MonkeyMood.HIGH_WORRIED, MonkeyMood.STACKING_WARNING, MonkeyMood.TYPO_BLOCKED -> Color(0xFFFFB74D)
        }
    } else {
        when (mood) {
            MonkeyMood.IDLE -> RosePrimary
            MonkeyMood.HAPPY_IN_RANGE -> SafeGreen
            MonkeyMood.CALM_SLIGHTLY_HIGH -> CalmPlum
            MonkeyMood.SPEAKING_DOSE -> DoseRose
            MonkeyMood.VERY_HIGH_WORRIED, MonkeyMood.HYPO_ALERT -> DangerRed
            MonkeyMood.HIGH_WORRIED, MonkeyMood.STACKING_WARNING, MonkeyMood.TYPO_BLOCKED -> WarningAmber
        }
    }

    val bubbleSurface = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    val badgeSurface = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)

    val moodBadge = when (mood) {
        MonkeyMood.IDLE -> "Acá estoy con vos"
        MonkeyMood.HAPPY_IN_RANGE -> "¡Estás impecable!"
        MonkeyMood.CALM_SLIGHTLY_HIGH -> "Apenitas arriba · 0 U"
        MonkeyMood.SPEAKING_DOSE -> "Esto te toca ahora"
        MonkeyMood.HIGH_WORRIED -> "Un poco alta · Corregimos"
        MonkeyMood.VERY_HIGH_WORRIED -> "¡Bastante alta! A bajarla"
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
                    MonkeyPortraitAvatar(
                        mood = mood,
                        moodDescription = moodBadge,
                        messageKey = message,
                        accentColor = accentColor,
                        modifier = Modifier.size(96.dp)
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
private fun MonkeyPortraitAvatar(
    mood: MonkeyMood,
    moodDescription: String,
    messageKey: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    // Pulso breve al cambiar el mensaje + flotación suave GPU-accelerated en graphicsLayer (0 recomposiciones)
    val popScaleAnim = remember { Animatable(1f) }
    LaunchedEffect(messageKey, mood) {
        if (
            mood == MonkeyMood.SPEAKING_DOSE ||
            mood == MonkeyMood.HIGH_WORRIED ||
            mood == MonkeyMood.VERY_HIGH_WORRIED ||
            mood == MonkeyMood.HYPO_ALERT
        ) {
            popScaleAnim.animateTo(1.06f, tween(durationMillis = 150, easing = FastOutSlowInEasing))
            popScaleAnim.animateTo(1f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
        } else {
            popScaleAnim.snapTo(1f)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "monkeyIdle")
    val bobOffsetState = infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobOffset"
    )

    Box(
        modifier = modifier
            .semantics { contentDescription = "Avatar del monito: $moodDescription" }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
            .border(2.dp, accentColor.copy(alpha = 0.42f), CircleShape)
            .padding(3.dp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = mood,
            animationSpec = tween(durationMillis = 240),
            label = "monkeyMoodCrossfade",
            modifier = Modifier.fillMaxSize()
        ) { targetMood ->
            Image(
                painter = painterResource(id = drawableForMood(targetMood)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = popScaleAnim.value
                        scaleX = s
                        scaleY = s
                        translationY = bobOffsetState.value
                    }
            )
        }
    }
}

@DrawableRes
private fun drawableForMood(mood: MonkeyMood): Int = when (mood) {
    MonkeyMood.IDLE -> R.drawable.monkey_idle
    MonkeyMood.HAPPY_IN_RANGE -> R.drawable.monkey_happy
    MonkeyMood.CALM_SLIGHTLY_HIGH -> R.drawable.monkey_calm
    MonkeyMood.SPEAKING_DOSE -> R.drawable.monkey_speaking
    MonkeyMood.HIGH_WORRIED -> R.drawable.monkey_warning
    MonkeyMood.VERY_HIGH_WORRIED -> R.drawable.monkey_very_worried
    MonkeyMood.HYPO_ALERT -> R.drawable.monkey_very_worried
    MonkeyMood.STACKING_WARNING -> R.drawable.monkey_warning
    MonkeyMood.TYPO_BLOCKED -> R.drawable.monkey_typo
}
