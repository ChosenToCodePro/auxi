package com.shine.auxi.screens

import android.annotation.SuppressLint
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedToggleButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentGrade
import com.shine.auxi.AssessmentType
import com.shine.auxi.AverageToggleAnswerLibrary
import com.shine.auxi.AverageToggleCountItems
import com.shine.auxi.AverageToggleSumItems
import com.shine.auxi.BlockRole
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.GradeLevel
import com.shine.auxi.MathItemSource
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ScreenRarity
import com.shine.auxi.SoundProfiles
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.CustomAssessmentPreparation
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.algorithms.prepareAverageToggleAssessment
import com.shine.auxi.formatAverageToggleAverage
import com.shine.auxi.settings.LocalAverageToggleFormatInstead
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.skins.LocalRubyDungEntityBlockScale
import com.shine.auxi.skins.LocalSkinPageIndex
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinToggleButtonColors
import com.shine.auxi.toPoints
import com.shine.auxi.ui.theme.IsAuxiDarkTheme
import com.shine.auxi.ui.theme.OnPrimaryColor
import com.shine.auxi.ui.theme.OnSurfaceVariantColor
import com.shine.auxi.ui.theme.OutlineColor
import com.shine.auxi.ui.theme.Primary
import com.shine.auxi.ui.theme.PrimaryCont
import com.shine.auxi.ui.theme.SurfaceColor
import com.shine.auxi.ui.theme.SurfaceVariantColor
import com.shine.auxi.ui.theme.TextColor
import com.shine.auxi.vertarc.DifficultyChip
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

