package uz.muzaffariy.btstask.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

internal fun createAppDatabaseBuilder(context: Context): RoomDatabase.Builder<AppDatabase> {
    val databaseFile = context.applicationContext.getDatabasePath(DATABASE_FILE_NAME)
    return Room.databaseBuilder<AppDatabase>(
        context = context.applicationContext,
        name = databaseFile.absolutePath,
    )
}
