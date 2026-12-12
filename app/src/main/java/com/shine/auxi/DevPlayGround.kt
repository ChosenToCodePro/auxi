package com.shine.auxi

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shine.auxi.algorithms.AssessmentPreparer
import com.shine.auxi.algorithms.CustomAssessmentPreparation
import com.shine.auxi.algorithms.DeckEntry
import com.shine.auxi.screens.AverageTogglePuzzle
import com.shine.auxi.screens.BonusPoints
import com.shine.auxi.screens.GridPuzzle
import com.shine.auxi.screens.TargetScreenEVariantFactories
import com.shine.auxi.settings.SettingsOptionCard
import com.shine.auxi.settings.groupedSettingsShape
import com.shine.auxi.ui.theme.OnTertiaryContainerColor
import com.shine.auxi.ui.theme.TertiaryCont

class DevPlayGroundState {
    var deck by mutableStateOf(emptyList<DeckEntry>())
        private set
    private var deckRevision = 0

    fun initializeDeck() {
        if (deck.isEmpty()) refreshDeck()
    }

    fun refreshDeck() {
        deckRevision++
        deck = createDevPlayGroundDeck(deckRevision)
    }
}

private fun createDevPlayGroundDeck(Revision: Int): List<DeckEntry> {
    val Profiles: List<PagesProfiles> = TargetScreenEVariantFactories.map { Factory ->
        Factory()
    } + listOf(
        AverageTogglePuzzle(),
        GridPuzzle(),
        BonusPoints()
    )
    return Profiles.mapIndexed { Index, Profile ->
        val EntryId = -(Revision.toLong() * 100L + Index + 1L)
        val AssessmentId = -(Revision.toLong() * 1000L + Index + 1L)
        val Assessment = when {
            Profile is CustomAssessmentPreparation ->
                Profile.prepareAssessment(AssessmentId)
            Profile.assessmentType != null && Profile.assessmentConfig != null ->
                AssessmentPreparer.Prepare(
                    id = AssessmentId,
                    type = Profile.assessmentType,
                    config = Profile.assessmentConfig,
                    pageCount = 3,
                    blocksPerPage = 3
                )
            else -> null
        }
        DeckEntry(
            id = EntryId,
            profile = Profile,
            assessment = Assessment
        )
    }
}

@Composable
fun DevPlayGroundSettings(
    isDemoMode: Boolean,
    onDemoModeChange: (Boolean) -> Unit,
    onboardingEveryRestart: Boolean,
    onOnboardingEveryRestartChange: (Boolean) -> Unit,
    toggleFormatInstead: Boolean,
    onToggleFormatInsteadChange: (Boolean) -> Unit,
    disableLogin: Boolean,
    onDisableLoginChange: (Boolean) -> Unit
) {
    SettingsOptionCard(
        icon = Icons.Default.Settings,
        title = "Demo Mode",
        subtitle = "Browse a fixed set of screens without earning points",
        shape = groupedSettingsShape(0, 4),
        trailingContent = {
            Switch(
                checked = isDemoMode,
                onCheckedChange = onDemoModeChange
            )
        }
    )
    SettingsOptionCard(
        icon = Icons.Default.Settings,
        title = "Onboarding at every app restart",
        subtitle = "Show the welcome screen whenever the app opens",
        shape = groupedSettingsShape(1, 4),
        trailingContent = {
            Switch(
                checked = onboardingEveryRestart,
                onCheckedChange = onOnboardingEveryRestartChange
            )
        }
    )
    SettingsOptionCard(
        icon = Icons.Default.Settings,
        title = "Toggle Format Instead",
        subtitle = "Turns off the dialpad format and reverts to the previous design",
        shape = groupedSettingsShape(2, 4),
        trailingContent = {
            Switch(
                checked = toggleFormatInstead,
                onCheckedChange = onToggleFormatInsteadChange
            )
        }
    )
    SettingsOptionCard(
        icon = Icons.Default.Settings,
        title = "Disable Login",
        subtitle = "Disables the login in onboarding and the profile card",
        shape = groupedSettingsShape(3, 4),
        trailingContent = {
            Switch(
                checked = disableLogin,
                onCheckedChange = onDisableLoginChange
            )
        }
    )
}

@Composable
fun DemoModeChip(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(percent = 50),
        color = TertiaryCont,
        contentColor = OnTertiaryContainerColor
    ) {
        Text(
            text = "Demo Mode",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}
