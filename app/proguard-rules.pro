# MarkQ R8 / ProGuard.
# Rely on each library's consumer rules. Keep only reflection / JNI / Manifest
# entry points that R8 cannot see from call sites.

-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod, Exceptions
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault
-keep class kotlin.Metadata { *; }

# kotlinx.serialization
# Consumer rules keep Companion + serializer() on @Serializable types.
# Generated $$serializer classes encode/decode WebDAV JSON, MQ1_/kcbdav1 share
# codes, timetable import/export, GitHub updates, and Nominatim cache.
-dontnote kotlinx.serialization.**
-dontwarn kotlinx.serialization.internal.ClassValueReferences
-keep,includedescriptorclasses class **$$serializer { *; }
-keepclassmembers class **$$serializer {
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclassmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers public class **$$serializer {
    private ** descriptor;
}

# Room loads AppDatabase_Impl / MarkDatabase_Impl with Class.forName.
-keep class * extends androidx.room.RoomDatabase
-keep class cn.sysu.kcb.data.local.AppDatabase_Impl { *; }
-keep class com.markq.data.local.MarkDatabase_Impl { *; }
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *
-dontwarn androidx.room.paging.**

# WorkManager constructs workers by class name and (Context, WorkerParameters).
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context,androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context,androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context,androidx.work.WorkerParameters);
}
-keep class com.markq.data.remote.IncrementalSyncWorker { *; }
-keep class cn.sysu.kcb.data.remote.WebDavSyncWorker { *; }
-keep class cn.sysu.kcb.data.remote.ApkUpdateWorker { *; }

# Glance widgets. Manifest Application/Activity/Receiver/Provider/Service names
# are kept by proguard-android-optimize.txt.
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class cn.sysu.kcb.KcbApp
-keep class cn.sysu.kcb.MainActivity
-keep class com.markq.data.InstallStatusReceiver
-keep class cn.sysu.kcb.notify.ClassAlarmReceiver
-keep class cn.sysu.kcb.notify.BootReceiver

# Retrofit reflects on JwxtApi method annotations and generic signatures.
-keep interface cn.sysu.kcb.data.remote.JwxtApi { *; }

# Cronet HTTP/3 DoH. CronetProvider.loadClass() looks up the app-packaged
# implementation by the literal name org.chromium.net.impl.NativeCronetProvider.
# The cronet-embedded consumer rules already keep CalledByNative / JNI entry
# points; do not keep the whole org.chromium.** tree.
-keep class org.chromium.net.impl.NativeCronetProvider {
    public <init>(android.content.Context);
}
-dontwarn org.chromium.**
-dontwarn com.google.android.gms.net.**
-keepclasseswithmembernames class * {
    native <methods>;
}

# OkHttp optional TLS providers (consumer rules also cover PublicSuffixDatabase).
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Coil / Compose / coroutines ship their own consumer rules.
-dontwarn coil.**
-dontwarn kotlinx.coroutines.**

# security-crypto / Tink reference Error Prone annotations that are not packaged.
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.crypto.tink.**
-keepclassmembers class * extends com.google.crypto.tink.shaded.protobuf.GeneratedMessageLite {
    <fields>;
}

# Academic login WebView has no JS bridge today; keep any future @JavascriptInterface.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
