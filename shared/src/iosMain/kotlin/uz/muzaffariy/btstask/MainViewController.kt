package uz.muzaffariy.btstask

import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Entry point used by the iOS host app to embed the Compose UI. */
fun mainViewController(): UIViewController =
    ComposeUIViewController(
        // Screens handle the keyboard with imePadding; the default behaviour shifts the whole UI up.
        configure = { onFocusBehavior = OnFocusBehavior.DoNothing },
    ) { App() }
