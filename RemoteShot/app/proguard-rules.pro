# Add project specific ProGuard rules here.
# NanoHTTPD
-keep class fi.iki.elonen.** { *; }
# ZXing
-keep class com.google.zxing.** { *; }
-keep class com.journeyapps.** { *; }
# Gson
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }
