package com.shine.auxi.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.shine.auxi.R

@OptIn(ExperimentalTextApi::class)
private val GoogleSansFlexFamily = FontFamily(
    Font(
        resId = R.font.google_sans_flex_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400),
            FontVariation.opticalSizing(24.sp)
        )
    ),
    Font(
        resId = R.font.google_sans_flex_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(500),
            FontVariation.opticalSizing(24.sp)
        )
    ),
    Font(
        resId = R.font.google_sans_flex_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.opticalSizing(24.sp)
        )
    )
)

private val MaterialTypographyDefaults = Typography()

private fun TextStyle.withFontFamily(fontFamily: FontFamily): TextStyle =
    copy(fontFamily = fontFamily)

fun auxiTypography(useSystemFont: Boolean = false): Typography {
    val fontFamily = if (useSystemFont) FontFamily.Default else GoogleSansFlexFamily

    return Typography(
        displayLarge = MaterialTypographyDefaults.displayLarge.withFontFamily(fontFamily),
        displayMedium = MaterialTypographyDefaults.displayMedium.withFontFamily(fontFamily),
        displaySmall = MaterialTypographyDefaults.displaySmall.withFontFamily(fontFamily),
        headlineLarge = MaterialTypographyDefaults.headlineLarge.withFontFamily(fontFamily),
        headlineMedium = MaterialTypographyDefaults.headlineMedium.withFontFamily(fontFamily),
        headlineSmall = MaterialTypographyDefaults.headlineSmall.withFontFamily(fontFamily),
        titleLarge = MaterialTypographyDefaults.titleLarge.withFontFamily(fontFamily).copy(
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp
        ),
        titleMedium = MaterialTypographyDefaults.titleMedium.withFontFamily(fontFamily),
        titleSmall = MaterialTypographyDefaults.titleSmall.withFontFamily(fontFamily),
        bodyLarge = MaterialTypographyDefaults.bodyLarge.withFontFamily(fontFamily).copy(
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.5.sp
        ),
        bodyMedium = MaterialTypographyDefaults.bodyMedium.withFontFamily(fontFamily),
        bodySmall = MaterialTypographyDefaults.bodySmall.withFontFamily(fontFamily),
        labelLarge = MaterialTypographyDefaults.labelLarge.withFontFamily(fontFamily),
        labelMedium = MaterialTypographyDefaults.labelMedium.withFontFamily(fontFamily),
        labelSmall = MaterialTypographyDefaults.labelSmall.withFontFamily(fontFamily)
    )
}