val LocalAverageToggleTapBoundsChanged = staticCompositionLocalOf<(AverageTogglePuzzle, Rect) -> Unit> {
    { _, _ -> }
}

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
    var elapsedSeconds by mutableIntStateOf(0)
        private set
    var isTimerVisible by mutableStateOf(false)
        private set
    var isTimerRunning by mutableStateOf(false)
        private set
    var hasTimerStartedAfterInput by mutableStateOf(false)
        private set
    private var accumulatedTimerMillis = 0L
    private var timerStartedAtMillis: Long? = null

    val topBarTimerSeconds: Int? get() = elapsedSeconds.takeIf { isTimerVisible }

    fun updateTimerVisibility(visible: Boolean) {
        isTimerVisible = visible
        if (!visible) pauseTimer()
    }

    fun startTimer() {
        if (timerStartedAtMillis == null) {
            timerStartedAtMillis = SystemClock.elapsedRealtime()
            isTimerRunning = true
            hasTimerStartedAfterInput = true
        }
    }

    fun updateTimer() {
        val startedAt = timerStartedAtMillis ?: return
        elapsedSeconds = ((accumulatedTimerMillis + SystemClock.elapsedRealtime() - startedAt) / 1_000L)
            .toInt()
    }

    fun pauseTimer() {
        val startedAt = timerStartedAtMillis ?: return
        accumulatedTimerMillis += SystemClock.elapsedRealtime() - startedAt
        timerStartedAtMillis = null
        elapsedSeconds = (accumulatedTimerMillis / 1_000L).toInt()
        isTimerRunning = false
    }

    fun resetTimer() {
        timerStartedAtMillis = null
        accumulatedTimerMillis = 0L
        elapsedSeconds = 0
        isTimerRunning = false
        hasTimerStartedAfterInput = false
    }

    private fun elapsedMillisNow(): Long = accumulatedTimerMillis +
        (timerStartedAtMillis?.let { SystemClock.elapsedRealtime() - it } ?: 0L)

    fun elapsedSecondsForSubmission(): Int = (elapsedMillisNow() / 1_000L).toInt()

    fun pointsForAverageState(state: Anstate): Float = when {
        state != Anstate.VALID -> state.toPoints()
        elapsedMillisNow() <= 60_000L -> 6f
        elapsedMillisNow() <= 120_000L -> 4f
        else -> 2f
    }

    override fun prepareAssessment(id: Long): PreparedAssessment {
        val assessment = prepareAverageToggleAssessment(id)
        val target = assessment.problems.first().first()
        currentTargetAverage = target.TargetAItem
        currentTargetCount = target.TargetSecondaryItem
        return assessment
    }

    override fun canResetAverageToggle(session: AssessmentSession): Boolean =
        isTimerRunning || elapsedSeconds > 0 || session.pageStates.flatten().any { block ->
            block.X.Value != "0" || block.Y.Value != "0"
        }

    override fun resetAverageToggle(session: AssessmentSession) {
        resetTimer()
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
        AverageTogglePuzzleContent(
            BlockState = block,
            Session = session,
            Profile = this,
            EvaluateState = ::evaluateAverageToggle
        )
    }
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
private fun AverageTogglePuzzleContent(
    BlockState: MathBlockState,
    Session: AssessmentSession,
    Profile: AverageTogglePuzzle,
    EvaluateState: (MathBlockState) -> Anstate
) {
    val theme = LocalAuxiSkin.current
    val playSoundProfile = LocalSoundProfilePlayer.current
    val isReadOnly = LocalAssessmentReviewMode.current
    val isPageSettled = LocalPageSettled.current
    val useToggleFormatInstead = LocalAverageToggleFormatInstead.current
    val reportTapBounds = LocalAverageToggleTapBoundsChanged.current
    var targetAverage by remember(BlockState) { mutableStateOf(BlockState.TargetValue) }
    var targetCount by remember(BlockState) {
        mutableStateOf(BlockState.TargetSecondaryValue ?: error("Average toggle target is missing its required count."))
    }
    val activeNumbers = remember(BlockState) { mutableStateListOf<Int>() }
    val guideRegistry = LocalEntityGuideRegistry.current
    val dialPadGuideKey = remember(Profile) { Any() }
    var dialPadGuideRequest by remember(Profile) { mutableIntStateOf(0) }
    val guidedDialPadNumbers = remember(BlockState) { mutableStateListOf<Int>() }
    val canShowDialPadGuide = !isReadOnly && !useToggleFormatInstead
    val requestDialPadGuide: () -> Unit = remember(Profile) {
        {
            dialPadGuideRequest++
        }
    }
    DisposableEffect(guideRegistry, dialPadGuideKey, canShowDialPadGuide) {
        if (canShowDialPadGuide) {
            guideRegistry?.report(
                key = dialPadGuideKey,
                canScroll = true,
                playGuide = requestDialPadGuide
            )
        }
        onDispose { guideRegistry?.remove(dialPadGuideKey) }
    }
    LaunchedEffect(dialPadGuideRequest, canShowDialPadGuide) {
        if (dialPadGuideRequest == 0 || !canShowDialPadGuide) return@LaunchedEffect
        guidedDialPadNumbers.clear()
        for (number in 1..10) {
            guidedDialPadNumbers.add(number)
            delay(36L.milliseconds)
        }
        for (number in 1..10) {
            guidedDialPadNumbers.remove(number)
            delay(24L.milliseconds)
        }
        guidedDialPadNumbers.clear()
    }

    fun toggleNumberFromUser(value: Int) {
        val previousCoercedAnswerValue = BlockState.Ans.Value
        toggleAverageNumber(value, activeNumbers, BlockState)
        val coercedAnswerChanged = previousCoercedAnswerValue != BlockState.Ans.Value
        if (coercedAnswerChanged && !Session.scoreAwarded && !Profile.isTimerRunning) {
            Profile.startTimer()
            playSoundProfile(SoundProfiles.TIMERSTART)
        }
    }

    LaunchedEffect(BlockState.ResetVersion) {
        activeNumbers.clear()
        targetAverage = BlockState.TargetValue
        targetCount = BlockState.TargetSecondaryValue ?: targetCount
    }
    LaunchedEffect(isPageSettled, Session.scoreAwarded) {
        Profile.updateTimerVisibility(isPageSettled)
        if (!isPageSettled || Session.scoreAwarded) {
            Profile.pauseTimer()
            return@LaunchedEffect
        }
        if (Profile.hasTimerStartedAfterInput && !Profile.isTimerRunning) {
            Profile.startTimer()
            playSoundProfile(SoundProfiles.TIMERSTART)
        }
        try {
            while (true) {
                delay(250L.milliseconds)
                Profile.updateTimer()
            }
        } finally {
            Profile.pauseTimer()
        }
    }

    val assessmentState = EvaluateState(BlockState)
    val navigationBarBottomInset = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    val submitFooterClearance = 64.dp + navigationBarBottomInset +
        if (navigationBarBottomInset >= 32.dp) 36.dp else 24.dp
    val configuration = LocalConfiguration.current
    val targetBlockScale = when {
        configuration.screenHeightDp <= 640 -> 0.68f
        configuration.screenHeightDp <= 720 -> 0.78f
        configuration.screenHeightDp <= 800 -> 0.88f
        else -> 1f
    }
    // Android's display zoom reduces the available dp width. Scale the target
    // equation from that width too, so it gives the dialpad room on narrow layouts.
    val targetBlockWidthScale = when {
        configuration.screenWidthDp <= 360 -> 0.62f
        configuration.screenWidthDp <= 390 -> 0.72f
        configuration.screenWidthDp <= 420 -> 0.84f
        else -> 1f
    }
    val effectiveTargetBlockScale = minOf(targetBlockScale, targetBlockWidthScale)
    val targetBlockWidth = (configuration.screenWidthDp.dp * 0.8f)
        .coerceAtMost(350.dp)
        .coerceAtLeast(0.dp)
    val equationValueWidth = ((targetBlockWidth - 42.dp) / 3).coerceIn(36.dp, 106.dp)
    val entityImageScale = minOf(
        targetBlockWidthScale,
        (equationValueWidth / 110.dp).coerceIn(0.1f, 1f)
    )
    val targetEntityHeight = 140.dp * effectiveTargetBlockScale
    val targetEntityItemHeight = 70.dp * effectiveTargetBlockScale
    val targetEquationHeight = 150.dp * effectiveTargetBlockScale
    val targetEntityTextSize = MaterialTheme.typography.displaySmall.fontSize * effectiveTargetBlockScale

    // Let the 3D artwork recover to full size as horizontal space returns,
    // even when the target wheel is still reduced to fit a short screen.
    CompositionLocalProvider(LocalRubyDungEntityBlockScale provides entityImageScale) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        theme.DrawBackground(
            state = com.shine.auxi.VisualState(
                Role = BlockRole.APPBG,
                ActiveIndex = 0,
                NumberState = assessmentState
            ),
            modifier = Modifier.fillMaxSize()
        )
        AdaptivePageContent {
        val tabletLandscape = LocalAdaptiveWindowProfile.current.supports(
            AdaptiveContentProfile.TabletLandscape
        )
        Column(
            modifier = Modifier
                .then(if (tabletLandscape) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .then(if (tabletLandscape) Modifier else Modifier.verticalScroll(rememberScrollState()))
                .padding(top = if (tabletLandscape) 0.dp else 20.dp)
                .padding(bottom = if (useToggleFormatInstead) 20.dp else submitFooterClearance),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val targetInfo: @Composable () -> Unit = { InfoContainer(
                state = assessmentState,
                modifier = Modifier.fillMaxWidth()
            ) {
                DifficultyChip(
                    state = assessmentState,
                    useDayNightTextColor = true
                )
                Text(
                    text = "Target Average: ${targetAverage.Display}",
                    style = AdaptiveTitleStyle(),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "With ${targetCount.Display} ${if (targetCount.Value == "1") "number" else "numbers"} on.",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            } }

            val targetBlock: @Composable () -> Unit = { Box(
                modifier = Modifier
                    .requiredWidth(targetBlockWidth)
                    .height(targetEquationHeight),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LockedAverageValue(
                        Items = AverageToggleSumItems,
                        TargetItem = BlockState.X,
                        Role = BlockRole.XNUMBER,
                        BlockState = BlockState,
                        Theme = theme,
                        AnswerState = assessmentState,
                        Width = equationValueWidth,
                        Height = targetEntityHeight,
                        ItemHeight = targetEntityItemHeight,
                        TextSize = targetEntityTextSize,
                        InitialIndex = BlockState.X.Value.toIntOrNull() ?: 0
                    )
                    EquationSymbol("÷")
                    LockedAverageValue(
                        Items = AverageToggleCountItems,
                        TargetItem = BlockState.Y,
                        Role = BlockRole.TOTALCOUNT,
                        BlockState = BlockState,
                        Theme = theme,
                        AnswerState = assessmentState,
                        Width = equationValueWidth,
                        Height = targetEntityHeight,
                        ItemHeight = targetEntityItemHeight,
                        TextSize = targetEntityTextSize,
                        InitialIndex = BlockState.Y.Value.toIntOrNull() ?: 0
                    )
                    EquationSymbol("=")
                    LockedAverageValue(
                        Items = AverageToggleAnswerLibrary,
                        TargetItem = BlockState.Ans,
                        Role = BlockRole.COERCEDANSWER,
                        BlockState = BlockState,
                        Theme = theme,
                        AnswerState = assessmentState,
                        Width = equationValueWidth,
                        Height = targetEntityHeight,
                        ItemHeight = targetEntityItemHeight,
                        TextSize = targetEntityTextSize,
                        InitialIndex = AverageToggleAnswerLibrary.indexOfFirst {
                            it.Value == BlockState.Ans.Value
                        }.coerceAtLeast(0)
                    )
                }
            } }

            val dialPad: @Composable () -> Unit = { Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (useToggleFormatInstead) {
                            Modifier.onGloballyPositioned { coordinates ->
                                reportTapBounds(Profile, coordinates.boundsInRoot())
                            }
                        } else Modifier
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (useToggleFormatInstead) {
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
                                        PrimaryCont.copy(alpha = 0.84f)
                                    else SurfaceVariantColor.copy(alpha = 0.68f)
                                ),
                                onClick = {
                                    if (isReadOnly) return@Card
                                    playSoundProfile(SoundProfiles.BUTTON)
                                    toggleNumberFromUser(value)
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
                                            playSoundProfile(SoundProfiles.BUTTON)
                                            toggleNumberFromUser(value)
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
                                        color = if (isActive) Primary
                                        else SurfaceColor
                                    ) {
                                        Text(
                                            if (isActive) "ON" else "OFF",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            color = if (isActive) OnPrimaryColor
                                            else OnSurfaceVariantColor,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            }
                        }
                    }
                } else {
                    AverageToggleDialPad(
                        activeNumbers = activeNumbers,
                        guidedNumbers = guidedDialPadNumbers,
                        assessmentState = assessmentState,
                        theme = theme,
                        forceWhiteNumbers = theme.id == "RubyDung" &&
                            !IsAuxiDarkTheme && LocalSkinPageIndex.current in 0..2,
                        isReadOnly = isReadOnly,
                        onBoundsChanged = { bounds -> reportTapBounds(Profile, bounds) },
                        onToggleNumber = { value ->
                            val soundProfile = if (theme.id == "RubyDung") {
                                if (value in activeNumbers) {
                                    SoundProfiles.DECREMENT
                                } else {
                                    SoundProfiles.INCREMENT
                                }
                            } else SoundProfiles.BUTTON
                            playSoundProfile(soundProfile)
                            toggleNumberFromUser(value)
                        }
                    )
                }
            } }
            if (tabletLandscape) {
                HandednessSwapLayout(Modifier.fillMaxSize(), LocalRightHandedLayout.current) { rightHanded ->
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val sidePadding = maxWidth * 0.05f
                    val targetAlignment = if (rightHanded) Alignment.TopStart else Alignment.TopEnd
                    val sourceAlignment = if (rightHanded) Alignment.TopEnd else Alignment.TopStart
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .fillMaxHeight()
                            .align(targetAlignment)
                            .padding(horizontal = sidePadding),
                        contentAlignment = targetAlignment
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (rightHanded) Alignment.Start else Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            targetInfo()
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                targetBlock()
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .fillMaxHeight()
                            .align(sourceAlignment)
                            .padding(horizontal = sidePadding),
                        contentAlignment = Alignment.Center
                    ) {
                        dialPad()
                    }
                }
                }
            } else {
                targetInfo()
                targetBlock()
                dialPad()
            }
        }
        }
    }
    }
}

