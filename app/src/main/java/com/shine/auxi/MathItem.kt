package com.shine.auxi

import android.view.SoundEffectConstants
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.skins.BlockBackground
import com.shine.auxi.skins.MaterialDesign
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.JustWrong
import com.shine.auxi.ui.theme.TextColor
import kotlin.math.roundToInt
class MathBlockState(
    iX : MathItemSource = NumberList[0],
    iY : MathItemSource = NumberList[0],
    iOP : MathItemSource = OperationList[0],
    iAns : MathItemSource = AnswerLibrary.firstOrNull { it.Display == "0" } ?: AnswerLibrary[0]
){
    var X by mutableStateOf(iX)
    var Y by mutableStateOf(iY)
    var OP by mutableStateOf(iOP)
    var Ans by mutableStateOf(iAns)
    fun isCoerced(): Int {
        val V1 = X.Value.toFloatOrNull() ?: return -1
        val V2 = Y.Value.toFloatOrNull() ?: return -1
        val Op = OP.Value

        if ((Op == "/" || Op == "÷") && V2 == 0f) {
            return AnswerLibrary.indexOfFirst { it.Display == "?" }
        }
        val ActualValue = when (Op) {
            "+" -> V1 + V2
            "-" -> V1 - V2
            "*", "×" -> V1 * V2
            "/", "÷" -> (V1 / V2 * 100f).roundToInt() / 100f
            else -> null
        } ?: return -1

        val TargetDisplay = if (ActualValue % 1f == 0f) {
            ActualValue.toInt().toString()
        } else {
            ActualValue.toString()
        }
        val MatchedAnswer = AnswerLibrary.find { it.Display == TargetDisplay || it.Value == ActualValue.toString() }
        if (MatchedAnswer != null) {
            Ans = MatchedAnswer
        }
        return AnswerLibrary.indexOfFirst { it.Display == TargetDisplay }
    }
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
    XOverride : MathItemSource? = null,
    YOverride : MathItemSource? = null,
    OPOverride : MathItemSource? = null,
    AnsOverride : MathItemSource? = null,
    HasCoercionEnabled: Boolean = true,
    IsAutoEvalEnabled: Boolean = true,
    XScrolling : Boolean = true,
    YScrolling : Boolean = true,
    OPScrolling : Boolean = true,
    AnsScrolling : Boolean = true
    ) {
    val XListState = rememberLazyListState()
    val YListState = rememberLazyListState()
    val AnswerListState = rememberLazyListState()
    val OPListState = rememberLazyListState()

    LaunchedEffect(
        XOverride,
        YOverride,
        OPOverride,
        AnsOverride
    ) {
        XOverride?.let { BlockState.X = it }
        YOverride?.let { BlockState.Y = it }
        OPOverride?.let { BlockState.OP = it }
        AnsOverride?.let { BlockState.Ans = it }
    }
    LaunchedEffect(BlockState.X, BlockState.Y, BlockState.OP, HasCoercionEnabled) {
        if (!HasCoercionEnabled) return@LaunchedEffect
        val TargetIndex = BlockState.isCoerced()
        if (TargetIndex != -1) {
            AnswerListState.animateScrollToItem(TargetIndex)
            BlockState.Ans = AnswerLibrary[TargetIndex]
        }
    }
    LaunchedEffect(BlockState.X, BlockState.Y, BlockState.OP) {
        val xIndex = NumberList.indexOfFirst { it.Value == BlockState.X.Value }
        if (xIndex != -1 && XListState.firstVisibleItemIndex != xIndex) XListState.scrollToItem(
            xIndex
        )
        val yIndex = NumberList.indexOfFirst { it.Value == BlockState.Y.Value }
        if (yIndex != -1 && YListState.firstVisibleItemIndex != yIndex) YListState.scrollToItem(
            yIndex
        )
        val opIndex = OperationList.indexOfFirst { it.Value == BlockState.OP.Value }
        if (opIndex != -1 && OPListState.firstVisibleItemIndex != opIndex) OPListState.scrollToItem(
            opIndex
        )
    }
    val CurrentState =
        remember(BlockState.X, BlockState.Y, BlockState.OP, BlockState.Ans, IsAutoEvalEnabled) {
            BlockState.Evaluate(IsAutoEvalEnabled)
        }
    Box(
        modifier = Modifier
            .requiredSize(width = 350.dp, height = 130.dp),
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
            NumberContainer(
                NumberList,
                BlockRole.NUMBER,
                ActiveTheme = Theme,
                State = XListState,
                ValueShift = { BlockState.X = it },
                IsScrollEnabled = XScrolling
            )
            NumberContainer(
                OperationList,
                BlockRole.OPERATION,
                ActiveTheme = Theme,
                State = OPListState,
                ValueShift = { BlockState.OP = it },
                IsScrollEnabled = OPScrolling
            )
            NumberContainer(
                NumberList,
                BlockRole.NUMBER,
                ActiveTheme = Theme,
                State = YListState,
                ValueShift = { BlockState.Y = it },
                IsScrollEnabled = YScrolling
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
            NumberContainer(
                AnswerLibrary,
                BlockRole.ANSWER,
                CurrentState,
                Theme,
                State = AnswerListState,
                ValueShift = { BlockState.Ans = it },
                IsScrollEnabled = AnsScrolling
            )
        }
    }
}
@Composable
fun NumberContainer(
    Items : List<MathItemSource>,
    Role: BlockRole = BlockRole.NUMBER,
    AnswerState: Anstate = Anstate.INVALID,
    ActiveTheme: AuxiTheme = MaterialDesign,
    Width: Dp = if (Role == BlockRole.OPERATION) 50.dp else 90.dp,
    State: LazyListState = rememberLazyListState(),
    BackgroundSlot: (@Composable (VisualState) -> Unit)? = null,
    ValueShift: (MathItemSource) -> Unit,
    IsScrollEnabled: Boolean
){
    val Haptic = LocalHapticFeedback.current
    val View = LocalView.current
    val ActiveIndex by remember { derivedStateOf { State.firstVisibleItemIndex } }
    val VisualState = remember(Role, ActiveIndex, AnswerState) {
        VisualState(Role = Role, ActiveIndex = ActiveIndex, NumberState = AnswerState)
    }
    val TopGr = remember {
        Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black),
            startY = 0f,
            endY = 150f
        )
    }
    val BotGr = remember {
        Brush.verticalGradient(
            colors = listOf(Color.Black, Color.Transparent),
            startY = 150f,
            endY = 300f
        )
    }
    LaunchedEffect(ActiveIndex) {
        val safeIndex = ActiveIndex.coerceIn(0, Items.lastIndex)
        ValueShift(Items[safeIndex])
        runCatching {
            Haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            View.playSoundEffect(SoundEffectConstants.CLICK)
        }
    }
    Box(
        modifier = Modifier
            .wrapContentSize(),
        contentAlignment = Alignment.Center,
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
            userScrollEnabled = IsScrollEnabled,
            modifier = Modifier
                .height(100.dp)
                .width(Width)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = TopGr, blendMode = BlendMode.DstIn)
                    drawRect(brush = BotGr, blendMode = BlendMode.DstIn)
                },
            flingBehavior = rememberSnapFlingBehavior(lazyListState = State),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 25.dp)
        ) {
            items(Items.size) { index ->
                Box(
                    modifier = Modifier.height(50.dp).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Items[index].Display,
                        style = MaterialTheme.typography.headlineMedium,
                        fontSize = 30.sp,
                        color = if (Items[index].Display == "?") JustWrong else BackgroundColor,
                    )
                }
            }
        }
    }
}