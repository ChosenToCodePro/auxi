package com.shine.auxi.screens
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.Anstate
import com.shine.auxi.AnswerPosition
import com.shine.auxi.AssessmentType
import com.shine.auxi.BlockRole
import com.shine.auxi.MathEngine
import com.shine.auxi.MathItemSource
import com.shine.auxi.NumberList
import com.shine.auxi.OperationLibraries
import com.shine.auxi.OperationList
import com.shine.auxi.ProbGenConf
import com.shine.auxi.ReflectCoercionBehavior
import com.shine.auxi.ReflectCoercionEffect
import com.shine.auxi.VisualState
import com.shine.auxi.buildAnswerLibraries
import com.shine.auxi.buildAnswerLibrariesByOperation
import com.shine.auxi.buildDisplayAnswerLibraries
import com.shine.auxi.centeredExpansionRect
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.AuxiTheme
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.skins.SkinEvent
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

val LocalAssessmentReviewMode = staticCompositionLocalOf { false }

@Composable
fun ExpressionTargetBlock(
    Theme: AuxiTheme,
    AnsScrolling: Boolean,
    BlockState: MathBlockState,
    AnswerLibraries: List<List<MathItemSource>>,
    TargetAnswer: MathItemSource,
    TargetOpIndex: Int,
    AnsListStates: List<LazyListState>,
    AnsPagerState: PagerState,
    TargetNumberItems: List<MathItemSource> = NumberList,
    TargetHintOperations: List<String> = emptyList(),
    TargetListState: LazyListState = rememberLazyListState(),
    OperationRotationTicks: Int = 0,
    CurrentState: Anstate = Anstate.INVALID,
    CoercionActivity: State<Boolean>? = null,
    BlockHeight: Dp = 150.dp,
    EntitySize: Dp = 120.dp,
    EntityHeight: Dp = 130.dp,
    EntityItemHeight: Dp = 65.dp,
    EntityTextSize: TextUnit = MathEntityTextSize,
    TargetAnswerTextSize: TextUnit = EntityTextSize,
    EquationHeight: Dp = 130.dp,
    EquationTextSize: TextUnit = 30.sp
) {
    val answerEntityWidth = if (Theme.id == "RubyDung") EntitySize + 20.dp else EntitySize
    val targetBlockCoordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val leftEntityCenter = remember { mutableStateOf<Offset?>(null) }
    val rightEntityCenter = remember { mutableStateOf<Offset?>(null) }
    val showTargetOperationHint = remember { mutableStateOf(false) }
    val targetHintOperation = remember { mutableStateOf<String?>(null) }
    val targetHintRevealProgress = remember { Animatable(0f) }
    val reduceMotion = LocalReduceMotion.current
    val hintSkinState = remember(reduceMotion) {
        VisualState(
            Role = BlockRole.SHAPEHINT,
            ActiveIndex = 0,
            Spinning = !reduceMotion
        )
    }
    LaunchedEffect(TargetAnswer.Value) {
        showTargetOperationHint.value = false
        delay(
            Theme.delayMillis(
                hintSkinState,
                SkinEvent.SHAPE_HINT_INITIAL_DELAY,
                suggestedMillis = 15_000L
            ).milliseconds
        )
        while (true) {
            showTargetOperationHint.value = true
            delay(
                Theme.delayMillis(
                    hintSkinState,
                    SkinEvent.SHAPE_HINT_VISIBLE_DELAY,
                    suggestedMillis = 5_000L
                ).milliseconds
            )
            showTargetOperationHint.value = false
            delay(
                Theme.delayMillis(
                    hintSkinState,
                    SkinEvent.SHAPE_HINT_HIDDEN_DELAY,
                    suggestedMillis = 5_000L
                ).milliseconds
            )
        }
    }
    LaunchedEffect(showTargetOperationHint.value, TargetHintOperations, reduceMotion) {
        val shouldShow = showTargetOperationHint.value && TargetHintOperations.isNotEmpty()
        if (shouldShow && targetHintOperation.value == null) {
            targetHintOperation.value = TargetHintOperations.first()
        }
        targetHintRevealProgress.animateTo(
            targetValue = if (shouldShow) 1f else 0f,
            animationSpec = tween(
                durationMillis = motionDuration(
                    Theme.delayMillis(
                        hintSkinState,
                        SkinEvent.SHAPE_HINT_REVEAL,
                        suggestedMillis = 450L
                    ).toInt(),
                    reduceMotion
                ),
                easing = motionEasing(reduceMotion)
            )
        )
        if (!shouldShow) {
            targetHintOperation.value = null
            return@LaunchedEffect
        }
    }
    LaunchedEffect(showTargetOperationHint.value, TargetHintOperations, reduceMotion) {
        if (!showTargetOperationHint.value || TargetHintOperations.isEmpty()) {
            return@LaunchedEffect
        }
        var operationIndex = 0
        while (true) {
            targetHintOperation.value = TargetHintOperations[operationIndex % TargetHintOperations.size]
            operationIndex++
            delay(
                Theme.delayMillis(
                    hintSkinState,
                    SkinEvent.SHAPE_HINT_STEP,
                    suggestedMillis = if (reduceMotion) 1_000L else 600L
                ).milliseconds
            )
        }
    }
    Box(
        modifier = Modifier
            .requiredSize(width = 350.dp, height = BlockHeight)
            .onGloballyPositioned { targetBlockCoordinates.value = it },
        contentAlignment = Alignment.Center
    ) {
        OperationShapeOverlay(
            Theme = Theme,
            Operation = BlockState.OP.Value,
            RotationTicks = OperationRotationTicks,
            Center = leftEntityCenter.value,
            Size = EntitySize,
            ParentWidth = 350.dp,
            ParentHeight = BlockHeight,
            RevealProgress = 1f,
            Role = BlockRole.SHAPECOERCED
        )
        targetHintOperation.value?.let { operation ->
            OperationShapeOverlay(
                Theme = Theme,
                Operation = operation,
                RotationTicks = 0,
                Center = rightEntityCenter.value,
                Size = EntitySize,
                ParentWidth = 350.dp,
                ParentHeight = BlockHeight,
                RevealProgress = targetHintRevealProgress.value,
                Role = BlockRole.SHAPEHINT,
                Spinning = !reduceMotion
            )
        }
        Row(
            modifier = Modifier.padding(horizontal = 1.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(answerEntityWidth, EntityHeight)
                    .onGloballyPositioned {
                        leftEntityCenter.value = targetBlockCoordinates.value?.localPositionOf(
                            sourceCoordinates = it,
                            relativeToSource = Offset(it.size.width / 2f, it.size.height / 2f)
                        )
                    }
            ) {
                EntityContainer(
                    PagedItems = AnswerLibraries,
                    TargetItem = TargetAnswer,
                    PagedStates = AnsListStates,
                    PagerState = AnsPagerState,
                    InitialRollPage = TargetOpIndex.coerceAtLeast(0),
                    IsHorizontalPaged = true,
                    Role = BlockRole.COERCEDANSWER,
                    InitialRollDelayMillis = 660L,
                    AnswerState = CurrentState,
                    ActiveTheme = Theme,
                    ExternalActivity = CoercionActivity,
                    Width = answerEntityWidth,
                    Height = EntityHeight,
                    ItemHeight = EntityItemHeight,
                    TextSize = TargetAnswerTextSize,
                    BackgroundSlot = { wheelState ->
                        Theme.DrawBackground(
                            state = wheelState.copy(Role = BlockRole.COERCEDANSWER),
                            modifier = Modifier.size(answerEntityWidth)
                        )
                    },
                    ValueShift = { BlockState.Ans = it },
                    ResetVersion = BlockState.ResetVersion,
                    VertScrollEnabled = AnsScrolling,
                    LoopingEnabled = true,
                    PlayInitialRoll = AnsScrolling && !BlockState.HasAnswerRollPlayed,
                    OnInitialRollStarted = { BlockState.HasAnswerRollPlayed = true },
                    TouchInput = false,
                    AnimateTargetChanges = false
                )
            }
            Box(
                modifier = Modifier.height(EquationHeight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "=",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    fontSize = EquationTextSize,
                    color = TextColor
                )
            }
            Box(
                modifier = Modifier
                    .size(answerEntityWidth, EntityHeight)
                    .onGloballyPositioned {
                        rightEntityCenter.value = targetBlockCoordinates.value?.localPositionOf(
                            sourceCoordinates = it,
                            relativeToSource = Offset(it.size.width / 2f, it.size.height / 2f)
                        )
                    }
            ) {
                EntityContainer(
                    Items = TargetNumberItems,
                    TargetItem = BlockState.TargetValue,
                    Role = BlockRole.TARGETANSWER,
                    InitialRollDelayMillis = 700L,
                    ActiveTheme = Theme,
                    State = TargetListState,
                    ValueShift = { BlockState.TargetValue = it },
                    ResetVersion = BlockState.ResetVersion,
                    VertScrollEnabled = true,
                    Width = answerEntityWidth,
                    Height = EntityHeight,
                    ItemHeight = EntityItemHeight,
                    TextSize = EntityTextSize,
                    TouchInput = false
                )
            }
        }
    }
}

