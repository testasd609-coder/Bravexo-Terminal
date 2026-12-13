package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AccessRequestDao
import com.example.data.local.dao.ActionLogDao
import com.example.data.local.dao.AuthAccountDao
import com.example.data.local.dao.CalloutDao
import com.example.data.local.dao.FilterPresetDao
import com.example.data.local.dao.PositionDao
import com.example.data.local.dao.ProfileDao
import com.example.data.local.dao.TokenDao
import com.example.data.local.dao.TradeFillDao
import com.example.data.local.dao.WalletDao
import com.example.data.local.entity.AccessRequestEntity
import com.example.data.local.entity.ActionLogEntity
import com.example.data.local.entity.AuthAccountEntity
import com.example.data.local.entity.CalloutEntity
import com.example.data.local.entity.FilterPresetEntity
import com.example.data.local.entity.PositionEntity
import com.example.data.local.entity.ProfileEntity
import com.example.data.local.entity.TokenEntity
import com.example.data.local.entity.TradeFillEntity
import com.example.data.local.entity.WalletStateEntity

@Database(
    entities = [
        TokenEntity::class,
        WalletStateEntity::class,
        PositionEntity::class,
        TradeFillEntity::class,
        CalloutEntity::class,
        FilterPresetEntity::class,
        ActionLogEntity::class,
        ProfileEntity::class,
        AuthAccountEntity::class,
        AccessRequestEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class BravexoDatabase : RoomDatabase() {
    abstract fun tokenDao(): TokenDao
    abstract fun walletDao(): WalletDao
    abstract fun positionDao(): PositionDao
    abstract fun tradeFillDao(): TradeFillDao
    abstract fun calloutDao(): CalloutDao
    abstract fun filterPresetDao(): FilterPresetDao
    abstract fun actionLogDao(): ActionLogDao
    abstract fun profileDao(): ProfileDao
    abstract fun authAccountDao(): AuthAccountDao
    abstract fun accessRequestDao(): AccessRequestDao

    companion object {
        @Volatile
        private var INSTANCE: BravexoDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Multi-launchpad & audit telemetry on tokens
                db.execSQL("ALTER TABLE tokens ADD COLUMN launchpad TEXT NOT NULL DEFAULT 'pump.fun'")
                db.execSQL("ALTER TABLE tokens ADD COLUMN liquidityUsd REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE tokens ADD COLUMN holderCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tokens ADD COLUMN topHoldersPercent REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE tokens ADD COLUMN organicScore REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE tokens ADD COLUMN mintAuthDisabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE tokens ADD COLUMN freezeAuthDisabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE tokens ADD COLUMN isVerified INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tokens_launchpad ON tokens(launchpad)")

                // Extended pro filters on filter_presets
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN launchpadsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN excludeKeywords TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN maxVolumeSol REAL")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN minLiquidityUsd REAL")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN minHolders INTEGER")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN maxTopHoldersPct REAL")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN minCurvePct REAL")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN maxCurvePct REAL")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN maxAgeMinutes INTEGER")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN minTxns INTEGER")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN requireTwitter INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN requireWebsite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN requireTelegram INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN requireAnySocial INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN requireSafeAudit INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE filter_presets ADD COLUMN sortMode TEXT NOT NULL DEFAULT 'DEFAULT'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // USDC balance & Display Currency toggle on wallet_state
                db.execSQL("ALTER TABLE wallet_state ADD COLUMN usdcBalance REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE wallet_state ADD COLUMN displayCurrency TEXT NOT NULL DEFAULT 'SOL'")

                // Auth accounts table (PBKDF2 hashed credentials & role-based access)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS auth_accounts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        username TEXT NOT NULL,
                        email TEXT NOT NULL,
                        passwordHash TEXT NOT NULL,
                        passwordSalt TEXT NOT NULL,
                        role TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        isSessionActive INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_auth_accounts_username ON auth_accounts(username)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_auth_accounts_email ON auth_accounts(email)")

                // Access requests log table (auto-dispatched to kontakt@bravexo.pl)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS access_requests (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        requestedUsername TEXT NOT NULL,
                        email TEXT NOT NULL,
                        note TEXT NOT NULL,
                        deliveryStatus TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_access_requests_createdAtMillis ON access_requests(createdAtMillis)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN lastHandleChangeMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN boundUsername TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): BravexoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BravexoDatabase::class.java,
                    "bravexo_terminal.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
