# Bhakti Sagar - Production R8 / ProGuard Configuration

# Preserve readable crash stack traces in Google Play Console
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep ViewModels, Data Models, and Room Entities/DAOs
-keep class com.example.ui.viewmodel.** { *; }
-keep class com.example.data.model.** { *; }
-keep class com.example.data.local.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-dontwarn androidx.room.**

# App ad/service classes are referenced directly and may be shrunk/optimized.

# Google Next-Gen SDK supplies its own reflection/mediation consumer rules.
# Keep the existing UMP rules while allowing unused SDK APIs to shrink.
-dontwarn com.google.android.libraries.ads.mobile.sdk.**
-keep class com.google.android.ump.** { *; }
-dontwarn com.google.android.ump.**
-dontwarn com.google.android.gms.ads.**
-dontwarn com.google.ads.**

# Keep Kotlin Coroutines & Reflection metadata
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**

# Keep DataStore & Preferences
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# Keep Android Resource identifiers
-keepclassmembers class com.example.R$* {
    public static <fields>;
}

