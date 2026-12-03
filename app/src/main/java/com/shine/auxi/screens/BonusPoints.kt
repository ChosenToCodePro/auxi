package com.shine.auxi.screens
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
            val landscape = LocalAdaptiveWindowProfile.current.width > LocalAdaptiveWindowProfile.current.height
            val contentTextColor = if (BackgroundColor.luminance() < 0.5f) Color.White else Color.Black
            val details: @Composable () -> Unit = { Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Here's Free Points",
                    style = AdaptiveTitleStyle(),
                    color = contentTextColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "+$points Points",
                    style = AdaptiveTitleStyle(),
                    color = contentTextColor
                )
            } }
            val claimButton: @Composable () -> Unit = { Button(
                    colors = SkinButtonColors(),
                    onClick = {
                        playSoundProfile(SoundProfiles.BUTTON)
                        if (claim()) onEarnPoints(eventId, points.toFloat())
                    },
                    enabled = !isClaimed,
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(if (isClaimed) "Claimed" else "Claim $points Points")
                } }
            if (landscape) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.widthIn(max = 560.dp)) { details() }
                    claimButton()
                }
            } else {
                Column(
                    modifier = Modifier.padding(32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    details()
                    claimButton()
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
