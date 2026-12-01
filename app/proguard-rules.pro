# Keep Room entities, Retrofit/OkHttp DTOs, and Porcupine JNI classes
-keep class com.heyassistant.ai.data.local.db.** { *; }
-keep class com.heyassistant.ai.data.remote.** { *; }
-keep class ai.picovoice.porcupine.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
