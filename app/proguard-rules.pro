# Room
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# Hilt/Dagger
-keep class dagger.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp
-keep class * extends dagger.hilt.android.HiltApplication
-keep class * extends dagger.hilt.android.HiltActivity
-keep class * extends dagger.hilt.android.HiltFragment
-keep class * extends dagger.hilt.android.HiltViewModel
-keep class * extends dagger.hilt.android.HiltView
-keep class * extends dagger.hilt.android.HiltService
-keep class * extends dagger.hilt.android.HiltBroadcastReceiver
-keep class * extends dagger.hilt.android.HiltContentProvider
-keep class * extends dagger.hilt.android.HiltIntentService
-keepattributes *Annotation*
-keepattributes RuntimeVisibleAnnotations
-keepattributes RuntimeInvisibleAnnotations
-dontwarn dagger.hilt.**

# Kotlinx Serialization
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class * { @kotlinx.serialization.Serializable *; }
-keepclassmembers enum * { **[] $VALUES; public *; }
-if @interface kotlinx.serialization.Serializable
-keep @kotlinx.serialization.Serializable class *
-keepclassmembers @kotlinx.serialization.Serializable class * { *; }

# Coil
-keep class coil3.** { *; }
-dontwarn coil3.**

# OkHttp
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

# WebView
-keep class android.webkit.** { *; }
-keep class org.chromium.** { *; }
-dontwarn android.webkit.**
-dontwarn org.chromium.**

# Coroutines
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# kotlinx-datetime
-keep class kotlinx.datetime.** { *; }
-dontwarn kotlinx.datetime.**

# Navigation
-keep class androidx.navigation.** { *; }
-dontwarn androidx.navigation.**

# Material3
-keep class androidx.compose.material3.** { *; }
-dontwarn androidx.compose.material3.**

# Compose
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# Lifecycle
-keep class androidx.lifecycle.** { *; }
-dontwarn androidx.lifecycle.**

# Room Entities and DAOs
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep @androidx.room.Database class * { *; }

# Type Converters
-keep class * extends androidx.room.TypeConverter { *; }

# Project Classes
-keep class com.epubreader.** { *; }
-dontwarn com.epubreader.**

# Remove logging in release
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# Keep line numbers for debugging
-keepattributes SourceFile,LineNumberTable

# Prevent obfuscation of exported classes
-keep public class * extends android.app.Application
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider
-keep public class * extends android.view.View
-keep public class * extends androidx.fragment.app.Fragment