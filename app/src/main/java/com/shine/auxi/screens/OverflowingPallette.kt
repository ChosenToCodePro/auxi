package com.shine.auxi.screens
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ScreenRarity
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.SecCont
import com.shine.auxi.ui.theme.TextColor
data class GridPuzzle(
    override val displayShape: RoundedPolygon =
        GACHA_SHAPE_POOL.random()
) : PagesProfiles(
    rarity = ScreenRarity.EPIC,
    displayShape = displayShape
) {
    @Composable
    override fun Content(
        Prepared: PreparedAssessment?,
        Session: AssessmentSession?,
        onEarnPoints: (String, Float) -> Unit
    ) {
        GridPuzzleScreenPreview()
    }
}
enum class ColorType { RED, BLUE, GREEN, YELLOW }
fun ColorType.toComposeColor(): Color = when (this) {
    ColorType.RED -> Color(0xFFE53935)
    ColorType.BLUE -> Color(0xFF1E88E5)
    ColorType.GREEN -> Color(0xFF43A047)
    ColorType.YELLOW -> Color(0xFFFDD835)
}
data class Point(val row: Int, val col: Int)
data class Cell(
    val color: ColorType,
    val isBlocked: Boolean = false,
    val linkedPortal: Point? = null
)
class GridEngine(
    val rows: Int,
    val cols: Int,
    var targetColor: ColorType,
    var turnsLeft: Int,
    initialBoard: Array<Array<Cell>>
) {
    var board: Array<Array<Cell>> = initialBoard
        private set
    fun playTurn(startRow: Int, startCol: Int, newColor: ColorType): Boolean {
        val startCell = board.getOrNull(startRow)?.getOrNull(startCol) ?: return false

        if (startCell.isBlocked || startCell.color == newColor || turnsLeft <= 0) {
            return false
        }
        floodFill(startRow, startCol, startCell.color, newColor)
        turnsLeft--
        return true
    }

    private fun floodFill(startRow: Int, startCol: Int, originalColor: ColorType, newColor: ColorType) {
        val queue = ArrayDeque<Point>()
        val visited = mutableSetOf<Point>()

        val startPoint = Point(startRow, startCol)
        queue.add(startPoint)
        visited.add(startPoint)

        val directions = listOf(Point(-1, 0), Point(1, 0), Point(0, -1), Point(0, 1))

        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            val currentCell = board[r][c]

            board[r][c] = currentCell.copy(color = newColor)

            currentCell.linkedPortal?.let { portal ->
                if (portal !in visited) {
                    visited.add(portal)
                    queue.add(portal)
                }
            }
            for ((dr, dc) in directions) {
                val nr = r + dr
                val nc = c + dc

                if (nr in 0 until rows && nc in 0 until cols) {
                    val neighbor = board[nr][nc]
                    val neighborPoint = Point(nr, nc)

                    if (!neighbor.isBlocked && neighbor.color == originalColor && neighborPoint !in visited) {
                        visited.add(neighborPoint)
                        queue.add(neighborPoint)
                    }
                }
            }
        }
    }
    companion object {
        fun createRandomBoard(
            rows: Int,
            cols: Int,
            availableColors: List<ColorType> = ColorType.entries
        ): Array<Array<Cell>> {
            return Array(rows) {
                Array(cols) {
                    Cell(color = availableColors.random())
                }
            }
        }
    }
    fun isWon(): Boolean = board.all { row ->
        row.all { cell -> cell.isBlocked || cell.color == targetColor }
    }
}

@Composable
fun GridPuzzleScreenPreview() {
    val rows = 5
    val cols = 5
    val maxTurns = 10
    val targetColor = ColorType.BLUE

    var engine by remember {
        mutableStateOf(
            GridEngine(
                rows = rows,
                cols = cols,
                targetColor = targetColor,
                turnsLeft = maxTurns,
                initialBoard = GridEngine.createRandomBoard(rows, cols)
            )
        )
    }
    var boardState by remember { mutableStateOf(engine.board) }
    var turnsLeft by remember { mutableIntStateOf(engine.turnsLeft) }
    var selectedColor by remember { mutableStateOf(ColorType.RED) }
    var isWon by remember { mutableStateOf(engine.isWon()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "Turns: $turnsLeft", color = TextColor, fontSize = 20.sp)
                Text(
                    text = if (isWon) "VICTORY!" else if (turnsLeft <= 0) "GAME OVER" else "PLAYING",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isWon) Color.Green else if (turnsLeft <= 0) Color.Red else Color.Gray,
                    fontSize = 14.sp
                )
            }
            Button(
                onClick = {
                    engine = GridEngine(
                        rows = rows,
                        cols = cols,
                        targetColor = targetColor,
                        turnsLeft = maxTurns,
                        initialBoard = GridEngine.createRandomBoard(rows, cols)
                    )
                    boardState = engine.board
                    turnsLeft = engine.turnsLeft
                    isWon = engine.isWon()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SecCont)
            ) {
                Text("Restart", color = Color.White, style = MaterialTheme.typography.bodyLarge)
            }
        }
        Column(
            modifier = Modifier
                .border(7.dp, targetColor.toComposeColor(), RoundedCornerShape(8.dp))
                .padding(15.dp)
        ) {
            for (r in 0 until rows) {
                Row {
                    for (c in 0 until cols) {
                        val cell = boardState[r][c]

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .padding(2.dp)
                                .background(
                                    color = cell.color.toComposeColor(),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                                )
                                .clickable(enabled = !isWon && turnsLeft > 0) {
                                    val moved = engine.playTurn(r, c, selectedColor)
                                    if (moved) {
                                        boardState = engine.board.map { it.clone() }.toTypedArray()
                                        turnsLeft = engine.turnsLeft
                                        isWon = engine.isWon()
                                    }
                                }
                        )
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            ColorType.entries.forEach { colorType ->
                val isSelected = selectedColor == colorType
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            colorType.toComposeColor(),
                            androidx.compose.foundation.shape.RoundedCornerShape(26.dp)
                        )
                        .border(
                            width = if (isSelected) 4.dp else 0.dp,
                            color = if (isSelected) Color.White else Color.Transparent,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp)
                        )
                        .clickable { selectedColor = colorType }
                )
            }
        }
    }
}
