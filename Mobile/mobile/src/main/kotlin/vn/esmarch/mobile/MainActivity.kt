package vn.esmarch.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import vn.esmarch.platform.AppVisibility
import vn.esmarch.shared.AndroidPlatform

/** Android shell of the shared app (:shared EsmarchApp). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            // Dark scrim only where the system cannot draw dark navigation icons (API 26)
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.argb(0x80, 0x1B, 0x1B, 0x1B))
        )
        val platform = AndroidPlatform(this, defaultBackendUrl = BuildConfig.BACKEND_URL)
        setContent { EsmarchApp(platform) }
    }

    // While the app is on screen a watch SOS shows as an in-app dialog, so it can be acknowledged without a notification
    override fun onStart() { super.onStart(); AppVisibility.visible = true }
    override fun onStop() { AppVisibility.visible = false; super.onStop() }
}
