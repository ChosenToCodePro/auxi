package com.shine.auxi.skins

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.BlockRole
import com.shine.auxi.MathItemSource
import com.shine.auxi.R
import com.shine.auxi.SoundProfiles
import com.shine.auxi.VisualState
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.screens.LocalPageBackgroundTopInset
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.ui.theme.IsAuxiDarkTheme
import kotlin.random.Random

val LocalRubyDungEntityBlockScale = compositionLocalOf { 1f }

private val DaySurfaceScenes = listOf(
    R.drawable.rubydung_scene_cherry_1,
    R.drawable.rubydung_scene_cherry_2,
    R.drawable.rubydung_scene_plains_1,
    R.drawable.rubydung_scene_plains_2
)
private val NightSurfaceScenes = listOf(
    R.drawable.rubydung_scene_cherry_night_1,
    R.drawable.rubydung_scene_cherry_night_2,
    R.drawable.rubydung_scene_forest_night_1,
    R.drawable.rubydung_scene_forest_night_2
)
private val CaveScenes = listOf(
    R.drawable.rubydung_scene_caves_1,
    R.drawable.rubydung_scene_caves_2
)
private val DeepCaveScenes = listOf(
    R.drawable.rubydung_scene_deep_caves_1,
    R.drawable.rubydung_scene_deep_caves_2
)
private data class RubyDungSceneKey(val pageIndex: Int, val isNight: Boolean)
private val RubyDungSceneSelections = mutableMapOf<RubyDungSceneKey, Int>()

private fun rubyDungSceneFor(pageIndex: Int, isNight: Boolean): Int =
    synchronized(RubyDungSceneSelections) {
        RubyDungSceneSelections.getOrPut(RubyDungSceneKey(pageIndex, isNight)) {
            val availableScenes = when {
                pageIndex < 3 -> if (isNight) NightSurfaceScenes else DaySurfaceScenes
                pageIndex < 6 -> CaveScenes
                else -> DeepCaveScenes
            }
            availableScenes[Random.nextInt(availableScenes.size)]
        }
    }

private val RubyDungOperationItems = listOf(
    MathItemSource(Display = "+", Value = "+", TextColor = Color.White),
    MathItemSource(Display = "−", Value = "-", TextColor = Color.White),
    MathItemSource(Display = "×", Value = "*", TextColor = Color.White),
    MathItemSource(Display = "÷", Value = "/", TextColor = Color.White)
)

private fun BlockRole.usesRubyDungStackCounter() = this in setOf(
    BlockRole.OPERATION,
    BlockRole.OPLOCKED,
    BlockRole.EXPONENTVALUE,
    BlockRole.TOTALCOUNT,
    BlockRole.ANSWER,
    BlockRole.COERCEDANSWER,
    BlockRole.TARGETANSWER
)
private fun BlockRole.usesRubyDungCopperItem() = this in setOf(
    BlockRole.ANSWER,
    BlockRole.COERCEDANSWER,
    BlockRole.TARGETANSWER
)
private fun BlockRole.usesRubyDungPerItemCounter() =
    usesRubyDungStackCounter() &&
        this != BlockRole.COERCEDANSWER &&
        this != BlockRole.TARGETANSWER &&
        this != BlockRole.EXPONENTVALUE &&
        this != BlockRole.TOTALCOUNT

private fun Modifier.rubyDungStackCounterSurface(): Modifier =
    clip(RoundedCornerShape(4.dp))
        .background(Color.Black.copy(alpha = 0.7f))
        .padding(horizontal = 4.dp, vertical = 1.dp)

private val RubyDungFontFamily = FontFamily(
    Font(R.font.mojangles_32x_typography, weight = FontWeight.Normal),
    Font(R.font.mojangles_32x_typography, weight = FontWeight.Medium),
    Font(R.font.mojangles_32x_typography, weight = FontWeight.Bold)
)

private fun Typography.withRubyDungFont(): Typography = copy(
    displayLarge = displayLarge.copy(fontFamily = RubyDungFontFamily),
    displayMedium = displayMedium.copy(fontFamily = RubyDungFontFamily),
    displaySmall = displaySmall.copy(fontFamily = RubyDungFontFamily),
    headlineLarge = headlineLarge.copy(fontFamily = RubyDungFontFamily),
    headlineMedium = headlineMedium.copy(fontFamily = RubyDungFontFamily),
    headlineSmall = headlineSmall.copy(fontFamily = RubyDungFontFamily),
    titleLarge = titleLarge.copy(fontFamily = RubyDungFontFamily),
    titleMedium = titleMedium.copy(fontFamily = RubyDungFontFamily),
    titleSmall = titleSmall.copy(fontFamily = RubyDungFontFamily),
    bodyLarge = bodyLarge.copy(fontFamily = RubyDungFontFamily),
    bodyMedium = bodyMedium.copy(fontFamily = RubyDungFontFamily),
    bodySmall = bodySmall.copy(fontFamily = RubyDungFontFamily),
    labelLarge = labelLarge.copy(fontFamily = RubyDungFontFamily),
    labelMedium = labelMedium.copy(fontFamily = RubyDungFontFamily),
    labelSmall = labelSmall.copy(fontFamily = RubyDungFontFamily)
)

