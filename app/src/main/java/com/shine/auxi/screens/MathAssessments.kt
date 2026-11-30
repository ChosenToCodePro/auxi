package com.shine.auxi.screens
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.AssessmentGrade
import com.shine.auxi.AssessmentType
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.GradeLevel
import com.shine.auxi.OperationList
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ProbGenConf
import com.shine.auxi.ScreenRarity
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.operationInputRange
import com.shine.auxi.ui.theme.OnTertiaryContainerColor
import com.shine.auxi.ui.theme.TertiaryCont

private fun operationAssessmentConfig(operation: String) = ProbGenConf(
    RandomizeX = true,
    RandomizeY = true,
    RandomizeOP = false,
    RandomizeAns = true,
    OverrideOP = OperationList.first { it.Value == operation },
    AllowTrivial = false,
    NumberRange = operationInputRange(operation)
)
val AdditionAssessmentConfig = operationAssessmentConfig("+")
val SubtractionAssessmentConfig = operationAssessmentConfig("-")
val MultiplicationAssessmentConfig = operationAssessmentConfig("*")
val DivisionAssessmentConfig = operationAssessmentConfig("/")
abstract class OperationAssessmentProfile(
    type: AssessmentType,
    config: ProbGenConf,
    displayShape: RoundedPolygon
) : PagesProfiles(
    rarity = ScreenRarity.COMMON,
    displayShape = displayShape,
    assessmentType = type,
    assessmentConfig = config,
    grade = AssessmentGrade(
        when (type) {
            AssessmentType.ADDITION -> GradeLevel.FIRST
            AssessmentType.SUBTRACTION -> GradeLevel.SIXTH
            AssessmentType.MULTIPLICATION -> GradeLevel.THIRD
            AssessmentType.DIVISION -> GradeLevel.FIFTH
            AssessmentType.RANDOM -> GradeLevel.FIRST
        }
    )
) {
    @Composable
    final override fun Content(
        Prepared: PreparedAssessment?,
        Session: AssessmentSession?,
        onEarnPoints: (String, Float) -> Unit
    ) {
        val assessment = requireNotNull(Prepared) {
            "$assessmentType requires prepared problems."
        }
        val session = requireNotNull(Session) {
            "$assessmentType requires an assessment session."
        }
        MathAssessment(
            Prepared = assessment,
            Session = session,
            Grade = requireNotNull(grade),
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
data class AdditionAssessment(
    override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random()
) : OperationAssessmentProfile(
    type = AssessmentType.ADDITION,
    config = AdditionAssessmentConfig,
    displayShape = displayShape
)
data class SubtractionAssessment(
    override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random()
) : OperationAssessmentProfile(
    type = AssessmentType.SUBTRACTION,
    config = SubtractionAssessmentConfig,
    displayShape = displayShape
)
data class MultiplicationAssessment(
    override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random()
) : OperationAssessmentProfile(
    type = AssessmentType.MULTIPLICATION,
    config = MultiplicationAssessmentConfig,
    displayShape = displayShape
)
data class DivisionAssessment(
    override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random()
) : OperationAssessmentProfile(
    type = AssessmentType.DIVISION,
    config = DivisionAssessmentConfig,
    displayShape = displayShape
)
@Composable
fun GradePill(
    grade: AssessmentGrade,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(32.dp),
        shape = CircleShape,
        color = TertiaryCont,
        contentColor = OnTertiaryContainerColor
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = grade.level.label,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
