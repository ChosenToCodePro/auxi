package com.shine.auxi.skins

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shine.auxi.BlockRole
import com.shine.auxi.MathItemSource
import com.shine.auxi.SoundProfiles
import com.shine.auxi.VisualState

/**
 * Skin contract. Screen code sends semantic state and interaction events here;
 * each skin owns the drawing, motion, and feedback used to present them.
 */
interface AuxiSkin {
    val id: String
    val Name: String get() = id
    val fontScaleMultiplier: Float get() = 1f
    fun typography(base: Typography): Typography = base
    /** Theme default for fading entity contents after they have been idle. */
    val fadeEntityContentsWhenIdle: Boolean get() = false
    /** Optional foreground tint for all content on a pager page. */
    fun pageContentForeground(pageIndex: Int): Color? = null
    /** Optional theme-owned display/value items for a semantic entity container. */
    fun entityItems(
        role: BlockRole,
        semanticItems: List<MathItemSource>
    ): List<MathItemSource>? = null
    /** Draw a theme-specific image behind the standard scrolling text item. */
    @Composable
    fun DrawEntityItemBackground(
        state: VisualState,
        item: MathItemSource,
        modifier: Modifier
    ) {}
    /** Resolve the standard scrolling item's text style for this theme and role. */
    @Composable
    fun entityItemTextStyle(
        state: VisualState,
        item: MathItemSource,
        defaultStyle: TextStyle
    ): TextStyle = defaultStyle
    fun entityItemTextAlignment(state: VisualState, item: MathItemSource): Alignment =
        Alignment.Center
    fun entityItemTextPadding(state: VisualState, item: MathItemSource): PaddingValues =
        PaddingValues(0.dp)
    fun entityItemTextModifier(
        state: VisualState,
        item: MathItemSource,
        modifier: Modifier
    ): Modifier = modifier
    fun entityItemTextVisible(state: VisualState, item: MathItemSource): Boolean = true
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
    fun DrawExponentBaseBackground(
        value: String,
        rotationTicks: Int,
        modifier: Modifier = Modifier
    ) {
        DrawBackground(
            state = VisualState(
                Role = BlockRole.EXPONENTBASE,
                ActiveIndex = rotationTicks,
                Value = value,
                RotationTicks = rotationTicks
            ),
            modifier = modifier
        )
    }
    /** Draw the background for the scrollable exponent value wheel. */
    @Composable
    fun DrawExponentValueBackground(state: VisualState, modifier: Modifier = Modifier) {
        DrawBackground(state, modifier)
    }
    @Composable
    fun DrawEquationFrame(state: VisualState, modifier: Modifier = Modifier, width: Dp, height: Dp) {
        DrawBackground(
            state = state.copy(Role = BlockRole.BLOCKBACKGROUND),
            modifier = modifier.size(width, height)
        )
    }
    /** Draw this skin's guide marker; its position and motion are controlled by the shared wheel. */
    @Composable
    fun DrawGuideOrb(state: VisualState, modifier: Modifier = Modifier)
    /** Resolve the platform switch appearance for a semantic toggle role. */
    @Composable
    fun ToggleColors(state: VisualState): SwitchColors
    /** Resolve the number typography used beside a semantic toggle. */
    @Composable
    fun ToggleNumberTextStyle(state: VisualState): TextStyle
    /** Resolve dialpad number text for its active and inactive states. */
    @Composable
    fun ToggleNumberTextColor(state: VisualState): Color
    @Composable
    fun buttonColors(state: VisualState, variant: SkinButtonVariant): ButtonColors
    @Composable
    fun iconButtonColors(state: VisualState, filled: Boolean): IconButtonColors
    @Composable
    fun toggleButtonColors(state: VisualState): ToggleButtonColors
    /** Resolve a delay for a semantic interaction using the current entity state. */
    fun delayMillis(state: VisualState, event: SkinEvent, suggestedMillis: Long = 0L): Long = suggestedMillis

    /** Resolve this skin's private sound for a semantic sound role. */
    fun soundProfile(profile: SoundProfiles): SkinSoundDefinition?

    @Composable
    fun rememberWheelValueFeedback(state: VisualState): WheelValueFeedback
}

enum class SkinButtonVariant { FILLED, OUTLINED, TEXT }
enum class SkinEvent {
    INITIAL_WHEEL_ROLL,
    SHAPE_HINT_INITIAL_DELAY,
    SHAPE_HINT_VISIBLE_DELAY,
    SHAPE_HINT_HIDDEN_DELAY,
    SHAPE_HINT_STEP,
    SHAPE_HINT_REVEAL,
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
    val notes: List<SkinSoundNote> = emptyList(),
    val gain: Float = 1f,
    val loops: Boolean = false,
    val rawResourceId: Int? = null
)

val LocalSoundProfilePlayer = staticCompositionLocalOf<(SoundProfiles) -> Unit> { { } }
val LocalSkinPageIndex = staticCompositionLocalOf { 0 }

/** Public skin declarations live here; each delegates drawing to its own theme implementation. */
object MaterialDesignDefault : AuxiSkin by MaterialDesignSkinImplementation
/** The communicator: maps the persisted choice and semantic app state to a skin. */
object SkinRegistry {
    private val skins: Map<String, AuxiSkin> =
        listOf(MaterialDesignDefault, RubyDungSkin).associateBy { it.id }
    fun resolve(id: String?): AuxiSkin = skins[id] ?: MaterialDesignDefault
    fun available(): List<AuxiSkin> = skins.values.toList()
}

val LocalAuxiSkin = staticCompositionLocalOf<AuxiSkin> { MaterialDesignDefault }
typealias AuxiTheme = AuxiSkin

@Composable
fun SkinButtonColors(variant: SkinButtonVariant = SkinButtonVariant.FILLED): ButtonColors =
    LocalAuxiSkin.current.buttonColors(
        state = VisualState(Role = BlockRole.BUTTONS, ActiveIndex = 0),
        variant = variant
    )

@Composable
fun SkinIconButtonColors(filled: Boolean = false): IconButtonColors =
    LocalAuxiSkin.current.iconButtonColors(
        state = VisualState(Role = BlockRole.BUTTONS, ActiveIndex = 0),
        filled = filled
    )

@Composable
fun SkinToggleButtonColors(): ToggleButtonColors =
    LocalAuxiSkin.current.toggleButtonColors(
        state = VisualState(Role = BlockRole.BUTTONS, ActiveIndex = 0)
    )
