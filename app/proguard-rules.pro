# HyperShield R8 / ProGuard Rules

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Floating FPS Turbo service and overlay classes
-keep class com.rahuldebnath.hypershield.gameturbo.** { *; }

# Keep HyperShield data models, hardware telemetry, preferences, and updater classes
-keep class com.rahuldebnath.hypershield.data.** { *; }
-keep class com.rahuldebnath.hypershield.hardware.** { *; }
-keep class com.rahuldebnath.hypershield.updater.** { *; }

# Keep MainActivity and Android components
-keep public class com.example.MainActivity { *; }
-keep class * extends android.app.Service { *; }
-keep class * extends android.accessibilityservice.AccessibilityService { *; }
-keep class * extends android.content.BroadcastReceiver { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# Kotlin Coroutines & DataStore safety
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.flow.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
