# Project-specific R8 rules.

# jaudiotagger is a desktop library: its artwork helpers reach for AWT and ImageIO, which Android does not have.
# The app writes covers itself (see FlacCover, SongTags), so those classes are never loaded.
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.swing.**

-keepattributes *Annotation*
-keep class io.github.marckuku.listentime.core.ai.** { *; }

# Keep Rhino and Legado book-source JS bridge classes reflected at runtime.
-keep class !org.mozilla.javascript.ast.**,!org.mozilla.javascript.xml.**,!org.mozilla.javascript.commonjs.**,!org.mozilla.javascript.optimizer.**,!org.mozilla.javascript.serialize.**,org.mozilla.javascript.** { *; }
-dontwarn org.mozilla.javascript.engine.RhinoScriptEngineFactory
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**
-keep class * extends io.github.marckuku.listentime.core.book.engine.JsExtensions { *; }
-keep class io.github.marckuku.listentime.core.book.engine.JsExtensions { *; }
-keep class io.github.marckuku.listentime.core.book.engine.BookCookieStore { *; }
-keep class io.github.marckuku.listentime.core.book.engine.BookMemoryCache { *; }
-keep class io.github.marckuku.listentime.core.book.engine.StrResponse { *; }
-keep class io.github.marckuku.listentime.core.book.model.** { *; }
-keep class cn.hutool.crypto.** { *; }
-keep class cn.hutool.core.codec.** { *; }
-keep class cn.hutool.core.util.** { *; }
-dontwarn cn.hutool.**
-keep class org.jsoup.** { *; }
-dontwarn org.jspecify.annotations.**
-keep,allowobfuscation class * implements org.seimicrawler.xpath.core.AxisSelector { *; }
-keep,allowobfuscation class * implements org.seimicrawler.xpath.core.NodeTest { *; }
-keep,allowobfuscation class * implements org.seimicrawler.xpath.core.Function { *; }
-keep class com.jayway.jsonpath.** { *; }
-dontwarn com.jayway.jsonpath.**
-dontwarn net.minidev.json.**
-dontwarn org.slf4j.**
