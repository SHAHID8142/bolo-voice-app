# Bolo release R8 rules — keep Compose & AndroidX Worker entrypoints intact
-keepattributes SourceFile,LineNumberTable
-keep class com.shahidul.bolo.updater.DailyUpdateCheckWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
