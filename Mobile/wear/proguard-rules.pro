# App-specific R8 rules for release builds, on top of proguard-android-optimize.txt and the consumer rules that the
# libraries ship themselves (kotlinx-coroutines, Compose, Wear Compose, Play services, Firebase) and those of
# :platform.

# Crashlytics: keep file names and line numbers so deobfuscated stack traces point at the right lines, and keep
# exception class names readable in crash reports.
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception
