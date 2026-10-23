package com.shine.auxi
import android.view.SoundEffectConstants
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.skins.AuxiTheme
import com.shine.auxi.skins.BlockBackground
import com.shine.auxi.skins.MaterialDesign
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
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
@Composable
fun EquationBlock(
    BlockState: MathBlockState = remember { MathBlockState() },
    Theme: AuxiTheme = MaterialDesign,
    HasCoercionEnabled: Boolean = true,
    IsAutoEvalEnabled: Boolean = true,
    XScrolling: Boolean = true,
    YScrolling: Boolean = true,
    OPScrolling: Boolean = true,
    AnsScrolling: Boolean = true
) {
    val InitX = remember(BlockState) {
        NumberList.indexOfFirst { it.Value == BlockState.X.Value }.coerceAtLeast(0)
    }
    val InitY = remember(BlockState) {
        NumberList.indexOfFirst { it.Value == BlockState.Y.Value }.coerceAtLeast(0)
    }
    val InitOp = remember(BlockState) {
        OperationList.indexOfFirst { it.Value == BlockState.OP.Value }.coerceAtLeast(0)
    }
    val XListState = rememberLazyListState(initialFirstVisibleItemIndex = InitX)
    val YListState = rememberLazyListState(initialFirstVisibleItemIndex = InitY)
    val OPListState = rememberLazyListState(initialFirstVisibleItemIndex = InitOp)
    val TargetOpIndex = remember(BlockState.OP) { MathEngine.CoerceHorizontalIndex(BlockState.OP.Value) }
    val AnsPagerState = rememberPagerState(initialPage = TargetOpIndex.coerceAtLeast(0)) { 4 }
    val AnsListStates = List(4) { PageIdx ->
        val InitAnsIdx = if (PageIdx == TargetOpIndex) {
            OperationLookupMaps[PageIdx][BlockState.Ans.Display] ?: 0
        } else 0
        rememberLazyListState(initialFirstVisibleItemIndex = InitAnsIdx)
    }
    LaunchedEffect(BlockState.X.Value, BlockState.Y.Value, BlockState.OP.Value, HasCoercionEnabled) {
        if (!HasCoercionEnabled) return@LaunchedEffect
        val Position = MathEngine.CoercePosition(
            XVal = BlockState.X.Value,
            OpVal = BlockState.OP.Value,
            YVal = BlockState.Y.Value
        )
        if (Position.HorizontalIndex != -1) {
            if (AnsPagerState.currentPage != Position.HorizontalIndex) {
                AnsPagerState.animateScrollToPage(Position.HorizontalIndex)
            }
            if (Position.VerticalIndex != -1) {
                AnsListStates[Position.HorizontalIndex].animateScrollToItem(Position.VerticalIndex)
                BlockState.Ans = OperationLibraries[Position.HorizontalIndex][Position.VerticalIndex]
            }
        }
    }
    LaunchedEffect(AnsPagerState.currentPage) {
        if (AnsPagerState.currentPage in OperationList.indices) {
            val TargetOp = OperationList[AnsPagerState.currentPage]
            if (BlockState.OP != TargetOp) {
                BlockState.OP = TargetOp
                OPListState.animateScrollToItem(AnsPagerState.currentPage)
            }
        }
    }
    val CurrentState = remember(BlockState.X, BlockState.Y, BlockState.OP, BlockState.Ans, IsAutoEvalEnabled) {
        BlockState.Evaluate(IsAutoEvalEnabled)
    }
    Box(
        modifier = Modifier
            .requiredSize(width = 330.dp, height = 110.dp)
            .systemGestureExclusion(),
        contentAlignment = Alignment.Center
    ) {
        BlockBackground(
            Theme = Theme,
            InMotion = CurrentState != Anstate.INVALID,
            State = CurrentState
        )
        Row(
            modifier = Modifier.padding(horizontal = 1.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EntityContainer(
                Items = NumberList,
                Role = if (XScrolling) BlockRole.NUMBER else BlockRole.NLOCKED,
                ActiveTheme = Theme,
                State = XListState,
                ValueShift = { BlockState.X = it },
                VertScrollEnabled = XScrolling
            )
            EntityContainer(
                Items = OperationList,
                Role = BlockRole.OPLOCKED,
                ActiveTheme = Theme,
                State = OPListState,
                ValueShift = { BlockState.OP = it },
                VertScrollEnabled = OPScrolling,
                TextSize = 25.sp
            )
            EntityContainer(
                Items = NumberList,
                Role = if (YScrolling) BlockRole.NUMBER else BlockRole.NLOCKED,
                ActiveTheme = Theme,
                State = YListState,
                ValueShift = { BlockState.Y = it },
                VertScrollEnabled = YScrolling
            )
            Box(
                modifier = Modifier.height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "=",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    fontSize = 25.sp,
                    color = TextColor
                )
            }
            EntityContainer(
                PagedItems = OperationLibraries,
                PagedStates = AnsListStates,
                PagerState = AnsPagerState,
                IsHorizontalPaged = true,
                Role = if (AnsScrolling) BlockRole.ANSWER else BlockRole.NLOCKED,
                AnswerState = CurrentState,
                ActiveTheme = Theme,
                ValueShift = { BlockState.Ans = it },
                VertScrollEnabled = AnsScrolling
            )
        }
    }
}
@Composable
fun EntityContainer(
    Items: List<MathItemSource> = emptyList(),
    PagedItems: List<List<MathItemSource>> = emptyList(),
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
    HorScrollEnabled: Boolean = false,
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
                Role = Role,
                AnswerState = AnswerState,
                ActiveTheme = ActiveTheme,
                Width = Width,
                State = TargetState,
                BackgroundSlot = BackgroundSlot,
                ValueShift = ValueShift,
                IsScrollEnabled = VertScrollEnabled,
                TextSize = TextSize
            )
        }
    } else {
        SingleNumberColumn(
            Items = Items,
            Role = Role,
            AnswerState = AnswerState,
            ActiveTheme = ActiveTheme,
            Width = Width,
            State = State,
            BackgroundSlot = BackgroundSlot,
            ValueShift = ValueShift,
            IsScrollEnabled = VertScrollEnabled,
            TextSize = TextSize
        )
    }
}
@Composable
private fun SingleNumberColumn(
    Items: List<MathItemSource>,
    Role: BlockRole,
    AnswerState: Anstate,
    ActiveTheme: AuxiTheme,
    Width: Dp,
    State: LazyListState,
    BackgroundSlot: (@Composable (VisualState) -> Unit)?,
    ValueShift: (MathItemSource) -> Unit,
    IsScrollEnabled: Boolean,
    TextSize: TextUnit = 30.sp
) {
    val Haptic = LocalHapticFeedback.current
    val View = LocalView.current
    val ActiveIndex by remember { derivedStateOf { State.firstVisibleItemIndex } }
    val VisualState = remember(Role, ActiveIndex, AnswerState) {
        VisualState(Role = Role, ActiveIndex = ActiveIndex, NumberState = AnswerState)
    }
    var PreviousValue by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(ActiveIndex, Items) {
        if (Items.isEmpty()) return@LaunchedEffect
        val SafeIndex = ActiveIndex.coerceIn(0, Items.lastIndex)
        val CurrentValue = Items[SafeIndex].Display
        if (PreviousValue != null && PreviousValue != CurrentValue) {
            ValueShift(Items[SafeIndex])
            runCatching {
                Haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                View.playSoundEffect(SoundEffectConstants.CLICK)
            }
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
            items(Items.size) { Index ->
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