@Composable
private fun AverageToggleDialPad(
    activeNumbers: MutableList<Int>,
    guidedNumbers: List<Int>,
    assessmentState: Anstate,
    theme: com.shine.auxi.skins.AuxiTheme,
    forceWhiteNumbers: Boolean,
    isReadOnly: Boolean,
    onBoundsChanged: (Rect) -> Unit,
    onToggleNumber: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(4.dp)
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) },
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        listOf(1..3, 4..6, 7..9).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { value ->
                    AverageToggleDialKey(
                        value = value,
                        active = value in activeNumbers || value in guidedNumbers,
                        assessmentState = assessmentState,
                        theme = theme,
                        forceWhiteNumber = forceWhiteNumbers,
                        enabled = !isReadOnly
                    ) {
                        onToggleNumber(value)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.width(238.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            AverageToggleDialKey(
                value = 10,
                active = 10 in activeNumbers || 10 in guidedNumbers,
                assessmentState = assessmentState,
                theme = theme,
                forceWhiteNumber = forceWhiteNumbers,
                enabled = !isReadOnly
            ) {
                onToggleNumber(10)
            }
        }
    }
}

@Composable
private fun AverageToggleDialKey(
    value: Int,
    active: Boolean,
    assessmentState: Anstate,
    theme: com.shine.auxi.skins.AuxiTheme,
    forceWhiteNumber: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val visualState = com.shine.auxi.VisualState(
        Role = com.shine.auxi.BlockRole.TOGGLES,
        ActiveIndex = if (active) 1 else 0,
        NumberState = assessmentState,
        Value = value.toString()
    )
    val keyShape = RoundedCornerShape(
        topStart = if (value == 1) 20.dp else 6.dp,
        topEnd = if (value == 3) 20.dp else 6.dp,
        bottomStart = if (value == 7 || value == 10) 20.dp else 6.dp,
        bottomEnd = if (value == 9 || value == 10) 20.dp else 6.dp
    )
    val checkedShape = RoundedCornerShape(percent = 50)
    OutlinedToggleButton(
        checked = active,
        onCheckedChange = { checked -> if (checked != active) onClick() },
        modifier = Modifier.size(68.dp),
        buttonSize = ToggleButtonSize.Small,
        enabled = enabled,
        shapes = ToggleButtonShapes(
            shape = keyShape,
            pressedShape = checkedShape,
            checkedShape = checkedShape
        ),
        colors = SkinToggleButtonColors(),
        border = if (active) null else BorderStroke(
            width = 3.dp,
            color = OutlineColor.copy(alpha = 0.5f)
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(
            text = value.toString(),
            style = theme.ToggleNumberTextStyle(visualState),
            fontWeight = if (active) FontWeight.Normal else FontWeight.Bold,
            color = if (forceWhiteNumber) Color.White
            else theme.ToggleNumberTextColor(visualState)
        )
    }
}

@Composable
private fun LockedAverageValue(
    Items: List<MathItemSource>,
    TargetItem: MathItemSource,
    Role: BlockRole,
    BlockState: MathBlockState,
    Theme: com.shine.auxi.skins.AuxiTheme,
    AnswerState: Anstate,
    Width: Dp,
    Height: Dp,
    ItemHeight: Dp,
    TextSize: TextUnit,
    InitialIndex: Int
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = InitialIndex)
    val reduceMotion = LocalReduceMotion.current
    val isPageSettled = LocalPageSettled.current
    LaunchedEffect(TargetItem.Value, BlockState.ResetVersion, isPageSettled, reduceMotion) {
        if (!isPageSettled) return@LaunchedEffect
        val targetIndex = Items.indexOfFirst { it.Value == TargetItem.Value }
        if (targetIndex < 0) return@LaunchedEffect
        if (reduceMotion) listState.scrollToItem(targetIndex)
        else listState.animateScrollToItem(targetIndex)
    }
    EntityContainer(
        Items = Items,
        TargetItem = TargetItem,
        Role = Role,
        CurrentValue = TargetItem.Value,
        AnswerState = AnswerState,
        ActiveTheme = Theme,
        Width = Width,
        Height = Height,
        ItemHeight = ItemHeight,
        State = listState,
        ValueShift = {},
        ResetVersion = BlockState.ResetVersion,
        VertScrollEnabled = false,
        TouchInput = false,
        LoopingEnabled = false,
        PlayInitialRoll = false,
        AnimateTargetChanges = Role != BlockRole.TOTALCOUNT,
        TextSize = TextSize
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
