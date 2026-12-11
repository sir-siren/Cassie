# Caisse — Production R8 / ProGuard Keep & Optimization Rules

# Preserve SQLCipher native JNI bindings
-keep,includedescriptorclasses class net.zetetic.** { *; }

# Preserve Glance ActionCallback zero-arg constructors instantiated reflectively by RunCallbackAction
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# Room ships its own consumer R8 keep rules; ignore optional Room Paging references
-dontwarn androidx.room.paging.**

# Repackage obfuscated classes into a flat package for smaller DEX and faster ART lookup
-repackageclasses 'o'

# Strip verbose/debug/info log calls in production release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
