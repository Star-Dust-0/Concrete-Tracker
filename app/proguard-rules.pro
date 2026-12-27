# Concrete Tracker R8 / ProGuard Rules

# Preserve Samsung One UI & SESL reflection-instantiated views, layouts, preferences, and interpolators
-keep class dev.oneuiproject.oneui.layout.** { *; }
-keep class dev.oneuiproject.oneui.widget.** { *; }
-keep class dev.oneuiproject.oneui.preference.** { *; }
-keep class androidx.appcompat.animation.SeslElasticInterpolator {
    <init>(float, float);
}
-keep class androidx.picker.** { *; }
-keep class androidx.preference.** { *; }

# Keep custom WorkManager worker & BroadcastReceiver
-keep class com.example.notification.CrushingNotificationWorker { *; }
-keep class com.example.notification.BootReceiver { *; }
-keep class com.example.ui.settings.SettingsFragment { *; }

# Keep Room database & entities
-keep class com.example.data.ConcreteBatch { *; }
-keep class * extends androidx.room.RoomDatabase

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
}

# Suppress harmless missing-class warnings from transitive libraries stripped by R8
-dontwarn javax.annotation.**
-dontwarn com.google.j2objc.**
-dontwarn java.sql.**
-dontwarn javax.lang.model.**
-dontwarn com.google.mlkit.**
-dontwarn androidx.camera.**
-dontwarn com.airbnb.lottie.**
-dontwarn com.google.zxing.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
