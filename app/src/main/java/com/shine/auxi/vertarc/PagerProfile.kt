package com.shine.auxi.vertarc

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.shine.auxi.ProfileAnimatedSection
import com.shine.auxi.ProfileMorphButton
import com.shine.auxi.ProfileStat
import com.shine.auxi.R
import com.shine.auxi.SoundProfiles
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.remote.AuthManager
import com.shine.auxi.remote.MaskEmail
import com.shine.auxi.remote.Receive
import com.shine.auxi.remote.Send
import com.shine.auxi.remote.awaitValidatedInternet
import com.shine.auxi.remote.hasValidatedInternet
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.settings.ScoreStorage
import com.shine.auxi.settings.groupedSettingsShape
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinIconButtonColors
import com.shine.auxi.ui.theme.ErrorColor
import com.shine.auxi.ui.theme.OnSurfaceVariantColor
import com.shine.auxi.ui.theme.Primary
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

private enum class ProfileView {
    HOME,
    SIGN_IN,
    SIGN_UP,
    ACCOUNTS
}

private class NicknameSyncRequiredException : Exception()
@Composable
internal fun ProfileAccountCard(
    currentPoints: Float,
    lifetimePoints: Float,
    onSettingsClick: () -> Unit,
    onDismiss: () -> Unit,
    onSignedIn: suspend () -> Unit,
    onSignedOut: suspend () -> Unit,
    scope: CoroutineScope,
    nicknameSyncJob: MutableState<Job?>,
    online: Boolean,
    compactLandscape: Boolean = false,
    disableLogin: Boolean = true
) {
    val playSoundProfile = LocalSoundProfilePlayer.current
    val context = LocalContext.current
    var view by remember { mutableStateOf(ProfileView.HOME) }
    var signedIn by remember {
        mutableStateOf(AuthManager.IsSignedIn())
    }
    LaunchedEffect(disableLogin) {
        if (disableLogin) view = ProfileView.HOME
    }
    var profileWasOffline by remember { mutableStateOf(!online) }
    val nicknamePreferences = remember {
        context.getSharedPreferences("auxiliary_profile", android.content.Context.MODE_PRIVATE)
    }
    fun pendingNicknameKey(userId: String) = "pending_nickname_$userId"
    fun accountNicknameKey(userId: String) = "account_nickname_$userId"
    fun nicknameRetryCountKey(userId: String) = "nickname_retry_count_$userId"
    fun nicknameRetryAtKey(userId: String) = "nickname_retry_at_$userId"
    var busy by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    val passwordState = rememberTextFieldState()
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
        val lastSuccessfulSyncAt = nicknamePreferences.getLong(
            "nickname_last_successful_sync_$userId", 0L
        )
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
        return lastSuccessfulSyncAt > 0L &&
                System.currentTimeMillis() - lastSuccessfulSyncAt < 20 * 60 * 1000L || try {
            val profile = withContext(Dispatchers.IO) {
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
                putLong("nickname_last_successful_sync_$userId", System.currentTimeMillis())
                remove("nickname")
            }
            true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            nicknamePreferences.edit { remove("nickname_last_successful_sync_$userId") }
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
                        delay((RetryAtMillis - System.currentTimeMillis()).milliseconds)
                    }
                    if (FailedRetries >= 3) {
                        FailedRetries = 0
                        nicknamePreferences.edit {
                            remove(RetryCountKey)
                            remove(RetryAtKey)
                        }
                    } else if (RetryAtMillis > 0L) {
                        nicknamePreferences.edit { remove(RetryAtKey) }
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
                            putLong(
                                "nickname_last_successful_sync_$userId",
                                System.currentTimeMillis()
                            )
                            remove(PendingKey)
                            remove(RetryCountKey)
                            remove(RetryAtKey)
                        }
                        status = "Nickname saved."
                        return@launch
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        nicknamePreferences.edit {
                            remove("nickname_last_successful_sync_$userId")
                        }
                        busy = false
                        NicknameRetryWaiting = true
                        val WaitMillis = run {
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
                        }
                        delay(WaitMillis.milliseconds)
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
    LaunchedEffect(online, signedIn) {
        val userId = AuthManager.UserId()
        if (!online) {
            profileWasOffline = true
            if (userId != null) {
                nicknamePreferences.edit {
                    remove("nickname_last_successful_sync_$userId")
                }
            }
        } else if (profileWasOffline && signedIn) {
            profileWasOffline = false
            loadOrResumeAccountNickname()
        }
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
                putLong(
                    "nickname_last_successful_sync_$userId",
                    System.currentTimeMillis()
                )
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
            nicknamePreferences.edit {
                remove("nickname_last_successful_sync_$userId")
            }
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
                val nicknameLoaded = !completedSignIn || loadOrResumeAccountNickname()
                val nicknameReady = nicknameLoaded && !NicknameHasPendingSync
                if (nicknameReady) status = successMessage
                if (signedIn) {
                    rememberEmail(email)
                    passwordState.clearText()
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
            .padding(vertical = if (compactLandscape) 2.dp else 5.dp),
        shape = RoundedCornerShape(if (compactLandscape) 22.dp else 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compactLandscape) 14.dp else 24.dp, vertical = if (compactLandscape) 10.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 2.dp else 5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.weight(1f))
                IconButton(
                    colors = SkinIconButtonColors(filled = false),
                    onClick = { playSoundProfile(SoundProfiles.BUTTON); onDismiss() },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close profile"
                    )
                }
            }
            if (!disableLogin) {
                Icon(
                    painter = painterResource(R.drawable.account_circle),
                    contentDescription = "Profile avatar",
                    modifier = Modifier.size(if (compactLandscape) 48.dp else 64.dp)
                )
            }
            ProfileAnimatedSection(Visible = view == ProfileView.HOME && !disableLogin) {
                AnimatedVisibility(
                    visible = IsEditingNickname,
                    enter = fadeIn(
                        tween(
                            motionDuration(
                                180,
                                LocalReduceMotion.current
                            ),
                            easing = motionEasing(
                                LocalReduceMotion.current
                            )
                        )
                    ) +
                            expandVertically(
                                tween(
                                    motionDuration(
                                        220,
                                        LocalReduceMotion.current
                                    ),
                                    easing = motionEasing(
                                        LocalReduceMotion.current
                                    )
                                )
                            ),
                    exit = fadeOut(
                        tween(
                            motionDuration(
                                120,
                                LocalReduceMotion.current
                            ),
                            easing = motionEasing(
                                LocalReduceMotion.current
                            )
                        )
                    ) +
                            shrinkVertically(
                                tween(
                                    motionDuration(
                                        180,
                                        LocalReduceMotion.current
                                    ),
                                    easing = motionEasing(
                                        LocalReduceMotion.current
                                    )
                                )
                            )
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
                                    !signedIn -> OnSurfaceVariantColor
                                    NicknameHasPendingSync || !NicknameSynced -> ErrorColor
                                    else -> Primary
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
                    enter = fadeIn(
                        tween(
                            motionDuration(
                                180,
                                LocalReduceMotion.current
                            ),
                            easing = motionEasing(
                                LocalReduceMotion.current
                            )
                        )
                    ) +
                            expandVertically(
                                tween(
                                    motionDuration(
                                        220,
                                        LocalReduceMotion.current
                                    ),
                                    easing = motionEasing(
                                        LocalReduceMotion.current
                                    )
                                )
                            ),
                    exit = fadeOut(
                        tween(
                            motionDuration(
                                120,
                                LocalReduceMotion.current
                            ),
                            easing = motionEasing(
                                LocalReduceMotion.current
                            )
                        )
                    ) +
                            shrinkVertically(
                                tween(
                                    motionDuration(
                                        180,
                                        LocalReduceMotion.current
                                    ),
                                    easing = motionEasing(
                                        LocalReduceMotion.current
                                    )
                                )
                            )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.clickable(enabled = false) {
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
                                !signedIn -> OnSurfaceVariantColor
                                NicknameHasPendingSync || !NicknameSynced -> ErrorColor
                                else -> Primary
                            }
                        )
                    }
                }
            }
            ProfileAnimatedSection(Visible = view != ProfileView.HOME && !disableLogin) {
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
                if (!disableLogin) {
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
                    horizontalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 12.dp),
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
                        Enabled = false,
                        OnClick = {
                            status = ""
                            view = ProfileView.SIGN_IN
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (compactLandscape) 46.dp else 60.dp),
                        Outlined = false,
                        ButtonShape = groupedSettingsShape(0, 3),
                        MorphShape = false,
                        PressedNeighborOffsetY = if (IsCreateAccountActionPressed) (-3).dp else 0.dp,
                        OnPressedChange = { IsSignInActionPressed = it }
                    )
                    ProfileMorphButton(
                        Label = "Create account",
                        Enabled = false,
                        OnClick = {
                            status = ""
                            view = ProfileView.SIGN_UP
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = if (compactLandscape) 46.dp else 60.dp),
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
                        Enabled = false,
                        Outlined = true,
                        modifier = Modifier.fillMaxWidth().heightIn(min = if (compactLandscape) 46.dp else 60.dp),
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
                }
                ProfileMorphButton(
                    Label = "General Settings",
                    OnClick = onSettingsClick,
                    Outlined = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (compactLandscape) 46.dp else 60.dp),
                    ButtonShape = if (disableLogin) groupedSettingsShape(0, 1)
                    else groupedSettingsShape(if (signedIn) 1 else 2, if (signedIn) 2 else 3),
                    MorphShape = false,
                    PressedNeighborOffsetY = if (disableLogin) 0.dp else if (signedIn) {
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
                OutlinedSecureTextField(
                    state = passwordState,
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth()
                )
                ProfileMorphButton(
                    Label = if (busy) "Please wait..."
                    else if (view == ProfileView.SIGN_IN) "Sign in" else "Create account",
                    Enabled = !busy &&
                            email.isNotBlank() &&
                            passwordState.text.isNotBlank(),
                    Outlined = false,
                    modifier = Modifier.fillMaxWidth(),
                    OnClick = {
                        if (view == ProfileView.SIGN_IN) {
                            runAuth(
                                action = {
                                    AuthManager.SignIn(email, passwordState.text.toString())
                                },
                                successMessage = "Signed in.",
                                dismissOnSuccess = true
                            )
                        } else {
                            runAuth(
                                action = {
                                    AuthManager.SignUp(email, passwordState.text.toString())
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
            ProfileAnimatedSection(Visible = view == ProfileView.ACCOUNTS && !disableLogin) {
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
                            passwordState.clearText()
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
                visible = busy && !disableLogin,
                enter = fadeIn(tween(
                    motionDuration(
                        120,
                        LocalReduceMotion.current
                    ), easing = motionEasing(LocalReduceMotion.current)
                )),
                exit = fadeOut(tween(
                    motionDuration(
                        100,
                        LocalReduceMotion.current
                    ), easing = motionEasing(LocalReduceMotion.current)
                ))
            ) {
                CircularProgressIndicator()
            }
            AnimatedVisibility(
                visible = status.isNotBlank() && !disableLogin,
                enter = fadeIn(tween(
                    motionDuration(
                        180,
                        LocalReduceMotion.current
                    ), easing = motionEasing(LocalReduceMotion.current)
                )) +
                    expandVertically(tween(
                        motionDuration(
                            220,
                            LocalReduceMotion.current
                        ), easing = motionEasing(LocalReduceMotion.current)
                    )),
                exit = fadeOut(tween(
                    motionDuration(
                        120,
                        LocalReduceMotion.current
                    ), easing = motionEasing(LocalReduceMotion.current)
                )) +
                    shrinkVertically(tween(
                        motionDuration(
                            160,
                            LocalReduceMotion.current
                        ), easing = motionEasing(LocalReduceMotion.current)
                    ))
            ) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

