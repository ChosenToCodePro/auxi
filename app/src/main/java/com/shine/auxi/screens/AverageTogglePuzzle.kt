package com.shine.auxi.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentGrade
import com.shine.auxi.AssessmentType
import com.shine.auxi.AverageToggleAnswerLibrary
import com.shine.auxi.AverageToggleCountItems
import com.shine.auxi.AverageToggleSumItems
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.GradeLevel
import com.shine.auxi.MathItemSource
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ScreenRarity
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.CustomAssessmentPreparation
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.algorithms.prepareAverageToggleAssessment
import com.shine.auxi.formatAverageToggleAverage
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.ui.theme.TextColor

interface AverageTogglePuzzleResettable {
    fun canResetAverageToggle(session: AssessmentSession): Boolean
    fun resetAverageToggle(session: AssessmentSession)
}
interface AverageTogglePuzzleAssessment {
    fun evaluateAverageToggle(blockState: MathBlockState): Anstate
}

class AverageTogglePuzzle(
    override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random()
) : PagesProfiles(
    rarity = ScreenRarity.COMMON,
    displayShape = displayShape,
    assessmentType = AssessmentType.RANDOM,
    grade = AssessmentGrade(GradeLevel.SIXTH)
), CustomAssessmentPreparation, AverageTogglePuzzleResettable, AverageTogglePuzzleAssessment {
    private var currentTargetAverage: MathItemSource? = null
    private var currentTargetCount: MathItemSource? = null

    override fun prepareAssessment(id: Long): PreparedAssessment {
        val assessment = prepareAverageToggleAssessment(id)
        val target = assessment.problems.first().first()
        currentTargetAverage = target.TargetAItem
        currentTargetCount = target.TargetSecondaryItem
        return assessment
    }

    override fun canResetAverageToggle(session: AssessmentSession): Boolean =
        session.pageStates.flatten().any { block ->
            block.X.Value != "0" || block.Y.Value != "0"
        }

    override fun resetAverageToggle(session: AssessmentSession) {
        val block = session.pageStates.firstOrNull()?.firstOrNull() ?: return
        block.ResetToInitialValues()
        currentTargetAverage?.let { block.TargetValue = it }
        currentTargetCount?.let { block.TargetSecondaryValue = it }
    }

    override fun evaluateAverageToggle(blockState: MathBlockState): Anstate {
        val count = blockState.Y.Value.toIntOrNull() ?: return Anstate.INVALID
        if (count == 0) return Anstate.INVALID
        val state = blockState.Evaluate(isAutomaticEnabled = true, compareTarget = true)
        return if (
            state == Anstate.VALID &&
            count != blockState.TargetSecondaryValue?.Value?.toIntOrNull()
        ) Anstate.PERCH else state
    }

    @Composable
    override fun Content(
        Prepared: PreparedAssessment?,
        Session: AssessmentSession?,
        onEarnPoints: (String, Float) -> Unit
    ) {
        requireNotNull(Prepared) { "Average toggle puzzle requires a prepared target." }
        val session = requireNotNull(Session) { "Average toggle puzzle requires an assessment session." }
        val block = session.pageStates.firstOrNull()?.firstOrNull()
            ?: error("Average toggle puzzle has no generated problem state.")
        AverageTogglePuzzleContent(BlockState = block, EvaluateState = ::evaluateAverageToggle)
    }
}

