# Concrete Tracker R8 / ProGuard Rules (One UI 8 + SESL8 safe)

# Keep Samsung One UI Design Library (excluding unused qr scanner) & SESL Reflection / Rikka Refine
-keep class dev.oneuiproject.oneui.layout.** { *; }
-keep class dev.oneuiproject.oneui.widget.** { *; }
-keep class dev.oneuiproject.oneui.app.** { *; }
-keep class dev.oneuiproject.oneui.dialog.** { *; }
-keep class dev.oneuiproject.oneui.preference.** { *; }
-keep class dev.oneuiproject.oneui.delegates.** { *; }
-keep class dev.oneuiproject.oneui.utils.** { *; }
-keep class dev.oneuiproject.oneui.ktx.** { *; }
-keep class androidx.reflect.** { *; }
-keep class dev.rikka.tools.refine.** { *; }

# Keep all sesl* / sem* methods & fields invoked via SeslBaseReflector across AndroidX & Material
-keepclassmembers class androidx.** {
    *** sesl*(...);
    *** sem*(...);
    *** mSesl*;
}
-keepclassmembers class com.google.android.material.** {
    *** sesl*(...);
    *** sem*(...);
    *** mSesl*;
}

# Keep all AndroidX / Material Views, Behaviors, Pickers, and Preferences inflated from XML
-keep public class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    public <init>(android.content.Context, android.util.AttributeSet, int, int);
}
-keep public class * extends androidx.coordinatorlayout.widget.CoordinatorLayout$Behavior {
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>();
}
-keep class androidx.appcompat.animation.SeslElasticInterpolator {
    <init>(float, float);
}
-keep class androidx.picker.** { *; }
-keep class androidx.preference.** { *; }

# Keep App Workers, ViewModels, Receivers, Fragments, and Room Database / Entities
-keep class com.stardust.mixtracker.ConcreteTrackerApp { *; }
-keep public class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keep public class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(...);
}
-keep public class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.stardust.mixtracker.notification.CrushingNotificationWorker { *; }
-keep class com.stardust.mixtracker.notification.BootReceiver { *; }
-keep class com.stardust.mixtracker.ui.settings.SettingsFragment { *; }
-keep class com.stardust.mixtracker.ui.AddEditBatchBottomSheet { *; }
-keep class com.stardust.mixtracker.data.ConcreteBatch { *; }
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }

# Keep protobuf / datastore generated fields if referenced transitively
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
}

# Suppress harmless warnings from excluded / stripped optional transitive libraries
-dontwarn javax.annotation.**
-dontwarn com.google.j2objc.**
-dontwarn java.sql.**
-dontwarn javax.lang.model.**
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
-dontwarn androidx.camera.**
-dontwarn com.airbnb.lottie.**
-dontwarn com.google.zxing.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn android.view.SemWindowManager**
-dontwarn android.os.SemSystemProperties**
