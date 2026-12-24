# Keep native method signatures so JNI lookup works in minified release builds
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Keep AndroidX Startup initializers
-keep public class * implements androidx.startup.Initializer {
    <init>();
}

# Keep SQLCipher database classes used via JNI/reflection
-keep class net.zetetic.database.** { *; }

# Keep OpenCV classes
-keep class org.opencv.** { *; }
