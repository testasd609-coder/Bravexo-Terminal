package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.ActionLogDao
import com.example.data.local.dao.CalloutDao
import com.example.data.local.dao.FilterPresetDao
import com.example.data.local.dao.PositionDao
import com.example.data.local.dao.ProfileDao
import com.example.data.local.dao.TokenDao
import com.example.data.local.dao.TradeFillDao
import com.example.data.local.dao.WalletDao
import com.example.data.local.entity.ActionLogEntity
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
        ProfileEntity::class
    ],
    version = 1,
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

    companion object {
        @Volatile
        private var INSTANCE: BravexoDatabase? = null

        fun getInstance(context: Context): BravexoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BravexoDatabase::class.java,
                    "bravexo_terminal.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
