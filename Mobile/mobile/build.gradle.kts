plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }

// Version code/name, release signing, R8 and Crashlytics are configured for both apps in the root build.gradle.kts.

/*
 * Default backend address of a build: ESMARCH_BACKEND_URL (Gradle property, then environment variable; default empty,
 * the user then enters it in the app). Only an https:// URL is accepted: anything else is left out of the build, with a
 * warning for debug builds and an error for release builds.
 */
val backendUrlSetting: String = (providers.gradleProperty("ESMARCH_BACKEND_URL").orNull
    ?: providers.environmentVariable("ESMARCH_BACKEND_URL").orNull ?: "").trim()
val backendUrlValid = backendUrlSetting.isEmpty() ||
    Regex("""https://[A-Za-z0-9.-]+(:\d{1,5})?(/[A-Za-z0-9._~%!$&'()*+,;=:@/-]*)?""").matches(backendUrlSetting)
val backendUrl = if (backendUrlValid) backendUrlSetting.trimEnd('/') else ""
if (!backendUrlValid) logger.warn("ESMARCH_BACKEND_URL is not an https:// URL and is ignored: $backendUrlSetting")

android {
    namespace = "vn.esmarch.mobile"
    compileSdk = 36
    defaultConfig {
        applicationId = "vn.esmarch.app"
        minSdk = 26
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "BACKEND_URL", "\"$backendUrl\"")
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}

val backendUrlProblem = if (backendUrlValid) null else "ESMARCH_BACKEND_URL must be an https:// URL, got: $backendUrlSetting"
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    doFirst { if (backendUrlProblem != null) throw GradleException(backendUrlProblem) }
}

dependencies {
    // Screens, navigation and logic live in :shared (Compose Multiplatform); this module is the Android shell
    implementation(project(":shared"))
    implementation(project(":platform"))
    implementation("androidx.activity:activity-compose:1.13.0")
    // Inert without google-services.json (see the root build file)
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-crashlytics")
    // Kept on the Jetpack Compose version Compose Multiplatform 1.9.3 is built on (UI 1.9.4)
    debugImplementation(platform("androidx.compose:compose-bom:2025.10.01"))
    debugImplementation("androidx.compose.ui:ui-tooling")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
