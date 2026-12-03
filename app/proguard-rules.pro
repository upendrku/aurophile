# Keep rules for the optimized (R8) release build.

# WorkManager stores its jobs in a Room database. Room creates the generated
# database class (e.g. WorkDatabase_Impl) by reflection, so its constructor must survive shrinking.
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# WorkManager creates workers (ours and Glance's widget session worker) by reflection.
-keep class * extends androidx.work.ListenableWorker {
    <init>(android.content.Context, androidx.work.WorkerParameters);
}

# App Startup creates initializers (WorkManager, ProfileInstaller, ...) by reflection.
-keep class * implements androidx.startup.Initializer { <init>(); }

# DataStore Preferences uses a shaded protobuf that reads message fields reflectively.
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
