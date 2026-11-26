# Caisse — Production R8 / ProGuard Keep Rules

# Preserve SQLCipher native JNI bindings
-keep,includedescriptorclasses class net.zetetic.** { *; }
-keep,includedescriptorclasses class net.sqlcipher.** { *; }

# Preserve Room generated database & DAO implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
