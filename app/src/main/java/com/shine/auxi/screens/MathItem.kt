package com.shine.auxi.screens
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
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
import com.shine.auxi.VisualState
import com.shine.auxi.algorithms.ProblemGenerator
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.settings.LocalSoundEnabled
import com.shine.auxi.settings.LocalVibrationEnabled
import com.shine.auxi.skins.AuxiTheme
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.skins.SkinEvent
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

val LocalPageSettled = staticCompositionLocalOf { true }
val LocalPageBackgroundTopInset = staticCompositionLocalOf { 0.dp }
val LocalPagerWheelGestureActive = staticCompositionLocalOf<(Boolean) -> Unit>({ { } })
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
        val percentDifference = kotlin.math.abs(inputPercent - targetPercent)
        return when {
            percentDifference < 0.001f && kotlin.math.abs(inputNumber - targetNumber) < 0.001f ->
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
private fun wheelItemIndex(virtualIndex: Int, itemCount: Int): Int =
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
    PagerGesturePassthrough: Boolean = false,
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
    ContentOffsetY: Float = 0f
) {
    val resolvedTheme = ActiveTheme ?: LocalAuxiSkin.current
    if (IsHorizontalPaged && PagedItems.isNotEmpty()) {
        HorizontalPager(
            state = PagerState,
            userScrollEnabled = HorScrollEnabled && TouchInput,
            modifier = Modifier
                .width(Width)
                .height(Height)
        ) { PageIndex ->
            val TargetItems = PagedItems.getOrElse(PageIndex) { emptyList() }
            val TargetState = PagedStates.getOrElse(PageIndex) { rememberLazyListState() }
            SingleNumberColumn(
                Items = TargetItems,
                TargetItem = TargetItem,
                Role = Role,
                CurrentValue = CurrentValue,
                AnswerState = AnswerState,
                ActiveTheme = resolvedTheme,
                Width = Width,
                Height = Height,
                ItemHeight = ItemHeight,
                State = TargetState,
                BackgroundSlot = BackgroundSlot,
                ValueShift = ValueShift,
                ResetVersion = ResetVersion,
                VertScrollEnabled = VertScrollEnabled,
                TouchInput = TouchInput,
                PagerGesturePassthrough = PagerGesturePassthrough,
                LoopingEnabled = LoopingEnabled,
                OnInitialRollStarted = OnInitialRollStarted,
                OnInitialRollCompleted = OnInitialRollCompleted,
                RollToInitialValue = PlayInitialRoll && PageIndex == InitialRollPage,
                InitialRollDelayMillis = InitialRollDelayMillis,
                TextSize = TextSize,
                AnimateTargetChanges = AnimateTargetChanges,
                TargetChangeDirection = TargetChangeDirection,
                ContentOffsetY = ContentOffsetY
            )
        }
    } else {
        SingleNumberColumn(
            Items = Items,
            TargetItem = TargetItem,
            Role = Role,
            CurrentValue = CurrentValue,
            AnswerState = AnswerState,
            ActiveTheme = resolvedTheme,
            Width = Width,
            Height = Height,
            ItemHeight = ItemHeight,
            State = State,
            BackgroundSlot = BackgroundSlot,
            ValueShift = ValueShift,
            ResetVersion = ResetVersion,
            VertScrollEnabled = VertScrollEnabled,
            TouchInput = TouchInput,
            PagerGesturePassthrough = PagerGesturePassthrough,
            LoopingEnabled = LoopingEnabled,
            OnInitialRollStarted = OnInitialRollStarted,
            OnInitialRollCompleted = OnInitialRollCompleted,
            RollToInitialValue = PlayInitialRoll,
            InitialRollDelayMillis = InitialRollDelayMillis,
            TextSize = TextSize,
            AnimateTargetChanges = AnimateTargetChanges,
            TargetChangeDirection = TargetChangeDirection,
            ContentOffsetY = ContentOffsetY
        )
    }
}
@Composable
private fun SingleNumberColumn(
    Items: List<MathItemSource>,
    TargetItem: MathItemSource?,
    Role: BlockRole,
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
    PagerGesturePassthrough: Boolean,
    LoopingEnabled: Boolean,
    RollToInitialValue: Boolean = true,
    OnInitialRollStarted: () -> Unit,
    OnInitialRollCompleted: () -> Unit,
    InitialRollDelayMillis: Long = 0L,
    TextSize: TextUnit = MathEntityTextSize,
    AnimateTargetChanges: Boolean = false,
    TargetChangeDirection: Int = 0,
    ContentOffsetY: Float = 0f
) {
    val OnPagerWheelGestureActive = LocalPagerWheelGestureActive.current
    val reduceMotion = LocalReduceMotion.current
    val IsSoundEnabled = LocalSoundEnabled.current
    val IsVibrationEnabled = LocalVibrationEnabled.current
    val IsLooping = LoopingEnabled && Items.size > 1
    val IsPageSettled = LocalPageSettled.current
    val VirtualItemCount = if (IsLooping) Items.size * WHEEL_CYCLES else Items.size
    val VerticalWheelPadding = ((Height - ItemHeight) / 2).coerceAtLeast(0.dp)
    val RotationTickCount = rememberWheelRotationTicks(State, Items.size, IsLooping)
    val ActiveIndex by remember(IsLooping, Items.size) {
        derivedStateOf {
            if (Items.isEmpty()) 0 else if (IsLooping) {
                wheelItemIndex(State.firstVisibleItemIndex, Items.size)
            } else State.firstVisibleItemIndex.coerceIn(0, Items.lastIndex)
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
    val VisualState = remember(Role, ActiveIndex, AnswerState, CurrentValue, RotationTickCount) {
        VisualState(
            Role = Role,
            ActiveIndex = ActiveIndex,
            NumberState = AnswerState,
            Value = Items.getOrNull(ActiveIndex)?.Value ?: CurrentValue,
            RotationTicks = RotationTickCount
        )
    }
    var PreviousValue by remember { mutableStateOf<String?>(null) }
    var IsRolling by remember { mutableStateOf(false) }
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
        val targetIndex = Items.indexOfFirst { it == TargetItem }
        if (targetIndex < 0 || Items.isEmpty()) return@LaunchedEffect
        val settledDestination = if (IsLooping) {
            nearestWheelIndex(targetIndex, State.firstVisibleItemIndex, Items.size)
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
                    wheelItemIndex(State.firstVisibleItemIndex, Items.size)
                } else {
                    State.firstVisibleItemIndex
                }
            ) != targetIndex
        ) {
            val destination = if (IsLooping) {
                if (TargetChangeDirection == 0) {
                    nearestWheelIndex(
                        targetIndex,
                        State.firstVisibleItemIndex,
                        Items.size
                    )
                } else {
                    directionalWheelIndex(
                        targetIndex,
                        State.firstVisibleItemIndex,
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
                    State.firstVisibleItemIndex,
                    Items.size
                )
            } else targetIndex
            if (State.firstVisibleItemIndex != destination) {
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
        IsVibrationEnabled
    ) {
        if (Items.isEmpty()) return@LaunchedEffect
        val SafeIndex = ActiveIndex.coerceIn(0, Items.lastIndex)
        val CurrentValue = Items[SafeIndex].Display
        val IsAutoCoercedAnswer = Role == BlockRole.ANSWER && !TouchInput
        val IsAtCoercedTarget = !IsAutoCoercedAnswer ||
                Items[SafeIndex].Value == TargetItem?.Value
        if (!IsRolling && IsAtCoercedTarget &&
            PreviousValue != null && PreviousValue != CurrentValue
        ) {
            ValueShift(Items[SafeIndex])
            if (IsSoundEnabled) WheelValueFeedback.playSound()
            if (IsVibrationEnabled) WheelValueFeedback.vibrate()
        }
        PreviousValue = CurrentValue
    }
    Box(
        modifier = Modifier
            .wrapContentSize()
            .then(
                if (TouchInput && VertScrollEnabled) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            OnPagerWheelGestureActive(true)
                            try {
                                do {
                                    val event = awaitPointerEvent()
                                } while (event.changes.any { it.pressed })
                            } finally {
                                OnPagerWheelGestureActive(false)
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
                    translationY = ContentOffsetY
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
                    Text(
                        text = Items[Index].Display,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = TextSize,
                            lineHeight = TextSize * 1.15f
                        ),
                        color = Items[Index].TextColor ?: BackgroundColor
                    )
                }
            }
        }
        if (!TouchInput && !PagerGesturePassthrough) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                        }
                    }
            )
        }
        if (!TouchInput && Role != BlockRole.SCORE) {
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
    }
}
