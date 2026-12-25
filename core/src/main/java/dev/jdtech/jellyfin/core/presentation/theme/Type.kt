package dev.jdtech.jellyfin.core.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import dev.jdtech.jellyfin.core.R

private fun allo(opticalSize: Float) =
    FontFamily(
        listOf(300, 400, 500, 600, 700, 800).map { weight ->
            Font(
                R.font.allo_variable,
                weight = FontWeight(weight),
                variationSettings =
                    FontVariation.Settings(
                        FontVariation.weight(weight),
                        FontVariation.Setting("opsz", opticalSize),
                    ),
            )
        },
    )

val AlloText = allo(opticalSize = 14f)
val AlloDisplay = allo(opticalSize = 32f)

private fun TextStyle.display() = copy(fontFamily = AlloDisplay)

val AlloTypography =
    with(Typography()) {
        Typography(
            fontFamily = AlloText,
            displayLarge = displayLarge.display(),
            displayMedium = displayMedium.display(),
            displaySmall = displaySmall.display(),
            headlineLarge = headlineLarge.display(),
            headlineMedium = headlineMedium.display(),
            headlineSmall = headlineSmall.display(),
        )
    }
