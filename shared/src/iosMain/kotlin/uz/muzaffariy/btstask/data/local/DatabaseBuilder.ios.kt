package uz.muzaffariy.btstask.data.local

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
internal fun createAppDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val documentDirectory =
        NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        )
    val documentDirectoryPath =
        requireNotNull(documentDirectory?.path) { "iOS document directory is unavailable" }
    return Room.databaseBuilder<AppDatabase>(name = "$documentDirectoryPath/$DATABASE_FILE_NAME")
}
