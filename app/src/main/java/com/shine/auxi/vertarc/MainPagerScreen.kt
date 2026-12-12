package com.shine.auxi.vertarc
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentGrade
import com.shine.auxi.AssessmentType
import com.shine.auxi.DevPlayGroundState
import com.shine.auxi.GradeLevel
import com.shine.auxi.LoadingOverlay
import com.shine.auxi.MathEngine
import com.shine.auxi.MathItemSource
import com.shine.auxi.SoundProfiles
import com.shine.auxi.SubmissionCompletionOverlay
import com.shine.auxi.SubmissionReveal
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.GachaManager
import com.shine.auxi.algorithms.exponentiationItem
import com.shine.auxi.centeredExpansionRect
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.onboard.OnboardingAccountSetup
import com.shine.auxi.onboard.OnboardingTutorial
import com.shine.auxi.onboard.OnboardingWelcome
import com.shine.auxi.remote.AuthManager
import com.shine.auxi.remote.NetworkStatus
import com.shine.auxi.remote.SyncStatus
import com.shine.auxi.screens.AverageTogglePuzzle
import com.shine.auxi.screens.AverageTogglePuzzleAssessment
import com.shine.auxi.screens.AverageTogglePuzzleResettable
import com.shine.auxi.screens.EntityGuideHost
import com.shine.auxi.screens.LocalAssessmentReviewMode
import com.shine.auxi.screens.LocalAverageToggleTapBoundsChanged
import com.shine.auxi.screens.LocalPagerSwipeEntityBoundsChanged
import com.shine.auxi.screens.LocalRightHandedLayout
import com.shine.auxi.screens.MathBlockState
import com.shine.auxi.screens.OverflowingPaletteResettable
import com.shine.auxi.screens.TargetScreenMSubmission
import com.shine.auxi.settings.LocalAverageToggleFormatInstead
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.settings.LocalSoundEnabled
import com.shine.auxi.settings.LocalVibrationEnabled
import com.shine.auxi.settings.MainSettingsUI
import com.shine.auxi.settings.SettingsConfig
import com.shine.auxi.settings.SubmissionInteractionMode
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinButtonColors
import com.shine.auxi.skins.SkinButtonVariant
import com.shine.auxi.toPoints
import com.shine.auxi.ui.theme.BackgroundColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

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
    if (OP.Value == "^") {
        Ans = exponentiationItem(X.Value, Y.Value) ?: return
        return
    }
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
        MathItemSource(
            Display = display,
            Value = actual.toString()
        )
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
    val playSoundProfile = LocalSoundProfilePlayer.current
    val settings by settingsConfig.current.collectAsState()
    val settingsLoaded by settingsConfig.isLoaded.collectAsState()
    val isOnline by NetworkStatus.online.collectAsState()
    val isSyncing by SyncStatus.isSyncing.collectAsState()
    var isAccountSignedIn by remember { mutableStateOf(AuthManager.IsSignedIn()) }
    val reduceMotion = settings.reduceMotion
    val scope = rememberCoroutineScope()
    var autoPagerLockJob by remember { mutableStateOf<Job?>(null) }
    val assessmentSessions = remember { mutableMapOf<Long, AssessmentSession>() }
    val submittedPagerIds = remember { mutableStateMapOf<Long, Boolean>() }
    val completionReveals = remember { mutableStateMapOf<Long, SubmissionReveal>() }
    var currentPagerPage by remember { mutableIntStateOf(0) }
    var averageToggleResetDialogPage by remember { mutableIntStateOf(-1) }
    var averageToggleTapBounds by remember { mutableStateOf<Rect?>(null) }
    val pagerSwipeEntityBounds = remember { mutableStateMapOf<Any, Rect>() }
    LaunchedEffect(currentPagerPage) {
        averageToggleTapBounds = null
        pagerSwipeEntityBounds.clear()
    }
    var acceptedSubmissionVersion by remember { mutableIntStateOf(0) }
    var isPagerLocked by remember { mutableStateOf(false) }
    var isPagerAutoLocked by remember { mutableStateOf(false) }
    var pagerLockChipProgress by remember { mutableStateOf<Float?>(null) }
    var pagerAutoLockProgress by remember { mutableStateOf<Float?>(null) }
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
    LaunchedEffect(settings.longPressPagerLockEnabled, settings.autoLockPager) {
        if (!settings.longPressPagerLockEnabled) {
            autoPagerLockJob?.cancel()
            pagerAutoLockProgress = null
            isPagerLocked = false
            isPagerAutoLocked = false
        } else if (!settings.autoLockPager) {
            autoPagerLockJob?.cancel()
            pagerAutoLockProgress = null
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
    var rightHandedLayout by remember { mutableStateOf(true) }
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
                    durationMillis = motionDuration(
                        300,
                        reduceMotion
                    ),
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
                    durationMillis = motionDuration(
                        300,
                        reduceMotion
                    ),
                    easing = motionEasing(reduceMotion)
                )
            )
            throw e
        }
    }
    var isRefreshing by remember { mutableStateOf(false) }
    var pagerRefreshEventVersion by remember { mutableIntStateOf(0) }
    var pagerRefreshCompletedVersion by remember { mutableIntStateOf(0) }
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
        isAccountSignedIn = AuthManager.IsSignedIn()
    }
    suspend fun refreshActiveDeck() {
        playSoundProfile(SoundProfiles.GACHAPULL)
        if (isDemoMode) {
            DevPlayGround.refreshDeck()
        } else {
            val pointsBefore = gachaManager.totalPoints
            gachaManager.executePull()
            pointsUsed = (pointsBefore - gachaManager.totalPoints).coerceAtLeast(0f)
        }
        delay(4_000L)
        playSoundProfile(SoundProfiles.GACHAPULLFINISH)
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
                isAccountSignedIn = AuthManager.IsSignedIn()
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
                    durationMillis = motionDuration(
                        700,
                        reduceMotion
                    ),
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
    LaunchedEffect(acceptedSubmissionVersion) {
        val currentProfile = deck.getOrNull(currentPagerPage)?.profile
        val targetScreenMIsIncomplete =
            currentProfile is TargetScreenMSubmission && !currentProfile.isTargetScreenMComplete
        if (
            acceptedSubmissionVersion > 0 &&
            settings.autoUnlockPagerOnSubmit &&
            !targetScreenMIsIncomplete
        ) {
            autoPagerLockJob?.cancel()
            pagerAutoLockProgress = null
            isPagerLocked = false
            isPagerAutoLocked = false
        }
    }
    val totalPoints = gachaManager.totalPoints
    var lastSoundedScoreTens by remember { mutableIntStateOf(0) }
    var scoreSoundBaselineReady by remember { mutableStateOf(false) }
    LaunchedEffect(isCommitted, totalPoints) {
        if (!isCommitted) return@LaunchedEffect
        val scoreTens = (totalPoints / 10f).toInt()
        if (!scoreSoundBaselineReady) {
            lastSoundedScoreTens = scoreTens
            scoreSoundBaselineReady = true
        } else if (scoreTens > lastSoundedScoreTens) {
            playSoundProfile(SoundProfiles.TENSCORE)
            lastSoundedScoreTens = scoreTens
        } else {
            lastSoundedScoreTens = scoreTens
        }
    }
    val activeAverageToggle = deck.getOrNull(currentPagerPage)?.profile as? AverageTogglePuzzle
    val averageTimerSeconds = activeAverageToggle?.topBarTimerSeconds
    val averageTimerRunning = activeAverageToggle?.isTimerRunning == true
    val resetAvailability = remember { mutableStateMapOf<Int, Boolean>() }
    LaunchedEffect(deck) {
        val ActivePageIds = deck.mapTo(mutableSetOf()) { it.id }
        val ActiveAssessmentIds = deck.mapNotNullTo(mutableSetOf()) {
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
        if (Profile is AverageTogglePuzzleResettable) {
            return Profile.canResetAverageToggle(Session)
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
        if (Profile is AverageTogglePuzzleResettable) {
            Profile.resetAverageToggle(Session)
            return
        }
        Session.pageStates
            .flatten()
            .forEach { MathBlock -> MathBlock.ResetToInitialValues() }
    }
    fun requestResetPage(PageIndex: Int) {
        if (deck.getOrNull(PageIndex)?.profile is AverageTogglePuzzle) {
            averageToggleResetDialogPage = PageIndex
        } else {
            resetPage(PageIndex)
        }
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
                    val TargetMStepTwoResult =
                        (Profile as? TargetScreenMSubmission)?.targetScreenMStageTwoResult
                    val ResultStates = ResultBlocks.mapIndexed { index, Block ->
                        if (index == 1 && TargetMStepTwoResult != null) {
                            TargetMStepTwoResult
                        } else {
                            Block.Evaluate(isAutomaticEnabled = true, compareTarget = true)
                        }
                    }
                    val Reveal = SubmissionReveal(
                        key = "${Entry.id}:$acceptedSubmissionVersion",
                        pageId = Entry.id,
                        grade = Profile.grade
                            ?: AssessmentGrade(
                                GradeLevel.SIXTH
                            ),
                        points = Profile.pointsEarnedThisScreen,
                        outcomeTitle = ResultStates.completionOutcomeTitle(),
                        pointEvents = pointEvents
                    )
                    completionReveals[Entry.id] = Reveal
                    playSoundProfile(SoundProfiles.SUBMISSION)
                    scope.launch {
                        delay(2000L.milliseconds)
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
            (Profile as? AverageTogglePuzzleAssessment)?.evaluateAverageToggle(MathBlock)
                ?: MathBlock.Evaluate(
                    isAutomaticEnabled = true,
                    compareTarget = IsTargetAssessment
                )
        }
        val AverageToggleProfile = Profile as? AverageTogglePuzzle
        val AverageToggleTimeSeconds = AverageToggleProfile?.elapsedSecondsForSubmission()
        val Score = EvaluatedStates.sumOf { State ->
            (AverageToggleProfile?.pointsForAverageState(State) ?: State.toPoints()).toDouble()
        }.toFloat()
        val AverageToggleHasteBonus = AverageToggleProfile?.let {
            if (EvaluatedStates.any { state -> state == Anstate.VALID }) {
                (Score - 2f).coerceAtLeast(0f)
            } else 0f
        }
        AverageToggleProfile?.resetTimer()
        acceptedSubmissionVersion++
        val Reveal = SubmissionReveal(
            key = "${Entry.id}:$acceptedSubmissionVersion",
            pageId = Entry.id,
            grade = Profile.grade
                ?: AssessmentGrade(GradeLevel.FIRST),
            points = Score,
            outcomeTitle = EvaluatedStates.completionOutcomeTitle(),
            pointEvents = listOf(Session.id to Score),
            timeSeconds = AverageToggleTimeSeconds,
            hasteBonusPoints = AverageToggleHasteBonus
        )
        completionReveals[Entry.id] = Reveal
        playSoundProfile(SoundProfiles.SUBMISSION)
        scope.launch {
            delay(2000L.milliseconds)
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
                !showOnboarding && !showPostOnboardingTutorial &&
                !showPagerDirectionTutorial && !showLongPressPagerTutorial &&
                (isPagerLocked || (
                        completionReveals[deck.getOrNull(currentPagerPage)?.id] == null &&
                                reviewedPageIds[deck.getOrNull(currentPagerPage)?.id] != true
                        )),
        isPagerLocked = isPagerLocked,
        pagerAutoLocked = isPagerAutoLocked,
        onLockChipProgressChanged = { pagerLockChipProgress = it },
        onLockedPagerSwipeAttempt = { startPosition ->
            val startedOnEntity = pagerSwipeEntityBounds.values.any { it.contains(startPosition) }
            val startedOnAverageDialPad = averageToggleTapBounds?.contains(startPosition) == true
            if (!startedOnEntity && !startedOnAverageDialPad) {
                Toast.makeText(
                    context,
                    "Long Press to Unlock Pager",
                    Toast.LENGTH_SHORT
                ).show()
            }
        },
        tutorialLockRequest = tutorialLockRequest,
        onPagerLockChanged = {
            autoPagerLockJob?.cancel()
            pagerAutoLockProgress = null
            isPagerLocked = it
            if (!it) isPagerAutoLocked = false
        },
        onOverlayVisibilityChanged = { isDoubleTapConfirmOverlayVisible = it },
        isDoubleTapExcluded = { position -> averageToggleTapBounds?.contains(position) == true },
        onDoubleTap = { submitPage(currentPagerPage) }
    ) {
        CompositionLocalProvider(
            LocalReduceMotion provides reduceMotion,
            LocalSoundEnabled provides settings.soundEnabled,
            LocalVibrationEnabled provides settings.vibrationEnabled,
            LocalAverageToggleFormatInstead provides settings.averageToggleFormatInstead,
            LocalRightHandedLayout provides rightHandedLayout,
            LocalAverageToggleTapBoundsChanged provides { profile, bounds ->
                if (deck.getOrNull(currentPagerPage)?.profile === profile) {
                    averageToggleTapBounds = bounds
                }
            },
            LocalPagerSwipeEntityBoundsChanged provides { key, bounds ->
                if (bounds == null) pagerSwipeEntityBounds.remove(key)
                else pagerSwipeEntityBounds[key] = bounds
            }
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
                    PagerLockChipProgress = pagerLockChipProgress ?: pagerAutoLockProgress,
                    AutoLockPager = settings.autoLockPager &&
                        settings.longPressPagerLockEnabled &&
                        reviewedPageIds[deck.getOrNull(currentPagerPage)?.id] != true,
                    onCancelAutoLockPager = {
                        if (!isPagerLocked && autoPagerLockJob?.isActive == true) {
                            autoPagerLockJob?.cancel()
                            autoPagerLockJob = null
                            pagerAutoLockProgress = null
                            isPagerAutoLocked = false
                        }
                    },
                    onAutoLockPager = {
                        if (!isPagerLocked && autoPagerLockJob?.isActive != true) {
                            autoPagerLockJob = scope.launch {
                                var completed = false
                                try {
                                    // Mount and intro-clip the chip during the reaction window.
                                    pagerAutoLockProgress = 0f
                                    delay(1_500L)
                                    val lockStartedAt = SystemClock.uptimeMillis()
                                    val lockDurationMillis = 2_850L
                                    while (true) {
                                        delay(16L)
                                        val linearProgress = (
                                            (SystemClock.uptimeMillis() - lockStartedAt).toFloat() /
                                                lockDurationMillis
                                            ).coerceIn(0f, 1f)
                                        pagerAutoLockProgress = FastOutSlowInEasing.transform(linearProgress)
                                        if (linearProgress >= 1f) break
                                    }
                                    isPagerLocked = true
                                    isPagerAutoLocked = true
                                    pagerAutoLockProgress = 1f
                                    completed = true
                                } finally {
                                    if (!completed) {
                                        pagerAutoLockProgress = null
                                        isPagerAutoLocked = false
                                    }
                                }
                            }
                        }
                    },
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
                    Online = isOnline,
                    IsSyncing = isSyncing,
                    IsSignedIn = isAccountSignedIn,
                    DisableLogin = settings.disableLogin,
                    RefreshEventVersion = pagerRefreshEventVersion,
                    RefreshCompletedVersion = pagerRefreshCompletedVersion,
                    AverageTimerSeconds = averageTimerSeconds,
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
                    AutoAdvanceOnSubmit = settings.autoUnlockPagerOnSubmit,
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
                    onRefreshAnimationComplete = {
                        pagerRefreshCompletedVersion = pagerRefreshEventVersion
                    },
                    onAccountSignIn = { scope.launch { handleAccountSignIn() } },
                    onSignOut = {
                        scope.launch {
                            runLoadingSequence {
                                assessmentSessions.clear()
                                gachaManager.resetProgress()
                                gachaManager.initialize()
                            }
                            isAccountSignedIn = AuthManager.IsSignedIn()
                        }
                    },
                    onRefresh = {
                        if (!isRefreshing) {
                            isRefreshing = true
                            pagerRefreshEventVersion++
                            scope.launch {
                                runLoadingSequence { refreshActiveDeck() }
                            }
                        }
                    },
                    onResetCurrentPage = ::requestResetPage,
                    onSettingsClick = {
                        scope.launch {
                            settingsBackProgress.snapTo(1f)
                            horizontalPagerAtSettingsOpen = settings.HorizontalPagerEnabled
                            showSettings = true
                            settingsBackProgress.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = motionDuration(
                                        700,
                                        reduceMotion
                                    ),
                                    easing = motionEasing(
                                        reduceMotion
                                    )
                                )
                            )
                        }
                    },
                    onProfileCardVisibilityChanged = { isProfileCardOpen = it },
                    rightHandedLayout = rightHandedLayout,
                    onToggleHandedness = { rightHandedLayout = !rightHandedLayout },
                    pageOverlayContent = { pageIndex, isCurrentPage, autoAdvanceEnabled, onAutoAdvance ->
                        val entry = deck.getOrNull(pageIndex)
                        if (entry != null) {
                            completionReveals[entry.id]?.let { Reveal ->
                                SubmissionCompletionOverlay(
                                    reveal = Reveal,
                                    horizontalPagerEnabled = settings.HorizontalPagerEnabled,
                                    isCurrentPage = isCurrentPage,
                                    isLastPage = pageIndex == deck.lastIndex,
                                    autoAdvanceEnabled = autoAdvanceEnabled,
                                    onAutoAdvance = onAutoAdvance,
                                    onReview = {
                                        if (!Reveal.isReviewing) {
                                            Reveal.isReviewing = true
                                            reviewedPageIds[Reveal.pageId] = true
                                            autoPagerLockJob?.cancel()
                                            autoPagerLockJob = null
                                            pagerAutoLockProgress = null
                                            isPagerAutoLocked = false
                                            scope.launch {
                                                Reveal.closeProgress.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = tween(
                                                        durationMillis = motionDuration(
                                                            650,
                                                            reduceMotion
                                                        ),
                                                        easing = motionEasing(
                                                            reduceMotion
                                                        )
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
                        // Keep each profile at full page bounds so its background stays edge to edge.
                        // Apply adaptive margins to foreground content inside the individual screens.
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
                if (averageToggleResetDialogPage >= 0) {
                    AlertDialog(
                        onDismissRequest = { averageToggleResetDialogPage = -1 },
                        title = { Text("Reset?") },
                        text = { Text("This will remove your progress and reset the timer.") },
                        confirmButton = {
                            Button(
                                colors = SkinButtonColors(),
                                onClick = {
                                    val pageToReset = averageToggleResetDialogPage
                                    averageToggleResetDialogPage = -1
                                    resetPage(pageToReset)
                                    playSoundProfile(SoundProfiles.BUTTON)
                                },
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Text("Continue")
                            }
                        },
                        dismissButton = {
                            OutlinedButton(
                                colors = SkinButtonColors(SkinButtonVariant.OUTLINED),
                                onClick = {
                                    averageToggleResetDialogPage = -1
                                    playSoundProfile(SoundProfiles.BUTTON)
                                },
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Text("Cancel")
                            }
                        }
                    )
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
                                            durationMillis = motionDuration(
                                                700,
                                                reduceMotion
                                            ),
                                            easing = motionEasing(
                                                reduceMotion
                                            )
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
                                        durationMillis = motionDuration(
                                            700,
                                            reduceMotion
                                        ),
                                        easing = motionEasing(
                                            reduceMotion
                                        )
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
                                        durationMillis = motionDuration(
                                            700,
                                            reduceMotion
                                        ),
                                        easing = motionEasing(
                                            reduceMotion
                                        )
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
                                val expandedRect =
                                    centeredExpansionRect(
                                        canvasSize = size,
                                        progress = expansion,
                                        initialSizePx = 10.dp.toPx()
                                    )
                                val revealPath = Path().apply {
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
                    val onboardingBackdropColor = BackgroundColor
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                val exitProgress = onboardingOutroProgress.value
                                if (exitProgress <= 0f) {
                                    drawRect(onboardingBackdropColor)
                                } else {
                                    val backdropRect =
                                        centeredExpansionRect(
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
                                        motionDuration(
                                            420,
                                            reduceMotion
                                        ),
                                        easing = motionEasing(
                                            reduceMotion
                                        )
                                    )
                                ) { it } + fadeIn(
                                    tween(
                                        motionDuration(
                                            280,
                                            reduceMotion
                                        ),
                                        easing = motionEasing(
                                            reduceMotion
                                        )
                                    )
                                ) togetherWith slideOutHorizontally(
                                    animationSpec = tween(
                                        motionDuration(
                                            360,
                                            reduceMotion
                                        ),
                                        easing = motionEasing(
                                            reduceMotion
                                        )
                                    )
                                ) { -it / 4 } + fadeOut(
                                    tween(
                                        motionDuration(
                                            180,
                                            reduceMotion
                                        ),
                                        easing = motionEasing(
                                            reduceMotion
                                        )
                                    )
                                )
                            } else {
                                slideInHorizontally(
                                    animationSpec = tween(
                                        motionDuration(
                                            420,
                                            reduceMotion
                                        ),
                                        easing = motionEasing(
                                            reduceMotion
                                        )
                                    )
                                ) { -it / 4 } + fadeIn(
                                    tween(
                                        motionDuration(
                                            280,
                                            reduceMotion
                                        ),
                                        easing = motionEasing(
                                            reduceMotion
                                        )
                                    )
                                ) togetherWith slideOutHorizontally(
                                    animationSpec = tween(
                                        motionDuration(
                                            360,
                                            reduceMotion
                                        ),
                                        easing = motionEasing(
                                            reduceMotion
                                        )
                                    )
                                ) { it } + fadeOut(
                                    tween(
                                        motionDuration(
                                            180,
                                            reduceMotion
                                        ),
                                        easing = motionEasing(
                                            reduceMotion
                                        )
                                    )
                                )
                            }
                        },
                        label = "OnboardingStepTransition"
                    ) { flowPage ->
                        when (flowPage) {
                            OnboardingFlowPage.ACCOUNT_SETUP -> {
                                if (settings.disableLogin) {
                                    LaunchedEffect(flowPage) {
                                        onboardingFlowPage = OnboardingFlowPage.TUTORIAL
                                    }
                                } else OnboardingAccountSetup(
                                    reduceMotion = reduceMotion,
                                    onAccountSignedIn = ::handleAccountSignIn,
                                    onComplete = {
                                        onboardingFlowPage = OnboardingFlowPage.TUTORIAL
                                    },
                                    onSkip = { onboardingFlowPage = OnboardingFlowPage.TUTORIAL },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            val expansion = 1f - onboardingOutroProgress.value
                                            val expandedRect =
                                                centeredExpansionRect(
                                                    canvasSize = size,
                                                    progress = expansion,
                                                    initialSizePx = 10.dp.toPx()
                                                )
                                            val revealPath = Path().apply {
                                                addRoundRect(
                                                    RoundRect(
                                                        rect = expandedRect,
                                                        cornerRadius = CornerRadius(
                                                            24.dp.toPx(),
                                                            24.dp.toPx()
                                                        )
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
                                        onboardingFlowPage = OnboardingFlowPage.TUTORIAL
                                    },
                                    showLogin = !settings.disableLogin,
                                    onAccountSetup = {
                                        onboardingFlowPage = OnboardingFlowPage.ACCOUNT_SETUP
                                    },
                                    onSkip = ::finishOnboarding,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            val expansion = 1f - onboardingOutroProgress.value
                                            val expandedRect =
                                                centeredExpansionRect(
                                                    canvasSize = size,
                                                    progress = expansion,
                                                    initialSizePx = 10.dp.toPx()
                                                )
                                            val revealPath = Path().apply {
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
                                EntityGuideHost {
                                    OnboardingTutorial(
                                    reduceMotion = reduceMotion,
                                    rightHanded = rightHandedLayout,
                                    onToggleHandedness = { rightHandedLayout = !rightHandedLayout },
                                    onBackAtFirstPage = {
                                        onboardingFlowPage = OnboardingFlowPage.WELCOME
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
                                            val expandedRect =
                                                centeredExpansionRect(
                                                    canvasSize = size,
                                                    progress = 1f - onboardingOutroProgress.value,
                                                    initialSizePx = 10.dp.toPx()
                                                )
                                            val revealPath = Path().apply {
                                                addRoundRect(
                                                    RoundRect(
                                                        rect = expandedRect,
                                                        cornerRadius = CornerRadius(
                                                            24.dp.toPx(),
                                                            24.dp.toPx()
                                                        )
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
