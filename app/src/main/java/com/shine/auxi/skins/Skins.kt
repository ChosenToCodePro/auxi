package com.shine.auxi.skins

import androidx.compose.material3.SwitchColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.shine.auxi.BlockRole
import com.shine.auxi.SoundProfiles
import com.shine.auxi.VisualState

/**
 * Skin contract. Screen code sends semantic state and interaction events here;
 * each skin owns the drawing, motion, and feedback used to present them.
 */
interface AuxiSkin {
    val id: String
    val Name: String get() = id
    /** Theme default for the optional idle fade on editable entity contents. */
    val fadeEditableEntityContentsWhenIdle: Boolean get() = false
    @Composable
    fun DrawBackground(state: VisualState, modifier: Modifier = Modifier)
    /** Draw a skin-owned operation motif, resolving [operationValue] in the active skin. */
    @Composable
    fun DrawOperationShapeBackground(
        operationValue: String,
        rotationTicks: Int,
        modifier: Modifier = Modifier
    ) {
        DrawBackground(
            state = VisualState(
                Role = BlockRole.OPSHBG,
                ActiveIndex = rotationTicks,
                Value = operationValue,
                RotationTicks = rotationTicks
            ),
            modifier = modifier
        )
    }

    /** Draw the large number's exponent-responsive background layer. */
    @Composable
    fun DrawExponentBaseBackground(rotationTicks: Int, modifier: Modifier = Modifier) {
        DrawBackground(
            state = VisualState(
                Role = BlockRole.NUMBER,
                ActiveIndex = rotationTicks,
                RotationTicks = rotationTicks
            ),
            modifier = modifier
        )
    }
    @Composable
    fun DrawEquationFrame(state: VisualState, modifier: Modifier = Modifier, width: Dp, height: Dp)
    /** Draw this skin's guide marker; its position and motion are controlled by the shared wheel. */
    @Composable
    fun DrawGuideOrb(state: VisualState, modifier: Modifier = Modifier)
    /** Resolve the platform switch appearance for a semantic toggle role. */
    @Composable
    fun ToggleColors(state: VisualState): SwitchColors
    /** Resolve the number typography used beside a semantic toggle. */
    @Composable
    fun ToggleNumberTextStyle(state: VisualState): TextStyle
    /** Resolve a delay for a semantic interaction using the current entity state. */
    fun delayMillis(state: VisualState, event: SkinEvent, suggestedMillis: Long = 0L): Long = suggestedMillis

    /** Resolve this skin's private sound for a semantic sound role. */
    fun soundProfile(profile: SoundProfiles): SkinSoundDefinition?

    @Composable
    fun rememberWheelValueFeedback(state: VisualState): WheelValueFeedback
}
enum class SkinEvent {
    INITIAL_WHEEL_ROLL,
    VALUE_CHANGED,
    ANSWER_COERCED,
    SUBMITTED
}

data class WheelValueFeedback(
    val playSound: (SoundProfiles) -> Unit = {},
    val vibrate: () -> Unit = {}
)

enum class SkinSoundWaveform { SINE, PLUCK, CHIME, SOFT_NOISE }

data class SkinSoundNote(
    val startFrequencyHz: Float,
    val durationMillis: Int,
    val endFrequencyHz: Float = startFrequencyHz,
    val gain: Float = 1f,
    val waveform: SkinSoundWaveform = SkinSoundWaveform.SINE
)

data class SkinSoundDefinition(
    val notes: List<SkinSoundNote>,
    val gain: Float = 1f,
    val loops: Boolean = false
)

val LocalSoundProfilePlayer = staticCompositionLocalOf<(SoundProfiles) -> Unit> { { } }

/** Public skin declarations live here; each delegates drawing to its own theme implementation. */
object MaterialDesignDefault : AuxiSkin by MaterialDesignSkinImplementation

/** The communicator: maps the persisted choice and semantic app state to a skin. */
object SkinRegistry {
    private val skins: Map<String, AuxiSkin> = listOf(MaterialDesignDefault).associateBy { it.id }
    fun resolve(id: String?): AuxiSkin = skins[id] ?: MaterialDesignDefault
    fun available(): List<AuxiSkin> = skins.values.toList()
}

val LocalAuxiSkin = staticCompositionLocalOf<AuxiSkin> { MaterialDesignDefault }
typealias AuxiTheme = AuxiSkin
