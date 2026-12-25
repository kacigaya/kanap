package dev.jdtech.jellyfin.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Typography as TypographyTv
import dev.jdtech.jellyfin.core.presentation.theme.AlloDisplay
import dev.jdtech.jellyfin.core.presentation.theme.AlloText

val Typography =
    Typography(
        fontFamily = AlloText,
        displayMedium =
            TextStyle(fontFamily = AlloDisplay, fontWeight = FontWeight.Bold, fontSize = 48.sp),
        headlineMedium =
            TextStyle(fontFamily = AlloDisplay, fontWeight = FontWeight.Medium, fontSize = 24.sp),
        titleMedium =
            TextStyle(fontFamily = AlloText, fontWeight = FontWeight.Medium, fontSize = 16.sp),
        titleSmall =
            TextStyle(fontFamily = AlloText, fontWeight = FontWeight.Medium, fontSize = 14.sp),
        bodyMedium =
            TextStyle(fontFamily = AlloText, fontWeight = FontWeight.Normal, fontSize = 14.sp),
        labelMedium =
            TextStyle(fontFamily = AlloText, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    )

val TypographyTv =
    with(TypographyTv()) {
        TypographyTv(
            displayLarge = displayLarge.copy(fontFamily = AlloDisplay),
            displayMedium = Typography.displayMedium,
            displaySmall = displaySmall.copy(fontFamily = AlloDisplay),
            headlineLarge = headlineLarge.copy(fontFamily = AlloDisplay),
            headlineMedium = Typography.headlineMedium,
            headlineSmall = headlineSmall.copy(fontFamily = AlloDisplay),
            titleLarge = titleLarge.copy(fontFamily = AlloText),
            titleMedium = Typography.titleMedium,
            titleSmall = Typography.titleSmall,
            bodyLarge = bodyLarge.copy(fontFamily = AlloText),
            bodyMedium = Typography.bodyMedium,
            bodySmall = bodySmall.copy(fontFamily = AlloText),
            labelLarge = labelLarge.copy(fontFamily = AlloText),
            labelMedium = Typography.labelMedium,
            labelSmall = labelSmall.copy(fontFamily = AlloText),
        )
    }
