package com.shine.auxi.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
val TextColor : Color
    @Composable
    get() = MaterialTheme.colorScheme.onBackground
val PrimaryCont : Color
    @Composable
    get() = MaterialTheme.colorScheme.primaryContainer
val BackgroundColor : Color
    @Composable
    get() = MaterialTheme.colorScheme.background
val Primary : Color
    @Composable
    get() = MaterialTheme.colorScheme.primary
val SecCont: Color
    @Composable
    get() = MaterialTheme.colorScheme.secondaryContainer
val Secondary: Color
    @Composable
    get() = MaterialTheme.colorScheme.secondary
val Tertiary: Color
    @Composable
    get() = MaterialTheme.colorScheme.tertiary
val TertiaryCont: Color
    @Composable
    get() = MaterialTheme.colorScheme.tertiaryContainer
val OnPrimaryColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.onPrimary
val SurfaceColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.surface
val SurfaceVariantColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.surfaceVariant
val OnSurfaceColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.onSurface
val OnSurfaceVariantColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.onSurfaceVariant
val OnSecondaryContainerColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.onSecondaryContainer
val OnTertiaryContainerColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.onTertiaryContainer
val OutlineColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.outline
val ErrorColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.error
val IsAuxiDarkTheme: Boolean
    @Composable
    get() = BackgroundColor.luminance() < 0.5f
val JustWrong = Color(0xFFE86262)
val Correct = Color(0xFF78CE78)
val PerchColor = Color(0xFFF3B89B)
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)
