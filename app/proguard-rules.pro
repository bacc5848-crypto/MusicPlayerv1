# Preserve line numbers for crash debugging
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Palette
-keep class androidx.palette.graphics.** { *; }

# Keep app data models
-keep class com.example.musicplayer.data.** { *; }

# Suppress optional Guava / annotation warnings in R8
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.checkerframework.**
-dontwarn javax.annotation.**