@Composable
private fun BoxScope.OperationShapeOverlay(
    Theme: AuxiTheme,
    Operation: String,
    RotationTicks: Int,
    Center: Offset?,
    Size: Dp,
    ParentWidth: Dp,
    ParentHeight: Dp,
    RevealProgress: Float,
    Role: BlockRole = BlockRole.OPSHBG,
    Spinning: Boolean = false
) {
    if (Center == null) return
    val shapeSize = Size * 1.4f
    val clipContainerSize = Size * 2f
    val clipContainerSizePx = with(LocalDensity.current) { clipContainerSize.toPx() }
    val (parentWidthPx, parentHeightPx) = with(LocalDensity.current) {
        ParentWidth.toPx() to ParentHeight.toPx()
    }
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .offset {
                // requiredSize lets the independent box exceed the target block's
                // height. Compose centers an oversized child in its constrained
                // slot, so compensate for that internal centering here.
                val constrainedWidth = minOf(clipContainerSizePx, parentWidthPx)
                val constrainedHeight = minOf(clipContainerSizePx, parentHeightPx)
                IntOffset(
                    x = (Center.x - clipContainerSizePx / 2f +
                        (clipContainerSizePx - constrainedWidth) / 2f).roundToInt(),
                    y = (Center.y - clipContainerSizePx / 2f +
                        (clipContainerSizePx - constrainedHeight) / 2f).roundToInt()
                )
            }
            .requiredSize(clipContainerSize)
            .drawWithContent {
                val progress = RevealProgress.coerceIn(0f, 1f)
                if (progress > 0f) {
                    val clipRect = centeredExpansionRect(
                        canvasSize = size,
                        progress = progress,
                        initialSizePx = 0f
                    )
                    val clipShape = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = clipRect,
                                cornerRadius = CornerRadius(12.dp.toPx())
                            )
                        )
                    }
                    clipPath(clipShape) { this@drawWithContent.drawContent() }
                }
            }
    ) {
        Theme.DrawBackground(
            state = VisualState(
                Role = Role,
                ActiveIndex = RotationTicks,
                Value = Operation,
                RotationTicks = RotationTicks,
                Spinning = Spinning
            ),
            modifier = Modifier
                .align(Alignment.Center)
                .size(shapeSize)
        )
    }
}

