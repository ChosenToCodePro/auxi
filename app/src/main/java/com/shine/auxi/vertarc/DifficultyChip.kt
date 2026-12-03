package com.shine.auxi.vertarc

import android.annotation.SuppressLint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.shine.auxi.Anstate
import com.shine.auxi.SmoothColorEasing
import com.shine.auxi.motionDuration
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.ui.theme.IsAuxiDarkTheme
import com.shine.auxi.ui.theme.OnTertiaryContainerColor
import com.shine.auxi.ui.theme.TertiaryCont
import kotlinx.coroutines.flow.first

private const val DifficultyChipTransitionMillis = 140

@Composable
fun DifficultyChip(
    state: Anstate? = null,
    useDayNightTextColor: Boolean = false,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val reveal = remember { Animatable(0f) }
    var displayedState by remember { mutableStateOf(state) }
    val currentState = rememberUpdatedState(state)

    suspend fun switchTo(nextState: Anstate?) {
        if (displayedState == nextState) return
        reveal.animateTo(
            0f,
            tween(motionDuration(DifficultyChipTransitionMillis, reduceMotion), easing = SmoothColorEasing)
        )
        displayedState = nextState
        reveal.animateTo(
            1f,
            tween(motionDuration(DifficultyChipTransitionMillis, reduceMotion), easing = SmoothColorEasing)
        )
    }

    LaunchedEffect(Unit) {
        reveal.animateTo(
            1f,
            tween(motionDuration(DifficultyChipTransitionMillis, reduceMotion), easing = SmoothColorEasing)
        )
        var lastState = displayedState
        val stateAfterIntro = currentState.value
        if (stateAfterIntro != lastState) {
            switchTo(stateAfterIntro)
            lastState = stateAfterIntro
        }
        while (true) {
            val nextState = snapshotFlow { currentState.value }
                .first { it != lastState }
            switchTo(nextState)
            lastState = nextState
        }
    }

    val stateLabel = when (displayedState) {
        Anstate.VALID -> "Valid"
        Anstate.TRIVIAL -> "Trivial"
        Anstate.PERCH -> "Close"
        Anstate.INVALID, Anstate.MATHERR -> "Invalid"
        null -> ""
    }
    val chipColor = when (displayedState) {
        Anstate.VALID -> Color(0xFF2E7D32)
        Anstate.TRIVIAL -> Color(0xFF1976D2)
        Anstate.PERCH -> Color(0xFFF9A825)
        Anstate.INVALID, Anstate.MATHERR -> Color(0xFFC62828)
        null -> TertiaryCont
    }
    val stateTextColor = if (useDayNightTextColor) {
        if (IsAuxiDarkTheme) Color.White else Color.Black
    } else {
        lerp(
            chipColor,
            if (IsAuxiDarkTheme) Color.White else Color.Black,
            0.45f
        )
    }
    val animatedChipColor by animateColorAsState(
        targetValue = if (displayedState == null) TertiaryCont else chipColor.copy(alpha = 0.5f),
        animationSpec = tween(
            durationMillis = motionDuration(DifficultyChipTransitionMillis, reduceMotion),
            easing = SmoothColorEasing
        ),
        label = "DifficultyChipColor"
    )

    Box(
        modifier = modifier
            .widthIn(min = 112.dp)
            .height(32.dp)
            .introOutroClip { reveal.value },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = animatedChipColor,
            contentColor = if (displayedState == null && !useDayNightTextColor) {
                OnTertiaryContainerColor
            } else stateTextColor,
            modifier = Modifier.matchParentSize()
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stateLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
