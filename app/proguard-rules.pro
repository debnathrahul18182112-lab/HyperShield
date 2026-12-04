# HyperShield R8 / ProGuard Hardening Rules
# Obfuscates internal ViewModels, inspectors, telemetry, and helpers while preserving manifest entry points.

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Android manifest-declared components
-keep public class com.example.MainActivity { *; }
-keep public class com.rahuldebnath.hypershield.gameturbo.FloatingFpsService { *; }
-keep public class com.rahuldebnath.hypershield.gameturbo.FpsServiceRestartReceiver { *; }
-keep class * extends android.app.Service { *; }
-keep class * extends android.content.BroadcastReceiver { *; }

# Keep ViewModel constructors instantiated by ViewModelProvider
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# Keep update metadata model
-keep class com.rahuldebnath.hypershield.updater.UpdateInfo { *; }

# Kotlin Coroutines & DataStore safety
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.flow.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement

# Shizuku IPC rules
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**