object RubyDungSkin : AuxiSkin by MaterialDesignDefault {
    override val id: String = "RubyDung"
    override val fontScaleMultiplier: Float = 0.75f
    override val fadeEntityContentsWhenIdle: Boolean = true
    override fun pageContentForeground(pageIndex: Int): Color? =
        if (pageIndex in 3..9) Color.White else null
    override fun entityItems(
        role: BlockRole,
        semanticItems: List<MathItemSource>
    ): List<MathItemSource>? {
        if (role == BlockRole.XNUMBER) {
            return semanticItems.map { item -> item.copy(TextColor = Color.Black) }
        }
        if (role == BlockRole.YNUMBER || role == BlockRole.TOTALCOUNT) {
            return semanticItems.map { item -> item.copy(TextColor = Color.White) }
        }
        if (!role.usesRubyDungStackCounter()) return null
        return semanticItems.map { semanticItem ->
            val themedItem = RubyDungOperationItems.firstOrNull { it.Value == semanticItem.Value }
                ?: semanticItem
            if (
                role == BlockRole.ANSWER ||
                role == BlockRole.COERCEDANSWER ||
                role == BlockRole.TARGETANSWER
            ) {
                themedItem.copy(
                    Display = rubyDungAnswerDisplay(semanticItem.Display),
                    TextColor = Color.White
                )
            } else themedItem
        }
    }

    @Composable
    override fun entityItemTextStyle(
        state: VisualState,
        item: MathItemSource,
        defaultStyle: TextStyle
    ): TextStyle = if (state.Role.usesRubyDungPerItemCounter()) {
        defaultStyle.copy(
            fontSize = if (item.Value == "-") 36.sp else 29.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold
        )
    } else defaultStyle

    override fun entityItemTextAlignment(state: VisualState, item: MathItemSource): Alignment =
        if (state.Role.usesRubyDungPerItemCounter()) {
            if (state.Role == BlockRole.OPERATION || state.Role == BlockRole.OPLOCKED) {
                Alignment.CenterEnd
            } else Alignment.BottomEnd
        } else Alignment.Center

    override fun entityItemTextPadding(state: VisualState, item: MathItemSource): PaddingValues =
        if (state.Role == BlockRole.OPERATION || state.Role == BlockRole.OPLOCKED) {
            PaddingValues(end = 4.dp)
        } else if (state.Role.usesRubyDungPerItemCounter()) {
            PaddingValues(end = 4.dp, bottom = 1.dp)
        } else PaddingValues(0.dp)

    @SuppressLint("ModifierFactoryExtensionFunction")
    override fun entityItemTextModifier(
        state: VisualState,
        item: MathItemSource,
        modifier: Modifier
    ): Modifier = if (state.Role.usesRubyDungPerItemCounter()) {
        modifier.rubyDungStackCounterSurface()
    } else modifier

    override fun entityItemTextVisible(state: VisualState, item: MathItemSource): Boolean =
        state.Role == BlockRole.COERCEDANSWER ||
            state.Role == BlockRole.TARGETANSWER ||
            !state.Role.usesRubyDungCopperItem()

    override fun typography(base: Typography): Typography = base.withRubyDungFont()

    @Composable
    override fun DrawExponentBaseBackground(value: String, rotationTicks: Int, modifier: Modifier) {
        RubyDungStackedItemBackground(
            state = VisualState(
                Role = BlockRole.EXPONENTBASE,
                ActiveIndex = rotationTicks,
                Value = value,
                RotationTicks = rotationTicks
            ),
            modifier = modifier,
            blockImage = R.drawable.rubydung_3d_lamp,
            imageSize = 180.dp,
            showCounter = false
        )
    }

    @Composable
    override fun DrawExponentValueBackground(state: VisualState, modifier: Modifier) {
        RubyDungStackedItemBackground(
            state = state,
            modifier = modifier,
            blockImage = R.drawable.rubydung_3d_multiplication_crafting_table,
            imageSize = 110.dp
        )
    }

    @Composable
    override fun rememberWheelValueFeedback(state: VisualState): WheelValueFeedback {
        val haptic = LocalHapticFeedback.current
        val playProfile = LocalSoundProfilePlayer.current
        return remember(haptic, playProfile) {
            WheelValueFeedback(
                playSound = playProfile,
                vibrate = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
            )
        }
    }

