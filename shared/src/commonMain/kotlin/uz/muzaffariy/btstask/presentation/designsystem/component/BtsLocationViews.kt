package uz.muzaffariy.btstask.presentation.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.location_disabled_message
import uz.muzaffariy.btstask.resources.location_disabled_title
import uz.muzaffariy.btstask.resources.location_open_settings
import uz.muzaffariy.btstask.resources.location_permission_denied_message
import uz.muzaffariy.btstask.resources.location_permission_denied_title

/** Shown when the location permission is denied; [onOpenSettings] leads to the app settings. */
@Composable
internal fun BtsPermissionDeniedView(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BtsMessageView(
        title = stringResource(Res.string.location_permission_denied_title),
        message = stringResource(Res.string.location_permission_denied_message),
        actionLabel = stringResource(Res.string.location_open_settings),
        onAction = onOpenSettings,
        modifier = modifier,
    )
}

/** Shown when the device location switch (GPS) is off. */
@Composable
internal fun BtsLocationDisabledView(modifier: Modifier = Modifier) {
    BtsMessageView(
        title = stringResource(Res.string.location_disabled_title),
        message = stringResource(Res.string.location_disabled_message),
        modifier = modifier,
    )
}
