# Bolo release R8 rules — keep Compose, WorkManager, and Google Tink consumer rules intact
-keepattributes SourceFile,LineNumberTable
-keep class com.shahidul.bolo.updater.DailyUpdateCheckWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.shahidul.bolo.worker.OfflineQueueRetryWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
# Tink 1.24.0 bundles META-INF/proguard/protobuf.pro for GeneratedMessageLite reflection;
# avoid keeping all com.google.crypto.tink.** so R8 strips unused signature/JWT/HPKE primitives.
-dontwarn org.conscrypt.**
-dontwarn javax.annotation.**
-dontwarn com.google.errorprone.annotations.**
