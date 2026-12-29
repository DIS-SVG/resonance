# Resonance ProGuard / R8 rules
-keepattributes SourceFile,LineNumberTable
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-keep class org.openmusic.resonance.playback.ResonancePlaybackService { *; }
-keep class org.openmusic.resonance.data.model.** { *; }
-dontwarn android.media.audiofx.**
