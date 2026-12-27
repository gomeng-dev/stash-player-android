package gomeng.dev.stashplayer.core.local

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver
import java.util.concurrent.TimeUnit

@Database(
    entities = [
        LocalFavoriteSceneEntity::class,
        LocalSceneListItemEntity::class,
        LocalSavedVideoFilterEntity::class,
        LocalSavedGalleryFilterEntity::class,
        LocalSavedImageFilterEntity::class,
        LocalShortsInteractionEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class StashLocalDatabase : RoomDatabase() {
    abstract fun localLibraryDao(): StashLocalLibraryDao
    internal val savedScenes = SavedSceneRows()

    companion object {
        private val databases = mutableMapOf<String, StashLocalDatabase>()

        @Synchronized
        internal fun get(context: Context, name: String): StashLocalDatabase =
            databases.getOrPut(name) { open(context, name) }

        // Release idle SQLite handles when switching between profiles.
        @OptIn(androidx.room3.ExperimentalRoomApi::class)
        internal fun open(context: Context, name: String): StashLocalDatabase =
            Room.databaseBuilder<StashLocalDatabase>(context.applicationContext, name)
                .setDriver(AndroidSQLiteDriver())
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .setAutoCloseTimeout(1, TimeUnit.MINUTES)
                .build()
    }
}
