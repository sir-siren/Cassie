# Caisse — Production R8 / ProGuard Keep & Optimization Rules

# Preserve SQLCipher native JNI bindings
-keep,includedescriptorclasses class net.zetetic.** { *; }
-keep,includedescriptorclasses class net.sqlcipher.** { *; }

# Preserve Room generated database & DAO implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Strip verbose/debug/info log calls in production release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