internal fun findTargetHintOperations(
    targetValue: String,
    targetNumberValue: String? = null,
    operations: List<MathItemSource> = OperationList,
    numberItems: List<MathItemSource> = NumberList,
    numberItemsByOperation: Map<String, List<MathItemSource>> = emptyMap(),
    xNumberItems: List<MathItemSource>? = null,
    yNumberItems: List<MathItemSource>? = null
): List<String> {
    val target = targetValue.toFloatOrNull() ?: return emptyList()
    return operations.filter { operation ->
        val operationNumbers = numberItemsByOperation[operation.Value]
            ?.takeIf { it.isNotEmpty() }
            ?: numberItems
        val xChoices = xNumberItems ?: operationNumbers
        val yChoices = yNumberItems ?: operationNumbers
        xChoices.any xLoop@{ xItem ->
            val x = xItem.Value.toFloatOrNull() ?: return@xLoop false
            yChoices.any yLoop@{ yItem ->
                if (targetNumberValue != null && yItem.Value != targetNumberValue) {
                    return@yLoop false
                }
                val y = yItem.Value.toFloatOrNull() ?: return@yLoop false
                if ((operation.Value == "/" || operation.Value == "÷") && y == 0f) {
                    return@yLoop false
                }
                val result = MathEngine.Calculate(x, operation.Value, y) ?: return@yLoop false
                abs(result - target) < 0.0001f
            }
        }
    }.map { it.Value }
}

