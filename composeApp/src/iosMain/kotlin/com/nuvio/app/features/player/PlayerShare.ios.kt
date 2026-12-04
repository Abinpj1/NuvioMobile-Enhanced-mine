package com.nuvio.app.features.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

@Composable
actual fun rememberPlayerShareAction(): (String) -> Unit = remember {
    val action: (String) -> Unit = { text ->
        var top: UIViewController? = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (top?.presentedViewController != null) {
            top = top.presentedViewController
        }
        val sheet = UIActivityViewController(
            activityItems = listOf(text),
            applicationActivities = null,
        )
        top?.presentViewController(sheet, animated = true, completion = null)
    }
    action
}
