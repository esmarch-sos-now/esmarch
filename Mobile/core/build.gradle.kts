plugins { id("org.jetbrains.kotlin.multiplatform") }

// Pure Kotlin first-aid content and logic shared by the phone (Android + iOS through :shared) and the watch
kotlin {
    jvmToolchain(21)
    jvm { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
    iosX64()
    iosArm64()
    iosSimulatorArm64()
    sourceSets {
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}
