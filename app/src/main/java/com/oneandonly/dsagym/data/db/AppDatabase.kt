package com.oneandonly.dsagym.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.oneandonly.dsagym.data.model.Attempt
import com.oneandonly.dsagym.data.model.MistakeCard
import com.oneandonly.dsagym.data.model.Profile
import com.oneandonly.dsagym.data.model.SkillStat

@Database(
    entities = [Attempt::class, SkillStat::class, MistakeCard::class, Profile::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun attemptDao(): AttemptDao
    abstract fun skillStatDao(): SkillStatDao
    abstract fun mistakeCardDao(): MistakeCardDao
    abstract fun profileDao(): ProfileDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "invisible_steps.db"
                ).fallbackToDestructiveMigration(true).build().also { instance = it }
            }
        }
    }
}