    @Composable
    override fun DrawBackground(state: VisualState, modifier: Modifier) {
        if (state.Role == BlockRole.INFOCONTAINER) {
            Box(modifier = modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                )
                LavaBackground(
                    modifier = Modifier.fillMaxSize(),
                    state = state.NumberState,
                    CustomColor = state.Tint,
                    waxAlpha = 1f,
                    speedMultiplier = 3f,
                    blobScale = 0.58f
                )
            }
            return
        }
        if (state.Role == BlockRole.OPSHBG ||
            state.Role == BlockRole.SHAPECOERCED ||
            state.Role == BlockRole.SHAPEHINT
        ) {
            RubyDungOperationShape(state, modifier)
            return
        }
        if (state.Role == BlockRole.TOTALCOUNT) {
            RubyDungStackedItemBackground(
                state = state,
                modifier = modifier,
                blockImage = R.drawable.rubydung_3d_totalcount_bookshelf,
                imageSize = 110.dp
            )
            return
        }
        if (state.Role == BlockRole.XNUMBER || state.Role == BlockRole.YNUMBER) {
            RubyDungInputNumberBackground(state, modifier)
            return
        }
        if (state.Role.usesRubyDungCopperItem()) {
            RubyDungCopperAnswerBackground(state, modifier)
            return
        }
        if (state.Role.usesRubyDungStackCounter()) {
            Box(modifier = modifier)
            return
        }
        if (state.Role != BlockRole.APPBG) {
            MaterialDesignDefault.DrawBackground(state, modifier)
            return
        }

        val pageIndex = LocalSkinPageIndex.current
        val isNight = IsAuxiDarkTheme
        val topInset = LocalPageBackgroundTopInset.current
        val scene = rubyDungSceneFor(pageIndex, isNight)
        Box(modifier = modifier.fillMaxSize()) {
            Image(
                painter = painterResource(scene),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val extensionPx = topInset.toPx()
                        if (extensionPx > 0f && size.height > 0f) {
                            scaleY = (size.height + extensionPx) / size.height
                            translationY = -extensionPx / 2f
                        }
                    }
            )
            if (!isNight && pageIndex in 3..9) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val extensionPx = topInset.toPx()
                            if (extensionPx > 0f && size.height > 0f) {
                                scaleY = (size.height + extensionPx) / size.height
                                translationY = -extensionPx / 2f
                            }
                        }
                        .background(
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.8f),
                                1f / 6f to Color.Transparent,
                                5f / 6f to Color.Transparent,
                                1f to Color.White.copy(alpha = 0.8f)
                            )
                        )
                )
            }
        }
    }

    @Composable
    override fun DrawEntityItemBackground(
        state: VisualState,
        item: MathItemSource,
        modifier: Modifier
    ) {
        if (state.Role != BlockRole.OPERATION && state.Role != BlockRole.OPLOCKED) return
        val drawable = when (item.Value) {
            "+" -> R.drawable.rubydung_3d_addition_piston
            "-" -> R.drawable.rubydung_3d_subtraction_tnt
            "*", "×" -> R.drawable.rubydung_3d_multiplication_crafting_table
            "/", "÷" -> R.drawable.rubydung_3d_division_stonecutter
            else -> return
        }
        Image(
            painter = painterResource(drawable),
            contentDescription = item.Display,
            contentScale = ContentScale.Fit,
            modifier = modifier.padding(4.dp)
        )
    }

    override fun soundProfile(profile: SoundProfiles): SkinSoundDefinition? = when (profile) {
        SoundProfiles.SUBMISSION -> SkinSoundDefinition(rawResourceId = R.raw.rubydung_test_complete)
        SoundProfiles.INCREMENT -> SkinSoundDefinition(rawResourceId = R.raw.rubydung_item_pickup_increment)
        SoundProfiles.DECREMENT -> SkinSoundDefinition(rawResourceId = R.raw.rubydung_item_drop_decrement)
        SoundProfiles.GACHAPULL -> SkinSoundDefinition(rawResourceId = R.raw.rubydung_refresh_begin)
        SoundProfiles.GACHAPULLFINISH -> SkinSoundDefinition(rawResourceId = R.raw.rubydung_refresh_finishes)
        SoundProfiles.FIVESTAR -> SkinSoundDefinition(rawResourceId = R.raw.rubydung_five_star_acquired)
        else -> MaterialDesignDefault.soundProfile(profile)
    }
}

private fun rubyDungOperationImage(value: String?): Int? = when (value) {
    "+" -> R.drawable.rubydung_2d_addition_piston
    "-", "−" -> R.drawable.rubydung_2d_subtraction_tnt
    "*", "×" -> R.drawable.rubydung_2d_multiplication_crafting_table
    "/", "÷" -> R.drawable.rubydung_2d_division_stonecutter
    else -> null
}

