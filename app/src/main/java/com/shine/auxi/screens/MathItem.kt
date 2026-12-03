package com.shine.auxi.screens
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentHistory
import com.shine.auxi.BlockRole
import com.shine.auxi.MathEngine
import com.shine.auxi.MathItemSource
import com.shine.auxi.NumberList
import com.shine.auxi.OperationLibraries
import com.shine.auxi.OperationList
import com.shine.auxi.ProbGenConf
import com.shine.auxi.R
import com.shine.auxi.SoundProfiles
import com.shine.auxi.VisualState
import com.shine.auxi.algorithms.ProblemGenerator
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.settings.LocalSoundEnabled
import com.shine.auxi.settings.LocalVibrationEnabled
import com.shine.auxi.skins.AuxiTheme
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.skins.SkinEvent
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

val LocalPageSettled = staticCompositionLocalOf { true }
val LocalPageBackgroundTopInset = staticCompositionLocalOf { 0.dp }
val LocalPagerWheelGestureActive = staticCompositionLocalOf<(Boolean) -> Unit>({ { } })
val LocalAutoLockExemptWheelGestureActive = staticCompositionLocalOf<(Boolean) -> Unit>({ { } })
val MathEntityTextSize = 44.sp
class MathBlockState(
    iX: MathItemSource = NumberList[0],
    iY: MathItemSource = NumberList[0],
    iOP: MathItemSource = OperationList[0],
    iAns: MathItemSource = run {
        val OpIdx = MathEngine.CoerceHorizontalIndex(iOP.Value).coerceAtLeast(0)
        val TargetLib = OperationLibraries[OpIdx]
        TargetLib.firstOrNull { it.Display == "0" } ?: TargetLib[0]
    },
    iTargetA: MathItemSource = iAns,
    iTargetB: MathItemSource? = null,
    val evaluateAsTargetPercent: Boolean = false
) {
    private val OriginalX = iX
    private val OriginalY = iY
    private val OriginalOP = iOP
    private val OriginalAns = iAns
    private val OriginalTargetValue = iTargetA
    var X by mutableStateOf(iX)
    var Y by mutableStateOf(iY)
    var OP by mutableStateOf(iOP)
    var Ans by mutableStateOf(iAns)
    var TargetValue by mutableStateOf(iTargetA)
    var TargetSecondaryValue by mutableStateOf(iTargetB)
    var HasAnswerRollPlayed = false
    var HasXInitialRollCompleted = false
    var HasYInitialRollCompleted = false
    val HasUserModified: Boolean
        get() = X.Value != OriginalX.Value ||
                Y.Value != OriginalY.Value ||
                OP.Value != OriginalOP.Value ||
                TargetValue.Value != OriginalTargetValue.Value
    var ResetVersion by mutableIntStateOf(0)
        private set

    fun ResetToInitialValues() {
        X = OriginalX
        Y = OriginalY
        OP = OriginalOP
        Ans = OriginalAns
        TargetValue = OriginalTargetValue
        ResetVersion++
    }

    fun Evaluate(
        isAutomaticEnabled: Boolean,
        compareTarget: Boolean = false
    ): Anstate {
        if (!isAutomaticEnabled) return Anstate.INVALID
        return if (evaluateAsTargetPercent) {
            EvaluateTargetPercent()
        } else {
            Anstate.Evaluate(
                x = X.Value,
                op = OP.Value,
                y = Y.Value,
                ans = Ans.Value,
                target = TargetValue.Value,
                compareTarget = compareTarget
            )
        }
    }

    private fun EvaluateTargetPercent(): Anstate {
        val targetPercent = (TargetValue.Value.toFloatOrNull() ?: return Anstate.INVALID) * 100f
        val sourceAnswer = MathEngine.Calculate(X.Value.toFloatOrNull() ?: return Anstate.INVALID,
            OP.Value,
            Y.Value.toFloatOrNull() ?: return Anstate.INVALID
        ) ?: return Anstate.INVALID
        val inputPercent = sourceAnswer * 100f
        val targetNumber = TargetSecondaryValue?.Value?.toFloatOrNull() ?: return Anstate.INVALID
        val inputNumber = Y.Value.toFloatOrNull() ?: return Anstate.INVALID
        val percentDifference = abs(inputPercent - targetPercent)
        return when {
            percentDifference < 0.001f && abs(inputNumber - targetNumber) < 0.001f ->
                Anstate.VALID
            percentDifference < 0.001f -> Anstate.TRIVIAL
            percentDifference <= 2f -> Anstate.PERCH
            else -> Anstate.INVALID
        }
    }

    companion object {
        fun Generate(
            Config: ProbGenConf = ProbGenConf(),
            AvailableNumbers: List<MathItemSource> = NumberList,
            AvailableNumbersByOperation: Map<String, List<MathItemSource>> = emptyMap(),
            AvailableAnswerLibraries: List<List<MathItemSource>> = OperationLibraries,
            History: AssessmentHistory? = null
        ): MathBlockState {
            val seed = ProblemGenerator.GenerateProblem(
                Config = Config,
                AvailableNumbers = AvailableNumbers,
                AvailableNumbersByOperation = AvailableNumbersByOperation,
                AvailableAnswerLibraries = AvailableAnswerLibraries,
                History = History
            )
            return MathBlockState(
                iX = seed.XItem,
                iY = seed.YItem,
                iOP = seed.OPItem,
                iAns = seed.AnsItem,
                iTargetA = seed.TargetAItem,
                iTargetB = seed.TargetSecondaryItem,
                evaluateAsTargetPercent = seed.EvaluateAsTargetPercent
            )
        }
    }
}
// A little over fifty repeats in each direction keeps wheel scrolling continuous
// while avoiding oversized virtual lists on large input ranges.
private const val WHEEL_CYCLES = 101
private const val WHEEL_MIDDLE_CYCLE = WHEEL_CYCLES / 2
internal fun wheelIndex(itemIndex: Int, itemCount: Int): Int =
    if (itemCount <= 0) 0
    else WHEEL_MIDDLE_CYCLE * itemCount + itemIndex.coerceIn(0, itemCount - 1)
