package com.shine.auxi.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.BlockRole
import com.shine.auxi.VisualState
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.OnSurfaceVariantColor
import com.shine.auxi.ui.theme.TextColor

@Composable
fun AboutAuxiliaryEntry(
    shape: RoundedCornerShape,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    SettingsOptionCard(
        icon = Icons.Default.Settings,
        title = "About Auxiliary",
        subtitle = "About this app",
        shape = shape,
        selected = selected,
        onClick = onClick,
        leadingContent = {
            AuxiliaryNumberWheel(
                modifier = Modifier.size(40.dp),
                textSize = 16.sp
            )
        }
    )
}

@Composable
fun AboutAuxiliaryPage(
    developerOptionsRevealed: Boolean,
    onRevealDeveloperOptions: () -> Unit
) {
    val Context = LocalContext.current
    val VersionName = remember(Context) {
        runCatching {
            Context.packageManager.getPackageInfo(Context.packageName, 0).versionName
        }.getOrNull() ?: "Unknown"
    }
    var VersionTapCount by remember { mutableIntStateOf(0) }
    var DeveloperOptionsToast by remember { mutableStateOf<Toast?>(null) }
    fun showDeveloperOptionsToast(message: String) {
        val toast = DeveloperOptionsToast
            ?: Toast.makeText(Context, message, Toast.LENGTH_SHORT).also {
                DeveloperOptionsToast = it
            }
        toast.setText(message)
        toast.duration = Toast.LENGTH_SHORT
        toast.show()
    }
    DisposableEffect(Unit) {
        onDispose { DeveloperOptionsToast?.cancel() }
    }
    LaunchedEffect(developerOptionsRevealed) {
        if (developerOptionsRevealed) VersionTapCount = 0
    }

    Spacer(modifier = Modifier.height(28.dp))
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        AuxiliaryNumberWheel(
            modifier = Modifier.size(112.dp),
            textSize = 44.sp
        )
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = "Auxiliary",
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.displaySmall,
        color = TextColor
    )
    Spacer(modifier = Modifier.height(24.dp))
    Text(
        text = "ver. $VersionName",
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .clickable {
                if (!developerOptionsRevealed) {
                    VersionTapCount = (VersionTapCount + 1).coerceAtMost(10)
                    when {
                        VersionTapCount == 5 -> showDeveloperOptionsToast(
                            "5 more taps to show Developer options"
                        )
                        VersionTapCount in 6..9 -> showDeveloperOptionsToast(
                            "${10 - VersionTapCount} taps left"
                        )
                        VersionTapCount == 10 -> {
                            onRevealDeveloperOptions()
                            showDeveloperOptionsToast("Developer options enabled")
                        }
                    }
                }
            }
            .padding(vertical = 12.dp),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelMedium,
        color = OnSurfaceVariantColor
    )
}

@Composable
private fun AuxiliaryNumberWheel(
    modifier: Modifier = Modifier,
    textSize: androidx.compose.ui.unit.TextUnit
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        LocalAuxiSkin.current.DrawBackground(
            state = VisualState(Role = BlockRole.NUMBER, ActiveIndex = 0),
            modifier = Modifier.fillMaxSize()
        )
        Text(
            text = "9",
            fontSize = textSize,
            color = BackgroundColor
        )
    }
}
