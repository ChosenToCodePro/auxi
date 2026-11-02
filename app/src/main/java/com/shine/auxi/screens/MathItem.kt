package com.shine.auxi.screens
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.Anstate
import com.shine.auxi.BlockRole
import com.shine.auxi.MathEngine
import com.shine.auxi.MathItemSource
import com.shine.auxi.NumberList
import com.shine.auxi.OperationLibraries
import com.shine.auxi.OperationList
import com.shine.auxi.R
import com.shine.auxi.VisualState
import com.shine.auxi.skins.AuxiTheme
import com.shine.auxi.skins.BlockBackground
import com.shine.auxi.skins.MaterialDesign
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
val LocalVerticalPageSettled = staticCompositionLocalOf { true }
class MathBlockState(
    iX : MathItemSource = NumberList[0],
    iY : MathItemSource = NumberList[0],
    iOP : MathItemSource = OperationList[0],
    iAns : MathItemSource = run {
        val OpIdx = MathEngine.CoerceHorizontalIndex(iOP.Value).coerceAtLeast(0)
        val TargetLib = OperationLibraries[OpIdx]
        TargetLib.firstOrNull { it.Display == "0" } ?: TargetLib[0]
    }
){
    var X by mutableStateOf(iX)
    var Y by mutableStateOf(iY)
    var OP by mutableStateOf(iOP)
    var Ans by mutableStateOf(iAns)
    var HasAnswerRollPlayed = false
    var HasXInitialRollCompleted = false
    var HasYInitialRollCompleted = false
    fun Evaluate(isAutomaticEnabled: Boolean): Anstate {
        return if (isAutomaticEnabled){
            Anstate.Evaluate(
                x = X.Value,
                op = OP.Value,
                y = Y.Value,
                ans = Ans.Value
            )
        } else {
            Anstate.INVALID
        }
    }
}
private const val WHEEL_CYCLES = 1001
private const val WHEEL_MIDDLE_CYCLE = WHEEL_CYCLES / 2
internal fun wheelIndex(itemIndex: Int, itemCount: Int): Int =
    WHEEL_MIDDLE_CYCLE * itemCount + itemIndex.coerceIn(0, itemCount - 1)
private fun wheelItemIndex(virtualIndex: Int, itemCount: Int): Int =
    ((virtualIndex % itemCount) + itemCount) % itemCount
