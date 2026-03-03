# Add project specific ProGuard rules here.

# NanoHTTPD – keep all server classes
-keep class fi.iki.elonen.** { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# ZXing
-keep class com.google.zxing.** { *; }
-keep class com.journeyapps.** { *; }

# Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# Keep Kotlin metadata for reflection
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod

# CameraX
-keep class androidx.camera.** { *; }

# App data classes (used in JSON)
-keep class com.remoteshot.client.ServerInfo { *; }
-keep class com.remoteshot.server.CameraState { *; }
