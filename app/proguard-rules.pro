# ── Room ──────────────────────────────────────────────────────────────────────
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface *
-keepclassmembers @androidx.room.Dao interface * { *; }
# Keep generated Room implementation classes
-keep class **_Impl { *; }

# ── DataStore ─────────────────────────────────────────────────────────────────
-keepclassmembers class * implements androidx.datastore.preferences.core.Preferences { *; }

# ── Kotlin serialization / coroutines ─────────────────────────────────────────
-keepclassmembers class kotlinx.coroutines.** { *; }
-keep class kotlin.Metadata { *; }
# Coroutine internal state machines — required for correct suspension behaviour
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

# ── WorkManager ───────────────────────────────────────────────────────────────
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
# WorkManager initializer content provider
-keep class androidx.work.impl.** { *; }

# ── Vico charts ───────────────────────────────────────────────────────────────
-keep class com.patrykandpatrick.vico.** { *; }
-dontwarn com.patrykandpatrick.vico.**

# ── Coil image loading ────────────────────────────────────────────────────────
-keep class coil.** { *; }
-dontwarn coil.**

# ── Google Play Services (location / activity recognition) ───────────────────
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# ── Kotlin data classes used as Room entities / DAOs ─────────────────────────
-keepclassmembers class com.example.habittracker.data.** { *; }
-keepclassmembers class com.example.habittracker.ui.screens.onboarding.** { *; }

# ── Broadcast receivers / Services (Play Store policy requires these) ─────────
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.app.Application
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Service

# ── General Android / Jetpack Compose ────────────────────────────────────────
# Preserve annotations so Room, Compose, and WorkManager can reflect correctly.
-keepattributes *Annotation*
# Preserve source file names and line numbers for readable crash reports.
-keepattributes SourceFile,LineNumberTable
# Rename the source file attribute in the stack trace to a generic name so
# Play Console can de-obfuscate traces correctly.
-renamesourcefileattribute SourceFile
