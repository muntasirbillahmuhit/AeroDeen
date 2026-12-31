# R8 / ProGuard optimization rules for AeroDeen (AGP 9.x)

# Keep generic signatures, annotations, and metadata required by Gson and Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# Keep line numbers for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Gson TypeToken and @SerializedName models
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Keep Retrofit & Gson DTOs (including models without @SerializedName)
-keep class com.example.data.AlQuranSurahResponse { *; }
-keep class com.example.data.AlQuranSurahData { *; }
-keep class com.example.data.AlQuranAyahDto { *; }
-keep class com.example.data.QuranComTafsirResponse { *; }
-keep class com.example.data.QuranComTafsirDto { *; }
-keep class com.example.data.QuranComVerseResponse { *; }
-keep class com.example.data.QuranComVerseDto { *; }
-keep class com.example.data.QuranComTranslationDto { *; }
-keep class com.example.data.AlQuranCloudTafsirResponse { *; }
-keep class com.example.data.AlQuranCloudTafsirAyahData { *; }
-keep class com.example.data.AladhanTimingsResponse { *; }
-keep class com.example.data.AladhanTimingsData { *; }
-keep class com.example.data.AladhanTimingsDto { *; }
-keep class com.example.data.AladhanDateDto { *; }
-keep class com.example.data.AladhanHijriDto { *; }
-keep class com.example.data.AladhanHijriMonthDto { *; }
-keep class com.example.data.AladhanLocalizedLabelDto { *; }
-keep class com.example.data.AladhanMetaDto { *; }
-keep class com.example.data.AladhanMethodMetaDto { *; }
-keep class com.example.data.CachedPrayerDay { *; }

# Retrofit service interfaces and HTTP method annotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# Preserve app components declared in AndroidManifest.xml
-keep class com.example.MainActivity { *; }
-keep class com.example.audio.QuranAudioService { *; }
-keep class com.example.alerts.PrayerAlarmReceiver { *; }
-keep class com.example.alerts.PrayerAlarmRescheduleReceiver { *; }

# Media3 / ExoPlayer optional modules
-dontwarn androidx.media3.**
