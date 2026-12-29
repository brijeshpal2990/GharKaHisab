# GharKaHisab R8 / ProGuard production rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Domain models & Room entities / database
-keep class com.gharkahisab.app.domain.model.** { *; }
-keep class com.gharkahisab.app.data.db.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# DataStore & WorkManager workers / receivers / widgets
-keep class com.gharkahisab.app.automation.** { *; }
-keep class com.gharkahisab.app.widget.** { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Biometric prompt
-keep class androidx.biometric.** { *; }

# ZXing QR generator
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# Kotlin coroutines & Compose stability
-dontwarn kotlinx.coroutines.**
-keepclassmembers class * {
    @androidx.annotation.Keep <methods>;
}
