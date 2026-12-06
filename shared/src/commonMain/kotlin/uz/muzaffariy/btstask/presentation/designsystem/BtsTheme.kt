package uz.muzaffariy.btstask.presentation.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val BtsColorScheme =
    lightColorScheme(
        primary = BtsColors.Primary,
        onPrimary = BtsColors.OnPrimary,
        background = BtsColors.Background,
        onBackground = BtsColors.TextPrimary,
        surface = BtsColors.Surface,
        onSurface = BtsColors.TextPrimary,
        onSurfaceVariant = BtsColors.TextSecondary,
        outlineVariant = BtsColors.Divider,
        error = BtsColors.Error,
        onError = BtsColors.OnError,
    )

/** App theme; light only, so it ignores the system dark mode on purpose. */
@Composable
internal fun BtsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BtsColorScheme,
        typography = BtsTypography,
        content = content,
    )
}
