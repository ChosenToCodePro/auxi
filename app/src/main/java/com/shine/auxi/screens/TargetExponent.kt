package com.shine.auxi.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentGrade
import com.shine.auxi.AssessmentType
import com.shine.auxi.BlockRole
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.GradeLevel
import com.shine.auxi.MathItemSource
import com.shine.auxi.OnboardingMotionEasing
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ScreenRarity
import com.shine.auxi.VisualState
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.CustomAssessmentPreparation
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.algorithms.exponentiationItem
import com.shine.auxi.algorithms.prepareExponentiationAssessment
import com.shine.auxi.motionDuration
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.vertarc.DifficultyChip
import kotlin.math.roundToInt

private val ExponentItems = (0..5).map { value ->
    MathItemSource(Display = value.toString(), Value = value.toString())
}
class TargetExponent(
    override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random()
) : PagesProfiles(
    rarity = ScreenRarity.COMMON,
    displayShape = displayShape,
    assessmentType = AssessmentType.RANDOM,
    grade = AssessmentGrade(GradeLevel.SIXTH)
), CustomAssessmentPreparation {
    override fun prepareAssessment(id: Long): PreparedAssessment =
        prepareExponentiationAssessment(id)

    @Composable
    override fun Content(
        Prepared: PreparedAssessment?,
        Session: AssessmentSession?,
        onEarnPoints: (String, Float) -> Unit
    ) {
        requireNotNull(Prepared) { "Exponent target requires a prepared assessment." }
        val block = requireNotNull(Session) {
            "Exponent target requires an assessment session."
        }.pageStates.firstOrNull()?.firstOrNull()
            ?: error("Exponent target assessment has no generated problem.")

        TargetExponentContent(block)
    }
}

