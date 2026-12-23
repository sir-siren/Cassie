/**
 * Encrypted Room database holding cash counts, calculations, and drawer templates.
 *
 * Runs on SQLCipher (`version = 5`) with explicit non-destructive migrations from
 * schema v2 through v5 so saved slips stay intact across upgrades.
 *
 * @module core/database/AppDatabase
 * @fileoverview Configure encrypted Room database schema
 * @version 3.4.0
 * @since 1.0.0
 * @license MIT
 */
package com.cashcounter.ledger.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.cashcounter.ledger.core.security.CryptoVault
import com.cashcounter.ledger.core.security.SensitiveBuffer
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.util.concurrent.atomic.AtomicBoolean

@Database(
    entities = [
        CashCountEntity::class,
        CalculationEntity::class,
        DrawerTemplateEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cashCountDao(): CashCountDao
    abstract fun calculationDao(): CalculationDao
    abstract fun drawerTemplateDao(): DrawerTemplateDao

    companion object {
        private const val DB_NAME = "cash_counter_vault.db"
        private val sqlCipherLoaded = AtomicBoolean(false)

        /**
         * Explicit non-destructive migration from schema v2 -> v3:
         * adds the `shiftTag` column with empty default so all existing saved slips remain intact.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cash_counts ADD COLUMN shiftTag TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Explicit non-destructive migration from schema v3 -> v4 (Caisse v3.0.0):
         * adds lossless text-encoded digital settlement columns (`upiAmount`, `cardAmount`, `bankAmount`),
         * `drawerName`, and the `drawer_templates` table for Opening Float & Multi-Drawer presets.
         */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cash_counts ADD COLUMN upiAmount TEXT NOT NULL DEFAULT '0'")
                db.execSQL("ALTER TABLE cash_counts ADD COLUMN cardAmount TEXT NOT NULL DEFAULT '0'")
                db.execSQL("ALTER TABLE cash_counts ADD COLUMN bankAmount TEXT NOT NULL DEFAULT '0'")
                db.execSQL("ALTER TABLE cash_counts ADD COLUMN drawerName TEXT NOT NULL DEFAULT 'Main Counter'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS drawer_templates (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        drawerName TEXT NOT NULL,
                        countsSerialized TEXT NOT NULL,
                        totalAmount TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_drawer_templates_updatedAtMillis ON drawer_templates(updatedAtMillis)",
                )
            }
        }

        /**
         * Explicit non-destructive migration from schema v4 to v5:
         * adds the `expectedAmount` text column defaulting to empty string so saved slips
         * retain expected cash targets without modifying existing rows.
         */
        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cash_counts ADD COLUMN expectedAmount TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context, cryptoVault: CryptoVault): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildEncryptedDatabase(context.applicationContext, cryptoVault).also {
                    instance = it
                }
            }
        }

        private fun ensureSqlCipherLoaded() {
            if (sqlCipherLoaded.compareAndSet(false, true)) {
                System.loadLibrary("sqlcipher")
            }
        }

        private fun buildEncryptedDatabase(
            appContext: Context,
            cryptoVault: CryptoVault,
        ): AppDatabase {
            ensureSqlCipherLoaded()
            val passphrase = cryptoVault.obtainDatabaseKey()
            return try {
                // clearPassphrase = true ensures SQLCipher wipes the passphrase ByteArray in memory
                // immediately after opening the local database.
                val factory = SupportOpenHelperFactory(passphrase, null, true)
                Room.databaseBuilder(appContext, AppDatabase::class.java, DB_NAME)
                    .openHelperFactory(factory)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .addCallback(PerformancePragmaCallback)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
            } catch (t: Throwable) {
                SensitiveBuffer.wipe(passphrase)
                throw t
            }
        }

        fun runAnalyze(db: AppDatabase) {
            runCatching {
                db.openHelper.writableDatabase.execSQL("ANALYZE")
            }
        }

        /** Releases unused SQLite page-cache memory on backgrounding (`ON_STOP`) / memory trims. */
        fun shrinkMemory(db: AppDatabase) {
            runCatching {
                if (db.isOpen) {
                    db.openHelper.writableDatabase.query("PRAGMA shrink_memory;").close()
                }
            }
        }

        private object PerformancePragmaCallback : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                runCatching {
                    db.query("PRAGMA synchronous = NORMAL;").close()
                    // Cap SQLite page cache at ~2 MB so 1 GB-2 GB RAM Android 7 devices avoid GC/LMK pressure.
                    db.query("PRAGMA cache_size = -2000;").close()
                    db.query("PRAGMA temp_store = MEMORY;").close()
                }
            }
        }
    }
}
