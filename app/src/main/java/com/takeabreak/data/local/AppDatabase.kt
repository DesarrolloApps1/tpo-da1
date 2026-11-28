package com.takeabreak.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [BreakSessionEntity::class, BusinessEntity::class, RewardEntity::class, RedemptionEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun breakDao(): BreakDao
    abstract fun catalogDao(): CatalogDao
    abstract fun redemptionDao(): RedemptionDao

    companion object {
        // Las pausas ya guardadas quedan sin bonus
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE break_sessions ADD COLUMN bonusPoints INTEGER NOT NULL DEFAULT 0")
            }
        }

        // Los comercios guardados no traen categoría: con updatedAt en 0 el próximo sync pide todo el catálogo
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE businesses ADD COLUMN category TEXT NOT NULL DEFAULT 'OTHER'")
                db.execSQL("UPDATE rewards SET updatedAt = 0")
            }
        }
    }
}
