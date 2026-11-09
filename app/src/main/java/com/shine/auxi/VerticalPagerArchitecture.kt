package com.shine.auxi
import android.annotation.SuppressLint
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.DeckEntry
import com.shine.auxi.algorithms.GachaManager
import com.shine.auxi.remote.AuthManager
import com.shine.auxi.remote.MaskEmail
import com.shine.auxi.remote.Receive
import com.shine.auxi.remote.Send
import com.shine.auxi.remote.awaitValidatedInternet
import com.shine.auxi.remote.hasValidatedInternet
import com.shine.auxi.screens.EntityContainer
import com.shine.auxi.screens.DifficultyPill
import com.shine.auxi.screens.LocalAssessmentReviewMode
import com.shine.auxi.screens.OverflowingPaletteResettable
import com.shine.auxi.screens.LocalPageBackgroundTopInset
import com.shine.auxi.screens.LocalPageSettled
import com.shine.auxi.screens.LocalPagerWheelGestureActive
import com.shine.auxi.screens.LocalOuterPagerIsHorizontal
import com.shine.auxi.screens.MathBlockState
import com.shine.auxi.screens.TargetScreenMSubmission
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.settings.LocalSoundEnabled
import com.shine.auxi.settings.LocalVibrationEnabled
import com.shine.auxi.AssessmentDifficulty
import com.shine.auxi.DifficultyLevel
import com.shine.auxi.settings.MainSettingsUI
import com.shine.auxi.settings.ScoreStorage
import com.shine.auxi.settings.SettingsConfig
import com.shine.auxi.settings.SubmissionInteractionMode
import com.shine.auxi.settings.groupedSettingsShape
import com.shine.auxi.DemoModeChip
import com.shine.auxi.DevPlayGroundSettings
import com.shine.auxi.DevPlayGroundState
import com.shine.auxi.AssessmentType
import com.shine.auxi.toPoints
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.time.Duration.Companion.milliseconds

private class SubmissionReveal(
    val key: String,
    val pageId: Long,
    val difficulty: AssessmentDifficulty,
    val points: Float,
    val outcomeTitle: String,
    val pointEvents: List<Pair<String, Float>>
) {
    val closeProgress = Animatable(0f)
    var isShown by mutableStateOf(false)
    var isReviewing by mutableStateOf(false)
}

private fun List<Anstate>.completionOutcomeTitle(): String {
    val summaryState = when {
        isEmpty() || any { it == Anstate.INVALID || it == Anstate.MATHERR } ->
            Anstate.INVALID
        any { it == Anstate.PERCH } -> Anstate.PERCH
        any { it == Anstate.TRIVIAL } -> Anstate.TRIVIAL
        else -> Anstate.VALID
    }
    return when (summaryState) {
        Anstate.VALID -> "Target Completed!"
        Anstate.INVALID, Anstate.MATHERR -> "Not Quite, Good Try Anyway"
        Anstate.TRIVIAL -> "It Gets the Job Done... I guess."
        Anstate.PERCH -> "Almost there, but not Really."
    }
}

private fun MathBlockState.coerceAnswerToExpression(
    answerLibraries: List<List<MathItemSource>>
) {
    val operationIndex = MathEngine.CoerceHorizontalIndex(OP.Value)
    val library = answerLibraries.getOrNull(operationIndex) ?: return
    val x = X.Value.toFloatOrNull() ?: return
    val y = Y.Value.toFloatOrNull() ?: return
    val result = MathEngine.Calculate(x, OP.Value, y)
    if (result == null && (OP.Value == "/" || OP.Value == "÷") && y == 0f) {
        Ans = library.firstOrNull { it.Display == "?" || it.Value == "?" }
            ?: MathItemSource("?", "?")
        return
    }
    val actual = result ?: return
    Ans = library.firstOrNull { item ->
        item.Value.toFloatOrNull()?.let { abs(it - actual) < 0.01f } == true
    } ?: run {
        val display = if (actual % 1f == 0f) actual.toInt().toString() else actual.toString()
        MathItemSource(Display = display, Value = actual.toString())
    }
}

private enum class OnboardingFlowPage {
    WELCOME,
    ACCOUNT_SETUP,
    TUTORIAL
}