@SuppressLint("LocalContextResourcesRead")
@Composable
private fun RubyDungOperationShape(state: VisualState, modifier: Modifier) {
    val drawable = rubyDungOperationImage(state.Value) ?: return
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    var currentDrawable by remember { mutableIntStateOf(drawable) }
    var outgoingDrawable by remember { mutableIntStateOf(drawable) }
    val transition = remember { Animatable(1f) }

    LaunchedEffect(drawable) {
        if (drawable != currentDrawable) {
            outgoingDrawable = currentDrawable
            currentDrawable = drawable
            transition.snapTo(0f)
            transition.animateTo(
                1f,
                animationSpec = tween(
                    durationMillis = motionDuration(280, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
        }
    }

    val currentBitmap = remember(currentDrawable, context) {
        BitmapFactory.decodeResource(context.resources, currentDrawable).asImageBitmap()
    }
    val outgoingBitmap = remember(outgoingDrawable, context) {
        BitmapFactory.decodeResource(context.resources, outgoingDrawable).asImageBitmap()
    }
    Box(
        modifier = modifier.graphicsLayer { alpha = 0.25f },
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = currentBitmap,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = transition.value }
        )
        if (transition.value < 1f) {
            Canvas(Modifier.fillMaxSize()) {
                val progress = transition.value.coerceIn(0f, 1f)
                val columns = 4
                val rows = 4
                for (row in 0 until rows) {
                    for (column in 0 until columns) {
                        val left = column * size.width / columns
                        val top = row * size.height / rows
                        val right = (column + 1) * size.width / columns
                        val bottom = (row + 1) * size.height / rows
                        val centerX = (column + 0.5f) / columns - 0.5f
                        val centerY = (row + 0.5f) / rows - 0.5f
                        val travel = 34.dp.toPx() * progress
                        val srcLeft = column * outgoingBitmap.width / columns
                        val srcTop = row * outgoingBitmap.height / rows
                        val srcRight = (column + 1) * outgoingBitmap.width / columns
                        val srcBottom = (row + 1) * outgoingBitmap.height / rows
                        drawImage(
                            image = outgoingBitmap,
                            srcOffset = IntOffset(srcLeft, srcTop),
                            srcSize = IntSize(srcRight - srcLeft, srcBottom - srcTop),
                            dstOffset = IntOffset(
                                (left + centerX * travel).toInt(),
                                (top + centerY * travel).toInt()
                            ),
                            dstSize = IntSize(
                                (right - left).toInt().coerceAtLeast(1),
                                (bottom - top).toInt().coerceAtLeast(1)
                            ),
                            alpha = 1f - progress
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun RubyDungInputNumberBackground(state: VisualState, modifier: Modifier) {
    val blockImage = when (state.Role) {
        BlockRole.XNUMBER -> R.drawable.rubydung_3d_froglight
        BlockRole.YNUMBER -> R.drawable.rubydung_3d_lamp
        else -> return
    }
    RubyDungStackedItemBackground(
        state = state,
        modifier = modifier,
        blockImage = blockImage,
        imageSize = 110.dp,
        showCounter = true
    )
}

@Composable
private fun RubyDungCopperAnswerBackground(state: VisualState, modifier: Modifier) {
    RubyDungStackedItemBackground(
        state = state,
        modifier = modifier,
        blockImage = R.drawable.rubydung_3d_copper_bulb_coereced_answer,
        imageSize = 110.dp
    )
}

@Composable
private fun RubyDungStackedItemBackground(
    state: VisualState,
    modifier: Modifier,
    blockImage: Int,
    imageSize: androidx.compose.ui.unit.Dp,
    showCounter: Boolean = true
) {
    val reduceMotion = LocalReduceMotion.current
    val entityBlockScale = LocalRubyDungEntityBlockScale.current.coerceIn(0.1f, 1f)
    val squeeze = remember { Animatable(0f) }
    LaunchedEffect(state.Value) {
        squeeze.snapTo(0f)
        squeeze.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = motionDuration(42, reduceMotion),
                easing = motionEasing(reduceMotion)
            )
        )
        squeeze.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = motionDuration(78, reduceMotion),
                easing = motionEasing(reduceMotion)
            )
        )
    }
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier.requiredSize(imageSize * entityBlockScale),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(blockImage),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1f + squeeze.value * 0.1f
                        scaleY = 1f - squeeze.value * 0.18f
                    }
            )
            val counterText = rubyDungAnswerDisplay(
                state.EntityDisplayValue ?: state.Value.orEmpty()
            )
            if (showCounter && counterText.isNotBlank()) {
                Text(
                    text = counterText,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(1.dp)
                        .rubyDungStackCounterSurface(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 29.sp * entityBlockScale,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

private fun rubyDungAnswerDisplay(value: String): String {
    val numericValue = value.toBigDecimalOrNull() ?: return value
    return numericValue.stripTrailingZeros().toPlainString()
}
