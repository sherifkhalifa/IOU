package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.FolderEntity
import com.example.data.model.PersonEntity

@Database(
    entities = [
        PersonEntity::class,
        DebtPaybackEntity::class,
        FolderEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao
    abstract fun debtPaybackDao(): DebtPaybackDao
    abstract fun folderDao(): FolderDao

    companion object {
        const val DB_NAME = "iou_backup.sqlite"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
