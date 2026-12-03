package com.shine.auxi.onboard
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.shine.auxi.SoundProfiles
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.remote.AuthManager
import com.shine.auxi.remote.Receive
import com.shine.auxi.remote.Send
import com.shine.auxi.settings.groupedSettingsShape
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinButtonColors
import com.shine.auxi.skins.SkinButtonVariant
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.ErrorColor
import com.shine.auxi.ui.theme.OnPrimaryColor
import com.shine.auxi.ui.theme.OnSurfaceVariantColor
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun OnboardingAccountSetup(
    reduceMotion: Boolean,
    onAccountSignedIn: suspend () -> Unit,
    onComplete: () -> Unit,
    onSkip: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val View = LocalView.current
    val scope = rememberCoroutineScope()
    DisposableEffect(View) {
        val Window = View.context.findActivity()?.window
        val OriginalSoftInputMode = Window?.attributes?.softInputMode
        if (OriginalSoftInputMode != null) {
            Window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        }
        onDispose {
            if (Window != null && OriginalSoftInputMode != null) {
                Window.setSoftInputMode(OriginalSoftInputMode)
            }
        }
    }
    var email by remember { mutableStateOf("") }
    val passwordState = rememberTextFieldState()
    var nickname by remember { mutableStateOf("") }
    var isCreatingAccount by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var IsSignInPressed by remember { mutableStateOf(false) }
    var IsSignUpPressed by remember { mutableStateOf(false) }
    var IsLaterPressed by remember { mutableStateOf(false) }
    val SignInShape = groupedSettingsShape(0, 3)
    val SignUpShape = groupedSettingsShape(1, 3)
    val LaterShape = groupedSettingsShape(2, 3)

    suspend fun finishAccountSetup(nicknameToSync: String) {
        val userId = AuthManager.UserId()
            ?: error("The account session could not be started.")
        val preferences = context.getSharedPreferences(
            "auxiliary_profile",
            Context.MODE_PRIVATE
        )
        val pendingKey = "pending_nickname_$userId"
        val accountKey = "account_nickname_$userId"
        val retryCountKey = "nickname_retry_count_$userId"
        val retryAtKey = "nickname_retry_at_$userId"
        if (nicknameToSync.isNotBlank()) {
            preferences.edit {
                putString(pendingKey, nicknameToSync)
                remove(retryCountKey)
                remove(retryAtKey)
            }
        }
        var nicknameSynced = nicknameToSync.isBlank()
        try {
            val resolvedNickname = withContext(Dispatchers.IO) {
                Receive.initializeGachaProgress()
                if (nicknameToSync.isNotBlank()) {
                    Send.updateAccountNickname(nicknameToSync).nickname
                } else {
                    Receive.accountNickname().nickname
                }
            }
            preferences.edit {
                putString(
                    accountKey,
                    resolvedNickname.takeIf { it.isNotBlank() } ?: "Your Account"
                )
                if (nicknameToSync.isNotBlank()) {
                    remove(pendingKey)
                    remove(retryCountKey)
                    remove(retryAtKey)
                }
                remove("nickname")
            }
            nicknameSynced = true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // Keep a pending nickname for the profile card's passive sync.
        }
        onAccountSignedIn()
        status = if (nicknameSynced) {
            "Signed in."
        } else {
            "Signed in. Your nickname will sync when online."
        }
        onComplete()
    }

    val skipNickname = {
        val cleanNickname = nickname.trim().take(32)
        val preferences = context.getSharedPreferences(
            "auxiliary_profile",
            Context.MODE_PRIVATE
        )
        preferences.edit {
            if (cleanNickname.isBlank() || cleanNickname == "Your Account") remove("nickname")
            else putString("nickname", cleanNickname)
        }
        onSkip(cleanNickname)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 210.dp)
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isCreatingAccount) "Create account" else "Sign in",
                style = MaterialTheme.typography.displaySmall,
                color = TextColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isCreatingAccount) {
                    "Create an account to link your progress and nickname."
                } else {
                    "Sign in to link your progress and nickname to your account."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = OnSurfaceVariantColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedSecureTextField(
                state = passwordState,
                label = { Text("Password") },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            )
            AnimatedVisibility(visible = isCreatingAccount) {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it.take(32) },
                    label = { Text("Nickname") },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (status.isNotBlank()) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (busy) OnSurfaceVariantColor
                    else ErrorColor,
                    textAlign = TextAlign.Center
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OnboardingAccountMorphButton(
                onClick = {
                    scope.launch {
                        busy = true
                        status = "Signing in…"
                        try {
                            AuthManager.SignIn(email, passwordState.text.toString())
                            finishAccountSetup(nicknameToSync = "")
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            val message = error.message.orEmpty()
                            status = if (
                                message.contains("invalid login credentials", ignoreCase = true) ||
                                message.contains("invalid credentials", ignoreCase = true)
                            ) {
                                "The email or password is incorrect. Please try again."
                            } else {
                                "We couldn't sign you in. Check your details and try again."
                            }
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy && email.isNotBlank() && passwordState.text.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                shape = SignInShape,
                outlined = false,
                reduceMotion = reduceMotion,
                pressedNeighborOffsetY = when {
                    IsSignUpPressed || IsLaterPressed -> (-3).dp
                    else -> 0.dp
                },
                onPressedChange = { IsSignInPressed = it }
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = OnPrimaryColor
                    )
                } else {
                    Text("Sign in")
                }
            }
            OnboardingAccountMorphButton(
                onClick = {
                    if (!isCreatingAccount) {
                        isCreatingAccount = true
                        status = ""
                    } else {
                        scope.launch {
                            busy = true
                            status = "Creating account…"
                            try {
                                AuthManager.SignUp(email, passwordState.text.toString())
                                if (!AuthManager.IsSignedIn()) {
                                    status = "Account created. Check your email to confirm it, then sign in."
                                    isCreatingAccount = false
                                    return@launch
                                }
                                finishAccountSetup(nickname.trim().take(32))
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                status = "We couldn't create the account. Check your details and try again."
                            } finally {
                                busy = false
                            }
                        }
                    }
                },
                enabled = !busy && (
                    !isCreatingAccount || (email.isNotBlank() && passwordState.text.isNotBlank())
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                shape = SignUpShape,
                outlined = true,
                reduceMotion = reduceMotion,
                pressedNeighborOffsetY = when {
                    IsSignInPressed -> 3.dp
                    IsLaterPressed -> (-3).dp
                    else -> 0.dp
                },
                onPressedChange = { IsSignUpPressed = it }
            ) {
                Text(if (isCreatingAccount) "Create account" else "Sign up")
            }
            OnboardingAccountMorphButton(
                onClick = skipNickname,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                shape = LaterShape,
                outlined = true,
                reduceMotion = reduceMotion,
                pressedNeighborOffsetY = when {
                    IsSignInPressed || IsSignUpPressed -> 3.dp
                    else -> 0.dp
                },
                onPressedChange = { IsLaterPressed = it }
            ) {
                Text("I’ll log in later.")
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun LegacyOnboardingAccountMorphButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
    shape: Shape,
    outlined: Boolean,
    reduceMotion: Boolean,
    pressedNeighborOffsetY: Dp,
    onPressedChange: (Boolean) -> Unit,
    content: @Composable RowScope.() -> Unit
) {
    val Interaction = remember { MutableInteractionSource() }
    val IsPressed by Interaction.collectIsPressedAsState()
    val NeighborOffset by animateDpAsState(
        targetValue = pressedNeighborOffsetY,
        animationSpec = tween(
            durationMillis = motionDuration(110, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "OnboardingAccountButtonNeighborPush"
    )
    LaunchedEffect(IsPressed) { onPressedChange(IsPressed) }
    val AnimatedModifier = modifier.graphicsLayer {
        translationY = NeighborOffset.toPx()
    }
    if (outlined) {
        OutlinedButton(
            colors = SkinButtonColors(SkinButtonVariant.OUTLINED),
            onClick = onClick,
            enabled = enabled,
            modifier = AnimatedModifier,
            shape = shape,
            interactionSource = Interaction,
            content = content
        )
    } else {
        Button(
            colors = SkinButtonColors(),
            onClick = onClick,
            enabled = enabled,
            modifier = AnimatedModifier,
            shape = shape,
            interactionSource = Interaction,
            content = content
        )
    }
}
@Composable
private fun OnboardingAccountMorphButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
    shape: Shape,
    outlined: Boolean,
    reduceMotion: Boolean,
    pressedNeighborOffsetY: Dp,
    onPressedChange: (Boolean) -> Unit,
    content: @Composable RowScope.() -> Unit
) {
    val playSound = LocalSoundProfilePlayer.current
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val neighborOffset by animateDpAsState(
        targetValue = pressedNeighborOffsetY,
        animationSpec = tween(
            durationMillis = motionDuration(110, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "OnboardingAccountButtonNeighborPush"
    )
    LaunchedEffect(isPressed) { onPressedChange(isPressed) }
    val buttonShapes = ButtonDefaults.shapes(shape = shape)
    val buttonModifier = modifier.graphicsLayer { translationY = neighborOffset.toPx() }
    if (outlined) {
        OutlinedButton(
            colors = SkinButtonColors(SkinButtonVariant.OUTLINED),
            onClick = { playSound(SoundProfiles.BUTTON); onClick() },
            enabled = enabled,
            modifier = buttonModifier,
            shapes = buttonShapes,
            interactionSource = interaction,
            content = content
        )
    } else {
        Button(
            colors = SkinButtonColors(),
            onClick = { playSound(SoundProfiles.BUTTON); onClick() },
            enabled = enabled,
            modifier = buttonModifier,
            shapes = buttonShapes,
            interactionSource = interaction,
            content = content
        )
    }
}

