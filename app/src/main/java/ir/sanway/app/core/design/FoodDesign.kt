package ir.sanway.app.core.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight

/** Food-specific tokens; the shared app theme and user theme selection remain intact. */
internal object FoodDesign {
    val venuePhoto = 76.dp
    val dishPhoto = 68.dp
    val ownerDishPhoto = 56.dp
    val headerPhoto = 80.dp
    val touch = 48.dp
    val icon = 22.dp
    val smallIcon = 16.dp
    val mark = 34.dp
    val searchMinHeight = 52.dp
    val statusDot = 7.dp
    val statMinHeight = 64.dp
    val skeletonShort = 100.dp
    val skeletonLong = 154.dp
    val skeletonLine = 12.dp
    val skeletonCount = 4
    val lightGreen = Color(0xFF186B45)
    val darkGreen = Color(0xFF8CDBAE)
    val lightBg = Color(0xFFFCFBFE)
    val darkBg = Color(0xFF141218)
    val lightSurface = Color(0xFFF2EFF6)
    val darkSurface = Color(0xFF211E28)
    val lightOutline = Color(0xFFE7E2ED)
    val darkOutline = Color(0xFF38333F)
    val lightMuted = Color(0xFF635D70)
    val darkMuted = Color(0xFFBDB5C8)
    val darkText = Color(0xFFEFEAF5)
    val darkAccent = Color(0xFFC5A2FF)
    val darkSegment = Color(0xFF8700DC)
    val darkTint = Color(0xFF302445)
    val lightTint = Color(0xFFF0E7FF)
}

@Composable
internal fun FoodTheme(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    MaterialTheme(
        colorScheme = if (dark) colors.copy(
            background = FoodDesign.darkBg, onBackground = FoodDesign.darkText,
            surface = FoodDesign.darkBg, onSurface = FoodDesign.darkText,
            surfaceVariant = FoodDesign.darkSurface, onSurfaceVariant = FoodDesign.darkMuted,
            primary = FoodDesign.darkAccent, primaryContainer = FoodDesign.darkTint,
            onPrimaryContainer = FoodDesign.darkText, outlineVariant = FoodDesign.darkOutline,
            secondaryContainer = FoodDesign.darkTint, onSecondaryContainer = FoodDesign.darkText
        ) else colors.copy(
            background = FoodDesign.lightBg, onBackground = BrandCharcoal,
            surface = FoodDesign.lightBg, onSurface = BrandCharcoal,
            surfaceVariant = FoodDesign.lightSurface, onSurfaceVariant = FoodDesign.lightMuted,
            primaryContainer = FoodDesign.lightTint, onPrimaryContainer = BrandCharcoal,
            outlineVariant = FoodDesign.lightOutline,
            secondaryContainer = FoodDesign.lightTint, onSecondaryContainer = BrandCharcoal
        ),
        typography = MaterialTheme.typography.copy(
            titleLarge = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            titleMedium = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        ),
        shapes = MaterialTheme.shapes,
        content = content
    )
}
