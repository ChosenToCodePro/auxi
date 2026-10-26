package com.shine.auxi.screens
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentSession
import com.shine.auxi.AssessmentType
import com.shine.auxi.EquationBlock
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.Interpolation
import com.shine.auxi.MathBlockState
import com.shine.auxi.OperationList
import com.shine.auxi.PagesProfiles
import com.shine.auxi.PreparedAssessment
import com.shine.auxi.ProbGenConf
import com.shine.auxi.ScreenRarity
import com.shine.auxi.skins.MaterialDesign
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
val AdditionAssessmentConfig = ProbGenConf(
    RandomizeX = true,
    RandomizeY = true,
    RandomizeOP = false,
    RandomizeAns = true,
    OverrideOP = OperationList.first { it.Value == "+" },
    AllowTrivial = false
)
data class AdditionAssessment(
    override val displayShape: RoundedPolygon =
        GACHA_SHAPE_POOL.random()
) : PagesProfiles(
    rarity = ScreenRarity.COMMON,
    displayShape = displayShape,
    assessmentType = AssessmentType.ADDITION,
    assessmentConfig = AdditionAssessmentConfig
) {
    @Composable
    override fun Content(
        Prepared: PreparedAssessment?,
        Session: AssessmentSession?,
        onEarnPoints: (String, Float) -> Unit
    ) {
        val assessment = requireNotNull(Prepared) { "AdditionAssessment requires prepared problems." }
        val session = requireNotNull(Session) { "AdditionAssessment requires an assessment session." }
        AddAssesment(
            Prepared = assessment,
            Session = session,
            OnAssessmentCompleted = { score, _ ->
                if (!session.isCompleted && !session.scoreAwarded) {
                    session.isCompleted = true
                    session.scoreAwarded = true
                    onEarnPoints(session.id, score)
                }
            }
        )
    }
}
fun Anstate.toPoints(): Float = when (this) {
    Anstate.VALID -> 2.0f
    Anstate.PERCH -> 1.0f
    Anstate.TRIVIAL -> 0.5f
    Anstate.MATHERR, Anstate.INVALID -> 0.0f
}
fun List<List<MathBlockState>>.calculateTotalPoints(): Float {
    return this.flatten().sumOf { blockState ->
        blockState.Evaluate(isAutomaticEnabled = true).toPoints().toDouble()
    }.toFloat()
}
class AssesmentState(
    val Pager: PagerState,
    val PageCount: Int,
    private val Scope: CoroutineScope,
    private val EvalDelay: Long = 3000L
) {
    var EvalPageIndex by mutableStateOf<Int?>(null)
        private set
    var IsCompleted by mutableStateOf(false)
        private set
    val IsEvaluating: Boolean
        get() = EvalPageIndex == Pager.currentPage
    fun lockAndAdvance(onComplete: () -> Unit = {}) {
        if (IsEvaluating || IsCompleted) return
        val currentPage = Pager.currentPage
        Scope.launch {
            EvalPageIndex = currentPage
            delay(EvalDelay.milliseconds)
            EvalPageIndex = null
            if (currentPage < PageCount - 1) {
                Pager.animateScrollToPage(currentPage + 1)
            } else {
                IsCompleted = true
                onComplete()
            }
        }
    }
}
@Composable
fun rememberState(
    PageCount: Int,
    InitialPage: Int = 0,
    EventDelay: Long = 3000L
): AssesmentState {
    val Pager = rememberPagerState(
        initialPage = InitialPage.coerceIn(0, PageCount - 1),
        pageCount = { PageCount }
    )
    val Scope = rememberCoroutineScope()
    return remember(Pager, PageCount, EventDelay, Scope) {
        AssesmentState(
            Pager = Pager,
            PageCount = PageCount,
            Scope = Scope,
            EvalDelay = EventDelay
        )
    }
}
@Composable
fun AddAssesment(
    Prepared: PreparedAssessment,
    Session: AssessmentSession,
    PageCount: Int = Prepared.problems.size,
    BlocksPerPage: Int = Prepared.problems.firstOrNull()?.size ?: 3,
    IsHorizontalScrollEnabled: Boolean = false,
    OnAssessmentCompleted: (score: Float, maxPossibleScore: Float) -> Unit = { _, _ -> }
) {
    val AssesmentPager = rememberState(
        PageCount = PageCount,
        InitialPage = Session.currentPage
    )
    val BC = BackgroundColor
    val PageStates = Session.pageStates
    LaunchedEffect(AssesmentPager.Pager, Session) {
        snapshotFlow { AssesmentPager.Pager.currentPage }
            .collect { page ->
                Session.currentPage = page
            }
    }
    val MaxPossibleScore = (PageCount * BlocksPerPage * 2).toFloat()
    val FrameProgress by animateFloatAsState(
        targetValue = if (AssesmentPager.IsCompleted) 0f else 1f,
        animationSpec = tween(
            durationMillis = 1200,
            easing = Interpolation
        ),
        label = "ShrinkWindowAnimation"
    )
    val TextProgress by animateFloatAsState(
        targetValue = if (AssesmentPager.IsCompleted) 1f else 0f,
        animationSpec = tween(
            durationMillis = 600,
            delayMillis = 300,
            easing = Interpolation
        ),
        label = "CompleteTextAnim"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor),
        contentAlignment = Alignment.Center
    ) {
        HorizontalPager(
            state = AssesmentPager.Pager,
            userScrollEnabled = IsHorizontalScrollEnabled && !AssesmentPager.IsEvaluating && !AssesmentPager.IsCompleted,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            EquationPage(
                PageIndex = pageIndex,
                PageCount = PageCount,
                BlockStates = PageStates[pageIndex],
                IsEvaluating = AssesmentPager.EvalPageIndex == pageIndex,
                OnNextClicked = {
                    AssesmentPager.lockAndAdvance {
                        val score = PageStates.calculateTotalPoints()
                        OnAssessmentCompleted(score, MaxPossibleScore)
                    }
                }
            )
        }
        if (FrameProgress < 1f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(100.dp))
                    .drawWithContent {
                        val holeWidth = size.width * FrameProgress
                        val holeHeight = size.height * FrameProgress
                        val holePath = Path().apply {
                            addRect(
                                Rect(
                                    offset = Offset(
                                        x = (size.width - holeWidth) / 2f,
                                        y = (size.height - holeHeight) / 2f
                                    ),
                                    size = Size(holeWidth, holeHeight)
                                )
                            )
                        }
                        clipPath(holePath, clipOp = ClipOp.Difference) {
                            drawRect(color = BC)
                        }
                        drawContent()
                    },
                contentAlignment = Alignment.Center
            ) {
                if (TextProgress > 0f) {
                    Text(
                        text = "Complete!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextColor,
                        modifier = Modifier
                            .padding(16.dp)
                            .graphicsLayer {
                                alpha = TextProgress
                                translationY = (1f - TextProgress) * 80.dp.toPx()
                            }
                    )
                }
            }
        }
    }
}
@Composable
private fun EquationPage(
    PageIndex: Int,
    PageCount: Int,
    BlockStates: List<MathBlockState> = emptyList(),
    IsEvaluating: Boolean = false,
    OnNextClicked: () -> Unit
) {
    val isLastPage = PageIndex == PageCount - 1
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(30.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Balance the Equation",
                style = MaterialTheme.typography.headlineMedium,
                color = TextColor
            )
            Text(
                text = "Stage ${PageIndex + 1} of $PageCount",
                style = MaterialTheme.typography.titleLarge,
                color = TextColor
            )
            BlockStates.forEach { BlockState ->
                EquationBlock(
                    BlockState = BlockState,
                    Theme = MaterialDesign,
                    HasCoercionEnabled = false,
                    IsAutoEvalEnabled = IsEvaluating,
                    XScrolling = false,
                    YScrolling = false,
                    OPScrolling = false,
                    AnsScrolling = !IsEvaluating
                )
            }
            Button(
                onClick = OnNextClicked,
                enabled = !IsEvaluating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = when {
                        IsEvaluating -> "Checking Answers..."
                        isLastPage -> "Finish"
                        else -> "Next"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}