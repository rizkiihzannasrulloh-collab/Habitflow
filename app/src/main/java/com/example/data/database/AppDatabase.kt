package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.AppDao
import com.example.data.model.*

@Database(
    entities = [
        Category::class,
        Habit::class,
        HabitLog::class,
        Todo::class,
        Setting::class,
        StatisticsCache::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "habitflow_database"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Prepopulate standard categories on database creation
                            db.execSQL("INSERT INTO categories (name, colorHex, iconName) VALUES ('Health', '#FF7D7D', 'favorite')")
                            db.execSQL("INSERT INTO categories (name, colorHex, iconName) VALUES ('Fitness', '#7DDF7D', 'fitness_center')")
                            db.execSQL("INSERT INTO categories (name, colorHex, iconName) VALUES ('Mind', '#C77DFF', 'self_improvement')")
                            db.execSQL("INSERT INTO categories (name, colorHex, iconName) VALUES ('Work', '#7DBCFF', 'architecture')")
                            db.execSQL("INSERT INTO categories (name, colorHex, iconName) VALUES ('Finance', '#FFE47D', 'euro_symbol')")
                            db.execSQL("INSERT INTO categories (name, colorHex, iconName) VALUES ('General', '#D1D5DB', 'category')")
                            
                            // Prepopulate initial system settings
                            db.execSQL("INSERT INTO settings (`key`, `value`) VALUES ('dark_mode', 'true')")
                            db.execSQL("INSERT INTO settings (`key`, `value`) VALUES ('visual_theme', 'ONYX')")
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
