package com.shine.auxi.screens
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ScreenRarity
import com.shine.auxi.SoundProfiles
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinButtonColors
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import java.util.UUID
import kotlin.random.Random

data class BonusPoints(
    override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random(),
    val points: Int = rollBonusPoints(),
    val eventId: String = "bonus-${UUID.randomUUID()}"
) : PagesProfiles(
    rarity = ScreenRarity.RARE,
    displayShape = displayShape
) {
    var isClaimed by mutableStateOf(false)
        private set
    private fun claim(): Boolean {
        if (isClaimed) return false
        isClaimed = true
        return true
    }
    @Composable
    override fun Content(
        Prepared: PreparedAssessment?,
        Session: AssessmentSession?,
        onEarnPoints: (String, Float) -> Unit
    ) {
        val playSoundProfile = LocalSoundProfilePlayer.current
        Box(
            modifier = Modifier.fillMaxSize().background(BackgroundColor),
            contentAlignment = Alignment.Center
        ) {
            AdaptivePageContent(contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Here's Free Points",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "+$points Points",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextColor
                )
                Button(
                    colors = SkinButtonColors(),
                    onClick = {
                        playSoundProfile(SoundProfiles.BUTTON)
                        if (claim()) onEarnPoints(eventId, points.toFloat())
                    },
                    enabled = !isClaimed,
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(if (isClaimed) "Claimed" else "Claim $points Points")
                }
            }
            }
        }
    }
}
private fun rollBonusPoints(): Int = when (Random.nextInt(100)) {
    in 0..59 -> 3
    in 60..89 -> 5
    else -> 7
}
