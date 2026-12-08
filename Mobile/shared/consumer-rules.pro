# R8 rules applied to the apps that depend on :shared.

# The 3D guide pages call GuideBridge.post(json) from JavaScript (addJavascriptInterface in GuideWebView.android.kt).
# Nothing in Kotlin calls it; if R8 removed or renamed it, the guides would lose step and narration updates.
# proguard-android-optimize.txt has a generic rule for this too; this one keeps the bridge safe with any app config.
-keepclassmembers class vn.esmarch.shared.GuideBridge {
    @android.webkit.JavascriptInterface public <methods>;
}
-keepattributes JavascriptInterface
