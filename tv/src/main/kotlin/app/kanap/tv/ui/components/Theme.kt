package app.kanap.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalContentColor as LocalContentColorTv
import androidx.tv.material3.MaterialTheme as MaterialThemeTv
import androidx.tv.material3.Shapes as ShapesTv
import androidx.tv.material3.Typography as TypographyTv
import androidx.tv.material3.contentColorFor as contentColorForTv
import androidx.tv.material3.darkColorScheme as darkColorSchemeTv
import app.kanap.KanapBrand
import app.kit.theme.alloFamily

val Yellow = Color(0xFFF2C94C)

private val AlloText = alloFamily(opticalSize = 14f, rond = KanapBrand.rond)
private val AlloDisplay = alloFamily(opticalSize = 32f, rond = KanapBrand.rond)

private val darkSchemeTv =
    with(KanapBrand.dark) {
        darkColorSchemeTv(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            scrim = scrim,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            inversePrimary = inversePrimary,
        )
    }

@Composable
fun KanapTheme(content: @Composable BoxScope.() -> Unit) {
    MaterialTheme(colorScheme = KanapBrand.dark, typography = Typography, shapes = shapes) {
        MaterialThemeTv(colorScheme = darkSchemeTv, typography = TypographyTv, shapes = shapesTv) {
            CompositionLocalProvider(
                LocalContentColor provides contentColorFor(MaterialTheme.colorScheme.background),
                LocalContentColorTv provides
                    contentColorForTv(MaterialThemeTv.colorScheme.background),
            ) {
                Box(
                    modifier =
                        Modifier.background(
                            Brush.linearGradient(listOf(Color.Black, Color(0xFF21100C))),
                        ),
                ) {
                    content()
                }
            }
        }
    }
}

val shapes = Shapes(extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(10.dp))

val shapesTv = ShapesTv(extraSmall = shapes.extraSmall, small = shapes.small)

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