@Composable
private fun AverageTogglePuzzleContent(
    BlockState: MathBlockState,
    EvaluateState: (MathBlockState) -> Anstate
) {
    val theme = LocalAuxiSkin.current
    val isReadOnly = LocalAssessmentReviewMode.current
    var targetAverage by remember(BlockState) { mutableStateOf(BlockState.TargetValue) }
    var targetCount by remember(BlockState) {
        mutableStateOf(BlockState.TargetSecondaryValue ?: error("Average toggle target is missing its required count."))
    }
    val activeNumbers = remember(BlockState) { mutableStateListOf<Int>() }
    LaunchedEffect(BlockState.ResetVersion) {
        activeNumbers.clear()
        targetAverage = BlockState.TargetValue
        targetCount = BlockState.TargetSecondaryValue ?: targetCount
    }

    val assessmentState = EvaluateState(BlockState)
    val stateColor = when (assessmentState) {
        Anstate.VALID -> Color(0xFF2E7D32)
        Anstate.PERCH -> Color(0xFFFFA000)
        Anstate.TRIVIAL -> Color(0xFF4D83D1)
        Anstate.INVALID, Anstate.MATHERR -> Color(0xFFC62828)
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        theme.DrawBackground(
            state = com.shine.auxi.VisualState(
                Role = com.shine.auxi.BlockRole.APPBG,
                ActiveIndex = 0,
                NumberState = assessmentState
            ),
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GradePill(AssessmentGrade(GradeLevel.SIXTH))
            Text(
                text = "Target Average: ${targetAverage.Display}",
                style = MaterialTheme.typography.displaySmall,
                color = TextColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = "With ${targetCount.Display} ${if (targetCount.Value == "1") "number" else "numbers"} on.",
                style = MaterialTheme.typography.titleMedium,
                color = TextColor,
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                theme.DrawEquationFrame(
                    state = com.shine.auxi.VisualState(
                        Role = com.shine.auxi.BlockRole.SECONDARYBACK,
                        ActiveIndex = 0,
                        NumberState = assessmentState
                    ),
                    width = 350.dp,
                    height = 130.dp
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LockedAverageValue(
                        Items = AverageToggleSumItems,
                        TargetItem = BlockState.X,
                        BlockState = BlockState,
                        Theme = theme,
                        AnswerState = assessmentState,
                        InitialIndex = BlockState.X.Value.toIntOrNull() ?: 0
                    )
                    EquationSymbol("÷")
                    LockedAverageValue(
                        Items = AverageToggleCountItems,
                        TargetItem = BlockState.Y,
                        BlockState = BlockState,
                        Theme = theme,
                        AnswerState = assessmentState,
                        InitialIndex = BlockState.Y.Value.toIntOrNull() ?: 0
                    )
                    EquationSymbol("=")
                    LockedAverageValue(
                        Items = AverageToggleAnswerLibrary,
                        TargetItem = BlockState.Ans,
                        BlockState = BlockState,
                        Theme = theme,
                        AnswerState = assessmentState,
                        InitialIndex = AverageToggleAnswerLibrary.indexOfFirst {
                            it.Value == BlockState.Ans.Value
                        }.coerceAtLeast(0)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (0 until 5).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(row + 1, row + 6).forEach { value ->
                            val isActive = value in activeNumbers
                            val toggleVisualState = com.shine.auxi.VisualState(
                                Role = com.shine.auxi.BlockRole.TOGGLES,
                                ActiveIndex = if (isActive) 1 else 0,
                                NumberState = assessmentState,
                                Value = if (isActive) "ON" else "OFF"
                            )
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isActive)
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.84f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.68f)
                                ),
                                onClick = {
                                    if (isReadOnly) return@Card
                                    toggleAverageNumber(value, activeNumbers, BlockState)
                                },
                                enabled = !isReadOnly
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(62.dp)
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Switch(
                                        checked = isActive,
                                        onCheckedChange = { checked ->
                                            if (isReadOnly || checked == isActive) return@Switch
                                            toggleAverageNumber(value, activeNumbers, BlockState)
                                        },
                                        enabled = !isReadOnly,
                                        colors = theme.ToggleColors(toggleVisualState)
                                    )
                                    Text(
                                        value.toString(),
                                        style = theme.ToggleNumberTextStyle(toggleVisualState),
                                        fontWeight = FontWeight.Bold,
                                        color = TextColor
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(percent = 50),
                                        color = if (isActive) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surface
                                    ) {
                                        Text(
                                            if (isActive) "ON" else "OFF",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            color = if (isActive) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Toggle switches to match Target",
                style = MaterialTheme.typography.bodyMedium,
                color = TextColor.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LockedAverageValue(
    Items: List<MathItemSource>,
    TargetItem: MathItemSource,
    BlockState: MathBlockState,
    Theme: com.shine.auxi.skins.AuxiTheme,
    AnswerState: Anstate,
    InitialIndex: Int
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = InitialIndex)
    EntityContainer(
        Items = Items,
        TargetItem = TargetItem,
        Role = com.shine.auxi.BlockRole.NLOCKED,
        CurrentValue = TargetItem.Value,
        AnswerState = AnswerState,
        ActiveTheme = Theme,
        Width = 92.dp,
        Height = 140.dp,
        ItemHeight = 70.dp,
        State = listState,
        ValueShift = {},
        ResetVersion = BlockState.ResetVersion,
        VertScrollEnabled = false,
        TouchInput = false,
        LoopingEnabled = false,
        PlayInitialRoll = false,
        AnimateTargetChanges = true,
        TextSize = MaterialTheme.typography.displaySmall.fontSize
    )
}

@Composable
private fun EquationSymbol(value: String) {
    Text(value, style = MaterialTheme.typography.headlineSmall, color = TextColor.copy(alpha = 0.8f))
}

private fun toggleAverageNumber(
    value: Int,
    activeNumbers: MutableList<Int>,
    blockState: MathBlockState
) {
    if (value in activeNumbers) activeNumbers.remove(value) else activeNumbers.add(value)
    val sum = activeNumbers.sum()
    val count = activeNumbers.size
    val average = if (count > 0) sum.toFloat() / count else 0f
    val averageDisplay = formatAverageToggleAverage(average)
    blockState.X = MathItemSource(sum.toString(), sum.toString())
    blockState.Y = MathItemSource(count.toString(), count.toString())
    blockState.Ans = MathItemSource(averageDisplay, averageDisplay)
}
