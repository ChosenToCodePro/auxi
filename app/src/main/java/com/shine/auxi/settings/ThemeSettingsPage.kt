package com.shine.auxi.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.BlockRole
import com.shine.auxi.MathItemSource
import com.shine.auxi.NumberList
import com.shine.auxi.OperationList
import com.shine.auxi.ScoreLibrary
import com.shine.auxi.VisualState
import com.shine.auxi.screens.EntityContainer
import com.shine.auxi.screens.EntityGuideHost
import com.shine.auxi.skins.SkinRegistry
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.OnSurfaceColor
import com.shine.auxi.ui.theme.OutlineColor
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private val ThemeOptions = listOf("MaterialDesign" to "Default", "RubyDung" to "RubyDung")

@Composable
fun ThemeSettingsPage(settingsConfig: SettingsConfig) {
    val settings by settingsConfig.current.collectAsState()
    val selectedTheme = ThemeOptions.firstOrNull { it.first == settings.auxiTheme }
        ?: ThemeOptions.first()
    var menuExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        ThemePreviewWindow(themeId = selectedTheme.first)
        ThemeChoiceCard(
            selectedTheme = selectedTheme.second,
            expanded = menuExpanded,
            onExpandedChange = { menuExpanded = it },
            onThemeSelected = { id ->
                settingsConfig.update { it.copy(auxiTheme = id) }
                menuExpanded = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeChoiceCard(
    selectedTheme: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onThemeSelected: (String) -> Unit
) {
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange
    ) {
        SettingsOptionCard(
            icon = Icons.Default.Palette,
            title = "Current Theme Applied",
            subtitle = selectedTheme,
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            trailingContent = {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Choose theme",
                    tint = OnSurfaceColor
                )
            }
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            ThemeOptions.forEach { (id, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = { onThemeSelected(id) }
                )
            }
        }
    }
}

@Composable
private fun ThemePreviewWindow(themeId: String) {
    val activeTheme = remember(themeId) { SkinRegistry.resolve(themeId) }
    val operations = OperationList
    var operationIndex by remember { mutableIntStateOf(0) }
    val operationState = rememberLazyListState()

    LaunchedEffect(operations) {
        while (true) {
            delay(1_000L.milliseconds)
            operationIndex = (operationIndex + 1) % operations.size
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(238.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, OutlineColor, RoundedCornerShape(22.dp))
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(22.dp))
                .background(BackgroundColor)
        )
        EntityGuideHost {
            Box(Modifier.fillMaxSize()) {
                activeTheme.DrawBackground(
                    state = VisualState(Role = BlockRole.APPBG, ActiveIndex = 0),
                    modifier = Modifier.matchParentSize().clip(RoundedCornerShape(22.dp))
                )
                val score17 = ScoreLibrary.firstOrNull { it.Value == "17" }
                    ?: MathItemSource("17", "17")
                Box(Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 6.dp)) {
                    EntityContainer(
                        Items = ScoreLibrary,
                        TargetItem = score17,
                        Role = BlockRole.SCORE,
                            ActiveTheme = activeTheme,
                        Width = 64.dp,
                        Height = 42.dp,
                        ItemHeight = 36.dp,
                        VertScrollEnabled = false,
                        TouchInput = false,
                        PlayInitialRoll = false,
                        ValueShift = {},
                        TextSize = 26.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 52.dp, y = (-36).dp)
                ) {
                    EntityContainer(
                        Items = NumberList,
                        TargetItem = NumberList.first { it.Value == "9" },
                        Role = BlockRole.XNUMBER,
                        ActiveTheme = activeTheme,
                        Width = 156.dp,
                        Height = 200.dp,
                        ItemHeight = 96.dp,
                        BackgroundSlot = { visualState ->
                            activeTheme.DrawBackground(
                                state = visualState,
                                modifier = Modifier.requiredSize(200.dp)
                            )
                        },
                        VertScrollEnabled = true,
                        TouchInput = true,
                        TextSize = 68.sp,
                        PlayInitialRoll = false,
                        ValueShift = {}
                    )
                }
                Box(Modifier.matchParentSize().clipToBounds()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = (-38).dp, y = 34.dp)
                    ) {
                        EntityContainer(
                            Items = operations,
                            TargetItem = operations[operationIndex],
                            Role = BlockRole.OPERATION,
                            ActiveTheme = activeTheme,
                            Width = 196.dp,
                            Height = 168.dp,
                            ItemHeight = 80.dp,
                            State = operationState,
                            BackgroundSlot = { visualState ->
                                val rotationTicks =
                                    visualState.RotationTicks ?: visualState.ActiveIndex
                                if (activeTheme.id == "RubyDung") {
                                    activeTheme.DrawBackground(
                                        state = visualState.copy(
                                            Role = BlockRole.SHAPECOERCED,
                                            RotationTicks = rotationTicks
                                        ),
                                        modifier = Modifier.size(196.dp)
                                    )
                                } else {
                                    activeTheme.DrawOperationShapeBackground(
                                        operationValue = visualState.Value.orEmpty(),
                                        rotationTicks = rotationTicks,
                                        modifier = Modifier.size(196.dp)
                                    )
                                }
                            },
                            VertScrollEnabled = true,
                            TouchInput = false,
                            PlayInitialRoll = false,
                            AnimateTargetChanges = true,
                            TargetChangeDirection = 1,
                            TextSize = 72.sp,
                            ValueShift = {}
                        )
                    }
                }
            }
        }
    }
}
