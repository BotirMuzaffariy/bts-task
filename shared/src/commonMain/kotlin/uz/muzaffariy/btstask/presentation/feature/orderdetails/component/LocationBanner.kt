package uz.muzaffariy.btstask.presentation.feature.orderdetails.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.presentation.designsystem.BtsCorners
import uz.muzaffariy.btstask.presentation.designsystem.BtsDimens
import uz.muzaffariy.btstask.presentation.designsystem.BtsSpacing
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.location_disabled_message
import uz.muzaffariy.btstask.resources.location_disabled_title
import uz.muzaffariy.btstask.resources.location_open_settings
import uz.muzaffariy.btstask.resources.location_permission_denied_message
import uz.muzaffariy.btstask.resources.location_permission_denied_title

/**
 * Compact notice over the map when live location is unavailable. The settings button is shown only when
 * [onOpenSettings] is given (permission denied); a disabled GPS switch has no in-app action.
 */
@Composable
internal fun LocationBanner(
    isPermissionDenied: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(BtsCorners.Radius12),
        shadowElevation = BtsDimens.PanelShadowElevation,
    ) {
        Row(
            modifier =
                Modifier.padding(
                    start = BtsSpacing.Space16,
                    top = BtsSpacing.Space8,
                    bottom = BtsSpacing.Space8,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                        stringResource(
                            if (isPermissionDenied) {
                                Res.string.location_permission_denied_title
                            } else {
                                Res.string.location_disabled_title
                            },
                        ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text =
                        stringResource(
                            if (isPermissionDenied) {
                                Res.string.location_permission_denied_message
                            } else {
                                Res.string.location_disabled_message
                            },
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isPermissionDenied) {
                TextButton(onClick = onOpenSettings) { Text(stringResource(Res.string.location_open_settings)) }
            }
        }
    }
}