@Composable
internal fun rememberWheelRotationTicks(
    State: LazyListState,
    ItemCount: Int,
    IsLooping: Boolean
): Int {
    val rotationTicks = remember(State) { mutableIntStateOf(0) }
    LaunchedEffect(State, ItemCount, IsLooping) {
        var previousIndex = State.firstVisibleItemIndex
        snapshotFlow { State.firstVisibleItemIndex }.collect { currentIndex ->
            val movement = currentIndex - previousIndex
            val edge = ItemCount * 2
            val centerStart = ItemCount * (WHEEL_MIDDLE_CYCLE - 2)
            val centerEnd = ItemCount * (WHEEL_MIDDLE_CYCLE + 2)
            val wasLoopRecentered = IsLooping && (
                (previousIndex < edge && currentIndex in centerStart..centerEnd) ||
                    (previousIndex > ItemCount * (WHEEL_CYCLES - 3) &&
                        currentIndex in centerStart..centerEnd)
                )
            if (movement != 0 && !wasLoopRecentered) {
                rotationTicks.intValue += movement
            }
            // The far jump from an edge back to the middle is not wheel motion.
            previousIndex = currentIndex
        }
    }
    return rotationTicks.intValue
}
@Composable
internal fun rememberValueRotationTicks(value: String, Items: List<MathItemSource>): Int {
    val previousIndex = remember(Items) {
        mutableIntStateOf(Items.indexOfFirst { it.Value == value })
    }
    val rotationTicks = remember(Items) { mutableIntStateOf(0) }
    val currentIndex = Items.indexOfFirst { it.Value == value }
    SideEffect {
        val oldIndex = previousIndex.intValue
        if (currentIndex >= 0 && oldIndex >= 0 && currentIndex != oldIndex) {
            var movement = currentIndex - oldIndex
            val midpoint = Items.size / 2
            if (movement > midpoint) movement -= Items.size
            if (movement < -midpoint) movement += Items.size
            rotationTicks.intValue += movement
        }
        previousIndex.intValue = currentIndex
    }
    return rotationTicks.intValue
}
internal fun wheelItemIndex(virtualIndex: Int, itemCount: Int): Int =
    if (itemCount <= 0) 0 else ((virtualIndex % itemCount) + itemCount) % itemCount
