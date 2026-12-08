package vn.esmarch.shared

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
import vn.esmarch.mobile.EsmarchApp

/** Entry point for the iOS app (Swift: `MainViewControllerKt.MainViewController()`), framework "Shared". */
fun MainViewController(): UIViewController = ComposeUIViewController { EsmarchApp(remember { IosPlatform() }) }
