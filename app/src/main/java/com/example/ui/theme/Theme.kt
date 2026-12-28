package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = SparkPurpleLight,
    onPrimary = SparkPurpleDeep,
    primaryContainer = SparkPurplePrimary,
    onPrimaryContainer = Color.White,
    secondary = SparkCyan,
    onSecondary = Color(0xFF002433),
    secondaryContainer = Color(0xFF003B52),
    onSecondaryContainer = Color(0xFFBDEEFF),
    tertiary = SparkGold,
    onTertiary = Color(0xFF332200),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    error = FeedbackWrong,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = SparkPurplePrimary,
    onPrimary = Color.White,
    primaryContainer = SparkPurpleContainer,
    onPrimaryContainer = SparkPurpleOnContainer,
    secondary = AnswerBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEBFF),
    onSecondaryContainer = Color(0xFF072B59),
    tertiary = SparkGold,
    onTertiary = Color(0xFF2B1C00),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    error = FeedbackWrong,
    onError = Color.White,
)

val QuizSparkShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun QuizSparkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = QuizSparkTypography,
        shapes = QuizSparkShapes,
        content = content,
    )
}
