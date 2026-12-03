package com.shine.auxi.screens
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.Anstate
import com.shine.auxi.BlockRole
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ScreenRarity
import com.shine.auxi.SoundProfiles
import com.shine.auxi.VisualState
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

interface OverflowingPaletteResettable {
    fun canResetOverflowingPalette(): Boolean
    fun resetOverflowingPalette()
}

class GridPuzzle(
    override val displayShape: RoundedPolygon =
        GACHA_SHAPE_POOL.random(),
    InitialTargetColor: ColorType = ColorType.entries.random()
) : PagesProfiles(
    rarity = ScreenRarity.EPIC,
    displayShape = displayShape
), OverflowingPaletteResettable {
    var TargetColor by mutableStateOf(InitialTargetColor)
        private set
    var ResetGeneration by mutableIntStateOf(0)
        private set
    private var resetsUsed by mutableIntStateOf(0)
    private var rewardedResetGeneration by mutableIntStateOf(-1)
    private val rewardId = java.util.UUID.randomUUID().toString()
    val resetsRemaining: Int
        get() = (3 - resetsUsed).coerceAtLeast(0)

    override fun canResetOverflowingPalette(): Boolean = resetsUsed < 3

    override fun resetOverflowingPalette() {
        if (!canResetOverflowingPalette()) return
        resetsUsed++
        TargetColor = ColorType.entries.filterNot { it == TargetColor }.random()
        ResetGeneration++
    }

    fun awardWinPoints(unusedTurns: Int, onEarnPoints: (String, Float) -> Unit) {
        if (rewardedResetGeneration == ResetGeneration) return
        rewardedResetGeneration = ResetGeneration
        val Points = unusedTurns.coerceAtLeast(0).toFloat()
        if (Points > 0f) {
            onEarnPoints("$rewardId:grid-win:$ResetGeneration", Points)
        }
    }

    @Composable
    override fun Content(
        Prepared: PreparedAssessment?,
        Session: AssessmentSession?,
        onEarnPoints: (String, Float) -> Unit
    ) {
        GridPuzzleScreen(
            profile = this,
            onEarnPoints = onEarnPoints
        )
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
private data class GridReveal(
    val Board: Array<Array<Cell>>,
    val OriginX: Float,
    val OriginY: Float
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as GridReveal

        if (OriginX != other.OriginX) return false
        if (OriginY != other.OriginY) return false
        if (!Board.contentDeepEquals(other.Board)) return false

        return true
    }
    override fun hashCode(): Int {
        var result = OriginX.hashCode()
        result = 31 * result + OriginY.hashCode()
        result = 31 * result + Board.contentDeepHashCode()
        return result
    }
}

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
fun GridPuzzleScreen(
    profile: GridPuzzle,
    ShowLavaLamp: Boolean = true,
    onEarnPoints: (String, Float) -> Unit = { _, _ -> }
) {
    val rows = 5
    val cols = 5
    val maxTurns = 10
    val targetColor = profile.TargetColor
    val ReduceMotion = LocalReduceMotion.current
    val Scope = rememberCoroutineScope()
    val RevealProgress = remember { Animatable(1f) }
    val IntroProgress = remember { Animatable(0f) }
    val CompletionProgress = remember { Animatable(1f) }
    val CompletionOffset = remember { Animatable(24f) }
    val CompletionAlpha = remember { Animatable(0f) }
    val NavigationBarInset = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    val ColorPickerBottomPadding = NavigationBarInset +
        if (NavigationBarInset >= 32.dp) 20.dp else 8.dp

    fun createEngine(Target: ColorType) = GridEngine(
        rows = rows,
        cols = cols,
        targetColor = Target,
        turnsLeft = maxTurns,
        initialBoard = GridEngine.createRandomBoard(rows, cols)
    )

    var engine by remember(profile) { mutableStateOf(createEngine(targetColor)) }
    var boardState by remember(profile) { mutableStateOf(engine.board) }
    var turnsLeft by remember(profile) { mutableIntStateOf(engine.turnsLeft) }
    var selectedColor by remember(profile) { mutableStateOf(ColorType.RED) }
    var isWon by remember(profile) { mutableStateOf(engine.isWon()) }
    var Reveal by remember(profile) { mutableStateOf<GridReveal?>(null) }
    var isIntroComplete by remember(profile) { mutableStateOf(false) }
    var completedSession by remember(profile) { mutableStateOf(false) }
    var lastResetGeneration by remember(profile) {
        mutableIntStateOf(profile.ResetGeneration)
    }
    val gameIsComplete = isWon || turnsLeft <= 0
    val playSoundProfile = com.shine.auxi.skins.LocalSoundProfilePlayer.current

    LaunchedEffect(isWon, Reveal, isIntroComplete) {
        if (isWon && Reveal == null && isIntroComplete) {
            delay(motionDuration(250, ReduceMotion).toLong().milliseconds)
            playSoundProfile(SoundProfiles.SUBMISSION)
        }
    }

    LaunchedEffect(profile) {
        IntroProgress.snapTo(0f)
        IntroProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = motionDuration(650, ReduceMotion),
                easing = motionEasing(ReduceMotion)
            )
        )
        isIntroComplete = true
    }
    LaunchedEffect(profile.ResetGeneration) {
        if (profile.ResetGeneration == lastResetGeneration) return@LaunchedEffect
        lastResetGeneration = profile.ResetGeneration
        engine = createEngine(targetColor)
        boardState = engine.board
        turnsLeft = engine.turnsLeft
        isWon = engine.isWon()
        Reveal = null
        RevealProgress.snapTo(1f)
        CompletionProgress.snapTo(1f)
        CompletionOffset.snapTo(24f)
        CompletionAlpha.snapTo(0f)
        if (completedSession) {
            isIntroComplete = false
            IntroProgress.snapTo(0f)
            IntroProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motionDuration(650, ReduceMotion),
                    easing = motionEasing(ReduceMotion)
                )
            )
            isIntroComplete = true
            completedSession = false
        } else {
            IntroProgress.snapTo(1f)
            isIntroComplete = true
        }
    }
    LaunchedEffect(gameIsComplete, Reveal, ReduceMotion, isIntroComplete) {
        if (!gameIsComplete || Reveal != null || !isIntroComplete) {
            CompletionProgress.snapTo(1f)
            CompletionOffset.snapTo(24f)
            CompletionAlpha.snapTo(0f)
            return@LaunchedEffect
        }
        completedSession = true
        CompletionProgress.snapTo(1f)
        coroutineScope {
            launch {
                CompletionProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = motionDuration(650, ReduceMotion),
                        easing = motionEasing(ReduceMotion)
                    )
                )
            }
            launch {
                delay(motionDuration(250, ReduceMotion).toLong().milliseconds)
                launch {
                    CompletionOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = motionDuration(650, ReduceMotion),
                            easing = motionEasing(ReduceMotion)
                        )
                    )
                }
                CompletionAlpha.animateTo(
                    1f,
                    tween(
                        durationMillis = motionDuration(100, ReduceMotion),
                        easing = motionEasing(ReduceMotion)
                    )
                )
                CompletionAlpha.animateTo(
                    0.2f,
                    tween(
                        durationMillis = motionDuration(80, ReduceMotion),
                        easing = motionEasing(ReduceMotion)
                    )
                )
                CompletionAlpha.animateTo(
                    1f,
                    tween(
                        durationMillis = motionDuration(100, ReduceMotion),
                        easing = motionEasing(ReduceMotion)
                    )
                )
                CompletionAlpha.animateTo(
                    0.45f,
                    tween(
                        durationMillis = motionDuration(100, ReduceMotion),
                        easing = motionEasing(ReduceMotion)
                    )
                )
                CompletionAlpha.animateTo(
                    1f,
                    tween(
                        durationMillis = motionDuration(270, ReduceMotion),
                        easing = motionEasing(ReduceMotion)
                    )
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(BackgroundColor)) {
        if (ShowLavaLamp) {
            LocalAuxiSkin.current.DrawBackground(
                state = VisualState(
                    Role = BlockRole.APPBG,
                    ActiveIndex = 0,
                    Tint = targetColor.toComposeColor()
                ),
                modifier = Modifier.fillMaxSize()
            )
        }
        AdaptivePageContent {
        val tabletLandscape = LocalAdaptiveWindowProfile.current.supports(
            AdaptiveContentProfile.TabletLandscape
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (tabletLandscape) 0.dp else 16.dp,
                    top = 16.dp,
                    end = if (tabletLandscape) 0.dp else 16.dp,
                    bottom = ColorPickerBottomPadding + 64.dp + 12.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            val infoPanel: @Composable () -> Unit = { InfoContainer(
                state = if (isWon) Anstate.VALID else Anstate.INVALID,
                modifier = Modifier.fillMaxWidth()
            ) {
                SpecialDifficultyPill()
                Text(
                    text = buildAnnotatedString {
                        append("Change all colors to ")
                        withStyle(SpanStyle(color = targetColor.toComposeColor())) {
                            append(
                                targetColor.name.lowercase()
                                    .replaceFirstChar { it.titlecase() }
                            )
                        }
                    },
                    style = AdaptiveTitleStyle(),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Turns Left: $turnsLeft",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "Resets Left: ${profile.resetsRemaining}",
                    style = MaterialTheme.typography.bodyLarge
                )
            } }

            val puzzleGrid: @Composable () -> Unit = {
            Spacer(Modifier.size(16.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .drawWithContent {
                            val Progress = (
                                if (isIntroComplete) CompletionProgress.value else IntroProgress.value
                            ).coerceIn(0f, 1f)
                            if (Progress > 0f) {
                                val Width = size.width * Progress
                                val Height = size.height * Progress
                                val Left = (size.width - Width) / 2f
                                val Top = (size.height - Height) / 2f
                                val ClipPath = Path().apply {
                                    addRoundRect(
                                        RoundRect(
                                            rect = Rect(Left, Top, Left + Width, Top + Height),
                                            cornerRadius = CornerRadius(12.dp.toPx() * Progress)
                                        )
                                    )
                                }
                                clipPath(ClipPath) { this@drawWithContent.drawContent() }
                            }
                        }
                        .border(7.dp, targetColor.toComposeColor(), RoundedCornerShape(8.dp))
                        .padding(15.dp)
                ) {
                    GridBoardContent(
                        Board = boardState,
                        ClickEnabled = isIntroComplete && Reveal == null && !gameIsComplete,
                        OnCellClick = { Row, Column ->
                            if (isIntroComplete && Reveal == null && !gameIsComplete &&
                                engine.playTurn(Row, Column, selectedColor)
                            ) {
                                val NewBoard = engine.board.map { it.clone() }.toTypedArray()
                                turnsLeft = engine.turnsLeft
                                isWon = engine.isWon()
                                if (isWon) {
                                    profile.awardWinPoints(turnsLeft, onEarnPoints)
                                }
                                if (isWon || turnsLeft <= 0) completedSession = true
                                Scope.launch {
                                    RevealProgress.snapTo(0f)
                                    Reveal = GridReveal(
                                        Board = NewBoard,
                                        OriginX = (Column + 0.5f) / cols,
                                        OriginY = (Row + 0.5f) / rows
                                    )
                                    RevealProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = motionDuration(550, ReduceMotion),
                                            easing = motionEasing(ReduceMotion)
                                        )
                                    )
                                    boardState = NewBoard
                                    Reveal = null
                                }
                            }
                        }
                    )
                    Reveal?.let { CurrentReveal ->
                        GridBoardContent(
                            Board = CurrentReveal.Board,
                            ClickEnabled = false,
                            OnCellClick = { _, _ -> },
                            LayoutModifier = Modifier
                                .matchParentSize()
                                .drawWithContent {
                                    val Progress = RevealProgress.value.coerceIn(0f, 1f)
                                    val OriginX = CurrentReveal.OriginX * size.width
                                    val OriginY = CurrentReveal.OriginY * size.height
                                    val RevealRect = Rect(
                                        left = OriginX * (1f - Progress),
                                        top = OriginY * (1f - Progress),
                                        right = OriginX + (size.width - OriginX) * Progress,
                                        bottom = OriginY + (size.height - OriginY) * Progress
                                    )
                                    val RevealPath = Path().apply {
                                        addRoundRect(
                                            RoundRect(
                                                rect = RevealRect,
                                                cornerRadius = CornerRadius(
                                                    12.dp.toPx() * (1f - Progress)
                                                )
                                            )
                                        )
                                    }
                                    clipPath(RevealPath) { this@drawWithContent.drawContent() }
                                    drawPath(
                                        path = RevealPath,
                                        color = Color.White,
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                }
                        )
                    }
                }
                if (gameIsComplete && Reveal == null) {
                    Text(
                        text = if (isWon) "VICTORY!" else "FAILED",
                        color = if (isWon) Color(0xFF4CAF50) else Color(0xFFF44336),
                        style = AdaptiveTitleStyle(),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .offset(y = CompletionOffset.value.dp)
                            .graphicsLayer { alpha = CompletionAlpha.value }
                    )
                }
            }

            Spacer(Modifier.size(16.dp))
            }

            val colorPicker: @Composable () -> Unit = { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ColorType.entries.forEach { colorType ->
                    val isSelected = selectedColor == colorType
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(colorType.toComposeColor(), CircleShape)
                            .border(
                                width = if (isSelected) 4.dp else 0.dp,
                                color = if (isSelected) Color.White else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable(enabled = !gameIsComplete) {
                                selectedColor = colorType
                            }
                    )
                }
            } }
            if (tabletLandscape) {
                HandednessSwapLayout(Modifier.fillMaxSize(), LocalRightHandedLayout.current) { rightHanded ->
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val sidePadding = maxWidth * 0.05f
                    val infoAlignment = if (rightHanded) Alignment.TopStart else Alignment.TopEnd
                    val puzzleAlignment = if (rightHanded) Alignment.TopEnd else Alignment.TopStart
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .fillMaxHeight()
                            .align(infoAlignment)
                            .padding(horizontal = sidePadding),
                        contentAlignment = infoAlignment
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (rightHanded) Alignment.Start else Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            infoPanel()
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .fillMaxHeight()
                            .align(puzzleAlignment)
                            .padding(horizontal = sidePadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            puzzleGrid()
                            colorPicker()
                        }
                    }
                }
                }
            } else {
                infoPanel()
                puzzleGrid()
                colorPicker()
            }
        }
        }
    }
}

@Composable
private fun SpecialDifficultyPill() {
    Surface(
        shape = CircleShape,
        color = Color(0xFFFFD700),
        contentColor = Color(0xFF3D2B00)
    ) {
        Text(
            text = "Special",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun GridBoardContent(
    Board: Array<Array<Cell>>,
    ClickEnabled: Boolean,
    OnCellClick: (Int, Int) -> Unit,
    LayoutModifier: Modifier = Modifier
) {
    Column(modifier = LayoutModifier) {
        Board.forEachIndexed { RowIndex, RowCells ->
            Row {
                RowCells.forEachIndexed { ColumnIndex, Cell ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .padding(2.dp)
                            .background(
                                color = Cell.color.toComposeColor(),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable(enabled = ClickEnabled) {
                                OnCellClick(RowIndex, ColumnIndex)
                            }
                    )
                }
            }
        }
    }
}