internal fun nearestWheelIndex(itemIndex: Int, currentIndex: Int, itemCount: Int):
        Int {
        if (itemCount <= 0) return 0
        val currentCycle = currentIndex / itemCount
        val candidates = (currentCycle - 1..currentCycle + 1).map{ cycle ->
            cycle * itemCount + itemIndex
        }
        return candidates.minBy { abs(it - currentIndex) }.coerceIn(0, WHEEL_CYCLES * itemCount - 1)
}
internal fun directionalWheelIndex(
    itemIndex: Int,
    currentIndex: Int,
    itemCount: Int,
    direction: Int
): Int {
    if (itemCount <= 0) return currentIndex
    if (direction == 0) {
        return nearestWheelIndex(itemIndex, currentIndex, itemCount)
    }
    if (wheelItemIndex(currentIndex, itemCount) == itemIndex) return currentIndex

    val currentCycle = currentIndex / itemCount
    val candidates = (currentCycle - 2..currentCycle + 2)
        .map { cycle -> cycle * itemCount + itemIndex }
        .filter { candidate ->
            if (direction > 0) candidate > currentIndex else candidate < currentIndex
        }
    val destination = candidates.minByOrNull { abs(it - currentIndex) }
        ?: return nearestWheelIndex(itemIndex, currentIndex, itemCount)
    return destination.coerceIn(0, WHEEL_CYCLES * itemCount - 1)
}
internal fun updateVariableWheelDirection(
    previousWheelIndices: IntArray,
    currentXIndex: Int,
    currentYIndex: Int,
    operation: String = ""
): Int {
    val xDelta = currentXIndex - previousWheelIndices[0]
    val yDelta = currentYIndex - previousWheelIndices[1]
    previousWheelIndices[0] = currentXIndex
    previousWheelIndices[1] = currentYIndex

    val xDirection = xDelta.compareTo(0)
    val yDirection = yDelta.compareTo(0)
    // Increasing Y lowers X - Y, so its answer wheel must travel opposite the Y wheel.
    val yAnswerDirection = if (operation == "-" || operation == "−") {
        -yDirection
    } else yDirection
    return when {
        xDirection == 0 -> yAnswerDirection
        yDirection == 0 -> xDirection
        abs(xDelta) >= abs(yDelta) -> xDirection
        else -> yAnswerDirection
    }
}
@Composable
fun EntityContainer(
    Items: List<MathItemSource> = emptyList(),
    PagedItems: List<List<MathItemSource>> = emptyList(),
    TargetItem: MathItemSource? = null,
    IsHorizontalPaged: Boolean = false,
    Role: BlockRole = BlockRole.NUMBER,
    BackgroundRole: BlockRole? = null,
    CurrentValue: String? = null,
    AnswerState: Anstate = Anstate.INVALID,
    ActiveTheme: AuxiTheme? = null,
    Width: Dp = if (
        Role == BlockRole.OPERATION ||
        Role == BlockRole.OPLOCKED
        ) 100.dp else 85.dp,
    Height: Dp = 100.dp,
    ItemHeight: Dp = 50.dp,
    State: LazyListState = rememberLazyListState(),
    PagedStates: List<LazyListState> = emptyList(),
    PagerState: PagerState = rememberPagerState { PagedItems.size },
    BackgroundSlot: (@Composable (VisualState) -> Unit)? = null,
    ValueShift: (MathItemSource) -> Unit,
    ResetVersion: Int = 0,
    VertScrollEnabled: Boolean = true,
    TouchInput: Boolean = true,
    FadeContentWhenIdle: Boolean? = null,
    LoopingEnabled: Boolean = VertScrollEnabled,
    HorScrollEnabled: Boolean = false,
    PlayInitialRoll: Boolean = true,
    OnInitialRollStarted: () -> Unit = {},
    OnInitialRollCompleted: () -> Unit = {},
    InitialRollDelayMillis: Long = 0L,
    InitialRollPage: Int = 0,
    TextSize : TextUnit = MathEntityTextSize,
    AnimateTargetChanges: Boolean = false,
    TargetChangeDirection: Int = 0,
    ContentOffsetY: Float = 0f,
    GuideRequestVersion: Int = 0,
    ExternalActivity: State<Boolean>? = null,
    GuideCooldownMillis: Long = 5_000L
) {
    val resolvedTheme = ActiveTheme ?: LocalAuxiSkin.current
    val visualRole = BackgroundRole ?: if (Role == BlockRole.NLOCKED) BlockRole.NUMBER else Role
    val fadeEntityContentWhenIdle = Role != BlockRole.SCORE &&
        (FadeContentWhenIdle ?: resolvedTheme.fadeEntityContentsWhenIdle)
    val semanticItems = (Items + PagedItems.flatten()).distinctBy { it.Value }
    val itemsForDisplay = remember(resolvedTheme, visualRole, Items) {
        resolvedTheme.entityItems(visualRole, Items) ?: Items
    }
    val pagedItemsForDisplay = remember(resolvedTheme, visualRole, PagedItems) {
        PagedItems.map { pageItems ->
            resolvedTheme.entityItems(visualRole, pageItems) ?: pageItems
        }
    }
    val onDisplayValueShift: (MathItemSource) -> Unit = { displayItem ->
        ValueShift(semanticItems.firstOrNull { it.Value == displayItem.Value } ?: displayItem)
    }
    if (IsHorizontalPaged && PagedItems.isNotEmpty()) {
        HorizontalPager(
            state = PagerState,
            userScrollEnabled = HorScrollEnabled && TouchInput,
            modifier = Modifier
                .width(Width)
                .height(Height)
        ) { PageIndex ->
            val TargetItems = pagedItemsForDisplay.getOrElse(PageIndex) { emptyList() }
            val TargetState = PagedStates.getOrElse(PageIndex) { rememberLazyListState() }
            SingleNumberColumn(
                Items = TargetItems,
                TargetItem = TargetItem,
                Role = Role,
                VisualRole = visualRole,
                CurrentValue = CurrentValue,
                AnswerState = AnswerState,
                ActiveTheme = resolvedTheme,
                Width = Width,
                Height = Height,
                ItemHeight = ItemHeight,
                State = TargetState,
                BackgroundSlot = BackgroundSlot,
                ValueShift = onDisplayValueShift,
                ResetVersion = ResetVersion,
                VertScrollEnabled = VertScrollEnabled,
                TouchInput = TouchInput,
                FadeContentWhenIdle = fadeEntityContentWhenIdle,
                LoopingEnabled = LoopingEnabled,
                OnInitialRollStarted = OnInitialRollStarted,
                OnInitialRollCompleted = OnInitialRollCompleted,
                RollToInitialValue = PlayInitialRoll && PageIndex == InitialRollPage,
                InitialRollDelayMillis = InitialRollDelayMillis,
                TextSize = TextSize,
                AnimateTargetChanges = AnimateTargetChanges,
                TargetChangeDirection = TargetChangeDirection,
                ContentOffsetY = ContentOffsetY,
                GuideRequestVersion = GuideRequestVersion,
                ExternalActivity = ExternalActivity,
                GuideCooldownMillis = GuideCooldownMillis
            )
        }
    } else {
        SingleNumberColumn(
            Items = itemsForDisplay,
            TargetItem = TargetItem,
            Role = Role,
            VisualRole = visualRole,
            CurrentValue = CurrentValue,
            AnswerState = AnswerState,
            ActiveTheme = resolvedTheme,
            Width = Width,
            Height = Height,
            ItemHeight = ItemHeight,
            State = State,
            BackgroundSlot = BackgroundSlot,
            ValueShift = onDisplayValueShift,
            ResetVersion = ResetVersion,
            VertScrollEnabled = VertScrollEnabled,
            TouchInput = TouchInput,
            FadeContentWhenIdle = fadeEntityContentWhenIdle,
            LoopingEnabled = LoopingEnabled,
            OnInitialRollStarted = OnInitialRollStarted,
            OnInitialRollCompleted = OnInitialRollCompleted,
            RollToInitialValue = PlayInitialRoll,
            InitialRollDelayMillis = InitialRollDelayMillis,
            TextSize = TextSize,
            AnimateTargetChanges = AnimateTargetChanges,
            TargetChangeDirection = TargetChangeDirection,
            ContentOffsetY = ContentOffsetY,
            GuideRequestVersion = GuideRequestVersion,
            ExternalActivity = ExternalActivity,
            GuideCooldownMillis = GuideCooldownMillis
        )
    }
}
@Composable
private fun SingleNumberColumn(
    Items: List<MathItemSource>,
    TargetItem: MathItemSource?,
    Role: BlockRole,
    VisualRole: BlockRole,
    CurrentValue: String?,
    AnswerState: Anstate,
    ActiveTheme: AuxiTheme,
    Width: Dp,
    Height: Dp,
    ItemHeight: Dp,
    VertScrollEnabled: Boolean,
    State: LazyListState,
    BackgroundSlot: (@Composable (VisualState) -> Unit)?,
    ValueShift: (MathItemSource) -> Unit,
    ResetVersion: Int,
    TouchInput: Boolean,
    FadeContentWhenIdle: Boolean,
    LoopingEnabled: Boolean,
    RollToInitialValue: Boolean = true,
    OnInitialRollStarted: () -> Unit,
    OnInitialRollCompleted: () -> Unit,
    InitialRollDelayMillis: Long = 0L,
    TextSize: TextUnit = MathEntityTextSize,
    AnimateTargetChanges: Boolean = false,
    TargetChangeDirection: Int = 0,
    ContentOffsetY: Float = 0f,
    GuideRequestVersion: Int = 0,
    ExternalActivity: State<Boolean>? = null,
    GuideCooldownMillis: Long = 5_000L
) {
    val OnPagerWheelGestureActive = LocalPagerWheelGestureActive.current
    val OnAutoLockExemptWheelGestureActive = LocalAutoLockExemptWheelGestureActive.current
    val EntityGuide = LocalEntityGuideRegistry.current
    val reportPagerSwipeEntityBounds = LocalPagerSwipeEntityBoundsChanged.current
    val EntityGuideKey = remember(State) { Any() }
    val isReadOnlyEntity = !TouchInput && Role != BlockRole.SCORE
    val isReadOnlyAnswerEntity = isReadOnlyEntity && Role in setOf(
        BlockRole.COERCEDANSWER,
        BlockRole.TARGETANSWER
    )
    val excludesPagerSwipeHint = Role in setOf(
        BlockRole.XNUMBER,
        BlockRole.YNUMBER,
        BlockRole.OPERATION,
        BlockRole.OPLOCKED,
        BlockRole.EXPONENTVALUE,
        BlockRole.TOTALCOUNT,
        BlockRole.ANSWER,
        BlockRole.COERCEDANSWER,
        BlockRole.TARGETANSWER,
        BlockRole.NLOCKED
    )
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val canPlayGuide = TouchInput && VertScrollEnabled
    var guideRequestVersion by remember(State) { mutableIntStateOf(0) }
    val playLocalGuide: () -> Unit = remember(State) {
        { guideRequestVersion++; Unit }
    }
    val guideAlpha = remember(State) { Animatable(0f) }
    var IsRolling by remember { mutableStateOf(false) }
    val guideProgress = remember(State) { Animatable(0f) }
    val guideTrailProgress = remember(State) { Animatable(0f) }
    val guideContentOffset = remember(State) { Animatable(0f) }
    var guideDirection by remember(State) { mutableIntStateOf(-1) }
    val guideNudgePx = with(density) { 8.dp.toPx() }
    val guideOrbSize = minOf(30.dp, Height)
    val guideOrbRadiusPx = with(density) { guideOrbSize.toPx() / 2f }
    val guideTravelPx = with(density) {
        (Height - guideOrbSize).coerceAtLeast(0.dp).toPx()
    }
    val guideBottomStartYPx = guideOrbRadiusPx + guideTravelPx
    val fadeEntityContentWhenIdle = FadeContentWhenIdle
    var lastTapGuideAtMillis by remember(State) { mutableLongStateOf(0L) }
    var readOnlyAnswerRevealVersion by remember(State) { mutableIntStateOf(0) }
    var isReadOnlyAnswerRevealed by remember(State) { mutableStateOf(false) }
    val idleContentAlpha = remember(State) { Animatable(1f) }
    LaunchedEffect(State, fadeEntityContentWhenIdle, reduceMotion, TargetItem?.Value, ExternalActivity) {
        if (!fadeEntityContentWhenIdle) {
            idleContentAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        // A new coerced target is activity too, even if the wheel is already at
        // that item and LazyListState never reports a scroll.
        idleContentAlpha.snapTo(1f)
        snapshotFlow {
            State.isScrollInProgress || IsRolling || ExternalActivity?.value == true ||
                guideAlpha.value != 0f || isReadOnlyAnswerRevealed
        }.collectLatest { isActive ->
            if (isActive) {
                idleContentAlpha.snapTo(1f)
            } else {
                delay(1_000L.milliseconds)
                if (!State.isScrollInProgress && !IsRolling &&
                    ExternalActivity?.value != true && guideAlpha.value == 0f &&
                    !isReadOnlyAnswerRevealed
                ) {
                    idleContentAlpha.animateTo(
                        0f,
                        animationSpec = tween(
                            durationMillis = 260,
                            easing = motionEasing(reduceMotion)
                        )
                    )
                }
            }
        }
    }
    LaunchedEffect(readOnlyAnswerRevealVersion) {
        if (readOnlyAnswerRevealVersion == 0) return@LaunchedEffect
        isReadOnlyAnswerRevealed = true
        delay(1_000L.milliseconds)
        isReadOnlyAnswerRevealed = false
    }
    LaunchedEffect(guideRequestVersion, GuideRequestVersion, canPlayGuide, reduceMotion) {
        if ((guideRequestVersion == 0 && GuideRequestVersion == 0) || !canPlayGuide) {
            return@LaunchedEffect
        }

        guideAlpha.snapTo(0f)
        guideProgress.snapTo(0f)
        guideTrailProgress.snapTo(0f)
        guideContentOffset.snapTo(0f)
        suspend fun playGuidePass(direction: Int) {
            guideDirection = direction
            guideTrailProgress.snapTo(0f)
            coroutineScope {
                launch {
                    guideAlpha.animateTo(
                        1f,
                        animationSpec = tween(
                            durationMillis = motionDuration(120, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        )
                    )
                }
                launch {
                    guideProgress.animateTo(
                        1f,
                        animationSpec = tween(
                            durationMillis = motionDuration(500, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        )
                    )
                }
                launch {
                    guideTrailProgress.animateTo(
                        1f,
                        animationSpec = tween(
                            durationMillis = motionDuration(800, reduceMotion),
                            delayMillis = motionDuration(70, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        )
                    )
                }
                launch {
                    guideContentOffset.animateTo(
                        direction * guideNudgePx,
                        animationSpec = tween(
                            durationMillis = motionDuration(180, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        )
                    )
                }
            }
        }

        playGuidePass(-1)
        guideProgress.snapTo(0f)
        playGuidePass(1)
        coroutineScope {
            launch {
                guideAlpha.animateTo(
                    0f,
                    animationSpec = tween(
                        durationMillis = motionDuration(160, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
            }
            launch { guideContentOffset.animateTo(0f) }
        }
    }
    val IsSoundEnabled = LocalSoundEnabled.current
    val IsVibrationEnabled = LocalVibrationEnabled.current
    val IsLooping = LoopingEnabled && Items.size > 1
    val IsPageSettled = LocalPageSettled.current
    val VirtualItemCount = if (IsLooping) Items.size * WHEEL_CYCLES else Items.size
    val VerticalWheelPadding = ((Height - ItemHeight) / 2).coerceAtLeast(0.dp)
    val RotationTickCount = rememberWheelRotationTicks(State, Items.size, IsLooping)
    val CenteredVirtualIndex by remember(State) {
        derivedStateOf {
            val layoutInfo = State.layoutInfo
            // Item offsets use the viewport coordinate space, where content padding
            // extends the visible range before/after the normal viewport. Center in
            // that same coordinate space so the badge follows the row under the wheel.
            val centerY = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo.minByOrNull { itemInfo ->
                abs(itemInfo.offset + itemInfo.size / 2 - centerY)
            }?.index ?: State.firstVisibleItemIndex
        }
    }
    val ActiveIndex by remember(IsLooping, Items.size, State) {
        derivedStateOf {
            if (Items.isEmpty()) 0 else if (IsLooping) {
                wheelItemIndex(CenteredVirtualIndex, Items.size)
            } else CenteredVirtualIndex.coerceIn(0, Items.lastIndex)
        }
    }
    val WheelValueFeedback = ActiveTheme.rememberWheelValueFeedback(
        VisualState(
            Role = Role,
            ActiveIndex = ActiveIndex,
            NumberState = AnswerState,
            Value = CurrentValue
        )
    )
    val VisualState = remember(
        VisualRole,
        Items,
        ActiveIndex,
        AnswerState,
        CurrentValue,
        RotationTickCount
    ) {
        VisualState(
            Role = VisualRole,
            ActiveIndex = ActiveIndex,
            NumberState = AnswerState,
            // Theme backgrounds and their stack counters must read the same value
            // as the number currently centered in this entity container. TargetItem
            // can already point at the next value while the wheel is still rolling.
            Value = Items.getOrNull(ActiveIndex)?.Value ?: CurrentValue,
            EntityDisplayValue = Items.getOrNull(ActiveIndex)?.Display,
            RotationTicks = RotationTickCount
        )
    }
    var PreviousValue by remember { mutableStateOf<String?>(null) }
    var PreviousWheelIndex by remember(State) { mutableIntStateOf(CenteredVirtualIndex) }
    var handledResetVersion by remember(State) { mutableIntStateOf(ResetVersion) }
    val IsRoleLocked = Role.name.contains("LOCK", ignoreCase = true)
    LaunchedEffect(
        Items,
        TargetItem,
        IsRoleLocked,
        IsLooping,
        IsPageSettled,
        RollToInitialValue,
        VertScrollEnabled,
        AnimateTargetChanges,
        TargetChangeDirection,
        ResetVersion,
        reduceMotion
    ) {
        if (!IsPageSettled) return@LaunchedEffect
        val targetIndex = Items.indexOfFirst { it.Value == TargetItem?.Value }
        if (targetIndex < 0 || Items.isEmpty()) return@LaunchedEffect
        // TOTALCOUNT owns an explicit value-keyed animation in LockedAverageValue.
        // Avoid racing it with this generic center-index synchronization path.
        if (Role == BlockRole.TOTALCOUNT) return@LaunchedEffect
        val settledDestination = if (IsLooping) {
            nearestWheelIndex(targetIndex, CenteredVirtualIndex, Items.size)
        } else targetIndex
        if (ResetVersion != handledResetVersion) {
            handledResetVersion = ResetVersion
            IsRolling = true
            try {
                if (reduceMotion) State.scrollToItem(settledDestination)
                else State.animateScrollToItem(settledDestination)
            } finally {
                IsRolling = false
            }
            return@LaunchedEffect
        }
        if (RollToInitialValue && !IsRoleLocked && VertScrollEnabled) {
            val skinDelay = ActiveTheme.delayMillis(
                state = VisualState(
                    Role = Role,
                    ActiveIndex = ActiveIndex,
                    NumberState = AnswerState,
                    Value = CurrentValue
                ),
                event = SkinEvent.INITIAL_WHEEL_ROLL,
                suggestedMillis = InitialRollDelayMillis
            )
            if (skinDelay > 0L && !reduceMotion) {
                delay(skinDelay.milliseconds)
            }
            OnInitialRollStarted()
            IsRolling = true
            val initialDestination = if (IsLooping) wheelIndex(targetIndex, Items.size) else targetIndex
            var completed = false
            try {
                if (reduceMotion) State.scrollToItem(initialDestination)
                else State.animateScrollToItem(initialDestination)
                completed = true
            } finally {
                IsRolling = false
            }
            if (!completed) return@LaunchedEffect
            ValueShift(Items[targetIndex])
            OnInitialRollCompleted()
        } else if (AnimateTargetChanges && (
                if (IsLooping) {
                    wheelItemIndex(CenteredVirtualIndex, Items.size)
                } else {
                    CenteredVirtualIndex
                }
            ) != targetIndex
        ) {
            val destination = if (IsLooping) {
                if (TargetChangeDirection == 0) {
                    nearestWheelIndex(
                        targetIndex,
                        CenteredVirtualIndex,
                        Items.size
                    )
                } else {
                    directionalWheelIndex(
                        targetIndex,
                        CenteredVirtualIndex,
                        Items.size,
                        TargetChangeDirection
                    )
                }
            } else targetIndex
            IsRolling = true
            try {
                if (reduceMotion) State.scrollToItem(destination)
                else State.animateScrollToItem(destination)
            } finally {
                IsRolling = false
            }
        } else if (IsRoleLocked || !VertScrollEnabled) {
            val destination = if (IsLooping) {
                nearestWheelIndex(
                    targetIndex,
                    CenteredVirtualIndex,
                    Items.size
                )
            } else targetIndex
            if (CenteredVirtualIndex != destination) {
                State.scrollToItem(destination)
            }
        } else if (!IsLooping) {
            if (reduceMotion) State.scrollToItem(targetIndex)
            else State.animateScrollToItem(targetIndex)
        }
    }
    LaunchedEffect(State, IsLooping, Items.size) {
        if (!IsLooping || Items.isEmpty()) return@LaunchedEffect
        val edge = Items.size * 2
        val lastVirtualIndex = VirtualItemCount - 1
        snapshotFlow {
            Triple(
                State.isScrollInProgress,
                State.firstVisibleItemIndex,
                State.firstVisibleItemScrollOffset
            )
        }.collect { (isScrolling, currentIndex, currentOffset) ->
            if (!isScrolling && (currentIndex < edge || currentIndex > lastVirtualIndex - edge)) {
                // Recenter only after scrolling settles, preserving the live logical item and offset.
                val logicalIndex = wheelItemIndex(currentIndex, Items.size)
                State.scrollToItem(wheelIndex(logicalIndex, Items.size), currentOffset)
            }
        }
    }
    LaunchedEffect(
        ActiveIndex,
        Items,
        WheelValueFeedback,
        IsSoundEnabled,
        IsVibrationEnabled,
        IsRolling
    ) {
        if (Items.isEmpty()) return@LaunchedEffect
        val SafeIndex = ActiveIndex.coerceIn(0, Items.lastIndex)
        // Display text is skin-formatted; coercion must compare the semantic item value.
        val CurrentValue = Items[SafeIndex].Value
        val IsAutoCoercedAnswer =
            (Role == BlockRole.COERCEDANSWER || Role == BlockRole.ANSWER) && !TouchInput
        val IsAtCoercedTarget = !IsAutoCoercedAnswer ||
                Items[SafeIndex].Value == TargetItem?.Value
        val currentWheelIndex = CenteredVirtualIndex
        val direction = (currentWheelIndex - PreviousWheelIndex).compareTo(0)
        val valueChanged = PreviousValue != null && PreviousValue != CurrentValue
        if (
            valueChanged &&
            IsSoundEnabled &&
            TouchInput &&
            Role != BlockRole.ANSWER &&
            Role != BlockRole.COERCEDANSWER &&
            direction != 0
        ) {
            WheelValueFeedback.playSound(
                if (direction > 0) SoundProfiles.INCREMENT else SoundProfiles.DECREMENT
            )
        }
        if (!IsRolling && IsAtCoercedTarget && valueChanged) {
            ValueShift(Items[SafeIndex])
            if (IsVibrationEnabled) WheelValueFeedback.vibrate()
        }
        PreviousValue = CurrentValue
        PreviousWheelIndex = currentWheelIndex
    }
    DisposableEffect(EntityGuide, EntityGuideKey) {
        onDispose { EntityGuide?.remove(EntityGuideKey) }
    }
    DisposableEffect(reportPagerSwipeEntityBounds, EntityGuideKey, excludesPagerSwipeHint) {
        onDispose {
            if (excludesPagerSwipeHint) reportPagerSwipeEntityBounds(EntityGuideKey, null)
        }
    }
    Box(
        modifier = Modifier
            .wrapContentSize()
            .onGloballyPositioned { coordinates ->
                EntityGuide?.report(
                    key = EntityGuideKey,
                    canScroll = canPlayGuide,
                    playGuide = playLocalGuide
                )
                if (excludesPagerSwipeHint) {
                    reportPagerSwipeEntityBounds(EntityGuideKey, coordinates.boundsInRoot())
                }
            }
            .then(
                if (canPlayGuide) {
                    Modifier.pointerInput(State, canPlayGuide) {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            var maximumDisplacement = 0f
                            var releasedAtMillis = down.uptimeMillis
                            var stillPressed = true
                            while (stillPressed) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: break
                                val displacement = change.position - down.position
                                maximumDisplacement = maxOf(
                                    maximumDisplacement,
                                    abs(displacement.x),
                                    abs(displacement.y)
                                )
                                releasedAtMillis = change.uptimeMillis
                                stillPressed = change.pressed
                            }
                            val wasTap = maximumDisplacement < viewConfiguration.touchSlop &&
                                releasedAtMillis - down.uptimeMillis <=
                                viewConfiguration.longPressTimeoutMillis
                            val now = SystemClock.elapsedRealtime()
                            if (wasTap && (GuideCooldownMillis <= 0L ||
                                    lastTapGuideAtMillis == 0L ||
                                    now - lastTapGuideAtMillis >= GuideCooldownMillis)
                            ) {
                                lastTapGuideAtMillis = now
                                playLocalGuide()
                            }
                        }
                    }
                } else Modifier
            )
            .then(
                if (isReadOnlyEntity) {
                    Modifier.pointerInput(EntityGuideKey, Role) {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            var maximumDisplacement = 0f
                            var requestedGuide = false
                            var blockedPagerGesture = false
                            var pressed = true
                            try {
                                while (pressed) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: break
                                    val displacement = change.position - down.position
                                    maximumDisplacement = maxOf(
                                        maximumDisplacement,
                                        abs(displacement.x),
                                        abs(displacement.y)
                                    )
                                    if (maximumDisplacement >= viewConfiguration.touchSlop) {
                                        // Read-only entity containers cannot handle the
                                        // drag, so route it to the guide instead of the pager.
                                        event.changes.forEach { it.consume() }
                                        if (!blockedPagerGesture) {
                                            blockedPagerGesture = true
                                            OnPagerWheelGestureActive(true)
                                        }
                                        if (!requestedGuide) {
                                            requestedGuide = true
                                            EntityGuide?.request(EntityGuideKey)
                                        }
                                    }
                                    pressed = change.pressed
                                }
                            } finally {
                                if (blockedPagerGesture) OnPagerWheelGestureActive(false)
                            }
                            if (maximumDisplacement < viewConfiguration.touchSlop) {
                                if (isReadOnlyAnswerEntity) readOnlyAnswerRevealVersion++
                                EntityGuide?.request(EntityGuideKey)
                            }
                        }
                    }
                } else Modifier
            )
            .then(
                if (TouchInput && VertScrollEnabled) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            OnPagerWheelGestureActive(true)
                            val isAutoLockExemptWheel = Role == BlockRole.XNUMBER ||
                                Role == BlockRole.YNUMBER
                            if (isAutoLockExemptWheel) {
                                OnAutoLockExemptWheelGestureActive(true)
                            }
                            try {
                                do {
                                    val event = awaitPointerEvent()
                                } while (event.changes.any { it.pressed })
                            } finally {
                                OnPagerWheelGestureActive(false)
                                if (isAutoLockExemptWheel) {
                                    OnAutoLockExemptWheelGestureActive(false)
                                }
                            }
                        }
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (BackgroundSlot != null) {
            BackgroundSlot(VisualState)
        } else {
            ActiveTheme.DrawBackground(
                state = VisualState,
                modifier = Modifier.size(Width)
            )
        }
        LazyColumn(
            state = State,
            userScrollEnabled = TouchInput,
            modifier = Modifier
                .height(Height)
                .width(Width)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    translationY = ContentOffsetY + guideContentOffset.value
                }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.25f to Color.Black,
                                0.75f to Color.Black,
                                1.0f to Color.Transparent
                            )
                        ),
                        blendMode = BlendMode.DstIn
                    )
                },
            flingBehavior = rememberSnapFlingBehavior(lazyListState = State),
            contentPadding = PaddingValues(
                horizontal = 10.dp,
                vertical = VerticalWheelPadding
            )
        ) {
            items(VirtualItemCount) { VirtualIndex ->
                val Index = if (IsLooping) wheelItemIndex(VirtualIndex, Items.size) else VirtualIndex
                Box(
                    modifier = Modifier
                        .height(ItemHeight)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val item = Items[Index]
                    val itemVisualState = VisualState(
                        Role = VisualRole,
                        ActiveIndex = Index,
                        NumberState = AnswerState,
                        Value = item.Value,
                        EntityDisplayValue = item.Display,
                        RotationTicks = RotationTickCount
                    )
                    ActiveTheme.DrawEntityItemBackground(
                        state = itemVisualState,
                        item = item,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (ActiveTheme.entityItemTextVisible(itemVisualState, item)) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = ActiveTheme.entityItemTextAlignment(itemVisualState, item)
                        ) {
                            Text(
                                text = item.Display,
                                modifier = Modifier
                                    .then(ActiveTheme.entityItemTextModifier(itemVisualState, item, Modifier))
                                    .padding(ActiveTheme.entityItemTextPadding(itemVisualState, item))
                                    .graphicsLayer {
                                        alpha = if (fadeEntityContentWhenIdle) {
                                            if (State.isScrollInProgress || IsRolling ||
                                                ExternalActivity?.value == true
                                            ) {
                                                1f
                                            } else idleContentAlpha.value
                                        } else 1f
                                    },
                                style = ActiveTheme.entityItemTextStyle(
                                    itemVisualState,
                                    item,
                                    MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = TextSize,
                                        lineHeight = TextSize * 1.15f
                                    )
                                ),
                                color = if (LocalInfoContainerActive.current) {
                                    LocalContentColor.current
                                } else {
                                    item.TextColor ?: BackgroundColor
                                }
                            )
                        }
                    }
                }
            }
        }
        if ((!TouchInput || Role == BlockRole.NLOCKED) && Role != BlockRole.SCORE) {
            Image(
                painter = painterResource(R.drawable.outlock),
                contentDescription = "Scrolling locked",
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 10.dp)
                    .size(14.dp),
                colorFilter = ColorFilter.tint(TextColor)
            )
        }
        if (canPlayGuide && guideAlpha.value > 0f) {
            val alpha = guideAlpha.value.coerceIn(0f, 1f)
            val trailStartY = if (guideDirection < 0) guideBottomStartYPx else guideOrbRadiusPx
            val currentOrbY = trailStartY + guideDirection * guideTravelPx * guideProgress.value
            val movingTrailTailY = trailStartY +
                guideDirection * guideTravelPx * guideTrailProgress.value
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { clip = false }
            ) {
                if (abs(currentOrbY - movingTrailTailY) > 1f) {
                    val trailStart = Offset(size.width / 2f, movingTrailTailY)
                    val trailEnd = Offset(size.width / 2f, currentOrbY)
                    val trailBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.26f * alpha),
                            Color.White.copy(alpha = 0.9f * alpha)
                        ),
                        start = trailStart,
                        end = trailEnd
                    )
                    drawLine(
                        brush = trailBrush,
                        start = trailStart,
                        end = trailEnd,
                        strokeWidth = 4.dp.toPx()
                    )
                    val coreBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.42f * alpha),
                            Color.White.copy(alpha = 0.88f * alpha)
                        ),
                        start = trailStart,
                        end = trailEnd
                    )
                    drawLine(
                        brush = coreBrush,
                        start = trailStart,
                        end = trailEnd,
                        strokeWidth = 1.2.dp.toPx()
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, (currentOrbY - guideOrbRadiusPx).roundToInt()) }
                    .size(guideOrbSize)
                    .graphicsLayer { this.alpha = alpha }
            ) {
                ActiveTheme.DrawGuideOrb(
                    state = VisualState(
                        Role = BlockRole.GUIDEORB,
                        ActiveIndex = guideRequestVersion,
                        RotationTicks = guideDirection
                    ),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
