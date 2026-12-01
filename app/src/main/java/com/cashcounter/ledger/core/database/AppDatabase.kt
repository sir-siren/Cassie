package com.cashcounter.ledger.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.cashcounter.ledger.core.security.CryptoVault
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.util.concurrent.atomic.AtomicBoolean

@Database(
    entities = [
        CashCountEntity::class,
        CalculationEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cashCountDao(): CashCountDao
    abstract fun calculationDao(): CalculationDao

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
                    .addMigrations(MIGRATION_2_3)
                    .addCallback(PerformancePragmaCallback)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
            } catch (t: Throwable) {
                passphrase.fill(0)
                throw t
            }
        }

        fun runAnalyze(db: AppDatabase) {
            runCatching {
                db.openHelper.writableDatabase.execSQL("ANALYZE")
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
