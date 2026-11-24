package com.shine.auxi.skins

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.shine.auxi.BlockRole
import com.shine.auxi.VisualState
/**
 * Skin contract. Screen code sends semantic state and interaction events here;
 * each skin owns the drawing, motion, and feedback used to present them.
 */
interface AuxiSkin {
    val id: String
    val Name: String get() = id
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
    /** Resolve the platform switch appearance for a semantic toggle role. */
    @Composable
    fun ToggleColors(state: VisualState): SwitchColors = SwitchDefaults.colors()
    /** Resolve the number typography used beside a semantic toggle. */
    @Composable
    fun ToggleNumberTextStyle(state: VisualState): TextStyle = MaterialTheme.typography.headlineSmall
    /** Resolve a delay for a semantic interaction using the current entity state. */
    fun delayMillis(state: VisualState, event: SkinEvent, suggestedMillis: Long = 0L): Long = suggestedMillis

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
    val playSound: () -> Unit = {},
    val vibrate: () -> Unit = {}
)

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

// Retained as a source-compatible alias while screen call sites are migrated.
@Deprecated("Use LocalAuxiSkin.current or MaterialDesignDefault",
    ReplaceWith("MaterialDesignDefault")
)
val MaterialDesign: AuxiSkin get() = MaterialDesignDefault
