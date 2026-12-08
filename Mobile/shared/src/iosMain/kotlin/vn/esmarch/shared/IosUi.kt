@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package vn.esmarch.shared

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

// Small UIKit helpers shared by the iOS services.

/** All windows of the connected scenes (one on iPhone, several in iPad multi-window). */
internal fun appWindows(): List<UIWindow> =
    UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }

/** The view controller on top of the key window, to present system sheets (share, photo picker) from. */
internal fun topViewController(): UIViewController? {
    val windows = appWindows()
    val window = windows.firstOrNull { it.keyWindow } ?: windows.firstOrNull() ?: return null
    var top: UIViewController = window.rootViewController ?: return null
    while (true) top = top.presentedViewController ?: break
    return top
}

/** Runs [block] on the main queue (system callbacks arrive on arbitrary queues). */
internal fun onMain(block: () -> Unit) {
    dispatch_async(dispatch_get_main_queue(), block)
}
