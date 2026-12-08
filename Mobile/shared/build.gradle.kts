plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

val ktor = "3.2.3"

// The phone app (screens, navigation, logic, resources) for Android and iOS. Platform services sit behind
// vn.esmarch.shared.AppPlatform: androidMain implements them, iosMain holds the iOS implementation.
kotlin {
    jvmToolchain(21)
    androidTarget { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
    listOf(iosX64(), iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }
    compilerOptions {
        // expect/actual classes are still Beta in Kotlin 2.2
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.9.6")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
            implementation("io.ktor:ktor-client-core:$ktor")
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        androidMain.dependencies {
            implementation(project(":platform"))
            implementation("androidx.activity:activity-compose:1.13.0")
            implementation("androidx.core:core-ktx:1.18.0")
            implementation("io.ktor:ktor-client-android:$ktor")
        }
        iosMain.dependencies {
            implementation("org.jetbrains.compose.ui:ui-backhandler:1.9.3")
            implementation("io.ktor:ktor-client-darwin:$ktor")
        }
    }
}

android {
    namespace = "vn.esmarch.shared"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
        // R8 rules the apps need for code in this module (the WebView JavaScript bridge)
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}

compose.resources {
    packageOfResClass = "vn.esmarch.shared.resources"
    publicResClass = false
    generateResClass = always
}
