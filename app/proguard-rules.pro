# Keep the foreground service entry point (referenced from the manifest).
-keep class com.picxy.download.manager.engine.DownloadService { *; }
-keep class com.picxy.download.manager.MainActivity { *; }
-keep class com.picxy.download.manager.PdmApp { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
