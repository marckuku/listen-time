# Listen Time Desktop ProGuard rules (retained for optional non-JEP-493 shrinking).
-dontobfuscate
-dontwarn kotlin.**
-dontwarn kotlinx.**
-dontwarn org.jetbrains.skia.**
-dontwarn org.jetbrains.skiko.**
-dontwarn androidx.**
-dontwarn com.dokar.quickjs.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.mozilla.javascript.**
-dontwarn org.jsoup.**
-dontwarn cn.hutool.**

-keep class io.github.marckuku.listentime.desktop.DesktopMainKt {
    public static void main(java.lang.String[]);
}

# Keep Kotlin Serialization generated serializers and companions.
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature
-keepclassmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.github.marckuku.listentime.**$$serializer { *; }
-keepclassmembers class io.github.marckuku.listentime.** {
    *** Companion;
}

# Keep SQLite bundled JNI, QuickJS JNI & Sherpa-ONNX JNI entry points.
-keep class androidx.sqlite.driver.bundled.** { *; }
-keep class com.dokar.quickjs.** { *; }
-keep class com.k2fsa.sherpa.onnx.** { *; }