internal fun nearestWheelIndex(itemIndex: Int, currentIndex: Int, itemCount: Int):
        Int {
        val currentCycle = currentIndex / itemCount
        val candidates = (currentCycle - 1..currentCycle + 1).map{ cycle ->
            cycle * itemCount + itemIndex
        }
        return candidates.minBy { abs(it - currentIndex) }.coerceIn(0, WHEEL_CYCLES * itemCount - 1)
}
@Composable
fun EntityContainer(
    Items: List<MathItemSource> = emptyList(),
    PagedItems: List<List<MathItemSource>> = emptyList(),
    TargetItem: MathItemSource? = null,
    IsHorizontalPaged: Boolean = false,
    Role: BlockRole = BlockRole.NUMBER,
    AnswerState: Anstate = Anstate.INVALID,
    ActiveTheme: AuxiTheme = MaterialDesign,
    Width: Dp = if (
        Role == BlockRole.OPERATION ||
        Role == BlockRole.OPLOCKED
        ) 50.dp else 85.dp,
    State: LazyListState = rememberLazyListState(),
    PagedStates: List<LazyListState> = emptyList(),
    PagerState: PagerState = rememberPagerState { PagedItems.size },
    BackgroundSlot: (@Composable (VisualState) -> Unit)? = null,
    ValueShift: (MathItemSource) -> Unit,
    VertScrollEnabled: Boolean = true,
    LoopingEnabled: Boolean = VertScrollEnabled,
    HorScrollEnabled: Boolean = false,
    PlayInitialRoll: Boolean = true,
    OnInitialRollStarted: () -> Unit = {},
    OnInitialRollCompleted: () -> Unit = {},
    InitialRollDelayMillis: Long = 0L,
    InitialRollPage: Int = 0,
    TextSize : TextUnit = 30.sp
) {
    if (IsHorizontalPaged && PagedItems.isNotEmpty()) {
        HorizontalPager(
            state = PagerState,
            userScrollEnabled = HorScrollEnabled,
            modifier = Modifier
                .width(Width)
                .height(100.dp)
        ) { PageIndex ->
            val TargetItems = PagedItems.getOrElse(PageIndex) { emptyList() }
            val TargetState = PagedStates.getOrElse(PageIndex) { rememberLazyListState() }
            SingleNumberColumn(
                Items = TargetItems,
                TargetItem = TargetItem,
                Role = Role,
                AnswerState = AnswerState,
                ActiveTheme = ActiveTheme,
                Width = Width,
                State = TargetState,
                BackgroundSlot = BackgroundSlot,
                ValueShift = ValueShift,
                IsScrollEnabled = VertScrollEnabled,
                LoopingEnabled = LoopingEnabled,
                OnInitialRollStarted = OnInitialRollStarted,
                OnInitialRollCompleted = OnInitialRollCompleted,
                RollToInitialValue = PlayInitialRoll && PageIndex == InitialRollPage,
                InitialRollDelayMillis = InitialRollDelayMillis,
                TextSize = TextSize
            )
        }
    } else {
        SingleNumberColumn(
            Items = Items,
            TargetItem = TargetItem,
            Role = Role,
            AnswerState = AnswerState,
            ActiveTheme = ActiveTheme,
            Width = Width,
            State = State,
            BackgroundSlot = BackgroundSlot,
            ValueShift = ValueShift,
            IsScrollEnabled = VertScrollEnabled,
            LoopingEnabled = LoopingEnabled,
            OnInitialRollStarted = OnInitialRollStarted,
            OnInitialRollCompleted = OnInitialRollCompleted,
            RollToInitialValue = PlayInitialRoll,
            InitialRollDelayMillis = InitialRollDelayMillis,
            TextSize = TextSize
        )
    }
}
@Composable
private fun SingleNumberColumn(
    Items: List<MathItemSource>,
    TargetItem: MathItemSource?,
    Role: BlockRole,
    AnswerState: Anstate,
    ActiveTheme: AuxiTheme,
    Width: Dp,
    State: LazyListState,
    BackgroundSlot: (@Composable (VisualState) -> Unit)?,
    ValueShift: (MathItemSource) -> Unit,
    IsScrollEnabled: Boolean,
    LoopingEnabled: Boolean,
    RollToInitialValue: Boolean = true,
    OnInitialRollStarted: () -> Unit,
    OnInitialRollCompleted: () -> Unit,
    InitialRollDelayMillis: Long = 0L,
    TextSize: TextUnit = 30.sp
) {
    val OnWheelValueChanged = ActiveTheme.rememberWheelValueFeedback()
    val IsLooping = LoopingEnabled && Items.size > 1
    val IsVerticalPageSettled = LocalVerticalPageSettled.current
    val VirtualItemCount = if (IsLooping) Items.size * WHEEL_CYCLES else Items.size
    val ActiveIndex by remember(IsLooping, Items.size) {
        derivedStateOf {
            if (Items.isEmpty()) 0 else if (IsLooping) {
                wheelItemIndex(State.firstVisibleItemIndex, Items.size)
            } else State.firstVisibleItemIndex.coerceIn(0, Items.lastIndex)
        }
    }
    val VisualState = remember(Role, ActiveIndex, AnswerState) {
        VisualState(Role = Role, ActiveIndex = ActiveIndex, NumberState = AnswerState)
    }
    var PreviousValue by remember { mutableStateOf<String?>(null) }
    var IsRolling by remember { mutableStateOf(false) }
    val IsRoleLocked = Role.name.contains("LOCK", ignoreCase = true)
    LaunchedEffect(Items, IsRoleLocked, IsLooping, IsVerticalPageSettled, RollToInitialValue) {
        if (!IsVerticalPageSettled) return@LaunchedEffect
        val targetIndex = Items.indexOfFirst { it == TargetItem }
        if (targetIndex < 0 || Items.isEmpty()) return@LaunchedEffect
        if (RollToInitialValue && !IsRoleLocked && IsLooping) {
            if (InitialRollDelayMillis > 0L) delay(InitialRollDelayMillis.milliseconds)
            OnInitialRollStarted()
            IsRolling = true
            State.animateScrollToItem(wheelIndex(targetIndex, Items.size))
            IsRolling = false
            ValueShift(Items[targetIndex])
            OnInitialRollCompleted()
        } else if (IsRoleLocked || !IsLooping) {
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
        }
    }
    LaunchedEffect(State, IsLooping, ActiveIndex) {
        if (!IsLooping || Items.isEmpty()) return@LaunchedEffect
        val edge = Items.size * 2
        val lastVirtualIndex = VirtualItemCount - 1
        if (State.firstVisibleItemIndex < edge || State.firstVisibleItemIndex > lastVirtualIndex - edge) {
            State.scrollToItem(wheelIndex(
                ActiveIndex,
                Items.size),
                State.firstVisibleItemScrollOffset
            )
        }
    }
    LaunchedEffect(ActiveIndex, Items, OnWheelValueChanged) {
        if (Items.isEmpty()) return@LaunchedEffect
        val SafeIndex = ActiveIndex.coerceIn(0, Items.lastIndex)
        val CurrentValue = Items[SafeIndex].Display
        if (!IsRolling && PreviousValue != null && PreviousValue != CurrentValue) {
            ValueShift(Items[SafeIndex])
            OnWheelValueChanged()
        }
        PreviousValue = CurrentValue
    }
    Box(
        modifier = Modifier.wrapContentSize(),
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
        if (!IsScrollEnabled && Role != BlockRole.SCORE) {
            Image(
                painter = painterResource(R.drawable.outlock),
                contentDescription = "Scrolling locked",
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 10.dp)
                    .size(14.dp),
                colorFilter = ColorFilter.tint(
                    TextColor
                )
            )
        }
        LazyColumn(
            state = State,
            userScrollEnabled = IsScrollEnabled,
            modifier = Modifier
                .height(100.dp)
                .width(Width)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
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
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 25.dp)
        ) {
            items(VirtualItemCount) { VirtualIndex ->
                val Index = if (IsLooping) wheelItemIndex(VirtualIndex, Items.size) else VirtualIndex
                Box(
                    modifier = Modifier
                        .height(50.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Items[Index].Display,
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = TextSize,
                        color = Items[Index].TextColor ?: BackgroundColor
                    )
                }
            }
        }
    }
}
