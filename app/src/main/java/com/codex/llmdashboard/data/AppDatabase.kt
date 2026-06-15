package com.codex.llmdashboard.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Converters {
    @TypeConverter
    fun requestMethodToString(method: RequestMethod): String = method.name

    @TypeConverter
    fun stringToRequestMethod(value: String): RequestMethod = RequestMethod.valueOf(value)

    @TypeConverter
    fun accountProviderToString(provider: AccountProvider): String = provider.name

    @TypeConverter
    fun stringToAccountProvider(value: String): AccountProvider = AccountProvider.valueOf(value)

    @TypeConverter
    fun balanceSourceToString(source: BalanceSource): String = source.name

    @TypeConverter
    fun stringToBalanceSource(value: String): BalanceSource = BalanceSource.valueOf(value)
}

@Database(
    entities = [SiteEntity::class, SiteResultEntity::class, AccountUsageEntity::class],
    version = 4,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun siteDao(): SiteDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "llm_api_dashboard.db",
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_1_3,
                        MIGRATION_1_4,
                        MIGRATION_2_4,
                    )
                    .build()
                    .also { instance = it }
            }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sites ADD COLUMN cacheReadPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sites ADD COLUMN rechargeRate REAL NOT NULL DEFAULT 1.0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addLoginColumns(db)
                createAccountUsageTable(db)
            }
        }

        private val MIGRATION_1_3 = object : Migration(1, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sites ADD COLUMN cacheReadPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sites ADD COLUMN rechargeRate REAL NOT NULL DEFAULT 1.0")
                addLoginColumns(db)
                createAccountUsageTable(db)
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addBalanceSourceColumn(db)
            }
        }

        private val MIGRATION_1_4 = object : Migration(1, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sites ADD COLUMN cacheReadPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sites ADD COLUMN rechargeRate REAL NOT NULL DEFAULT 1.0")
                addLoginColumns(db)
                addBalanceSourceColumn(db)
                createAccountUsageTable(db)
            }
        }

        private val MIGRATION_2_4 = object : Migration(2, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addLoginColumns(db)
                addBalanceSourceColumn(db)
                createAccountUsageTable(db)
            }
        }

        private fun addLoginColumns(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE sites ADD COLUMN accountProvider TEXT NOT NULL DEFAULT 'NONE'")
            db.execSQL("ALTER TABLE sites ADD COLUMN loginTokenFetchedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE sites ADD COLUMN loginInvalid INTEGER NOT NULL DEFAULT 0")
        }

        private fun addBalanceSourceColumn(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE sites ADD COLUMN balanceSource TEXT NOT NULL DEFAULT 'API_KEY'")
        }

        private fun createAccountUsageTable(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS account_usage (
                    siteId TEXT NOT NULL PRIMARY KEY,
                    provider TEXT NOT NULL,
                    summaryJson TEXT,
                    amountJson TEXT,
                    costJson TEXT,
                    selfJson TEXT,
                    isSuccess INTEGER NOT NULL,
                    errorMessage TEXT,
                    fetchedAt INTEGER NOT NULL,
                    FOREIGN KEY(siteId) REFERENCES sites(id) ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_account_usage_siteId ON account_usage(siteId)")
        }
    }
}
