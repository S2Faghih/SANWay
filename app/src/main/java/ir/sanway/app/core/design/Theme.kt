package ir.sanway.app.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = BrandPurple, onPrimary = BrandWhite,
    primaryContainer = BrandLavender, onPrimaryContainer = BrandCharcoal,
    secondary = LightMuted, onSecondary = BrandWhite,
    background = LightBackground, onBackground = BrandCharcoal,
    surface = BrandWhite, onSurface = BrandCharcoal,
    surfaceVariant = LightSurface, onSurfaceVariant = LightMuted
)
private val DarkColors = darkColorScheme(
    primary = DarkPrimary, onPrimary = DarkOnPrimary,
    primaryContainer = DarkOnPrimary, onPrimaryContainer = BrandLavender,
    secondary = BrandLavender, onSecondary = DarkOnPrimary,
    background = DarkBackground, onBackground = DarkOnSurface,
    surface = DarkSurface, onSurface = DarkOnSurface,
    surfaceVariant = DarkSurface, onSurfaceVariant = DarkOnSurface
)

@Composable
fun SANWayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = SANWayTypography,
        shapes = SANWayShapes,
        content = content
    )
}
