import com.android.build.api.dsl.ApplicationExtension
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import java.util.Properties

plugins {
    id("com.android.application") version "8.13.1" apply false
    id("com.android.library") version "8.13.1" apply false
    id("org.jetbrains.kotlin.android") version "2.2.0" apply false
    id("org.jetbrains.kotlin.jvm") version "2.2.0" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.2.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.0" apply false
    id("org.jetbrains.compose") version "1.9.3" apply false
    // Crashlytics: applied by an app module only when its google-services.json exists (see below)
    id("com.google.gms.google-services") version "4.4.4" apply false
    id("com.google.firebase.crashlytics") version "3.0.6" apply false
}

// ---------------------------------------------------------------------------------------------------------------------
// Release configuration shared by the phone (:mobile) and Wear OS (:wear) apps.
//
// Every setting is read, in order, from a Gradle property (-PNAME=value or ~/.gradle/gradle.properties), an environment
// variable of the same name, then the optional, git-ignored Mobile/keystore.properties (same keys):
//   ESMARCH_VERSION_CODE      base version code, a positive integer (CI passes github.run_number; default 1)
//   ESMARCH_VERSION_NAME      user-visible version name (default 0.1.0)
//   ESMARCH_KEYSTORE_FILE     upload keystore path (relative paths resolve against Mobile/)
//   ESMARCH_KEYSTORE_PASSWORD keystore password
//   ESMARCH_KEY_ALIAS         key alias
//   ESMARCH_KEY_PASSWORD      key password
// With no signing settings at all, release builds still assemble, unsigned. A partial signing configuration or a
// missing keystore file fails release builds only; debug builds never depend on any of this.
// ---------------------------------------------------------------------------------------------------------------------

val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

fun releaseSetting(name: String): String? =
    (providers.gradleProperty(name).orNull ?: providers.environmentVariable(name).orNull ?: keystoreProperties.getProperty(name))
        ?.trim()?.takeIf { it.isNotEmpty() }

/*
 * Version codes. Phone and watch bundles share one Play listing (applicationId vn.esmarch.app), so every upload needs
 * its own version code. Scheme: versionCode = base * 10 + form factor digit, phone = 0, Wear OS = 1
 * (base 42 -> phone 420, watch 421). The watch code is the higher one, as Play expects for Wear OS bundles, and both
 * grow with every CI run. Digits 2..9 are free for future form factors. Play's limit is 2_100_000_000, so the base
 * may go up to 209_999_999.
 */
val formFactorDigits = mapOf("mobile" to 0, "wear" to 1)
val maxBaseVersionCode = 209_999_999
val baseVersionCode: Int = releaseSetting("ESMARCH_VERSION_CODE").let { raw ->
    val value = if (raw == null) 1 else raw.toIntOrNull()
    if (value == null || value !in 1..maxBaseVersionCode) {
        throw GradleException("ESMARCH_VERSION_CODE must be an integer in 1..$maxBaseVersionCode, got '$raw'")
    }
    value
}
val appVersionName: String = releaseSetting("ESMARCH_VERSION_NAME") ?: "0.1.0"

val signingKeys = listOf("ESMARCH_KEYSTORE_FILE", "ESMARCH_KEYSTORE_PASSWORD", "ESMARCH_KEY_ALIAS", "ESMARCH_KEY_PASSWORD")
val signingValues: Map<String, String?> = signingKeys.associateWith { releaseSetting(it) }
val keystoreFile: File? = signingValues["ESMARCH_KEYSTORE_FILE"]?.let { rootProject.file(it) }

/** Why a release build must not run, or null. Reported when a release variant starts, never during configuration. */
val signingProblem: String? = when {
    signingValues.values.all { it == null } -> null
    signingValues.values.any { it == null } ->
        "Incomplete release signing configuration; missing: " + signingValues.filterValues { it == null }.keys.joinToString()
    keystoreFile?.isFile != true -> "ESMARCH_KEYSTORE_FILE does not point to a file: $keystoreFile"
    else -> null
}
val signingEnabled = signingValues.values.all { it != null } && signingProblem == null

subprojects {
    val module = name
    pluginManager.withPlugin("com.android.application") {
        val formFactor = formFactorDigits[module] ?: throw GradleException("No version-code form factor digit for :$module")

        // Firebase Crashlytics only when this module has its google-services.json (written by CI from a secret).
        // Without it the Firebase libraries stay inert: FirebaseInitProvider finds no google_app_id and skips init.
        val firebaseEnabled = file("google-services.json").isFile
        if (firebaseEnabled) {
            apply(plugin = "com.google.gms.google-services")
            apply(plugin = "com.google.firebase.crashlytics")
        }

        extensions.configure<ApplicationExtension> {
            defaultConfig {
                versionCode = baseVersionCode * 10 + formFactor
                versionName = appVersionName
                // Read by Crashlytics from the manifest (firebase_crashlytics_collection_enabled); off for debug
                manifestPlaceholders["crashlyticsCollectionEnabled"] = "true"
            }
            val releaseSigning = if (signingEnabled) signingConfigs.create("release") {
                storeFile = keystoreFile
                storePassword = signingValues.getValue("ESMARCH_KEYSTORE_PASSWORD")
                keyAlias = signingValues.getValue("ESMARCH_KEY_ALIAS")
                keyPassword = signingValues.getValue("ESMARCH_KEY_PASSWORD")
            } else null
            buildTypes {
                getByName("debug") {
                    manifestPlaceholders["crashlyticsCollectionEnabled"] = "false"
                }
                getByName("release") {
                    isMinifyEnabled = true
                    isShrinkResources = true
                    proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
                    signingConfig = releaseSigning
                    if (firebaseEnabled) {
                        // Upload the R8 mapping so release stack traces are deobfuscated in the Crashlytics console
                        (this as ExtensionAware).extensions.configure<CrashlyticsExtension> { mappingFileUploadEnabled = true }
                    }
                }
            }
        }

        val problem = signingProblem
        tasks.matching { it.name == "preReleaseBuild" }.configureEach {
            doFirst { if (problem != null) throw GradleException(problem) }
        }
        if (!signingEnabled && problem == null) {
            logger.info(":$module release builds are unsigned (no ESMARCH_KEYSTORE_* settings)")
        }
    }
}
