package com.shine.auxi.screens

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
import com.shine.auxi.Anstate
import com.shine.auxi.AnswerLibrary
import com.shine.auxi.AuxiTheme
import com.shine.auxi.BlockRole
import com.shine.auxi.MathItemSource
import com.shine.auxi.NumberList
import com.shine.auxi.OperationList
import com.shine.auxi.VisualState
import com.shine.auxi.skins.BlockBackground
import com.shine.auxi.skins.MaterialDesign
import com.shine.auxi.ui.theme.*
import kotlin.math.roundToInt

class MathBlockState(
    iX : MathItemSource = NumberList[0],
    iY : MathItemSource = NumberList[0],
    iOP : MathItemSource = OperationList[0],
    iAns : MathItemSource = NumberList[0]
){
    var x by mutableStateOf(iX)
    var y by mutableStateOf(iY)
    var op by mutableStateOf(iOP)
    var Ans by mutableStateOf(iAns)

    val CA: Anstate by derivedStateOf {
        Anstate.Evaluate(
            x = x.Value,
            op = op.Value,
            y = y.Value,
            ans = Ans.Value
        )
    }
}
@Composable
fun EquationBlock(
    BlockState: MathBlockState = remember { MathBlockState() },
    theme: AuxiTheme = MaterialDesign
) {
    val answerListState = rememberLazyListState()
    LaunchedEffect(
        BlockState.x,
        BlockState.op,
        BlockState.y
    ) {
        val V1 = BlockState.x.Value.toFloatOrNull() ?: return@LaunchedEffect
        val V2 = BlockState.y.Value.toFloatOrNull() ?: return@LaunchedEffect
        val Op = BlockState.op.Value

        if ((Op == "/" || Op == "÷") && V2 == 0f) {
            answerListState.animateScrollToItem(0)
            return@LaunchedEffect
        }

        val actualValue = when (Op) {
            "+" -> V1 + V2
            "-" -> V1 - V2
            "*", "×" -> V1 * V2
            "/", "÷" -> (V1 / V2 * 100f).roundToInt() / 100f
            else -> null
        } ?: return@LaunchedEffect
        val targetDisplay = if (actualValue % 1f == 0f) {
            actualValue.toInt().toString()
        } else {
            actualValue.toString()
        }
        val targetIndex = AnswerLibrary.indexOfFirst { it.Display == targetDisplay }
        if (targetIndex != -1) {
            answerListState.animateScrollToItem(targetIndex)
        }
    }
    Box(
        modifier = Modifier
            .requiredSize(width = 350.dp, height = 130.dp),
        contentAlignment = Alignment.Center
    ){
        BlockBackground(
            Theme = theme,
            InMotion = BlockState.CA != Anstate.INVALID,
            State = BlockState.CA
        )
        Row(
            modifier = Modifier.padding(horizontal = 1.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberContainer(
                NumberList,
                BlockRole.NUMBER,
                ActiveTheme = theme,
                ValueShift = { BlockState.x = it }
            )
            NumberContainer(
                OperationList,
                BlockRole.OPERATION,
                ActiveTheme = theme,
                ValueShift = { BlockState.op = it }
            )
            NumberContainer(
                NumberList,
                BlockRole.NUMBER,
                ActiveTheme = theme,
                ValueShift = { BlockState.y = it }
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
                BlockState.CA,
                theme,
                State = answerListState,
                ValueShift = { BlockState.Ans = it }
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
    ValueShift: (MathItemSource) -> Unit
){
    val Haptic = LocalHapticFeedback.current
    val View = LocalView.current
    val ActiveIndex by remember { derivedStateOf { State.firstVisibleItemIndex } }
    val VisualState = remember (Role, ActiveIndex, AnswerState) {
        VisualState(role = Role, activeIndex = ActiveIndex, gameState = AnswerState)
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
            View.playSoundEffect(android.view.SoundEffectConstants.CLICK)
        }
    }
    Box(
        modifier = Modifier
            .wrapContentSize(),
        contentAlignment = Alignment.Center,

    ){
        if (BackgroundSlot != null){
            BackgroundSlot(VisualState)
        } else {
            ActiveTheme.DrawBackground(
                state = VisualState,
                modifier = Modifier.size(Width)
            )
        }
        LazyColumn(
            state = State,
            modifier = Modifier
                .height(100.dp)
                .width(Width)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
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