@Composable
fun ExpressionSourceBlock(
    Theme: AuxiTheme,
    CurrentState: Anstate,
    XScrolling: Boolean,
    YScrolling: Boolean,
    OPScrolling: Boolean,
    BlockState: MathBlockState,
    NumberItems: List<MathItemSource>,
    XNumberItems: List<MathItemSource> = NumberItems,
    YNumberItems: List<MathItemSource> = NumberItems,
    XListState: LazyListState,
    YListState: LazyListState,
    OPListState: LazyListState,
    BlockHeight: Dp = 160.dp,
    BackgroundHeight: Dp = 130.dp,
    WheelHeight: Dp = 140.dp,
    WheelItemHeight: Dp = 70.dp,
    NumberTextSize: TextUnit = MathEntityTextSize,
    OperationTextSize: TextUnit = MathEntityTextSize,
    AnimateTargetChanges: Boolean = false,
    TouchInput: Boolean = true,
    BlockWidth: Dp = 350.dp,
    BackgroundWidth: Dp = 350.dp,
    NumberEntityWidth: Dp = 120.dp,
    OperationEntityWidth: Dp = 100.dp,
    HorizontalSpacing: Dp = 1.dp
) {
    Box(
        modifier = Modifier
            .requiredSize(width = BlockWidth, height = BlockHeight),
        contentAlignment = Alignment.Center
    ) {
        Theme.DrawEquationFrame(
            state = VisualState(Role = BlockRole.BLOCKBACKGROUND, ActiveIndex = 0, NumberState = CurrentState),
            width = BackgroundWidth,
            height = BackgroundHeight
        )
        Row(
            modifier = Modifier.padding(horizontal = 1.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(HorizontalSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EntityContainer(
                Items = XNumberItems,
                TargetItem = BlockState.X,
                Role = if (XScrolling) BlockRole.XNUMBER else BlockRole.NLOCKED,
                BackgroundRole = BlockRole.XNUMBER,
                InitialRollDelayMillis = 400L,
                PlayInitialRoll = XScrolling && !BlockState.HasXInitialRollCompleted,
                ActiveTheme = Theme,
                Width = NumberEntityWidth,
                Height = WheelHeight,
                ItemHeight = WheelItemHeight,
                State = XListState,
                ValueShift = { BlockState.X = it },
                ResetVersion = BlockState.ResetVersion,
                OnInitialRollCompleted = { BlockState.HasXInitialRollCompleted = true },
                VertScrollEnabled = XScrolling,
                TextSize = NumberTextSize,
                AnimateTargetChanges = AnimateTargetChanges,
                TouchInput = TouchInput
            )
            EntityContainer(
                Items = OperationList,
                TargetItem = BlockState.OP,
                Role = BlockRole.OPLOCKED,
                CurrentValue = BlockState.OP.Value,
                Width = OperationEntityWidth,
                Height = WheelHeight,
                ItemHeight = WheelItemHeight,
                InitialRollDelayMillis = 0L,
                ActiveTheme = Theme,
                State = OPListState,
                FadeContentWhenIdle = false,
                ValueShift = { BlockState.OP = it },
                ResetVersion = BlockState.ResetVersion,
                VertScrollEnabled = OPScrolling,
                TextSize = OperationTextSize,
                TouchInput = TouchInput && OPScrolling
            )
            EntityContainer(
                Items = YNumberItems,
                TargetItem = BlockState.Y,
                Role = if (YScrolling) BlockRole.YNUMBER else BlockRole.NLOCKED,
                BackgroundRole = BlockRole.YNUMBER,
                InitialRollDelayMillis = 530L,
                PlayInitialRoll = YScrolling && !BlockState.HasYInitialRollCompleted,
                ActiveTheme = Theme,
                Width = NumberEntityWidth,
                Height = WheelHeight,
                ItemHeight = WheelItemHeight,
                State = YListState,
                ValueShift = { BlockState.Y = it },
                ResetVersion = BlockState.ResetVersion,
                OnInitialRollCompleted = { BlockState.HasYInitialRollCompleted = true },
                VertScrollEnabled = YScrolling,
                TextSize = NumberTextSize,
                AnimateTargetChanges = AnimateTargetChanges,
                TouchInput = TouchInput
            )
        }
    }
}
@Composable
fun ExpressionBlock(
    GradeContent: @Composable (Anstate, Any) -> Unit,
    BlockState: MathBlockState? = null,
    Theme: AuxiTheme? = null,
    HCEnabled: Boolean = true,
    VCEnabled: Boolean = true,
    IsAutoEvalEnabled: Boolean = true,
    XScrolling: Boolean = true,
    YScrolling: Boolean = true,
    OPScrolling: Boolean = true,
    AnsScrolling: Boolean = true,
    NumberItems: List<MathItemSource> = NumberList,
    NumberItemsByOperation: Map<String, List<MathItemSource>> = emptyMap(),
    AnswerLibraries: List<List<MathItemSource>> = OperationLibraries,
    Config: ProbGenConf = targetScreenEVariantConfig(AssessmentType.ADDITION),
    TargetAScrolling: Boolean = true,
    Title: String = "Target Number:",
    Subtitle: ((MathBlockState) -> String)? = null,
    TargetDescription: ((MathBlockState) -> String)? = null,
    TargetAnswerTextSize: TextUnit = MathEntityTextSize,
    answerCoercionBehavior: ReflectCoercionBehavior = ReflectCoercionBehavior()
) {
    val activeTheme = Theme ?: LocalAuxiSkin.current
    val EffectiveNumberItemsByOperation = remember(
        NumberItemsByOperation,
        Config.NumberRangesByOperation
    ) {
        when {
            NumberItemsByOperation.isNotEmpty() -> NumberItemsByOperation
            Config.NumberRangesByOperation.isNotEmpty() ->
                Config.NumberRangesByOperation.mapValues { (_, range) ->
                    range.map { value ->
                        MathItemSource(Display = value.toString(), Value = value.toString())
                    }
                }
            else -> emptyMap()
        }
    }
    val EffectiveNumberItems = remember(
        NumberItems,
        Config.NumberRange,
        EffectiveNumberItemsByOperation,
        Config.XNumberItems,
        Config.YNumberItems
    ) {
        when {
            Config.XNumberItems != null || Config.YNumberItems != null ->
                (listOfNotNull(Config.XNumberItems, Config.YNumberItems).flatten() +
                    EffectiveNumberItemsByOperation.values.flatten())
                    .distinctBy { it.Value }
            EffectiveNumberItemsByOperation.isNotEmpty() ->
                EffectiveNumberItemsByOperation.values.flatten().distinctBy { it.Value }
            NumberItems === NumberList -> {
                Config.NumberRange.map { value ->
                    MathItemSource(Display = value.toString(), Value = value.toString())
                }
            }
            else -> NumberItems
        }
    }
    val EffectiveAnswerLibraries = remember(
        AnswerLibraries,
        EffectiveNumberItems,
        EffectiveNumberItemsByOperation,
        Config.AllowTrivial,
        Config.AnswerItemsByOperation
    ) {
        val hasCompleteCustomLibraries = OperationList.all {
            it.Value in Config.AnswerItemsByOperation
        }
        val generatedLibraries = if (hasCompleteCustomLibraries && AnswerLibraries === OperationLibraries) {
            OperationList.map { operation -> Config.AnswerItemsByOperation.getValue(operation.Value) }
        } else if (AnswerLibraries === OperationLibraries) {
            if (EffectiveNumberItemsByOperation.isNotEmpty()) {
                buildAnswerLibrariesByOperation(
                    EffectiveNumberItemsByOperation,
                    EffectiveNumberItems,
                    Config.AllowTrivial
                )
            } else buildAnswerLibraries(EffectiveNumberItems, Config.AllowTrivial)
        } else AnswerLibraries
        generatedLibraries.mapIndexed { index, library ->
            val operation = OperationList.getOrNull(index)?.Value
            operation?.let { Config.AnswerItemsByOperation[it] } ?: library
        }
    }
    val DisplayAnswerLibraries = remember(
        AnswerLibraries,
        EffectiveAnswerLibraries,
        EffectiveNumberItems,
        EffectiveNumberItemsByOperation,
        Config.AnswerItemsByOperation
    ) {
        val hasCompleteCustomLibraries = OperationList.all {
            it.Value in Config.AnswerItemsByOperation
        }
        val generatedLibraries = if (hasCompleteCustomLibraries) {
            EffectiveAnswerLibraries
        } else if (EffectiveNumberItemsByOperation.isNotEmpty()) {
            buildDisplayAnswerLibraries(
                EffectiveNumberItemsByOperation,
                EffectiveNumberItems,
                EffectiveAnswerLibraries
            )
        } else buildDisplayAnswerLibraries(EffectiveNumberItems, EffectiveAnswerLibraries)
        generatedLibraries.mapIndexed { index, library ->
            val operation = OperationList.getOrNull(index)?.Value
            operation?.let { Config.AnswerItemsByOperation[it] } ?: library
        }
    }
    val GeneratedState = remember(
        BlockState,
        Config,
        EffectiveNumberItems,
        EffectiveNumberItemsByOperation,
        EffectiveAnswerLibraries
    ) {
        BlockState ?: MathBlockState.Generate(
            Config = Config,
            AvailableNumbers = EffectiveNumberItems,
            AvailableNumbersByOperation = EffectiveNumberItemsByOperation,
            AvailableAnswerLibraries = EffectiveAnswerLibraries
        )
    }
    ExpressionBlockContent(
        BlockState = GeneratedState,
        Theme = activeTheme,
        HCEnabled = HCEnabled,
        VCEnabled = VCEnabled,
        IsAutoEvalEnabled = IsAutoEvalEnabled,
        XScrolling = XScrolling,
        YScrolling = YScrolling,
        OPScrolling = OPScrolling,
        AnsScrolling = AnsScrolling,
        NumberItems = EffectiveNumberItems,
        XNumberItems = Config.XNumberItems,
        YNumberItems = Config.YNumberItems,
        NumberItemsByOperation = EffectiveNumberItemsByOperation,
        AnswerLibraries = DisplayAnswerLibraries,
        TargetAType = Config.TargetAType,
        GradeContent = GradeContent,
        Title = Title,
        Subtitle = Subtitle,
        TargetDescription = TargetDescription,
        TargetAnswerTextSize = TargetAnswerTextSize,
        answerCoercionBehavior = answerCoercionBehavior,
        EvaluateAsTargetPercent = Config.EvaluateAsTargetPercent,
        InteractiveSourcePercentCap = Config.InteractiveSourcePercentCap,
        InteractiveCoercionDelayMillis = Config.InteractiveCoercionDelayMillis
    )
}

@Composable
private fun ExpressionBlockContent(
    BlockState: MathBlockState,
    Theme: AuxiTheme,
    HCEnabled: Boolean,
    VCEnabled: Boolean,
    IsAutoEvalEnabled: Boolean,
    XScrolling: Boolean,
    YScrolling: Boolean,
    OPScrolling: Boolean,
    AnsScrolling: Boolean,
    NumberItems: List<MathItemSource>,
    XNumberItems: List<MathItemSource>?,
    YNumberItems: List<MathItemSource>?,
    NumberItemsByOperation: Map<String, List<MathItemSource>>,
    AnswerLibraries: List<List<MathItemSource>>,
    TargetAType: AssessmentType,
    GradeContent: @Composable (Anstate, Any) -> Unit,
    Title: String,
    Subtitle: ((MathBlockState) -> String)?,
    TargetDescription: ((MathBlockState) -> String)?,
    TargetAnswerTextSize: TextUnit,
    answerCoercionBehavior: ReflectCoercionBehavior,
    EvaluateAsTargetPercent: Boolean,
    InteractiveSourcePercentCap: Int?,
    InteractiveCoercionDelayMillis: Long
) {
    val reduceMotion = LocalReduceMotion.current
    val isReadOnlyReview = LocalAssessmentReviewMode.current
    val SourceNumberItems = NumberItemsByOperation[BlockState.OP.Value] ?: NumberItems
    val SourceXNumberItems = XNumberItems ?: SourceNumberItems
    val SourceYNumberItems = YNumberItems ?: SourceNumberItems

    LaunchedEffect(BlockState.OP.Value, SourceXNumberItems, SourceYNumberItems) {
        if (SourceXNumberItems.isEmpty() || SourceYNumberItems.isEmpty()) return@LaunchedEffect

        fun nearestAllowedNumber(
            current: MathItemSource,
            choices: List<MathItemSource>
        ): MathItemSource = choices.minByOrNull { candidate ->
                abs(
                    (candidate.Value.toFloatOrNull() ?: 0f) -
                        (current.Value.toFloatOrNull() ?: 0f)
                )
            } ?: choices.first()

        if (SourceXNumberItems.none { it.Value == BlockState.X.Value }) {
            BlockState.X = nearestAllowedNumber(BlockState.X, SourceXNumberItems)
        }
        if (SourceYNumberItems.none { it.Value == BlockState.Y.Value }) {
            BlockState.Y = nearestAllowedNumber(BlockState.Y, SourceYNumberItems)
        }
    }

    val InitX = remember(BlockState, XScrolling, SourceXNumberItems, BlockState.HasXInitialRollCompleted) {
        val selected = SourceXNumberItems.indexOfFirst { it.Value == BlockState.X.Value }.coerceAtLeast(0)
        val initial = if (XScrolling && !BlockState.HasXInitialRollCompleted) {
            SourceXNumberItems.indexOfFirst { it.Value == "0" }.coerceAtLeast(0)
        } else selected
        if (XScrolling) wheelIndex(initial, SourceXNumberItems.size) else initial
    }
    val InitY = remember(BlockState, YScrolling, SourceYNumberItems, BlockState.HasYInitialRollCompleted) {
        val selected = SourceYNumberItems.indexOfFirst { it.Value == BlockState.Y.Value }.coerceAtLeast(0)
        val initial = if (YScrolling && !BlockState.HasYInitialRollCompleted) {
            SourceYNumberItems.indexOfFirst { it.Value == "0" }.coerceAtLeast(0)
        } else selected
        if (YScrolling) wheelIndex(initial, SourceYNumberItems.size) else initial
    }
    val InitOp = remember(BlockState, OPScrolling) {
        val selectedIndex = OperationList.indexOfFirst { it.Value == BlockState.OP.Value }.coerceAtLeast(0)
        if (OPScrolling) wheelIndex(selectedIndex, OperationList.size) else selectedIndex
    }
    val InitialTargetAOperationIndex = remember(BlockState) {
        MathEngine.CoerceHorizontalIndex(BlockState.OP.Value).coerceAtLeast(0)
    }
    val TargetAOperationIndex = when (TargetAType) {
        AssessmentType.ADDITION -> 0
        AssessmentType.SUBTRACTION -> 1
        AssessmentType.MULTIPLICATION -> 2
        AssessmentType.DIVISION -> 3
        AssessmentType.RANDOM -> InitialTargetAOperationIndex
    }
    val InitialTargetA = remember(BlockState) { BlockState.TargetValue }
    val TargetAItems = remember(BlockState, TargetAOperationIndex, AnswerLibraries, NumberItems, InitialTargetA) {
        val library = AnswerLibraries.getOrNull(TargetAOperationIndex)
            ?.takeIf { it.isNotEmpty() }
            ?: NumberItems
        if (library.any { it.Value == InitialTargetA.Value }) library
        else library + InitialTargetA
    }
    val TargetHintOperations = remember(
        BlockState.TargetValue.Value,
        BlockState.TargetSecondaryValue?.Value,
        BlockState.OP.Value,
        NumberItems,
        NumberItemsByOperation,
        XNumberItems,
        YNumberItems,
        OPScrolling,
        EvaluateAsTargetPercent
    ) {
        findTargetHintOperations(
            targetValue = BlockState.TargetValue.Value,
            targetNumberValue = BlockState.TargetSecondaryValue?.Value
                .takeIf { EvaluateAsTargetPercent },
            operations = if (OPScrolling) OperationList else listOf(BlockState.OP),
            numberItems = NumberItems,
            numberItemsByOperation = NumberItemsByOperation,
            xNumberItems = XNumberItems,
            yNumberItems = YNumberItems
        )
    }
    val InitTargetA = remember(BlockState, TargetAItems) {
        val selectedIndex = TargetAItems.indexOfFirst { it.Value == BlockState.TargetValue.Value }.coerceAtLeast(0)
        wheelIndex(selectedIndex, TargetAItems.size)
    }
    val XListState = rememberLazyListState(initialFirstVisibleItemIndex = InitX)
    val YListState = rememberLazyListState(initialFirstVisibleItemIndex = InitY)
    val OPListState = rememberLazyListState(initialFirstVisibleItemIndex = InitOp)
    val operationRotationTicks = rememberValueRotationTicks(BlockState.OP.Value, OperationList)
    val TargetAListState = rememberLazyListState(initialFirstVisibleItemIndex = InitTargetA)
    LaunchedEffect(
        BlockState.OP.Value,
        SourceXNumberItems,
        SourceYNumberItems,
        InteractiveSourcePercentCap
    ) {
        val cap = InteractiveSourcePercentCap ?: return@LaunchedEffect
        fun currentPercent(xValue: String, yValue: String): Float? {
            val x = xValue.toFloatOrNull() ?: return null
            val y = yValue.toFloatOrNull() ?: return null
            return MathEngine.Calculate(x, BlockState.OP.Value, y)?.times(100f)
        }

        var correctionJob: Job? = null
        var correctionInProgress = false
        var previousWheelIndex = XListState.firstVisibleItemIndex
        var lastScrollDirection = 0
        snapshotFlow {
            Triple(BlockState.X.Value, BlockState.Y.Value, XListState.firstVisibleItemIndex)
        }.collect { (xValue, yValue, wheelIndex) ->
            val wheelDelta = wheelIndex - previousWheelIndex
            if (wheelDelta != 0) lastScrollDirection = wheelDelta.compareTo(0)
            previousWheelIndex = wheelIndex
            if (correctionInProgress) return@collect

            correctionJob?.cancel()
            val percent = currentPercent(xValue, yValue) ?: return@collect
            if (percent <= cap) return@collect

            correctionJob = this@LaunchedEffect.launch {
                delay(InteractiveCoercionDelayMillis.milliseconds)
                val latestX = BlockState.X.Value
                val latestY = BlockState.Y.Value
                val latestPercent = currentPercent(latestX, latestY) ?: return@launch
                if (latestPercent <= cap) return@launch

                val nearestAllowedX = SourceXNumberItems
                    .filter { candidate ->
                        (currentPercent(candidate.Value, latestY) ?: Float.POSITIVE_INFINITY) <= cap
                    }
                    .minByOrNull { candidate ->
                        abs(
                            (candidate.Value.toFloatOrNull() ?: Float.POSITIVE_INFINITY) -
                                    (latestX.toFloatOrNull() ?: 0f)
                        )
                    } ?: return@launch
                val targetIndex = SourceXNumberItems.indexOfFirst {
                    it.Value == nearestAllowedX.Value
                }
                if (targetIndex < 0) return@launch

                val currentWheelIndex = XListState.firstVisibleItemIndex
                val destination = if (lastScrollDirection == 0) {
                    nearestWheelIndex(targetIndex, currentWheelIndex, SourceXNumberItems.size)
                } else {
                    directionalWheelIndex(
                        targetIndex,
                        currentWheelIndex,
                        SourceXNumberItems.size,
                        -lastScrollDirection
                    )
                }
                correctionInProgress = true
                try {
                    XListState.animateScrollToItem(destination)
                } finally {
                    correctionInProgress = false
                }
                if (BlockState.X.Value != nearestAllowedX.Value) {
                    BlockState.X = nearestAllowedX
                }
            }
        }
    }
    val TargetPosition = remember(
        BlockState.X.Value,
        BlockState.OP.Value,
        BlockState.Y.Value,
        AnswerLibraries,
        EvaluateAsTargetPercent
    ) {
        if (EvaluateAsTargetPercent) {
            val operationIndex = MathEngine.CoerceHorizontalIndex(BlockState.OP.Value)
            // The percentage answer wheel stores ratios at hundredth precision;
            // normalize the live quotient before looking up its destination.
            val targetFraction = MathEngine.Calculate(
                BlockState.X.Value.toFloatOrNull() ?: Float.NaN,
                BlockState.OP.Value,
                BlockState.Y.Value.toFloatOrNull() ?: Float.NaN
            )?.let { (it * 100f).roundToInt() / 100f } ?: Float.NaN
            val answerLibrary = AnswerLibraries.getOrNull(operationIndex).orEmpty()
            val answerIndex = answerLibrary.indexOfFirst { item ->
                val value = item.Value.toFloatOrNull()
                value != null && abs(value - targetFraction) < 0.0001f
            }
            AnswerPosition(operationIndex, answerIndex)
        } else {
            MathEngine.CoercePosition(
                XVal = BlockState.X.Value,
                OpVal = BlockState.OP.Value,
                YVal = BlockState.Y.Value,
                AnswerLibraries = AnswerLibraries
            )
        }
    }
    val TargetOpIndex = TargetPosition.HorizontalIndex
    val AnsPagerState = rememberPagerState(initialPage = TargetOpIndex.coerceAtLeast(0)) { AnswerLibraries.size }
    val answerCoercionActivity = remember(AnsPagerState) { mutableStateOf(false) }
    val TargetAnswer = remember(
        BlockState.Ans,
        TargetPosition,
        VCEnabled
    ) {
        val operationIndex = TargetPosition.HorizontalIndex
        val answerIndex = TargetPosition.VerticalIndex
        if (VCEnabled && operationIndex in AnswerLibraries.indices &&
            answerIndex in AnswerLibraries[operationIndex].indices
        ) AnswerLibraries[operationIndex][answerIndex]
        else BlockState.Ans
    }
    val AnsListStates = List(AnswerLibraries.size) { PageIdx ->
        val InitAnsIdx = if (PageIdx == TargetOpIndex) {
            AnswerLibraries[PageIdx].indexOfFirst { it.Display == TargetAnswer.Display }.coerceAtLeast(0)
        } else 0
        val initialIndex = if (!BlockState.HasAnswerRollPlayed) {
            wheelIndex(
                AnswerLibraries[PageIdx].indexOfFirst { it.Display == "0" }.coerceAtLeast(0),
                AnswerLibraries[PageIdx].size
            )
        } else {
            wheelIndex(InitAnsIdx, AnswerLibraries[PageIdx].size)
        }
        rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    }
    LaunchedEffect(TargetOpIndex, HCEnabled, AnswerLibraries, reduceMotion) {
        if (!HCEnabled || TargetOpIndex !in AnswerLibraries.indices) return@LaunchedEffect

        val PagerIsAlreadySettledAtTarget =
            !AnsPagerState.isScrollInProgress &&
                    AnsPagerState.settledPage == TargetOpIndex &&
                    AnsPagerState.currentPage == TargetOpIndex &&
                    abs(AnsPagerState.currentPageOffsetFraction) < 0.001f
        if (!PagerIsAlreadySettledAtTarget) {
            AnsPagerState.animateScrollToPage(
                page = TargetOpIndex,
                animationSpec = tween(
                    durationMillis = motionDuration(450, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
        }
    }
    ReflectCoercionEffect(
        blockState = BlockState,
        targetPosition = TargetPosition,
        answerLibraries = AnswerLibraries,
        answerListStates = AnsListStates,
        xListState = XListState,
        yListState = YListState,
        answerScrolling = AnsScrolling,
        enabled = VCEnabled,
        behavior = answerCoercionBehavior,
        activityState = answerCoercionActivity
    )
    val CurrentState = remember(
        BlockState.X,
        BlockState.Y,
        BlockState.OP,
        BlockState.Ans,
        BlockState.TargetValue,
        IsAutoEvalEnabled
    ) {
        BlockState.Evaluate(IsAutoEvalEnabled, compareTarget = true)
    }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Theme.DrawBackground(
            state = VisualState(
                Role = BlockRole.APPBG,
                ActiveIndex = 0,
                NumberState = CurrentState
            ),
            modifier = Modifier.fillMaxSize()
        )
        AdaptivePageContent {
        val tabletLandscape = LocalAdaptiveWindowProfile.current.supports(
            AdaptiveContentProfile.TabletLandscape
        )
        val targetInfo: @Composable () -> Unit = {
            InfoContainer(state = CurrentState, modifier = Modifier.fillMaxWidth()) {
                GradeContent(
                    CurrentState,
                    listOf(
                        BlockState.X.Value,
                        BlockState.OP.Value,
                        BlockState.Y.Value,
                        BlockState.Ans.Value,
                        BlockState.TargetValue.Value
                    )
                )
                Text(
                    text = Title,
                    style = AdaptiveTitleStyle(),
                    textAlign = TextAlign.Center
                )
                Subtitle?.invoke(BlockState)?.takeIf { it.isNotBlank() }?.let { subtitle ->
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = TargetDescription?.invoke(BlockState) ?: BlockState.TargetValue.Display,
                    style = MaterialTheme.typography.displayLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
        val targetBlock: @Composable () -> Unit = { ExpressionTargetBlock(
                Theme = Theme,
                AnsScrolling = AnsScrolling,
                BlockState = BlockState,
                AnswerLibraries = AnswerLibraries,
                TargetAnswer = TargetAnswer,
                TargetOpIndex = TargetOpIndex,
                AnsListStates = AnsListStates,
                AnsPagerState = AnsPagerState,
                TargetNumberItems = TargetAItems,
                TargetHintOperations = TargetHintOperations,
                EntityTextSize = TargetAnswerTextSize,
                TargetAnswerTextSize = TargetAnswerTextSize,
                TargetListState = TargetAListState,
                OperationRotationTicks = operationRotationTicks,
                CurrentState = CurrentState,
                CoercionActivity = answerCoercionActivity
        ) }
        val sourceBlock: @Composable () -> Unit = { ExpressionSourceBlock(
                Theme = Theme,
                CurrentState = CurrentState,
                XScrolling = XScrolling,
                YScrolling = YScrolling,
                OPScrolling = OPScrolling,
                BlockState = BlockState,
                NumberItems = SourceNumberItems,
                XNumberItems = SourceXNumberItems,
                YNumberItems = SourceYNumberItems,
                XListState = XListState,
                YListState = YListState,
                OPListState = OPListState,
                TouchInput = !isReadOnlyReview,
                BlockWidth = 350.dp,
                BackgroundWidth = 350.dp,
                NumberEntityWidth = 115.dp,
                OperationEntityWidth = 90.dp,
                HorizontalSpacing = 0.dp
        ) }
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
                            FitContentToWidth(350.dp, 150.dp) { targetBlock() }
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
                    FitContentToWidth(350.dp, 160.dp) { sourceBlock() }
                }
            }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                targetInfo()
                FitContentToWidth(350.dp, 150.dp) { targetBlock() }
                FitContentToWidth(350.dp, 160.dp) { sourceBlock() }
            }
        }
        }
    }
}
