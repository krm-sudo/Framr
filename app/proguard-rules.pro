# Framr R8 / ProGuard keep rules (zero runtime reflection issues)

# Keep app entry points, activity aliases & WorkManager workers
-keep class com.app.framr.FramrApp { *; }
-keep class com.app.framr.MainActivity { *; }
-keep class com.app.framr.data.TrashCleanupWorker { *; }

# Keep Kyant0 Liquid Glass & Haze blur shaders/nodes intact
-keep class com.kyant.backdrop.** { *; }
-keep class dev.chrisbanes.haze.** { *; }

# Keep ML Kit OCR & Play Services dynamic module classes
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.vision.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**

# Keep Media3 ExoPlayer reflection classes
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Keep Biometric & Coil safe from aggressive stripping
-keep class androidx.biometric.** { *; }
-dontwarn coil.**
-dontwarn okio.**
-dontwarn okhttp3.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.**
-dontwarn kotlin.reflect.**

# Keep ONNX Runtime AI Super-Resolution JNI classes
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**