@Composable
private fun TargetExponentContent(BlockState: MathBlockState) {
    val theme = LocalAuxiSkin.current
    val guideRegistry = LocalEntityGuideRegistry.current
    val isReadOnly = LocalAssessmentReviewMode.current
    val baseValue = BlockState.X.Value
    val basePowers = remember(baseValue) {
        ExponentItems.mapNotNull { exponentiationItem(baseValue, it.Value) }
            .distinctBy { it.Value }
    }
    val targetAnswer = remember(baseValue, BlockState.Y.Value) {
        exponentiationItem(baseValue, BlockState.Y.Value) ?: BlockState.Ans
    }
    val targetItems = remember(baseValue, BlockState.TargetValue.Value) {
        (basePowers + BlockState.TargetValue).distinctBy { it.Value }
    }
    val resultTextSize = 36.sp
    val answerState = rememberLazyListState()
    val targetState = rememberLazyListState()
    val initialExponentIndex = ExponentItems.indexOfFirst { it.Value == BlockState.Y.Value }
        .coerceAtLeast(0)
    val exponentState = rememberLazyListState(
        initialFirstVisibleItemIndex = wheelIndex(initialExponentIndex, ExponentItems.size)
    )
    LaunchedEffect(BlockState, exponentState) {
        val count = ExponentItems.size
        val edge = count * 2
        val centerStart = count * (50 - 2)
        val centerEnd = count * (50 + 2)
        var previousIndex = exponentState.firstVisibleItemIndex
        snapshotFlow { exponentState.firstVisibleItemIndex }.collect { currentIndex ->
            val wasLoopRecentered =
                (previousIndex < edge && currentIndex in centerStart..centerEnd) ||
                    (previousIndex > count * (101 - 3) && currentIndex in centerStart..centerEnd)
            if (!wasLoopRecentered && currentIndex != previousIndex) {
                val direction = if (currentIndex > previousIndex) 1 else -1
                var step = previousIndex
                while (step != currentIndex) {
                    step += direction
                    val selectedExponent = ExponentItems[((step % count) + count) % count]
                    BlockState.Y = selectedExponent
                    BlockState.Ans = exponentiationItem(
                        BlockState.X.Value,
                        selectedExponent.Value
                    ) ?: BlockState.Ans
                }
            }
            previousIndex = currentIndex
        }
    }
    val bigNumberRotationTicks = rememberWheelRotationTicks(
        State = exponentState,
        ItemCount = ExponentItems.size,
        IsLooping = !isReadOnly
    )
    val currentState = remember(BlockState.X, BlockState.Y, BlockState.Ans, BlockState.TargetValue) {
        val exponent = BlockState.Y.Value.toIntOrNull()
        when (exponent) {
            0 -> {
                if (BlockState.TargetValue.Value.toFloatOrNull() == 1f) {
                    Anstate.VALID
                } else {
                    Anstate.TRIVIAL
                }
            }
            1 -> {
                val base = BlockState.X.Value.toFloatOrNull()
                val target = BlockState.TargetValue.Value.toFloatOrNull()
                if (base != null && target != null && kotlin.math.abs(base - target) < 0.01f) {
                    Anstate.VALID
                } else {
                    Anstate.TRIVIAL
                }
            }
            else -> BlockState.Evaluate(isAutomaticEnabled = true, compareTarget = true)
        }
    }
    val reduceMotion = LocalReduceMotion.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val fontScale = LocalDensity.current.fontScale
    val formulaTextSize = remember(baseValue, screenWidthDp, fontScale) {
        val availableWidth = (screenWidthDp - 32).coerceAtLeast(240).toFloat()
        val maximumWidthInEm = baseValue.length * 10 * 0.55f + 9 * 1.25f
        (availableWidth / (maximumWidthInEm * fontScale))
            .coerceIn(12f, 36f)
            .sp
    }
    val formulaStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = formulaTextSize,
        color = Color.White
    )
    val formulaPrefixes = remember(baseValue) {
        (0..(ExponentItems.last().Value.toIntOrNull() ?: 0)).map { exponent ->
            if (exponent == 0) "" else List(exponent) { baseValue }.joinToString(" × ")
        }
    }
    val fullFormula = formulaPrefixes.last()
    val textMeasurer = rememberTextMeasurer()
    val formulaWidthsPx = remember(formulaPrefixes, formulaStyle, textMeasurer) {
        formulaPrefixes.map { formula ->
            textMeasurer.measure(
                text = AnnotatedString(formula),
                style = formulaStyle,
                softWrap = false,
                maxLines = 1
            ).size.width.toFloat()
        }
    }
    val activeFormulaWidth = remember(BlockState) {
        Animatable(formulaWidthsPx[initialExponentIndex])
    }
    LaunchedEffect(BlockState.Y.Value, formulaWidthsPx, reduceMotion) {
        val targetIndex = ExponentItems.indexOfFirst { it.Value == BlockState.Y.Value }
            .coerceIn(0, formulaWidthsPx.lastIndex)
        activeFormulaWidth.animateTo(
            targetValue = formulaWidthsPx[targetIndex],
            animationSpec = tween(
                durationMillis = motionDuration(420, reduceMotion),
                easing = if (reduceMotion) androidx.compose.animation.core.LinearEasing
                else OnboardingMotionEasing
            )
        )
    }
    val fullFormulaWidthDp = with(LocalDensity.current) { formulaWidthsPx.last().toDp() }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        theme.DrawBackground(
            state = VisualState(
                Role = BlockRole.APPBG,
                ActiveIndex = 0,
                NumberState = currentState
            ),
            modifier = Modifier.fillMaxSize()
        )
        AdaptivePageContent {
        val tabletLandscape = LocalAdaptiveWindowProfile.current.supports(
            AdaptiveContentProfile.TabletLandscape
        )
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val targetBlock: @Composable () -> Unit = { Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val answerWidth = if (theme.id == "RubyDung") 140.dp else 120.dp
                EntityContainer(
                    Items = basePowers,
                    TargetItem = targetAnswer,
                    Role = BlockRole.COERCEDANSWER,
                    AnswerState = currentState,
                    ActiveTheme = theme,
                    Width = answerWidth,
                    Height = 130.dp,
                    ItemHeight = 65.dp,
                    State = answerState,
                    ValueShift = {},
                    ResetVersion = BlockState.ResetVersion,
                    VertScrollEnabled = false,
                    TouchInput = false,
                    LoopingEnabled = false,
                    PlayInitialRoll = false,
                    AnimateTargetChanges = true,
                    TextSize = resultTextSize
                )
                Text(
                    text = "=",
                    style = MaterialTheme.typography.headlineMedium
                )
                EntityContainer(
                    Items = targetItems,
                    TargetItem = BlockState.TargetValue,
                    Role = BlockRole.TARGETANSWER,
                    ActiveTheme = theme,
                    Width = answerWidth,
                    Height = 130.dp,
                    ItemHeight = 65.dp,
                    State = targetState,
                    ValueShift = {},
                    ResetVersion = BlockState.ResetVersion,
                    VertScrollEnabled = false,
                    TouchInput = false,
                    LoopingEnabled = false,
                    PlayInitialRoll = false,
                    TextSize = resultTextSize
                )
            } }
            val targetInfo: @Composable () -> Unit = {
                InfoContainer(state = currentState) {
                    DifficultyChip(
                        state = currentState,
                        useDayNightTextColor = true
                    )
                    Text(
                        text = "Target Number:",
                        style = AdaptiveTitleStyle(),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = BlockState.TargetValue.Display,
                        style = MaterialTheme.typography.displayLarge,
                        textAlign = TextAlign.Center
                    )
                }
            }

            val sourceBlock: @Composable () -> Unit = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                theme.DrawExponentBaseBackground(
                    value = BlockState.X.Value,
                    rotationTicks = bigNumberRotationTicks,
                    modifier = Modifier.size(220.dp)
                )
                Text(
                    text = BlockState.X.Display,
                    modifier = Modifier.pointerInput(guideRegistry) {
                        awaitEachGesture {
                            awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            guideRegistry?.requestGuides()
                        }
                    },
                    style = MaterialTheme.typography.displaySmall,
                    fontSize = 90.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 32.dp)
                        .size(width = 132.dp, height = 168.dp)
                ) {
                    EntityContainer(
                        Items = ExponentItems,
                        TargetItem = BlockState.Y,
                        Role = BlockRole.EXPONENTVALUE,
                        ActiveTheme = theme,
                        Width = 132.dp,
                        Height = 168.dp,
                        ItemHeight = 112.dp,
                        State = exponentState,
                        ValueShift = {},
                        ResetVersion = BlockState.ResetVersion,
                        VertScrollEnabled = !isReadOnly,
                        TouchInput = !isReadOnly,
                        LoopingEnabled = !isReadOnly,
                        PlayInitialRoll = false,
                        BackgroundSlot = { exponentState ->
                            theme.DrawExponentValueBackground(
                                state = exponentState,
                                modifier = Modifier.size(132.dp)
                            )
                        },
                        TextSize = 52.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 8.dp)
                    .drawWithContent {
                        val clipWidth = activeFormulaWidth.value.coerceIn(0f, size.width)
                        val clipLeft = (size.width - clipWidth) / 2f
                        clipRect(
                            left = clipLeft,
                            top = 0f,
                            right = clipLeft + clipWidth,
                            bottom = size.height
                        ) {
                            this@drawWithContent.drawContent()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = fullFormula,
                    modifier = Modifier
                        .width(fullFormulaWidthDp)
                        .offset {
                            IntOffset(
                                x = ((formulaWidthsPx.last() - activeFormulaWidth.value) / 2f)
                                    .roundToInt(),
                                y = 0
                            )
                        },
                    style = formulaStyle,
                    textAlign = TextAlign.Start,
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
            }
            }
            if (tabletLandscape) {
                HandednessSwapLayout(Modifier.fillMaxSize(), LocalRightHandedLayout.current) { rightHanded ->
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val sidePadding = maxWidth * 0.05f
                    val targetAlignment = if (rightHanded) Alignment.TopStart else Alignment.TopEnd
                    val sourceAlignment = if (rightHanded) Alignment.TopEnd else Alignment.TopStart
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .fillMaxHeight()
                            .align(targetAlignment)
                            .padding(horizontal = sidePadding),
                        contentAlignment = targetAlignment
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (rightHanded) Alignment.Start else Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            targetInfo()
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                targetBlock()
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .fillMaxHeight()
                            .align(sourceAlignment)
                            .padding(horizontal = sidePadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.offset(y = (-24).dp)) {
                            sourceBlock()
                        }
                    }
                }
                }
            } else {
                targetInfo()
                targetBlock()
                sourceBlock()
            }
        }
        }
    }
}