@Composable
fun MainAppScreen(
    settingsConfig: SettingsConfig
) {
    val settings by settingsConfig.current.collectAsState()
    val settingsLoaded by settingsConfig.isLoaded.collectAsState()
    val reduceMotion = settings.reduceMotion
    val scope = rememberCoroutineScope()
    val assessmentSessions = remember { mutableMapOf<Long, AssessmentSession>() }
    val submittedPagerIds = remember { mutableStateMapOf<Long, Boolean>() }
    val completionReveals = remember { mutableStateMapOf<Long, SubmissionReveal>() }
    var currentPagerPage by remember { mutableIntStateOf(0) }
    var acceptedSubmissionVersion by remember { mutableIntStateOf(0) }
    var isPagerLocked by remember { mutableStateOf(false) }
    var showLongPressPagerTutorial by remember { mutableStateOf(false) }
    var awaitingLongPressPagerTutorial by remember { mutableStateOf(false) }
    var longPressTutorialPageAtDismiss by remember { mutableIntStateOf(0) }
    var tutorialLockRequest by remember { mutableIntStateOf(0) }
    var isShufflingComplete by remember { mutableStateOf(false) }
    var pointsUsed by remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current
    val tutorialPreferences = remember(context) {
        context.getSharedPreferences("auxiliary_tutorials", android.content.Context.MODE_PRIVATE)
    }
    var hasSeenLongPressPagerTutorial by remember(context) {
        mutableStateOf(tutorialPreferences.getBoolean("long_press_pager_tutorial_seen", false))
    }
    val gachaManager = remember { GachaManager(context, scope) }
    val DevPlayGround = remember { DevPlayGroundState() }
    var developerOptionsRevealed by remember { mutableStateOf(false) }
    val isDemoMode = settings.demoModeEnabled
    val doubleTapSubmissionEnabled =
        settings.submissionInteractionMode != SubmissionInteractionMode.SUBMIT_BUTTON
    val submitButtonShown =
        settings.submissionInteractionMode != SubmissionInteractionMode.DOUBLE_TAP
    var showSettings by remember { mutableStateOf(false) }
    var horizontalPagerAtSettingsOpen by remember {
        mutableStateOf(settings.HorizontalPagerEnabled)
    }
    var showPagerDirectionTutorial by remember { mutableStateOf(false) }
    fun queueLongPressPagerTutorial() {
        if (settings.longPressPagerLockEnabled && !hasSeenLongPressPagerTutorial) {
            longPressTutorialPageAtDismiss = currentPagerPage
            awaitingLongPressPagerTutorial = true
        }
    }
    LaunchedEffect(settings.longPressPagerLockEnabled) {
        if (!settings.longPressPagerLockEnabled) isPagerLocked = false
    }
    LaunchedEffect(acceptedSubmissionVersion) {
        if (acceptedSubmissionVersion > 0 && settings.autoUnlockPagerOnSubmit) {
            isPagerLocked = false
        }
    }
    LaunchedEffect(settingsLoaded) {
        if (!settingsLoaded) return@LaunchedEffect
        val versionPreferences = context.getSharedPreferences(
            "auxiliary_app_version",
            android.content.Context.MODE_PRIVATE
        )
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val currentVersionCode = packageInfo.longVersionCode.toInt()
        val previousVersionCode = versionPreferences.getInt("last_seen_version_code", 0)
        val hasVersionBumped = currentVersionCode > previousVersionCode &&
            (previousVersionCode > 0 || packageInfo.lastUpdateTime > packageInfo.firstInstallTime)
        if (hasVersionBumped && settings.hasCompletedOnboarding) {
            showPagerDirectionTutorial = true
        }
        versionPreferences.edit {
            putInt("last_seen_version_code", currentVersionCode)
        }
    }
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val lifecycle = lifecycleOwner?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                developerOptionsRevealed = false
                showSettings = false
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    var showOnboarding by remember { mutableStateOf(false) }
    var showPostOnboardingTutorial by remember { mutableStateOf(false) }
    var onboardingFlowPage by remember { mutableStateOf(OnboardingFlowPage.WELCOME) }
    var tutorialRefreshActive by remember { mutableStateOf(false) }
    var tutorialRefreshRequested by remember { mutableStateOf(false) }
    val onboardingOutroProgress = remember { Animatable(0f) }
    var isProfileCardOpen by remember { mutableStateOf(false) }
    var isDoubleTapConfirmOverlayVisible by remember { mutableStateOf(false) }
    val reviewedPageIds = remember { mutableStateMapOf<Long, Boolean>() }
    var settingsIsHome by remember { mutableStateOf(true) }
    val settingsBackProgress = remember {
        Animatable(0f)
    }
    PredictiveBackHandler(
        enabled = showSettings && settingsIsHome
    ) { progress ->
        try {
            progress.collect { event ->
                settingsBackProgress.snapTo(event.progress)
            }
            settingsBackProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motionDuration(300, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
            showSettings = false
            showPagerDirectionTutorial =
                settings.HorizontalPagerEnabled != horizontalPagerAtSettingsOpen
            settingsBackProgress.snapTo(0f)
        } catch (e: CancellationException) {
            settingsBackProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = motionDuration(300, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
            throw e
        }
    }
    var isRefreshing by remember { mutableStateOf(false) }
    var isCommitted by remember { mutableStateOf(false) }
    suspend fun runLoadingSequence(action: suspend () -> Unit): Boolean {
        isRefreshing = true
        isCommitted = false
        isShufflingComplete = false
        pointsUsed = 0f
        try {
            delay(1000L.milliseconds)
            action()
            isCommitted = true
            return true
        } catch (e: CancellationException) {
            isRefreshing = false
            isCommitted = false
            isShufflingComplete = false
            throw e
        } catch (_: Exception) {
            isRefreshing = false
            isCommitted = false
            isShufflingComplete = false
            return false
        }
    }
    suspend fun handleAccountSignIn() {
        runLoadingSequence {
            assessmentSessions.clear()
            gachaManager.resetProgress()
            try {
                val loaded = gachaManager.loadAccountProgress()
                if (loaded) {
                    gachaManager.retryPendingAssessmentRewards()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            gachaManager.initialize()
        }
    }
    suspend fun refreshActiveDeck() {
        if (isDemoMode) {
            DevPlayGround.refreshDeck()
        } else {
            val pointsBefore = gachaManager.totalPoints
            gachaManager.executePull()
            pointsUsed = (pointsBefore - gachaManager.totalPoints).coerceAtLeast(0f)
        }
    }
    LaunchedEffect(settingsLoaded) {
        if (!settingsLoaded) return@LaunchedEffect
        if (isDemoMode) {
            DevPlayGround.initializeDeck()
            isRefreshing = false
            isCommitted = true
            isShufflingComplete = true
        } else {
            runLoadingSequence {
                try {
                    AuthManager.AwaitSession()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
                if (AuthManager.IsSignedIn()) {
                    try {
                        val loaded = gachaManager.loadAccountProgress()
                        if (loaded) {
                            gachaManager.retryPendingAssessmentRewards()
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                }
                gachaManager.initialize()
            }
        }
    }
    LaunchedEffect(settingsLoaded) {
        if (settingsLoaded && (isDemoMode && settings.onboardingEveryRestart ||
                    !settings.hasCompletedOnboarding)
        ) {
            onboardingFlowPage = OnboardingFlowPage.WELCOME
            showOnboarding = true
        }
    }
    LaunchedEffect(showOnboarding) {
        if (showOnboarding) {
            onboardingFlowPage = OnboardingFlowPage.WELCOME
            tutorialRefreshRequested = false
            tutorialRefreshActive = false
        }
    }
    fun finishOnboarding() {
        scope.launch {
            settingsConfig.update { it.copy(hasCompletedOnboarding = true) }
            onboardingOutroProgress.snapTo(0f)
            onboardingOutroProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motionDuration(700, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
            showOnboarding = false
            showPostOnboardingTutorial = true
            onboardingOutroProgress.snapTo(0f)
        }
    }
    BackHandler(enabled = showOnboarding && onboardingFlowPage != OnboardingFlowPage.TUTORIAL) {
        when (onboardingFlowPage) {
            OnboardingFlowPage.ACCOUNT_SETUP -> {
                onboardingFlowPage = OnboardingFlowPage.WELCOME
            }
            OnboardingFlowPage.WELCOME -> finishOnboarding()
            OnboardingFlowPage.TUTORIAL -> Unit
        }
    }
    LaunchedEffect(isDemoMode) {
        if (isDemoMode && DevPlayGround.deck.isEmpty()) {
            DevPlayGround.initializeDeck()
        }
    }
    val deck = if (isDemoMode) DevPlayGround.deck else gachaManager.activeDeck
    val resetAvailability = remember { mutableStateMapOf<Int, Boolean>() }
    LaunchedEffect(deck) {
        val ActivePageIds = deck.mapTo(mutableSetOf<Long>()) { it.id }
        val ActiveAssessmentIds = deck.mapNotNullTo(mutableSetOf<Long>()) {
            it.assessment?.id
        }
        submittedPagerIds.keys
            .filterNot { it in ActivePageIds }
            .forEach { PageId -> submittedPagerIds.remove(PageId) }
        completionReveals.keys.filterNot { it in ActivePageIds }
            .forEach { PageId -> completionReveals.remove(PageId) }
        reviewedPageIds.keys.filterNot { it in ActivePageIds }
            .forEach { PageId -> reviewedPageIds.remove(PageId) }
        assessmentSessions.keys
            .filterNot { it in ActiveAssessmentIds }
            .forEach { AssessmentId -> assessmentSessions.remove(AssessmentId) }
    }
    fun isPageSubmitted(PageIndex: Int): Boolean {
        val Entry = deck.getOrNull(PageIndex) ?: return false
        val Assessment = Entry.assessment ?: return false
        return submittedPagerIds[Entry.id] == true ||
                assessmentSessions[Assessment.id]?.scoreAwarded == true
    }
    fun canSubmitPage(PageIndex: Int): Boolean =
        deck.getOrNull(PageIndex)?.let { Entry ->
            Entry.assessment != null &&
                !isPageSubmitted(PageIndex) &&
                ((Entry.profile as? TargetScreenMSubmission)
                    ?.canSubmitTargetScreenM() ?: true)
        } == true

    fun canResetPage(PageIndex: Int): Boolean {
        val Profile = deck.getOrNull(PageIndex)?.profile ?: return false
        if (Profile is OverflowingPaletteResettable) {
            return Profile.canResetOverflowingPalette()
        }
        if (isPageSubmitted(PageIndex)) return false
        val Assessment = deck.getOrNull(PageIndex)?.assessment ?: return false
        val Session = assessmentSessions[Assessment.id] ?: return false
        if (Profile is TargetScreenMSubmission) {
            return Profile.canResetTargetScreenM(Session)
        }
        return Session.pageStates.flatten().any { it.HasUserModified }
    }

    LaunchedEffect(deck) {
        deck.forEach { Entry ->
            Entry.assessment?.let { Assessment ->
                assessmentSessions.getOrPut(Assessment.id) {
                    AssessmentSession(Assessment)
                }
            }
        }
        snapshotFlow {
            deck.indices.associateWith { PageIndex -> canResetPage(PageIndex) }
        }.collect { Availability ->
            resetAvailability.clear()
            resetAvailability.putAll(Availability)
        }
    }

    fun resetPage(PageIndex: Int) {
        val Profile = deck.getOrNull(PageIndex)?.profile ?: return
        if (Profile is OverflowingPaletteResettable) {
            if (Profile.canResetOverflowingPalette()) {
                Profile.resetOverflowingPalette()
            }
            return
        }
        if (!canResetPage(PageIndex)) return
        val Assessment = deck.getOrNull(PageIndex)?.assessment ?: return
        val Session = assessmentSessions[Assessment.id] ?: return
        if (Profile is TargetScreenMSubmission) {
            Profile.resetTargetScreenM(Session)
            return
        }
        Session.pageStates
            .flatten()
            .forEach { MathBlock -> MathBlock.ResetToInitialValues() }
    }

    fun submitPage(PageIndex: Int): Boolean {
        if (!canSubmitPage(PageIndex)) return false
        val Entry = deck.getOrNull(PageIndex) ?: return false
        val Assessment = Entry.assessment ?: return false
        val Session = assessmentSessions.getOrPut(Assessment.id) {
            AssessmentSession(Assessment)
        }
        if (Session.scoreAwarded) {
            submittedPagerIds[Entry.id] = true
            return false
        }
        val Profile = Entry.profile
        if (Profile is TargetScreenMSubmission) {
            val pointEvents = mutableListOf<Pair<String, Float>>()
            val WasAccepted = Profile.submitTargetScreenM(Session) { EventId, EarnedPoints ->
                pointEvents += EventId to EarnedPoints
            }
            if (WasAccepted) {
                acceptedSubmissionVersion++
                if (Profile.isTargetScreenMComplete) {
                    val TargetBlocks = Session.pageStates.firstOrNull().orEmpty()
                    val ResultBlocks = TargetBlocks.take(2)
                    val ResultStates = ResultBlocks.map { Block ->
                        Block.Evaluate(isAutomaticEnabled = true, compareTarget = true)
                    }
                    val Reveal = SubmissionReveal(
                        key = "${Entry.id}:$acceptedSubmissionVersion",
                        pageId = Entry.id,
                        difficulty = Profile.difficulty ?: AssessmentDifficulty(DifficultyLevel.MEDIUM),
                        points = Profile.pointsEarnedThisScreen,
                        outcomeTitle = ResultStates.completionOutcomeTitle(),
                        pointEvents = pointEvents
                    )
                    completionReveals[Entry.id] = Reveal
                    scope.launch {
                        delay(2000L)
                        if (completionReveals[Entry.id] === Reveal && !Reveal.isShown) {
                            Reveal.isShown = true
                            if (!isDemoMode) {
                                Reveal.pointEvents.forEach { (EventId, EarnedPoints) ->
                                    gachaManager.addPoints(EventId, EarnedPoints)
                                }
                            }
                        }
                    }
                } else if (!isDemoMode) {
                    pointEvents.forEach { (EventId, EarnedPoints) ->
                        gachaManager.addPoints(EventId, EarnedPoints)
                    }
                }
            }
            if (Profile.isTargetScreenMComplete) {
                submittedPagerIds[Entry.id] = true
                Session.scoreAwarded = true
                Session.isCompleted = true
            }
            return WasAccepted
        }
        val IsTargetAssessment = Assessment.type == AssessmentType.RANDOM
        val ScoreStates = if (IsTargetAssessment) {
            listOfNotNull(Session.pageStates.firstOrNull()?.firstOrNull())
        } else {
            Session.pageStates.flatten()
        }
        // Submission may happen before the answer-wheel animation catches up.
        // Coerce the model synchronously so scoring always uses the current expression.
        ScoreStates.forEach { it.coerceAnswerToExpression(Assessment.answerLibraries) }
        val EvaluatedStates = ScoreStates.map { MathBlock ->
            MathBlock.Evaluate(
                isAutomaticEnabled = true,
                compareTarget = IsTargetAssessment
            )
        }
        val Score = EvaluatedStates.sumOf { it.toPoints().toDouble() }.toFloat()
        acceptedSubmissionVersion++
        val Reveal = SubmissionReveal(
            key = "${Entry.id}:$acceptedSubmissionVersion",
            pageId = Entry.id,
            difficulty = Profile.difficulty ?: AssessmentDifficulty(DifficultyLevel.EASY),
            points = Score,
            outcomeTitle = EvaluatedStates.completionOutcomeTitle(),
            pointEvents = listOf(Session.id to Score)
        )
        completionReveals[Entry.id] = Reveal
        scope.launch {
            delay(2000L)
            if (completionReveals[Entry.id] === Reveal && !Reveal.isShown) {
                Reveal.isShown = true
                if (!isDemoMode) {
                    Reveal.pointEvents.forEach { (EventId, EarnedPoints) ->
                        gachaManager.addPoints(EventId, EarnedPoints)
                    }
                }
            }
        }
        submittedPagerIds[Entry.id] = true
        Session.scoreAwarded = true
        Session.isCompleted = true
        return true
    }
    DoubleTapConfirmHost(
        enabled = !showSettings && !isProfileCardOpen && !isRefreshing,
        gestureEnabled = doubleTapSubmissionEnabled &&
                !showSettings && !isProfileCardOpen && !isRefreshing &&
                !showOnboarding && !showPostOnboardingTutorial &&
                !showPagerDirectionTutorial && !showLongPressPagerTutorial &&
                completionReveals[deck.getOrNull(currentPagerPage)?.id] == null &&
                reviewedPageIds[deck.getOrNull(currentPagerPage)?.id] != true,
        submissionVersion = acceptedSubmissionVersion,
        reduceMotion = reduceMotion,
        longPressEnabled = settings.longPressPagerLockEnabled &&
                !showSettings && !isProfileCardOpen && !isRefreshing &&
                !showOnboarding && !showLongPressPagerTutorial &&
                (isPagerLocked || (
                    completionReveals[deck.getOrNull(currentPagerPage)?.id] == null &&
                        reviewedPageIds[deck.getOrNull(currentPagerPage)?.id] != true
                    )),
        isPagerLocked = isPagerLocked,
        tutorialLockRequest = tutorialLockRequest,
        onPagerLockChanged = { isPagerLocked = it },
        onOverlayVisibilityChanged = { isDoubleTapConfirmOverlayVisible = it },
        onDoubleTap = { submitPage(currentPagerPage) }
    ) {
        CompositionLocalProvider(
            LocalReduceMotion provides reduceMotion,
            LocalSoundEnabled provides settings.soundEnabled,
            LocalVibrationEnabled provides settings.vibrationEnabled
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ExpandingVerticalPager(
                    ShowPostOnboardingTutorial = showPostOnboardingTutorial,
                    ShowPagerDirectionTutorial = showPagerDirectionTutorial,
                    onPostOnboardingTutorialFinished = {
                        showPostOnboardingTutorial = false
                        queueLongPressPagerTutorial()
                    },
                    onPagerDirectionTutorialFinished = {
                        showPagerDirectionTutorial = false
                        queueLongPressPagerTutorial()
                    },
                    ShowLongPressPagerTutorial = showLongPressPagerTutorial,
                    PagerLocked = isPagerLocked,
                    onLongPressPagerTutorialDismissed = {
                        showLongPressPagerTutorial = false
                        awaitingLongPressPagerTutorial = false
                        hasSeenLongPressPagerTutorial = true
                        tutorialPreferences.edit {
                            putBoolean("long_press_pager_tutorial_seen", true)
                        }
                    },
                    onLongPressPagerTutorialLock = {
                        showLongPressPagerTutorial = false
                        awaitingLongPressPagerTutorial = false
                        hasSeenLongPressPagerTutorial = true
                        tutorialPreferences.edit {
                            putBoolean("long_press_pager_tutorial_seen", true)
                        }
                        tutorialLockRequest++
                    },
                    deck = deck,
                    pageCount = deck.size,
                    DemoModeEnabled = isDemoMode,
                    HorizontalPagerEnabled = settings.HorizontalPagerEnabled,
                    PullToRefreshEnabled = settings.pullToRefreshEnabled,
                    HomeButtonRefreshEnabled = settings.HomeButtonRefreshEnabled,
                    ShowLoadingOverlay = !tutorialRefreshActive,
                    PagerGestureExclusionEnabled = settings.DisablePagerBackGesture &&
                            !showSettings && !isProfileCardOpen && !isRefreshing &&
                            !isDoubleTapConfirmOverlayVisible,
                    totalPoints = gachaManager.totalPoints,
                    lifetimePoints = gachaManager.lifetimePoints,
                    isRefreshing = isRefreshing,
                    onRefreshingChange = { isRefreshing = it },
                    isCommitted = isCommitted,
                    onCommittedChange = { isCommitted = it },
                    isShufflingComplete = isShufflingComplete,
                    onShufflingCompleteChange = { isShufflingComplete = it },
                    pointsUsed = pointsUsed,
                    ShowSubmitButton = submitButtonShown,
                    onSubmitCurrentPage = { PageIndex -> submitPage(PageIndex) },
                    isSubmitEnabled = ::canSubmitPage,
                    isResetEnabled = { PageIndex ->
                        resetAvailability[PageIndex] ?: canResetPage(PageIndex)
                    },
                    onCurrentPageChanged = { pageIndex ->
                        currentPagerPage = pageIndex
                        if (awaitingLongPressPagerTutorial &&
                            pageIndex != longPressTutorialPageAtDismiss
                        ) {
                            awaitingLongPressPagerTutorial = false
                            if (settings.longPressPagerLockEnabled && !hasSeenLongPressPagerTutorial) {
                                showLongPressPagerTutorial = true
                            }
                        }
                    },
                    onRefreshAnimationComplete = {},
                    onAccountSignIn = { scope.launch { handleAccountSignIn() } },
                    onSignOut = {
                        scope.launch {
                            runLoadingSequence {
                                assessmentSessions.clear()
                                gachaManager.resetProgress()
                                gachaManager.initialize()
                            }
                        }
                    },
                    onRefresh = {
                        if (!isRefreshing) {
                            scope.launch {
                                runLoadingSequence { refreshActiveDeck() }
                            }
                        }
                    },
                    onResetCurrentPage = ::resetPage,
                    onSettingsClick = {
                        scope.launch {
                            settingsBackProgress.snapTo(1f)
                            horizontalPagerAtSettingsOpen = settings.HorizontalPagerEnabled
                            showSettings = true
                            settingsBackProgress.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = motionDuration(700, reduceMotion),
                                    easing = motionEasing(reduceMotion)
                                )
                            )
                        }
                    },
                    onProfileCardVisibilityChanged = { isProfileCardOpen = it },
                    pageOverlayContent = { pageIndex ->
                        val entry = deck.getOrNull(pageIndex)
                        if (entry != null) {
                            completionReveals[entry.id]?.let { Reveal ->
                                SubmissionCompletionOverlay(
                                    reveal = Reveal,
                                    horizontalPagerEnabled = settings.HorizontalPagerEnabled,
                                    onReview = {
                                        if (!Reveal.isReviewing) {
                                            Reveal.isReviewing = true
                                            reviewedPageIds[Reveal.pageId] = true
                                            scope.launch {
                                                Reveal.closeProgress.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = tween(
                                                        durationMillis = motionDuration(650, reduceMotion),
                                                        easing = motionEasing(reduceMotion)
                                                    )
                                                )
                                                completionReveals.remove(Reveal.pageId)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                ) { pageIndex ->
                    val entry = deck.getOrNull(pageIndex)
                    if (entry != null) {
                        val assessment = entry.assessment
                        if (assessment != null) {
                            val session = assessmentSessions.getOrPut(assessment.id) {
                                AssessmentSession(assessment)
                            }
                            key(entry.id) {
                                CompositionLocalProvider(
                                    LocalAssessmentReviewMode provides
                                        (reviewedPageIds[entry.id] == true)
                                ) {
                                    entry.profile.Content(
                                        Prepared = assessment,
                                        Session = session,
                                        onEarnPoints = { eventId: String, earnedPoints: Float ->
                                                if (!isDemoMode) {
                                                    gachaManager.addPoints(eventId, earnedPoints)
                                                }
                                        }
                                    )
                                }
                            }
                        } else {
                            key(entry.id) {
                                CompositionLocalProvider(
                                    LocalAssessmentReviewMode provides
                                        (reviewedPageIds[entry.id] == true)
                                ) {
                                    entry.profile.Content(
                                        Prepared = null,
                                        Session = null,
                                        onEarnPoints = { eventId: String, earnedPoints: Float ->
                                                if (!isDemoMode) {
                                                    gachaManager.addPoints(eventId, earnedPoints)
                                                }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                if (showSettings) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        event.changes.forEach { it.consume() }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                    )
                }
                if (showSettings) {
                    MainSettingsUI(
                        settingsConfig = settingsConfig,
                        developerOptionsRevealed = developerOptionsRevealed,
                        onRevealDeveloperOptions = { developerOptionsRevealed = true },
                        isDemoMode = isDemoMode,
                        onDemoModeChange = { Enabled ->
                            if (Enabled != isDemoMode) {
                                if (Enabled) DevPlayGround.refreshDeck()
                                scope.launch {
                                    settingsBackProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = motionDuration(700, reduceMotion),
                                            easing = motionEasing(reduceMotion)
                                        )
                                    )
                                    settingsConfig.update { it.copy(demoModeEnabled = Enabled) }
                                    showSettings = false
                                    showPagerDirectionTutorial =
                                        settings.HorizontalPagerEnabled != horizontalPagerAtSettingsOpen
                                    settingsBackProgress.snapTo(0f)
                                }
                            }
                        },
                        onOpenOnboarding = {
                            scope.launch {
                                settingsBackProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = motionDuration(700, reduceMotion),
                                        easing = motionEasing(reduceMotion)
                                    )
                                )
                                showSettings = false
                                showPagerDirectionTutorial = false
                                settingsBackProgress.snapTo(0f)
                                showOnboarding = true
                            }
                        },
                        onClose = {
                            scope.launch {
                                settingsBackProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = motionDuration(700, reduceMotion),
                                        easing = motionEasing(reduceMotion)
                                    )
                                )
                                showSettings = false
                                showPagerDirectionTutorial =
                                    settings.HorizontalPagerEnabled != horizontalPagerAtSettingsOpen
                                settingsBackProgress.snapTo(0f)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                val expansion = 1f - settingsBackProgress.value
                                val expandedRect = centeredExpansionRect(
                                    canvasSize = size,
                                    progress = expansion,
                                    initialSizePx = 10.dp.toPx()
                                )
                                val revealPath = androidx.compose.ui.graphics.Path().apply {
                                    addRoundRect(
                                        RoundRect(
                                            rect = expandedRect,
                                            cornerRadius = CornerRadius(
                                                x = 24.dp.toPx(),
                                                y = 24.dp.toPx()
                                            )
                                        )
                                    )
                                }
                                clipPath(revealPath) {
                                    this@drawWithContent.drawContent()
                                }
                            },
                        onHomeChanged = { isHome ->
                            settingsIsHome = isHome
                        }
                    )
                }
                if (showOnboarding) {
                    val onboardingBackdropColor = MaterialTheme.colorScheme.background
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                val exitProgress = onboardingOutroProgress.value
                                if (exitProgress <= 0f) {
                                    drawRect(onboardingBackdropColor)
                                } else {
                                    val backdropRect = centeredExpansionRect(
                                        canvasSize = size,
                                        progress = 1f - exitProgress,
                                        initialSizePx = 10.dp.toPx()
                                    )
                                    drawRoundRect(
                                        color = onboardingBackdropColor,
                                        topLeft = Offset(backdropRect.left, backdropRect.top),
                                        size = Size(backdropRect.width, backdropRect.height),
                                        cornerRadius = CornerRadius(24.dp.toPx())
                                    )
                                }
                            }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        event.changes.forEach { it.consume() }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                    )
                    AnimatedContent(
                        targetState = onboardingFlowPage,
                        transitionSpec = {
                            if (targetState.ordinal > initialState.ordinal) {
                                slideInHorizontally(
                                    animationSpec = tween(
                                        motionDuration(420, reduceMotion),
                                        easing = motionEasing(reduceMotion)
                                    )
                                ) { it } + fadeIn(
                                    tween(motionDuration(280, reduceMotion), easing = motionEasing(reduceMotion))
                                ) togetherWith slideOutHorizontally(
                                    animationSpec = tween(
                                        motionDuration(360, reduceMotion),
                                        easing = motionEasing(reduceMotion)
                                    )
                                ) { -it / 4 } + fadeOut(
                                    tween(motionDuration(180, reduceMotion), easing = motionEasing(reduceMotion))
                                )
                            } else {
                                slideInHorizontally(
                                    animationSpec = tween(
                                        motionDuration(420, reduceMotion),
                                        easing = motionEasing(reduceMotion)
                                    )
                                ) { -it / 4 } + fadeIn(
                                    tween(motionDuration(280, reduceMotion), easing = motionEasing(reduceMotion))
                                ) togetherWith slideOutHorizontally(
                                    animationSpec = tween(
                                        motionDuration(360, reduceMotion),
                                        easing = motionEasing(reduceMotion)
                                    )
                                ) { it } + fadeOut(
                                    tween(motionDuration(180, reduceMotion), easing = motionEasing(reduceMotion))
                                )
                            }
                        },
                        label = "OnboardingStepTransition"
                    ) { flowPage ->
                        when (flowPage) {
                            OnboardingFlowPage.ACCOUNT_SETUP -> {
                            OnboardingAccountSetup(
                                reduceMotion = reduceMotion,
                                onAccountSignedIn = ::handleAccountSignIn,
                                onComplete = { onboardingFlowPage = OnboardingFlowPage.TUTORIAL },
                                onSkip = { onboardingFlowPage = OnboardingFlowPage.TUTORIAL },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawWithContent {
                                        val expansion = 1f - onboardingOutroProgress.value
                                        val expandedRect = centeredExpansionRect(
                                            canvasSize = size,
                                            progress = expansion,
                                            initialSizePx = 10.dp.toPx()
                                        )
                                        val revealPath = androidx.compose.ui.graphics.Path().apply {
                                            addRoundRect(
                                                RoundRect(
                                                    rect = expandedRect,
                                                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                                                )
                                            )
                                        }
                                        clipPath(revealPath) { this@drawWithContent.drawContent() }
                                    }
                            )
                            }
                            OnboardingFlowPage.WELCOME -> {
                            OnboardingWelcome(
                                reduceMotion = reduceMotion,
                                onGetStarted = {
                                    onboardingFlowPage = OnboardingFlowPage.ACCOUNT_SETUP
                                },
                                onSkip = ::finishOnboarding,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawWithContent {
                                val expansion = 1f - onboardingOutroProgress.value
                                val expandedRect = centeredExpansionRect(
                                    canvasSize = size,
                                    progress = expansion,
                                    initialSizePx = 10.dp.toPx()
                                )
                                val revealPath = androidx.compose.ui.graphics.Path().apply {
                                    addRoundRect(
                                        RoundRect(
                                            rect = expandedRect,
                                            cornerRadius = CornerRadius(
                                                x = 24.dp.toPx(),
                                                y = 24.dp.toPx()
                                            )
                                        )
                                    )
                                }
                                clipPath(revealPath) {
                                    this@drawWithContent.drawContent()
                                }
                                    }
                            )
                            }
                            OnboardingFlowPage.TUTORIAL -> {
                                OnboardingTutorial(
                                    reduceMotion = reduceMotion,
                                    onBackAtFirstPage = {
                                        onboardingFlowPage = OnboardingFlowPage.ACCOUNT_SETUP
                                    },
                                    onFinishWithRefresh = {
                                        if (tutorialRefreshRequested) {
                                            false
                                        } else {
                                            tutorialRefreshRequested = true
                                            snapshotFlow { isRefreshing }.first { !it }
                                            tutorialRefreshActive = true
                                            val RefreshSucceeded = runLoadingSequence {
                                                refreshActiveDeck()
                                            }
                                            if (!RefreshSucceeded) {
                                                tutorialRefreshActive = false
                                                tutorialRefreshRequested = false
                                            }
                                            RefreshSucceeded
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            val expandedRect = centeredExpansionRect(
                                                canvasSize = size,
                                                progress = 1f - onboardingOutroProgress.value,
                                                initialSizePx = 10.dp.toPx()
                                            )
                                            val revealPath = androidx.compose.ui.graphics.Path().apply {
                                                addRoundRect(
                                                    RoundRect(
                                                        rect = expandedRect,
                                                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                                                    )
                                                )
                                            }
                                            clipPath(revealPath) { this@drawWithContent.drawContent() }
                                        }
                                )
                            }
                        }
                    }
                }
                if (tutorialRefreshActive) {
                    LoadingOverlay(
                        isVisible = isRefreshing,
                        isShufflingComplete = isShufflingComplete,
                        pointsUsed = pointsUsed,
                        onRevealStarted = {
                            settingsConfig.update { it.copy(hasCompletedOnboarding = true) }
                            showOnboarding = false
                            showPostOnboardingTutorial = true
                        },
                        onRevealComplete = {
                            isCommitted = false
                            isRefreshing = false
                            isShufflingComplete = false
                            tutorialRefreshActive = false
                        }
                    )
                }
            }
        }
    }
}
@Composable
fun ExpandingVerticalPager(
    modifier: Modifier = Modifier,
    ShowPostOnboardingTutorial: Boolean = false,
    ShowPagerDirectionTutorial: Boolean = false,
    ShowLongPressPagerTutorial: Boolean = false,
    PagerLocked: Boolean = false,
    onPostOnboardingTutorialFinished: () -> Unit = {},
    onPagerDirectionTutorialFinished: () -> Unit = {},
    onLongPressPagerTutorialDismissed: () -> Unit = {},
    onLongPressPagerTutorialLock: () -> Unit = {},
    deck: List<DeckEntry> = emptyList(),
    pageCount: Int = deck.size,
    HorizontalPagerEnabled: Boolean = true,
    DemoModeEnabled: Boolean = false,
    HomeButtonRefreshEnabled: Boolean = true,
    ShowLoadingOverlay: Boolean = true,
    PullToRefreshEnabled: Boolean = true,
    PagerGestureExclusionEnabled: Boolean = false,
    ShowSubmitButton: Boolean = true,
    totalPoints: Float = 0f,
    lifetimePoints: Float = 0f,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onResetCurrentPage: (Int) -> Unit = {},
    onSubmitCurrentPage: (Int) -> Unit = {},
    isSubmitEnabled: (Int) -> Boolean = { true },
    isResetEnabled: (Int) -> Boolean = { true },
    onCurrentPageChanged: (Int) -> Unit = {},
    onRefreshingChange: (Boolean) -> Unit,
    isCommitted: Boolean,
    onCommittedChange: (Boolean) -> Unit,
    isShufflingComplete: Boolean,
    onShufflingCompleteChange: (Boolean) -> Unit,
    pointsUsed: Float,
    onRefreshAnimationComplete: () -> Unit,
    onAccountSignIn: suspend () -> Unit,
    onSignOut: suspend () -> Unit,
    onSettingsClick: () -> Unit = {},
    onProfileCardVisibilityChanged: (Boolean) -> Unit = {},
    pageOverlayContent: @Composable (pageIndex: Int) -> Unit = {},
    pageContent: @Composable (pageIndex: Int) -> Unit
)  {
    val refreshState = rememberPullToRefreshState()
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val pullDownRefreshThresholdPx = with(LocalDensity.current) { 80.dp.toPx() }
    val HomeButtonScope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val HorizontalPagerFlingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = tween(
            durationMillis = motionDuration(500, reduceMotion),
            easing = motionEasing(reduceMotion)
        )
    )
    val GestureExclusionHeightPx = with(LocalDensity.current) { 200.dp.toPx() }
    val GestureExclusionWidthPx = with(LocalDensity.current) { 32.dp.toPx() }
    val deckPageIds = remember(deck) { deck.map { it.id } }
    val deckProfiles = remember(deck) { deck.map { it.profile } }
    LaunchedEffect(isRefreshing, isCommitted, deckPageIds) {
        if (isRefreshing && isCommitted && deck.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }
    LaunchedEffect(deckPageIds) {
        if (deck.isNotEmpty()) pagerState.scrollToPage(0)
    }
    LaunchedEffect(pagerState.currentPage) {
        onCurrentPageChanged(pagerState.currentPage)
    }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    var pagerWheelGestureActive by remember { mutableStateOf(false) }
    val currentPagerWheelGestureActive = rememberUpdatedState(pagerWheelGestureActive)
    val currentOnRefresh = rememberUpdatedState(onRefresh)
    val onPagerWheelGestureActive: (Boolean) -> Unit = remember {
        { active -> pagerWheelGestureActive = active }
    }
    val scoreListState = rememberLazyListState()
    val targetPointIndex = remember(totalPoints) {
        totalPoints.toInt().coerceIn(0, ScoreLibrary.lastIndex)
    }
    LaunchedEffect(targetPointIndex, reduceMotion) {
        if (scoreListState.firstVisibleItemIndex == targetPointIndex) return@LaunchedEffect
        if (reduceMotion) scoreListState.scrollToItem(targetPointIndex)
        else scoreListState.animateScrollToItem(targetPointIndex)
    }
    val RenderPage: @Composable (Int) -> Unit = { PageIndex ->
        val Density = LocalDensity.current
        val PageContentTopInset = with(Density) {
            (topBarHeightPx.toDp() - 40.dp).coerceAtLeast(0.dp) + 16.dp
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val PageOffset =
                        (PageIndex - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                    val IsIncomingPage = !reduceMotion && (
                        if (HorizontalPagerEnabled) {
                            pagerState.isScrollInProgress &&
                                PageIndex != pagerState.settledPage &&
                                abs(PageOffset) <= 1f
                        } else {
                            PageOffset > 0f && PageOffset <= 1f
                        }
                    )
                    val PageExpansion = if (IsIncomingPage) {
                        (1f - abs(PageOffset)).coerceIn(0f, 1f)
                    } else 1f

                    val MinSquarePx = with(Density) { 100.dp.toPx() }
                    val TotalWidth = containerSize.width.toFloat()
                    val TotalHeight = containerSize.height.toFloat()
                    val CurrentWidthPx = MinSquarePx +
                        (TotalWidth - MinSquarePx) * PageExpansion
                    val CurrentHeightPx = MinSquarePx +
                        (TotalHeight - MinSquarePx) * PageExpansion
                    val CurrentCornerRadiusPx = with(Density) {
                        (100 * (1f - PageExpansion)).dp.toPx()
                    }
                    val LevitationProgress = (PageExpansion / 0.6f).coerceIn(0f, 1f)
                    val StartX = (TotalWidth + CurrentWidthPx) / 2f
                    val StartY = (TotalHeight + CurrentHeightPx) / 2f
                    val CurrentOffsetX = if (HorizontalPagerEnabled && IsIncomingPage) {
                        kotlin.math.sign(PageOffset) * StartX * (1f - LevitationProgress)
                    } else 0f
                    val CurrentOffsetY = if (!HorizontalPagerEnabled && IsIncomingPage) {
                        StartY * (1f - LevitationProgress)
                    } else 0f

                    clip = IsIncomingPage
                    if (IsIncomingPage) {
                        shape = GenericShape { Size, _ ->
                            val Left = (Size.width - CurrentWidthPx) / 2f + CurrentOffsetX
                            val Top = (Size.height - CurrentHeightPx) / 2f + CurrentOffsetY
                            addRoundRect(
                                RoundRect(
                                    rect = Rect(
                                        Left,
                                        Top,
                                        Left + CurrentWidthPx,
                                        Top + CurrentHeightPx
                                    ),
                                    cornerRadius = CornerRadius(CurrentCornerRadiusPx)
                                )
                            )
                        }
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val PageOffset =
                            (PageIndex - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                        val IsIncomingPage = !reduceMotion && (
                            if (HorizontalPagerEnabled) {
                                pagerState.isScrollInProgress &&
                                    PageIndex != pagerState.settledPage &&
                                    abs(PageOffset) <= 1f
                            } else {
                                PageOffset > 0f && PageOffset <= 1f
                            }
                        )
                        val PageExpansion = if (IsIncomingPage) {
                            (1f - abs(PageOffset)).coerceIn(0f, 1f)
                        } else 1f
                        val InnerScale = if (IsIncomingPage) {
                            1.20f - (PageExpansion * 0.20f)
                        } else 1f
                        scaleX = InnerScale
                        scaleY = InnerScale
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = PageContentTopInset)
                ) {
                    CompositionLocalProvider(
                        LocalPageBackgroundTopInset provides PageContentTopInset,
                        LocalOuterPagerIsHorizontal provides HorizontalPagerEnabled,
                        LocalPagerWheelGestureActive provides onPagerWheelGestureActive,
                        LocalPageSettled provides (
                            PageIndex == pagerState.settledPage && !pagerState.isScrollInProgress
                        )
                    ) {
                        pageContent(PageIndex)
                    }
                }
            }
            pageOverlayContent(PageIndex)
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .onSizeChanged { containerSize = it },
        contentAlignment = Alignment.Center
    ) {
        val PagerModifier = Modifier
            .fillMaxSize()
            .then(
                if (PagerGestureExclusionEnabled) {
                    Modifier
                        .systemGestureExclusion { Coordinates ->
                            val ExclusionHeight = Coordinates.size.height
                                .toFloat()
                                .coerceAtMost(GestureExclusionHeightPx)
                            val Top = ((Coordinates.size.height - ExclusionHeight) / 2f)
                                .coerceAtLeast(0f)
                            Rect(
                                left = 0f,
                                top = Top,
                                right = Coordinates.size.width.toFloat()
                                    .coerceAtMost(GestureExclusionWidthPx),
                                bottom = Top + ExclusionHeight
                            )
                        }
                        .systemGestureExclusion { Coordinates ->
                            val ExclusionHeight = Coordinates.size.height
                                .toFloat()
                                .coerceAtMost(GestureExclusionHeightPx)
                            val Top = ((Coordinates.size.height - ExclusionHeight) / 2f)
                                .coerceAtLeast(0f)
                            val Right = Coordinates.size.width.toFloat()
                            Rect(
                                left = (Right - GestureExclusionWidthPx).coerceAtLeast(0f),
                                top = Top,
                                right = Right,
                                bottom = Top + ExclusionHeight
                            )
                        }
                } else {
                    Modifier
                }
            )
            .then(
                if (HorizontalPagerEnabled && PullToRefreshEnabled) {
                    Modifier.pointerInput(isRefreshing, PullToRefreshEnabled) {
                        if (isRefreshing) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            var previous = down.position
                            var horizontalDistance = 0f
                            var verticalDistance = 0f
                            var rejected = down.position.y < topBarHeightPx
                            var refreshTriggered = false
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: break
                                val delta = change.position - previous
                                previous = change.position
                                horizontalDistance += delta.x
                                verticalDistance += delta.y
                                if (currentPagerWheelGestureActive.value) rejected = true
                                if (abs(horizontalDistance) > viewConfiguration.touchSlop &&
                                    abs(horizontalDistance) > abs(verticalDistance)
                                ) rejected = true
                                if (!rejected && !refreshTriggered &&
                                    verticalDistance > viewConfiguration.touchSlop &&
                                    verticalDistance > abs(horizontalDistance) &&
                                    verticalDistance >= pullDownRefreshThresholdPx
                                ) {
                                    refreshTriggered = true
                                    event.changes.forEach { it.consume() }
                                    currentOnRefresh.value()
                                } else if (refreshTriggered) {
                                    event.changes.forEach { it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                } else Modifier
            )
        val PagerPages: @Composable () -> Unit = {
            if (HorizontalPagerEnabled) {
                HorizontalPager(
                    state = pagerState,
                    modifier = PagerModifier,
                    userScrollEnabled = !pagerWheelGestureActive && !PagerLocked,
                    flingBehavior = HorizontalPagerFlingBehavior,
                    beyondViewportPageCount = 0,
                    key = { PageIndex -> deck.getOrNull(PageIndex)?.id ?: PageIndex }
                ) { PageIndex -> RenderPage(PageIndex) }
            } else {
                VerticalPager(
                    state = pagerState,
                    modifier = PagerModifier,
                    userScrollEnabled = !pagerWheelGestureActive && !PagerLocked,
                    flingBehavior = HorizontalPagerFlingBehavior,
                    beyondViewportPageCount = 0,
                    key = { PageIndex -> deck.getOrNull(PageIndex)?.id ?: PageIndex }
                ) { PageIndex -> RenderPage(PageIndex) }
            }
        }
        if (PullToRefreshEnabled && !HorizontalPagerEnabled) {
            PullToRefreshBox(
                state = refreshState,
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
                indicator = {}
            ) {
                PagerPages()
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                PagerPages()
            }
        }
        TopBar(
            currentPoints = totalPoints,
            lifetimePoints = lifetimePoints,
            demoModeEnabled = DemoModeEnabled,
            pagerLocked = PagerLocked,
            scoreListState = scoreListState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { topBarHeightPx = it.height },
            onSettingsClick = onSettingsClick,
            onProfileCardVisibilityChanged = onProfileCardVisibilityChanged,
            onAccountSignIn = onAccountSignIn,
            onSignedOut = onSignOut
        )
        BottomPagerControls(
            modifier = Modifier.align(Alignment.BottomCenter),
            pageCount = deck.size,
            pagerState = pagerState,
            horizontalPagerEnabled = HorizontalPagerEnabled,
            homeButtonRefreshEnabled = HomeButtonRefreshEnabled,
            showSubmitButton = ShowSubmitButton,
            onSubmitEnabled = isSubmitEnabled,
            onSubmit = onSubmitCurrentPage,
            onResetEnabled = isResetEnabled,
            onReset = onResetCurrentPage,
            onHome = {
                HomeButtonScope.launch {
                    if (reduceMotion) pagerState.scrollToPage(0)
                    else pagerState.animateScrollToPage(
                        0,
                        animationSpec = tween(
                            durationMillis = motionDuration(500, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        )
                    )
                    if (HomeButtonRefreshEnabled) onRefresh()
                }
            }
        )
        if (ShowLoadingOverlay) {
            LoadingOverlay(
                isVisible = isRefreshing,
                isShufflingComplete = isShufflingComplete,
                pointsUsed = pointsUsed,
                onRevealComplete = {
                    onCommittedChange(false)
                    onRefreshingChange(false)
                    onShufflingCompleteChange(false)
                    onRefreshAnimationComplete()
                }
            )
        }
        if (ShowPostOnboardingTutorial || ShowPagerDirectionTutorial) {
            PostOnboardingTutorial(
                reduceMotion = reduceMotion,
                horizontalPagerEnabled = HorizontalPagerEnabled,
                directionOnly = ShowPagerDirectionTutorial && !ShowPostOnboardingTutorial,
                onFinish = {
                    if (ShowPagerDirectionTutorial && !ShowPostOnboardingTutorial) {
                        onPagerDirectionTutorialFinished()
                    } else {
                        HomeButtonScope.launch {
                            if (reduceMotion) pagerState.scrollToPage(0)
                            else pagerState.animateScrollToPage(
                                0,
                                animationSpec = tween(
                                    durationMillis = motionDuration(500, reduceMotion),
                                    easing = motionEasing(reduceMotion)
                                )
                            )
                            onPostOnboardingTutorialFinished()
                        }
                    }
                },
                onNudgePager = { pageOffsetFraction, durationMillis ->
                    HomeButtonScope.launch {
                        pagerState.animateScrollToPage(
                            pagerState.currentPage,
                            animationSpec = tween(
                                durationMillis = motionDuration(durationMillis, reduceMotion),
                                easing = motionEasing(reduceMotion)
                            ),
                            pageOffsetFraction = pageOffsetFraction
                        )
                    }
                }
            )
        }
        if (ShowLongPressPagerTutorial) {
            LongPressPagerTutorialOverlay(
                reduceMotion = reduceMotion,
                onUnderstand = onLongPressPagerTutorialDismissed,
                onLongPressLock = onLongPressPagerTutorialLock
            )
        }
        val pullProgress = refreshState.distanceFraction.coerceIn(0f, 1f)
        val indicatorOffset = with(LocalDensity.current) {
            ((if (isRefreshing) 1f else pullProgress) * 100.dp.toPx()).toDp()
        }
        val indicatorAlpha = if (isRefreshing) 1f else pullProgress
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = indicatorOffset - 10.dp)
                .graphicsLayer {
                    alpha = indicatorAlpha.coerceIn(0f, 1f)
                }
        ) {
            LoadIndicator(
                deck = deckProfiles,
                isCommitted = isCommitted,
                isLoading = isRefreshing,
                refreshState = refreshState,
                modifier = Modifier.size(64.dp),
                onAnimationComplete = {
                    if (isCommitted) {
                        onShufflingCompleteChange(true)
                    }
                }
            )
        }
    }
}

@Composable
private fun BottomPagerControls(
    modifier: Modifier,
    pageCount: Int,
    pagerState: PagerState,
    horizontalPagerEnabled: Boolean,
    homeButtonRefreshEnabled: Boolean,
    showSubmitButton: Boolean,
    onSubmitEnabled: (Int) -> Boolean,
    onSubmit: (Int) -> Unit,
    onResetEnabled: (Int) -> Boolean,
    onReset: (Int) -> Unit,
    onHome: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val navigationBarBottomInset = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    val bottomControlPadding = navigationBarBottomInset +
        if (navigationBarBottomInset >= 32.dp) 20.dp else 8.dp
    val homeInteractionSource = remember { MutableInteractionSource() }
    val homeIsPressed by homeInteractionSource.collectIsPressedAsState()
    val homeCornerPercent by animateIntAsState(
        targetValue = if (homeIsPressed) 24 else 50,
        animationSpec = tween(
            durationMillis = motionDuration(120, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "HomeButtonShapeMorph"
    )
    val submitInteractionSource = remember { MutableInteractionSource() }
    val submitIsPressed by submitInteractionSource.collectIsPressedAsState()
    val submitCornerPercent by animateIntAsState(
        targetValue = if (submitIsPressed) 26 else 50,
        animationSpec = tween(
            durationMillis = motionDuration(150, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "SubmitButtonShapeMorph"
    )
    val submitPressScale by animateFloatAsState(
        targetValue = if (submitIsPressed) 0.96f else 1f,
        animationSpec = tween(
            durationMillis = motionDuration(110, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "SubmitButtonPress"
    )
    val sidePush by animateDpAsState(
        targetValue = if (submitIsPressed) 4.dp else 0.dp,
        animationSpec = tween(
            durationMillis = motionDuration(110, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "SubmitButtonSidePush"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomControlPadding)
            .height(64.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HomePagerButtonSlot(
            sidePush = sidePush,
            cornerPercent = homeCornerPercent,
            interactionSource = homeInteractionSource,
            homeButtonRefreshEnabled = homeButtonRefreshEnabled,
            onHome = onHome
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .clipToBounds()
        ) {
            for (pageIndex in 0 until pageCount) {
                val pageOffset =
                    (pageIndex - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                if (abs(pageOffset) <= 1.5f) {
                    val submitAvailable = onSubmitEnabled(pageIndex)
                    val submitAlpha by animateFloatAsState(
                        targetValue = if (submitAvailable) 1f else 0.42f,
                        animationSpec = tween(
                            durationMillis = motionDuration(220, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        ),
                        label = "SubmitButtonAvailability$pageIndex"
                    )
                    val resetAvailable = onResetEnabled(pageIndex)
                    val resetAlpha by animateFloatAsState(
                        targetValue = if (resetAvailable) 1f else 0.42f,
                        animationSpec = tween(
                            durationMillis = motionDuration(220, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        ),
                        label = "ResetButtonAvailability$pageIndex"
                    )
                    val resetInteractionSource = remember(pageIndex) {
                        MutableInteractionSource()
                    }
                    val resetIsPressed by resetInteractionSource.collectIsPressedAsState()
                    val resetCornerPercent by animateIntAsState(
                        targetValue = if (resetIsPressed) 24 else 50,
                        animationSpec = tween(
                            durationMillis = motionDuration(120, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        ),
                        label = "ResetButtonShapeMorph$pageIndex"
                    )
                    val submitHomeSqueeze by animateDpAsState(
                        targetValue = if (homeIsPressed) 6.dp else 0.dp,
                        animationSpec = tween(
                            durationMillis = motionDuration(130, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        ),
                        label = "HomeSubmitSqueeze$pageIndex"
                    )
                    val submitResetSqueeze by animateDpAsState(
                        targetValue = if (resetIsPressed) 6.dp else 0.dp,
                        animationSpec = tween(
                            durationMillis = motionDuration(130, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        ),
                        label = "ResetSubmitSqueeze$pageIndex"
                    )
                    val submitLabelOffset by animateDpAsState(
                        targetValue = when {
                            homeIsPressed -> 2.dp
                            resetIsPressed -> (-2).dp
                            else -> 0.dp
                        },
                        animationSpec = tween(
                            durationMillis = motionDuration(130, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        ),
                        label = "SubmitLabelDirectionalOffset$pageIndex"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = if (horizontalPagerEnabled) {
                                    pageOffset * size.width
                                } else {
                                    0f
                                }
                                translationY = if (horizontalPagerEnabled) {
                                    0f
                                } else {
                                    pageOffset * size.height
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showSubmitButton) {
                            Button(
                                onClick = {
                                    if (pagerState.currentPage == pageIndex &&
                                        !pagerState.isScrollInProgress
                                    ) {
                                        onSubmit(pageIndex)
                                    }
                                },
                                enabled = submitAvailable,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = submitHomeSqueeze, end = submitResetSqueeze)
                                    .height(56.dp)
                                    .graphicsLayer {
                                        scaleX = 1f
                                        scaleY = submitPressScale
                                        alpha = submitAlpha
                                    },
                                shape = RoundedCornerShape(percent = submitCornerPercent),
                                interactionSource = submitInteractionSource
                            ) {
                                Text(
                                    "Submit",
                                    modifier = Modifier.offset(x = submitLabelOffset)
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = {
                                if (pagerState.currentPage == pageIndex &&
                                    !pagerState.isScrollInProgress
                                ) {
                                    onReset(pageIndex)
                                }
                            },
                            enabled = resetAvailable,
                            modifier = Modifier
                                .size(56.dp)
                                .graphicsLayer {
                                    translationX = sidePush.toPx()
                                    alpha = resetAlpha
                                },
                            shape = RoundedCornerShape(percent = resetCornerPercent),
                            interactionSource = resetInteractionSource
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = "Reset current page"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePagerButtonSlot(
    sidePush: androidx.compose.ui.unit.Dp,
    cornerPercent: Int,
    interactionSource: MutableInteractionSource,
    homeButtonRefreshEnabled: Boolean,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier.size(56.dp),
        contentAlignment = Alignment.Center
    ) {
        FilledIconButton(
            onClick = onHome,
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    translationX = -sidePush.toPx()
                },
            shape = RoundedCornerShape(percent = cornerPercent),
            interactionSource = interactionSource
        ) {
            Icon(
                imageVector = Icons.Default.Home,
                contentDescription = if (homeButtonRefreshEnabled) {
                    "Return to first page and refresh deck"
                } else {
                    "Return to first page"
                }
            )
        }
    }
}

private enum class AnimPhase {
    HIDDEN, COVER, HOLD, REVEAL
}

private fun centeredExpansionRect(
    canvasSize: Size,
    progress: Float,
    initialSizePx: Float
): Rect {
    val normalizedProgress = progress.coerceIn(0f, 1f)
    val width = initialSizePx +
        (canvasSize.width - initialSizePx).coerceAtLeast(0f) * normalizedProgress
    val height = initialSizePx +
        (canvasSize.height - initialSizePx).coerceAtLeast(0f) * normalizedProgress
    return Rect(
        left = (canvasSize.width - width) / 2f,
        top = (canvasSize.height - height) / 2f,
        right = (canvasSize.width + width) / 2f,
        bottom = (canvasSize.height + height) / 2f
    )
}

@Composable
fun LoadingOverlay(
    isVisible: Boolean,
    isShufflingComplete: Boolean,
    pointsUsed: Float,
    onRevealStarted: () -> Unit = {},
    onRevealComplete: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    var phase by remember { mutableStateOf(AnimPhase.HIDDEN) }
    val coverProgress = remember { Animatable(0f) }
    val revealProgress = remember { Animatable(0f) }
    var textAnimationStarted by remember { mutableStateOf(false) }

    LaunchedEffect(isVisible, reduceMotion) {
        if (!isVisible) {
            textAnimationStarted = false
            phase = AnimPhase.HIDDEN
            coverProgress.snapTo(0f)
            revealProgress.snapTo(0f)
            return@LaunchedEffect
        }
        phase = AnimPhase.COVER
        textAnimationStarted = false
        coverProgress.snapTo(0f)
        revealProgress.snapTo(1f)
        val coverDuration = motionDuration(700, reduceMotion)
        val revealDuration = motionDuration(700, reduceMotion)
        coverProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = coverDuration,
                easing = motionEasing(reduceMotion)
            )
        )
        phase = AnimPhase.HOLD
        textAnimationStarted = true
        delay((5000 - coverDuration - 700).coerceAtLeast(0).toLong().milliseconds)
        onRevealStarted()
        phase = AnimPhase.REVEAL
        revealProgress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = revealDuration,
                easing = motionEasing(reduceMotion)
            )
        )
        phase = AnimPhase.HIDDEN
    }
    LaunchedEffect(isVisible, isShufflingComplete, phase) {
        if (isVisible && isShufflingComplete && phase == AnimPhase.HIDDEN) {
            onRevealComplete()
        }
    }
    if (!isVisible || phase == AnimPhase.HIDDEN) return
    val usedText = if (pointsUsed % 1f == 0f) {
        pointsUsed.toInt().toString()
    } else {
        pointsUsed.toString()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        val bc = BackgroundColor
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            val initialSize = 10.dp.toPx()
            when (phase) {
                AnimPhase.COVER -> {
                    val rect = centeredExpansionRect(size, coverProgress.value, initialSize)
                    drawRoundRect(
                        color = bc,
                        topLeft = Offset(rect.left, rect.top),
                        size = Size(rect.width, rect.height),
                        cornerRadius = CornerRadius(
                            x = 24.dp.toPx(),
                            y = 24.dp.toPx()
                        )
                    )
                }
                AnimPhase.HOLD -> {
                    drawRect(color = bc)
                }
                AnimPhase.REVEAL -> {
                    val rect = centeredExpansionRect(size, revealProgress.value, initialSize)
                    drawRoundRect(
                        color = bc,
                        topLeft = Offset(rect.left, rect.top),
                        size = Size(rect.width, rect.height),
                        cornerRadius = CornerRadius(
                            x = 24.dp.toPx(),
                            y = 24.dp.toPx()
                        )
                    )
                }
                AnimPhase.HIDDEN -> Unit
            }
        }
        if (phase == AnimPhase.HOLD || phase == AnimPhase.REVEAL) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        if (phase == AnimPhase.REVEAL) {
                            val rect = centeredExpansionRect(
                                canvasSize = size,
                                progress = revealProgress.value,
                                initialSizePx = 0f
                            )
                            val clipShape = androidx.compose.ui.graphics.Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = rect,
                                        cornerRadius = CornerRadius(24.dp.toPx())
                                    )
                                )
                            }
                            clipPath(clipShape) { this@drawWithContent.drawContent() }
                        } else {
                            drawContent()
                        }
                    }
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FloatingLoadingText(
                        text = "Shuffling Your Decks and Loading Them In",
                        color = TextColor,
                        start = textAnimationStarted,
                        style = MaterialTheme.typography.displayMedium
                    )
                    FloatingLoadingText(
                        text = "Used: $usedText Points",
                        color = TextColor,
                        start = textAnimationStarted,
                        delayMillis = 1000L,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}
@SuppressLint("UseOfNonLambdaOffsetOverload")
@Composable
private fun FloatingLoadingText(
    text: String,
    color: Color,
    start: Boolean,
    delayMillis: Long = 0L,
    style: TextStyle
) {
    val reduceMotion = LocalReduceMotion.current
    val offsetY = remember { Animatable(24f) }
    val textAlpha = remember { Animatable(0f) }
    LaunchedEffect(start, reduceMotion) {
        if (!start) {
            offsetY.snapTo(24f)
            textAlpha.snapTo(0f)
            return@LaunchedEffect
        }
        delay(delayMillis.milliseconds)
        kotlinx.coroutines.coroutineScope {
            launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = motionDuration(650, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
            }
            launch {
                textAlpha.animateTo(
                    1f,
                    tween(
                        durationMillis = motionDuration(100, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
                textAlpha.animateTo(
                    0.2f,
                    tween(
                        durationMillis = motionDuration(80, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
                textAlpha.animateTo(
                    1f,
                    tween(
                        durationMillis = motionDuration(100, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
                textAlpha.animateTo(
                    0.45f,
                    tween(
                        durationMillis = motionDuration(100, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
                textAlpha.animateTo(
                    1f,
                    tween(
                        durationMillis = motionDuration(270, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
            }
        }
    }
    Text(
        text = text,
        color = color,
        style = style,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .offset(y = offsetY.value.dp)
            .graphicsLayer {
                alpha = textAlpha.value
            }
    )
}

@Composable
private fun SubmissionCompletionOverlay(
    reveal: SubmissionReveal,
    horizontalPagerEnabled: Boolean,
    onReview: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val showStaticContent = reveal.isShown
    val closeProgress = reveal.closeProgress
    val isActive = reveal.isShown
    val isReviewing = reveal.isReviewing
    val formattedPoints = if (reveal.points % 1f == 0f) {
        reveal.points.toInt().toString()
    } else {
        reveal.points.toString()
    }
    val swipePrompt = if (horizontalPagerEnabled) {
        "Swipe Left or Right to continue"
    } else {
        "Swipe Up or Down to continue"
    }

    LaunchedEffect(reveal.key, isActive) {
        if (isActive && closeProgress.value < 1f) {
            closeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motionDuration(650, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
        }
    }
    val bc = BackgroundColor
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(reveal.key) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        awaitPointerEvent()
                    } while (currentEvent.changes.any { it.pressed })
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            drawRect(bc)
            val progress = closeProgress.value.coerceIn(0f, 1f)
            val holeWidth = size.width * (1f - progress)
            val holeHeight = size.height * (1f - progress)
            if (holeWidth > 0f && holeHeight > 0f) {
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(
                        x = (size.width - holeWidth) / 2f,
                        y = (size.height - holeHeight) / 2f
                    ),
                    size = Size(holeWidth, holeHeight),
                    cornerRadius = CornerRadius(24.dp.toPx()),
                    blendMode = BlendMode.Clear
                )
            }
        }
        if (isActive) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DifficultyPill(reveal.difficulty)
                if (showStaticContent) {
                    Text(
                        text = reveal.outcomeTitle,
                        color = TextColor,
                        style = MaterialTheme.typography.displayMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "$formattedPoints Points Gained",
                        color = TextColor,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = swipePrompt,
                        color = TextColor,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                } else {
                    FloatingLoadingText(
                        text = reveal.outcomeTitle,
                        color = TextColor,
                        start = true,
                        style = MaterialTheme.typography.displayMedium
                    )
                    FloatingLoadingText(
                        text = "$formattedPoints Points Gained",
                        color = TextColor,
                        start = true,
                        delayMillis = 180L,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    FloatingLoadingText(
                        text = swipePrompt,
                        color = TextColor,
                        start = true,
                        delayMillis = 360L,
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                Button(
                    enabled = !isReviewing,
                    onClick = {
                        onReview()
                    }
                ) {
                    Text("Review")
                }
            }
        }
    }
}
@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    scoreListState: LazyListState,
    currentPoints: Float = 0f,
    lifetimePoints: Float = 0f,
    demoModeEnabled: Boolean = false,
    pagerLocked: Boolean = false,
    onSettingsClick: () -> Unit = {},
    onProfileCardVisibilityChanged: (Boolean) -> Unit = {},
    onAccountSignIn: suspend () -> Unit,
    onSignedOut: suspend () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val lockIconAlpha by animateFloatAsState(
        targetValue = if (pagerLocked) 1f else 0f,
        animationSpec = tween(motionDuration(180, reduceMotion)),
        label = "pager-lock-icon-alpha"
    )
    val profileCoroutineScope = rememberCoroutineScope()
    val accountNicknameSyncJob = remember { mutableStateOf<Job?>(null) }
    val profileProgress = remember { Animatable(0f) }
    var isProfileExpanded by remember { mutableStateOf(false) }
    var isProfileCardVisible by remember { mutableStateOf(false) }
    var openSettingsAfterClose by remember { mutableStateOf(false) }
    var profileIconCenter by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(isProfileCardVisible) {
        onProfileCardVisibilityChanged(isProfileCardVisible)
    }

    LaunchedEffect(isProfileExpanded, reduceMotion) {
        val target = if (isProfileExpanded) 1f else 0f
        if (isProfileExpanded) isProfileCardVisible = true
        profileProgress.animateTo(
            targetValue = target,
            animationSpec = tween(
                durationMillis = motionDuration(400, reduceMotion),
                easing = motionEasing(reduceMotion)
            )
        )
        if (!isProfileExpanded) {
            isProfileCardVisible = false
            if (openSettingsAfterClose) {
                openSettingsAfterClose = false
                onSettingsClick()
            }
        }
    }
    fun closeProfile(openSettings: Boolean = false) {
        if (openSettings) openSettingsAfterClose = true
        isProfileExpanded = false
    }
    BackHandler(enabled = isProfileCardVisible) {
        closeProfile()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
    ) {
        if (demoModeEnabled) {
            DemoModeChip(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
            )
        }
        Row(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(8.dp))
            EntityContainer(
                Items = ScoreLibrary,
                State = scoreListState,
                Width = 40.dp,
                VertScrollEnabled = false,
                TouchInput = false,
                ValueShift = {},
                TextSize = 20.sp,
                Role = BlockRole.SCORE
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = if (pagerLocked) "Pager locked" else null,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { alpha = lockIconAlpha },
                        tint = TextColor
                    )
                    if (pagerLocked) {
                        Text(
                            text = "Pager Locked",
                            color = TextColor,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.graphicsLayer { alpha = lockIconAlpha }
                        )
                    } else {
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
            IconButton(
                onClick = { isProfileExpanded = true },
                modifier = Modifier.onGloballyPositioned { coordinates ->
                    val position = coordinates.positionInRoot()
                    profileIconCenter = Offset(
                        x = position.x + coordinates.size.width / 2f,
                        y = position.y + coordinates.size.height / 2f
                    )
                }
            ) {
                Icon(
                    painter = painterResource(R.drawable.account_circle),
                    contentDescription = "Open profile",
                    modifier = Modifier.size(25.dp),
                    tint = TextColor
                )
            }
        }
        if (isProfileCardVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.32f * profileProgress.value }
                    .clickable(enabled = isProfileExpanded) { closeProfile() }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(20.dp)
                    .widthIn(max = 420.dp)
                    .graphicsLayer {
                        val progress = profileProgress.value
                        val scale = 0.06f + 0.94f * progress
                        scaleX = scale
                        scaleY = scale
                        translationX =
                            (profileIconCenter.x - rootSize.width / 2f) * (1f - progress)
                        translationY =
                            (profileIconCenter.y - rootSize.height / 2f) * (1f - progress)
                        alpha = progress
                    }
            ) {
                ProfileAccountCard(
                    currentPoints = currentPoints,
                    lifetimePoints = lifetimePoints,
                    onSettingsClick = { closeProfile(openSettings = true) },
                    onDismiss = { closeProfile() },
                    onSignedIn = onAccountSignIn,
                    onSignedOut = onSignedOut,
                    scope = profileCoroutineScope,
                    nicknameSyncJob = accountNicknameSyncJob
                )
            }
        }
    }
}
private enum class ProfileView {
    HOME,
    SIGN_IN,
    SIGN_UP,
    ACCOUNTS
}

private class NicknameSyncRequiredException : Exception()
@Composable
private fun ProfileAccountCard(
    currentPoints: Float,
    lifetimePoints: Float,
    onSettingsClick: () -> Unit,
    onDismiss: () -> Unit,
    onSignedIn: suspend () -> Unit,
    onSignedOut: suspend () -> Unit,
    scope: CoroutineScope,
    nicknameSyncJob: MutableState<Job?>
) {
    val context = LocalContext.current
    var view by remember { mutableStateOf(ProfileView.HOME) }
    var signedIn by remember {
        mutableStateOf(AuthManager.IsSignedIn())
    }
    val nicknamePreferences = remember {
        context.getSharedPreferences("auxiliary_profile", android.content.Context.MODE_PRIVATE)
    }
    fun pendingNicknameKey(userId: String) = "pending_nickname_$userId"
    fun accountNicknameKey(userId: String) = "account_nickname_$userId"
    fun nicknameRetryCountKey(userId: String) = "nickname_retry_count_$userId"
    fun nicknameRetryAtKey(userId: String) = "nickname_retry_at_$userId"
    var busy by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var Nickname by remember {
        mutableStateOf(
            (AuthManager.UserId()?.let {
                nicknamePreferences.getString(pendingNicknameKey(it), null)
                    ?: nicknamePreferences.getString(accountNicknameKey(it), null)
            }
                ?: nicknamePreferences.getString("nickname", null))
                ?.takeIf { it.isNotBlank() } ?: "Your Account"
        )
    }
    var NicknameSynced by remember {
        val userId = AuthManager.UserId()
        mutableStateOf(
            userId != null &&
                    nicknamePreferences.getString(accountNicknameKey(userId), null)
                        ?.isNotBlank() == true &&
                    !nicknamePreferences.contains(pendingNicknameKey(userId))
        )
    }
    var NicknameHasPendingSync by remember {
        mutableStateOf(
            AuthManager.UserId()?.let { nicknamePreferences.contains(pendingNicknameKey(it)) } == true
        )
    }
    var NicknameRetryWaiting by remember {
        val userId = AuthManager.UserId()
        mutableStateOf(
            userId != null &&
                    (nicknamePreferences.getLong(nicknameRetryAtKey(userId), 0L) > System.currentTimeMillis() ||
                            nicknameSyncJob.value?.isActive == true)
        )
    }
    var NicknameSyncJob by nicknameSyncJob
    var NicknameDraft by remember {
        mutableStateOf(
            AuthManager.UserId()?.let { nicknamePreferences.getString(pendingNicknameKey(it), null) }
                ?.takeIf { it.isNotBlank() } ?: Nickname
        )
    }
    var IsEditingNickname by remember { mutableStateOf(NicknameHasPendingSync) }
    var IsCancelNicknamePressed by remember { mutableStateOf(false) }
    var IsResetNicknamePressed by remember { mutableStateOf(false) }
    var IsSignInActionPressed by remember { mutableStateOf(false) }
    var IsCreateAccountActionPressed by remember { mutableStateOf(false) }
    var IsSignOutActionPressed by remember { mutableStateOf(false) }
    var IsProfileSettingsActionPressed by remember { mutableStateOf(false) }
    val QueuedNickname = AuthManager.UserId()?.let {
        nicknamePreferences.getString(pendingNicknameKey(it), null)
    }
    val IsNewNicknameDraft = signedIn &&
            NicknameDraft.trim() != QueuedNickname &&
            (NicknameHasPendingSync || NicknameDraft.trim() != Nickname)
    var savedEmails by remember {
        mutableStateOf(
            context.getSharedPreferences(
                "auxiliary_accounts",
                android.content.Context.MODE_PRIVATE
            ).getStringSet("emails", emptySet())
                ?.toList()
                ?: emptyList()
        )
    }
    fun rememberEmail(value: String) {
        val normalized = value.trim()
        if (normalized.isBlank()) return
        val updated = (savedEmails + normalized).distinct()
        savedEmails = updated
        context.getSharedPreferences(
            "auxiliary_accounts",
            android.content.Context.MODE_PRIVATE
        ).edit {
            putStringSet("emails", updated.toSet())
        }
    }
    LaunchedEffect(NicknameSyncJob) {
        if (NicknameSyncJob?.isActive != true) {
            val userId = AuthManager.UserId()
            NicknameRetryWaiting = userId != null &&
                    nicknamePreferences.contains(pendingNicknameKey(userId)) &&
                    nicknamePreferences.getLong(nicknameRetryAtKey(userId), 0L) >
                    System.currentTimeMillis()
        }
    }
    suspend fun loadAccountNickname(): Boolean {
        val userId = AuthManager.UserId() ?: return false
        val CachedNickname = nicknamePreferences.getString(
            accountNicknameKey(userId),
            null
        )?.takeIf { it.isNotBlank() }
        val PendingNickname = nicknamePreferences.getString(
            pendingNicknameKey(userId),
            null
        )?.takeIf { it.isNotBlank() }
        Nickname = PendingNickname ?: CachedNickname ?: "Your Account"
        NicknameDraft = PendingNickname ?: Nickname
        NicknameSynced = CachedNickname != null && PendingNickname == null
        NicknameHasPendingSync = PendingNickname != null
        return try {
            val profile = withContext(Dispatchers.IO) {
                Receive.initializeGachaProgress()
                Receive.accountNickname()
            }
            if (AuthManager.UserId() != userId) return false
            val LatestPendingNickname = nicknamePreferences.getString(
                pendingNicknameKey(userId),
                null
            )?.takeIf { it.isNotBlank() }
            Nickname = profile.nickname.takeIf { it.isNotBlank() } ?: "Your Account"
            NicknameDraft = LatestPendingNickname ?: Nickname
            NicknameSynced = LatestPendingNickname == null
            NicknameHasPendingSync = LatestPendingNickname != null
            IsEditingNickname = LatestPendingNickname != null
            nicknamePreferences.edit {
                putString(accountNicknameKey(userId), Nickname)
                remove("nickname")
            }
            true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            NicknameSynced = CachedNickname != null && PendingNickname == null
            NicknameHasPendingSync = PendingNickname != null
            status = "Couldn't load this account's nickname. Check your connection and try again."
            false
        }
    }
    fun saveNickname(value: String, resetRetryState: Boolean = true) {
        val CleanNickname = value.trim().take(32).ifBlank { "Your Account" }
        val userId = AuthManager.UserId()
        if (userId == null) {
            Nickname = CleanNickname
            NicknameDraft = CleanNickname
            NicknameSynced = false
            NicknameHasPendingSync = false
            nicknamePreferences.edit {
                if (CleanNickname == "Your Account") remove("nickname")
                else putString("nickname", CleanNickname)
            }
            IsEditingNickname = false
            status = ""
            return
        }
        NicknameDraft = CleanNickname
        NicknameSynced = false
        NicknameHasPendingSync = true
        val PendingKey = pendingNicknameKey(userId)
        val RetryCountKey = nicknameRetryCountKey(userId)
        val RetryAtKey = nicknameRetryAtKey(userId)
        nicknamePreferences.edit {
            putString(PendingKey, CleanNickname)
            if (resetRetryState) {
                remove(RetryCountKey)
                remove(RetryAtKey)
            }
        }
        val PreviousSyncJob = NicknameSyncJob
        val NewSyncJob = scope.launch(start = CoroutineStart.LAZY) {
            val ThisSyncJob = coroutineContext[Job]
            var FailedRetries = nicknamePreferences.getInt(RetryCountKey, 0)
            var RetryAtMillis = nicknamePreferences.getLong(RetryAtKey, 0L)
            try {
                while (AuthManager.UserId() == userId) {
                    val HasScheduledRetry = RetryAtMillis > 0L
                    if (RetryAtMillis > System.currentTimeMillis()) {
                        busy = false
                        NicknameRetryWaiting = true
                        status = if (FailedRetries >= 3) {
                            "Nickname sync is paused for 20 minutes after 3 failed retries."
                        } else {
                            "Nickname sync retry $FailedRetries of 3 is cooling down."
                        }
                        delay(RetryAtMillis - System.currentTimeMillis())
                    }
                    if (FailedRetries >= 3) {
                        FailedRetries = 0
                        nicknamePreferences.edit {
                            remove(RetryCountKey)
                            remove(RetryAtKey)
                        }
                        RetryAtMillis = 0L
                    } else if (RetryAtMillis > 0L) {
                        nicknamePreferences.edit { remove(RetryAtKey) }
                        RetryAtMillis = 0L
                    }
                    if ((FailedRetries > 0 || HasScheduledRetry) && !hasValidatedInternet(context)) {
                        NicknameRetryWaiting = true
                        withContext(Dispatchers.IO) {
                            awaitValidatedInternet(context)
                        }
                    }
                    busy = true
                    NicknameRetryWaiting = false
                    status = "Saving nickname..."
                    try {
                        val response = withContext(Dispatchers.IO) {
                            Send.updateAccountNickname(CleanNickname)
                        }
                        if (AuthManager.UserId() != userId) return@launch
                        Nickname = response.nickname.takeIf { it.isNotBlank() } ?: "Your Account"
                        NicknameDraft = Nickname
                        NicknameSynced = true
                        NicknameHasPendingSync = false
                        IsEditingNickname = false
                        nicknamePreferences.edit {
                            putString(accountNicknameKey(userId), Nickname)
                            remove(PendingKey)
                            remove(RetryCountKey)
                            remove(RetryAtKey)
                        }
                        status = "Nickname saved."
                        return@launch
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        busy = false
                        NicknameRetryWaiting = true
                        val WaitMillis = if (FailedRetries < 3) {
                            FailedRetries += 1
                            val RetryDelay = when (FailedRetries) {
                                1 -> 60_000L
                                2 -> 5 * 60_000L
                                else -> 10 * 60_000L
                            }
                            RetryAtMillis = System.currentTimeMillis() + RetryDelay
                            nicknamePreferences.edit {
                                putInt(RetryCountKey, FailedRetries)
                                putLong(RetryAtKey, RetryAtMillis)
                            }
                            status = "Nickname not synced. Automatic retry $FailedRetries of 3 is scheduled."
                            RetryDelay
                        } else {
                            val Cooldown = 20 * 60_000L
                            RetryAtMillis = System.currentTimeMillis() + Cooldown
                            nicknamePreferences.edit {
                                putInt(RetryCountKey, FailedRetries)
                                putLong(RetryAtKey, RetryAtMillis)
                            }
                            status = "Nickname sync paused for 20 minutes after 3 failed retries."
                            Cooldown
                        }
                        delay(WaitMillis)
                    }
                }
            } finally {
                if (NicknameSyncJob === ThisSyncJob) {
                    busy = false
                    NicknameRetryWaiting = false
                    NicknameSyncJob = null
                }
            }
        }
        NicknameSyncJob = NewSyncJob
        PreviousSyncJob?.cancel()
        NewSyncJob.start()
    }
    suspend fun loadOrResumeAccountNickname(): Boolean {
        val loaded = loadAccountNickname()
        val userId = AuthManager.UserId() ?: return loaded
        val pendingNickname = nicknamePreferences.getString(
            pendingNicknameKey(userId),
            null
        )?.takeIf { it.isNotBlank() } ?: return loaded

        NicknameDraft = pendingNickname
        NicknameHasPendingSync = true
        NicknameSynced = false
        IsEditingNickname = true
        if (NicknameSyncJob?.isActive != true) {
            saveNickname(pendingNickname, resetRetryState = false)
        }
        return true
    }
    LaunchedEffect(Unit) {
        if (signedIn) loadOrResumeAccountNickname()
    }
    suspend fun syncNicknameBeforeSignOut(): Boolean {
        val userId = AuthManager.UserId() ?: return true
        val value = if (NicknameHasPendingSync) NicknameDraft else Nickname
        return try {
            val response = withContext(Dispatchers.IO) {
                Send.updateAccountNickname(value.trim().take(32).ifBlank { "Your Account" })
            }
            if (AuthManager.UserId() != userId) return false
            Nickname = response.nickname.takeIf { it.isNotBlank() } ?: "Your Account"
            NicknameDraft = Nickname
            NicknameSynced = true
            NicknameHasPendingSync = false
            nicknamePreferences.edit {
                putString(accountNicknameKey(userId), Nickname)
                remove(pendingNicknameKey(userId))
                remove(nicknameRetryCountKey(userId))
                remove(nicknameRetryAtKey(userId))
            }
            NicknameSyncJob?.cancel()
            NicknameSyncJob = null
            true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            false
        }
    }
    fun runAuth(
        action: suspend () -> Unit,
        successMessage: String,
        dismissOnSuccess: Boolean = false
    ) {
        scope.launch {
            busy = true
            status = ""
            try {
                action()
                signedIn = AuthManager.IsSignedIn()
                val completedSignIn = signedIn &&
                        view in setOf(ProfileView.SIGN_IN, ProfileView.SIGN_UP)
                if (completedSignIn) {
                    onSignedIn()
                }
                val nicknameLoaded = if (completedSignIn) {
                    loadOrResumeAccountNickname()
                } else {
                    true
                }
                val nicknameReady = nicknameLoaded && !NicknameHasPendingSync
                if (nicknameReady) status = successMessage
                if (signedIn) {
                    rememberEmail(email)
                    password = ""
                    view = ProfileView.HOME
                }
                if ((dismissOnSuccess || completedSignIn) && nicknameReady) {
                    onDismiss()
                }
                if (completedSignIn && !nicknameLoaded) {
                    view = ProfileView.HOME
                }
            } catch (_: NicknameSyncRequiredException) {
                status = "Nickname couldn't sync, so you are still signed in. Automatic retry will continue."
            } catch (error: Exception) {
                status = when (view) {
                    ProfileView.SIGN_IN -> {
                        val message = error.message.orEmpty()
                        if (
                            message.contains("invalid login credentials", ignoreCase = true) ||
                            message.contains("invalid credentials", ignoreCase = true)
                        ) {
                            "The email or password is incorrect. Please try again."
                        } else {
                            "We couldn't sign you in. Please check your connection and try again."
                        }
                    }
                    ProfileView.SIGN_UP -> {
                        val message = error.message.orEmpty()
                        when {
                            message.contains("already registered", ignoreCase = true) ||
                                    message.contains("user already exists", ignoreCase = true) ->
                                "An account with this email may already exist. Try signing in."
                            message.contains("password", ignoreCase = true) ->
                                "Your password doesn't meet the requirements. Please check it and try again."
                            else ->
                                "We couldn't create your account. Please check your details and try again."
                        }
                    }
                    else -> "Something went wrong. Please try again."
                }
            } finally {
                busy = false
            }
        }
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close profile"
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.account_circle),
                contentDescription = "Profile avatar",
                modifier = Modifier.size(64.dp)
            )
            ProfileAnimatedSection(Visible = view == ProfileView.HOME) {
                AnimatedVisibility(
                    visible = IsEditingNickname,
                    enter = fadeIn(tween(motionDuration(180, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current))) +
                        expandVertically(tween(motionDuration(220, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current))),
                    exit = fadeOut(tween(motionDuration(120, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current))) +
                        shrinkVertically(tween(motionDuration(180, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current)))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = NicknameDraft,
                                enabled = !busy,
                                onValueChange = {
                                    NicknameDraft = it.take(32)
                                    NicknameHasPendingSync = signedIn &&
                                            NicknameDraft.trim() != Nickname
                                },
                                label = { Text("Nickname") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                painter = painterResource(R.drawable.pen),
                                contentDescription = if (NicknameHasPendingSync) "Nickname not synced" else "Nickname sync status",
                                tint = when {
                                    !signedIn -> MaterialTheme.colorScheme.onSurfaceVariant
                                    NicknameHasPendingSync || !NicknameSynced -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProfileMorphButton(
                                Label = "Cancel",
                                Enabled = !busy,
                                Outlined = true,
                                modifier = Modifier.weight(1f),
                                PressedNeighborOffset = if (IsResetNicknamePressed) (-4).dp else 0.dp,
                                OnPressedChange = { IsCancelNicknamePressed = it },
                                OnClick = {
                                    NicknameSyncJob?.cancel()
                                    NicknameSyncJob = null
                                    NicknameRetryWaiting = false
                                    AuthManager.UserId()?.let { userId ->
                                        nicknamePreferences.edit {
                                            remove(pendingNicknameKey(userId))
                                            remove(nicknameRetryCountKey(userId))
                                            remove(nicknameRetryAtKey(userId))
                                        }
                                    }
                                    NicknameDraft = Nickname
                                    NicknameHasPendingSync = false
                                    IsEditingNickname = false
                                }
                            )
                            ProfileMorphButton(
                                Label = "Reset",
                                Enabled = !busy,
                                Outlined = true,
                                modifier = Modifier.weight(1f),
                                PressedNeighborOffset = if (IsCancelNicknamePressed) 4.dp else 0.dp,
                                OnPressedChange = { IsResetNicknamePressed = it },
                                OnClick = {
                                    NicknameDraft = "Your Account"
                                    saveNickname("Your Account")
                                }
                            )
                        }
                        ProfileMorphButton(
                            Label = when {
                                busy -> "Saving..."
                                NicknameRetryWaiting && !IsNewNicknameDraft -> "Waiting to sync..."
                                else -> "Save"
                            },
                            Enabled = !busy && (!NicknameRetryWaiting || IsNewNicknameDraft),
                            Outlined = false,
                            modifier = Modifier.fillMaxWidth(),
                            OnClick = {
                                saveNickname(NicknameDraft)
                            }
                        )
                    }
                }
                AnimatedVisibility(
                    visible = !IsEditingNickname,
                    enter = fadeIn(tween(motionDuration(180, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current))) +
                        expandVertically(tween(motionDuration(220, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current))),
                    exit = fadeOut(tween(motionDuration(120, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current))) +
                        shrinkVertically(tween(motionDuration(180, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current)))
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.clickable {
                            NicknameDraft = Nickname
                            IsEditingNickname = true
                        }
                    ) {
                        Text(
                            text = Nickname,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextColor
                        )
                        Icon(
                            painter = painterResource(R.drawable.pen),
                            contentDescription = "Edit nickname",
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = (-20).dp, y = (-10).dp)
                                .size(16.dp),
                            tint = when {
                                !signedIn -> MaterialTheme.colorScheme.onSurfaceVariant
                                NicknameHasPendingSync || !NicknameSynced -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
            }
            ProfileAnimatedSection(Visible = view != ProfileView.HOME) {
                Text(
                    text = when (view) {
                        ProfileView.SIGN_IN -> "Sign in"
                        ProfileView.SIGN_UP -> "Create account"
                        ProfileView.ACCOUNTS -> "Manage accounts"
                        ProfileView.HOME -> Nickname
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextColor
                )
            }
            ProfileAnimatedSection(Visible = view == ProfileView.HOME) {
                Text(
                    text = if (signedIn) {
                        AuthManager.UserEmail()
                            ?.let { MaskEmail(it) }
                            ?: "Signed in"
                    } else {
                        "Currently Not Signed In"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileStat(
                        label = "Current points",
                        value = currentPoints,
                        icon = painterResource(R.drawable.award)
                    )
                    ProfileStat(
                        label = "Lifetime points",
                        value = lifetimePoints,
                        icon = painterResource(R.drawable.lifetime)
                    )
                }
                if (!signedIn) {
                    ProfileMorphButton(
                        Label = "Sign in",
                        OnClick = {
                            status = ""
                            view = ProfileView.SIGN_IN
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp),
                        Outlined = false,
                        ButtonShape = groupedSettingsShape(0, 3),
                        MorphShape = false,
                        PressedNeighborOffsetY = if (IsCreateAccountActionPressed) (-3).dp else 0.dp,
                        OnPressedChange = { IsSignInActionPressed = it }
                    )
                    ProfileMorphButton(
                        Label = "Create account",
                        OnClick = {
                            status = ""
                            view = ProfileView.SIGN_UP
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                        Outlined = false,
                        ButtonShape = groupedSettingsShape(1, 3),
                        MorphShape = false,
                        PressedNeighborOffsetY =
                            (if (IsSignInActionPressed) 3.dp else 0.dp) +
                                (if (IsProfileSettingsActionPressed) (-3).dp else 0.dp),
                        OnPressedChange = { IsCreateAccountActionPressed = it }
                    )
                } else {
                    ProfileMorphButton(
                        Label = "Sign out",
                        Enabled = !busy,
                        Outlined = true,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                        ButtonShape = groupedSettingsShape(0, 2),
                        MorphShape = false,
                        PressedNeighborOffsetY = if (IsProfileSettingsActionPressed) (-3).dp else 0.dp,
                        OnPressedChange = { IsSignOutActionPressed = it },
                        OnClick = {
                            runAuth(
                                action = {
                                    if (!syncNicknameBeforeSignOut()) {
                                        throw NicknameSyncRequiredException()
                                    }
                                    val SignedOutUserId = AuthManager.UserId()
                                    AuthManager.SignOut()
                                    NicknameSyncJob?.cancel()
                                    NicknameSyncJob = null
                                    onSignedOut()
                                    ScoreStorage.saveScore(context, 0f)
                                    ScoreStorage.saveLifetimeScore(context, 0f)
                                    context.getSharedPreferences(
                                        "auxiliary_profile",
                                        android.content.Context.MODE_PRIVATE
                                    ).edit {
                                        remove("nickname")
                                        SignedOutUserId?.let { userId ->
                                            remove(accountNicknameKey(userId))
                                            remove(pendingNicknameKey(userId))
                                            remove(nicknameRetryCountKey(userId))
                                            remove(nicknameRetryAtKey(userId))
                                        }
                                    }
                                    Nickname = "Your Account"
                                    NicknameDraft = Nickname
                                    NicknameSynced = false
                                    NicknameHasPendingSync = false
                                    NicknameRetryWaiting = false
                                    IsEditingNickname = false
                                    signedIn = false
                                },
                                successMessage = "Signed out. Progress reset.",
                                dismissOnSuccess = true
                            )
                        }
                    )
                }
                ProfileMorphButton(
                    Label = "General settings",
                    OnClick = onSettingsClick,
                    Outlined = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp),
                    ButtonShape = groupedSettingsShape(if (signedIn) 1 else 2, if (signedIn) 2 else 3),
                    MorphShape = false,
                    PressedNeighborOffsetY = if (signedIn) {
                        if (IsSignOutActionPressed) 3.dp else 0.dp
                    } else {
                        if (IsCreateAccountActionPressed) 3.dp else 0.dp
                    },
                    OnPressedChange = { IsProfileSettingsActionPressed = it }
                )
            }
            ProfileAnimatedSection(
                Visible = view == ProfileView.SIGN_IN || view == ProfileView.SIGN_UP
            ) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation =
                        PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                ProfileMorphButton(
                    Label = if (busy) "Please wait..."
                    else if (view == ProfileView.SIGN_IN) "Sign in" else "Create account",
                    Enabled = !busy &&
                            email.isNotBlank() &&
                            password.isNotBlank(),
                    Outlined = false,
                    modifier = Modifier.fillMaxWidth(),
                    OnClick = {
                        if (view == ProfileView.SIGN_IN) {
                            runAuth(
                                action = {
                                    AuthManager.SignIn(email, password)
                                },
                                successMessage = "Signed in.",
                                dismissOnSuccess = true
                            )
                        } else {
                            runAuth(
                                action = {
                                    AuthManager.SignUp(email, password)
                                },
                                successMessage = "Account created."
                            )
                        }
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileMorphButton(
                        Label = if (view == ProfileView.SIGN_IN) "Create account" else "Sign in",
                        Enabled = !busy,
                        Outlined = true,
                        modifier = Modifier.weight(1f),
                        OnClick = {
                            status = ""
                            view = if (view == ProfileView.SIGN_IN) {
                                ProfileView.SIGN_UP
                            } else {
                                ProfileView.SIGN_IN
                            }
                        }
                    )
                    ProfileMorphButton(
                        Label = "Back",
                        Enabled = !busy,
                        Outlined = true,
                        modifier = Modifier.weight(1f),
                        OnClick = { view = ProfileView.HOME }
                    )
                }
            }
            ProfileAnimatedSection(Visible = view == ProfileView.ACCOUNTS) {
                if (savedEmails.isEmpty()) {
                    Text("No previously used accounts.")
                }
                savedEmails.forEach { savedEmail ->
                    ProfileMorphButton(
                        Label = savedEmail,
                        Outlined = true,
                        modifier = Modifier.fillMaxWidth(),
                        OnClick = {
                            email = savedEmail
                            password = ""
                            status = ""
                            view = ProfileView.SIGN_IN
                        }
                    )
                }
                Text(
                    "Choose an email, then enter its password to sign in."
                )
                ProfileMorphButton(
                    Label = "Back",
                    Outlined = true,
                    modifier = Modifier.fillMaxWidth(),
                    OnClick = { view = ProfileView.HOME }
                )
            }
            AnimatedVisibility(
                visible = busy,
                enter = fadeIn(tween(motionDuration(120, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current))),
                exit = fadeOut(tween(motionDuration(100, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current)))
            ) {
                CircularProgressIndicator()
            }
            AnimatedVisibility(
                visible = status.isNotBlank(),
                enter = fadeIn(tween(motionDuration(180, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current))) +
                    expandVertically(tween(motionDuration(220, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current))),
                exit = fadeOut(tween(motionDuration(120, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current))) +
                    shrinkVertically(tween(motionDuration(160, LocalReduceMotion.current), easing = motionEasing(LocalReduceMotion.current)))
            ) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun ProfileAnimatedSection(
    Visible: Boolean,
    Content: @Composable () -> Unit
) {
    val ReduceMotion = LocalReduceMotion.current
    AnimatedVisibility(
        visible = Visible,
        enter = fadeIn(
            tween(motionDuration(220, ReduceMotion), easing = motionEasing(ReduceMotion))
        ) + expandVertically(
            tween(motionDuration(280, ReduceMotion), easing = motionEasing(ReduceMotion))
        ),
        exit = fadeOut(
            tween(motionDuration(140, ReduceMotion), easing = motionEasing(ReduceMotion))
        ) + shrinkVertically(
            tween(motionDuration(200, ReduceMotion), easing = motionEasing(ReduceMotion))
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Content()
        }
    }
}

@Composable
private fun ProfileMorphButton(
    modifier: Modifier = Modifier,
    Label: String,
    OnClick: () -> Unit,
    Outlined: Boolean,
    Enabled: Boolean = true,
    PressedNeighborOffset: androidx.compose.ui.unit.Dp = 0.dp,
    PressedNeighborOffsetY: androidx.compose.ui.unit.Dp = 0.dp,
    ButtonShape: androidx.compose.ui.graphics.Shape? = null,
    MorphShape: Boolean = true,
    OnPressedChange: (Boolean) -> Unit = {}
) {
    val ReduceMotion = LocalReduceMotion.current
    val InteractionSource = remember { MutableInteractionSource() }
    val IsPressed by InteractionSource.collectIsPressedAsState()
    val CornerPercent by animateIntAsState(
        targetValue = if (MorphShape && IsPressed) 26 else 50,
        animationSpec = tween(
            durationMillis = motionDuration(150, ReduceMotion),
            easing = motionEasing(ReduceMotion)
        ),
        label = "ProfileButtonShape"
    )
    val PressScale by animateFloatAsState(
        targetValue = if (MorphShape && IsPressed) 0.96f else 1f,
        animationSpec = tween(
            durationMillis = motionDuration(110, ReduceMotion),
            easing = motionEasing(ReduceMotion)
        ),
        label = "ProfileButtonPress"
    )
    val NeighborOffset by animateDpAsState(
        targetValue = PressedNeighborOffset,
        animationSpec = tween(
            durationMillis = motionDuration(110, ReduceMotion),
            easing = motionEasing(ReduceMotion)
        ),
        label = "ProfileButtonNeighborPush"
    )
    val NeighborOffsetY by animateDpAsState(
        targetValue = PressedNeighborOffsetY,
        animationSpec = tween(
            durationMillis = motionDuration(110, ReduceMotion),
            easing = motionEasing(ReduceMotion)
        ),
        label = "ProfileButtonNeighborPushVertical"
    )
    LaunchedEffect(IsPressed) {
        OnPressedChange(IsPressed)
    }
    val AnimatedButtonModifier = modifier.graphicsLayer {
        scaleX = PressScale
        scaleY = PressScale
        translationY = NeighborOffsetY.toPx() +
            if (MorphShape && IsPressed) 1.dp.toPx() else 0f
        translationX = NeighborOffset.toPx()
    }
    val EffectiveShape = ButtonShape ?: RoundedCornerShape(percent = CornerPercent)
    if (Outlined) {
        OutlinedButton(
            onClick = OnClick,
            enabled = Enabled,
            modifier = AnimatedButtonModifier,
            shape = EffectiveShape,
            interactionSource = InteractionSource
        ) {
            Text(Label)
        }
    } else {
        Button(
            onClick = OnClick,
            enabled = Enabled,
            modifier = AnimatedButtonModifier,
            shape = EffectiveShape,
            interactionSource = InteractionSource
        ) {
            Text(Label)
        }
    }
}

@Composable
private fun ProfileStat(
    label: String,
    value: Float,
    icon: Painter
) {
    Card(
        shape = RoundedCornerShape(16.dp)
    ) {
        Row{
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .padding(2.dp)
            )
            Column(
                    modifier = Modifier.padding(5.dp),
            horizontalAlignment = Alignment.Start
            ) {
                Text(text = value.toString(), style = MaterialTheme.typography.titleLarge)
                Text(text = label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
@Composable
private fun DoubleTapConfirmHost(
    enabled: Boolean,
    gestureEnabled: Boolean,
    longPressEnabled: Boolean,
    isPagerLocked: Boolean,
    tutorialLockRequest: Int,
    submissionVersion: Int,
    reduceMotion: Boolean,
    onPagerLockChanged: (Boolean) -> Unit,
    onOverlayVisibilityChanged: (Boolean) -> Unit = {},
    onDoubleTap: () -> Boolean = { false },
    content: @Composable () -> Unit
) {
    var showOverlay by remember { mutableStateOf(false) }
    var trigger by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    var pagerLockHoldProgress by remember { mutableFloatStateOf(0f) }
    val pagerLockReveal = remember { Animatable(0f) }
    val pagerLockOutro = remember { Animatable(0f) }
    var showPagerLockedOverlay by remember { mutableStateOf(false) }
    val currentOnDoubleTap = rememberUpdatedState(onDoubleTap)
    val currentOnPagerLockChanged = rememberUpdatedState(onPagerLockChanged)
    val currentPagerLocked = rememberUpdatedState(isPagerLocked)

    LaunchedEffect(showOverlay) {
        onOverlayVisibilityChanged(showOverlay)
    }

    LaunchedEffect(trigger, enabled) {
        if (trigger == 0) return@LaunchedEffect
        if (!enabled) {
            showOverlay = false
            progress.snapTo(0f)
            trigger = 0
            return@LaunchedEffect
        }

        showOverlay = true
        progress.snapTo(0f)
        val enterDuration = motionDuration(450, reduceMotion)
        val exitDuration = motionDuration(250, reduceMotion)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = enterDuration,
                easing = motionEasing(reduceMotion)
            )
        )
        delay((2000 - enterDuration - exitDuration).coerceAtLeast(0).milliseconds)
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = exitDuration,
                easing = motionEasing(reduceMotion)
            )
        )
        showOverlay = false
        trigger = 0
    }
    LaunchedEffect(submissionVersion) {
        if (submissionVersion > 0) trigger++
    }
    LaunchedEffect(isPagerLocked, reduceMotion) {
        if (isPagerLocked) {
            showPagerLockedOverlay = true
            pagerLockOutro.snapTo(0f)
            pagerLockReveal.snapTo(0f)
            pagerLockReveal.animateTo(
                1f,
                tween(motionDuration(260, reduceMotion), easing = motionEasing(reduceMotion))
            )
            delay(650L)
            pagerLockOutro.animateTo(
                1f,
                tween(motionDuration(520, reduceMotion), easing = motionEasing(reduceMotion))
            )
            showPagerLockedOverlay = false
        } else {
            showPagerLockedOverlay = false
            pagerLockReveal.snapTo(0f)
            pagerLockOutro.snapTo(0f)
        }
    }
    LaunchedEffect(longPressEnabled) {
        if (!longPressEnabled) pagerLockHoldProgress = 0f
    }
    LaunchedEffect(tutorialLockRequest, reduceMotion) {
        if (tutorialLockRequest == 0) return@LaunchedEffect
        pagerLockHoldProgress = 0f
        val startedAt = SystemClock.uptimeMillis()
        while (SystemClock.uptimeMillis() - startedAt < 850L) {
            delay(16L)
            pagerLockHoldProgress =
                ((SystemClock.uptimeMillis() - startedAt) / 850f).coerceIn(0f, 1f)
        }
        pagerLockHoldProgress = 1f
        currentOnPagerLockChanged.value(true)
        pagerLockHoldProgress = 0f
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(gestureEnabled, longPressEnabled) {
                if (!gestureEnabled && !longPressEnabled) return@pointerInput
                val doubleTapTimeoutMillis = viewConfiguration.doubleTapTimeoutMillis
                val touchSlop = viewConfiguration.touchSlop
                val lockIndicatorDelayMillis = 350L
                val lockIndicatorDurationMillis = 850L
                var previousTapTime = 0L
                var previousTapPosition = Offset.Zero
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    var isTap = true
                    var upPosition = down.position
                    var holdCompleted = false
                    val downTime = SystemClock.uptimeMillis()
                    if (longPressEnabled) pagerLockHoldProgress = 0f
                    do {
                        val event = withTimeoutOrNull(16L) {
                            awaitPointerEvent(PointerEventPass.Initial)
                        }
                        if (event != null) {
                            if (event.changes.size > 1) {
                                isTap = false
                                pagerLockHoldProgress = 0f
                            }
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: break
                            upPosition = change.position
                            if ((upPosition - down.position).getDistance() > touchSlop) {
                                isTap = false
                                pagerLockHoldProgress = 0f
                            }
                        }
                        val heldForMillis = SystemClock.uptimeMillis() - downTime
                        if (longPressEnabled && isTap && !holdCompleted) {
                            pagerLockHoldProgress =
                                ((heldForMillis - lockIndicatorDelayMillis).toFloat() /
                                    lockIndicatorDurationMillis.toFloat()).coerceIn(0f, 1f)
                            if (heldForMillis >=
                                lockIndicatorDelayMillis + lockIndicatorDurationMillis
                            ) {
                                holdCompleted = true
                                currentOnPagerLockChanged.value(!currentPagerLocked.value)
                                pagerLockHoldProgress = 0f
                            }
                        }
                        if (holdCompleted) {
                            event?.changes?.forEach { it.consume() }
                        }
                    } while (event?.changes?.any { it.pressed } != false)

                    if (!holdCompleted) pagerLockHoldProgress = 0f
                    if (!holdCompleted && isTap && gestureEnabled) {
                        val now = SystemClock.uptimeMillis()
                        val isSecondTap = previousTapTime != 0L &&
                            now - previousTapTime <= doubleTapTimeoutMillis &&
                            (upPosition - previousTapPosition).getDistance() <= touchSlop
                        if (isSecondTap) {
                            currentOnDoubleTap.value()
                            previousTapTime = 0L
                        } else {
                            previousTapTime = now
                            previousTapPosition = upPosition
                        }
                    } else if (!holdCompleted) {
                        previousTapTime = 0L
                    }
                }
            }
    ) {
        content()
        if (pagerLockHoldProgress > 0f) {
            val holdIndicatorColor = if (MaterialTheme.colorScheme.background.luminance() > 0.5f) {
                Color(0xFF202124)
            } else Color.White
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val holdProgress = pagerLockHoldProgress.coerceIn(0f, 1f)
                if (holdProgress > 0f) {
                    val radius = size.minDimension / 3f * (1f - holdProgress)
                    if (radius > 0f) {
                        drawCircle(
                            holdIndicatorColor.copy(alpha = 0.20f),
                            radius,
                            center
                        )
                        drawCircle(
                            holdIndicatorColor.copy(alpha = 0.75f),
                            radius,
                            center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
            }
        }
        if (showPagerLockedOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val outro = pagerLockOutro.value.coerceIn(0f, 1f)
                        val clipWidth = size.width * (1f - outro)
                        val clipHeight = size.height * (1f - outro)
                        val startCenterY = size.height / 2f
                        val targetCenterY = 56.dp.toPx()
                        val centerY = startCenterY * (1f - outro) + targetCenterY * outro
                        val clipLeft = (size.width - clipWidth) / 2f
                        val clipTop = centerY - clipHeight / 2f
                        val cornerRadius = minOf(24.dp.toPx(), clipWidth / 2f, clipHeight / 2f)
                        val roundedClip = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    rect = Rect(
                                        clipLeft,
                                        clipTop,
                                        clipLeft + clipWidth,
                                        clipTop + clipHeight
                                    ),
                                    cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                                )
                            )
                        }
                        clipPath(roundedClip) { this@drawWithContent.drawContent() }
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = hypot(
                        size.width.toDouble(),
                        size.height.toDouble()
                    ).toFloat() / 2f * pagerLockReveal.value
                    if (radius > 0f) {
                        drawCircle(
                            Color.Black.copy(alpha = 0.62f * pagerLockReveal.value),
                            radius,
                            center
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "Pager is now Locked.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer { alpha = pagerLockReveal.value }
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Long press again to unlock. You can change this behavior in settings.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer { alpha = pagerLockReveal.value }
                    )
                }
            }
        }
        if (showOverlay) {
            val currentProgress = progress.value
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f * currentProgress)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.confirm),
                    contentDescription = "Confirm",
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer {
                            translationY = -56.dp.toPx() * currentProgress
                        },
                    colorFilter = ColorFilter.tint(Color.White)
                )
                Text(
                    text = "Answer submitted.",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    modifier = Modifier.graphicsLayer {
                        translationY = 56.dp.toPx() * currentProgress
                        alpha = currentProgress
                    }
                )
            }
        }
    }
}
