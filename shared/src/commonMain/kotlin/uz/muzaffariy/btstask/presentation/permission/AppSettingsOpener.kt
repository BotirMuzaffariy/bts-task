package uz.muzaffariy.btstask.presentation.permission

import androidx.compose.runtime.Composable

/** Returns a function that opens this app's page in the system settings. */
@Composable
expect fun rememberAppSettingsOpener(): () -> Unit
