package uz.muzaffariy.btstask.presentation.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import uz.muzaffariy.btstask.presentation.designsystem.BtsDimens
import uz.muzaffariy.btstask.presentation.designsystem.BtsSpacing
import uz.muzaffariy.btstask.presentation.designsystem.BtsTopBarTitleStyle

/**
 * Title bar that draws behind the status bar. The optional [navigationIcon] sits before the title and
 * [actions] after it; icon buttons bring their own padding, so the bar uses a smaller edge inset with a
 * navigation icon.
 */
@Composable
internal fun BtsTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    BtsTopBarContainer(
        modifier = modifier,
        horizontalPadding = if (navigationIcon != null) BtsSpacing.Space8 else BtsSpacing.Space16,
    ) {
        navigationIcon?.invoke()
        Text(
            text = title,
            style = BtsTopBarTitleStyle,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

/** Surface, status-bar inset and fixed height of a top bar, for bars whose content is not a plain title. */
@Composable
internal fun BtsTopBarContainer(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = BtsSpacing.Space16,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier =
                Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .height(BtsDimens.TopBarHeight)
                    .padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
