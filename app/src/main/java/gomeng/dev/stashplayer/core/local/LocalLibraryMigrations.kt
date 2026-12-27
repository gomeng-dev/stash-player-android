package gomeng.dev.stashplayer.core.local

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS local_shorts_interactions (
                sceneId TEXT NOT NULL PRIMARY KEY,
                explicitFeedback TEXT NOT NULL,
                impressionCount INTEGER NOT NULL,
                completedCount INTEGER NOT NULL,
                skipCount INTEGER NOT NULL,
                replayCount INTEGER NOT NULL,
                totalWatchMs INTEGER NOT NULL,
                lastProgress REAL NOT NULL,
                tagIdsSnapshot TEXT NOT NULL,
                studioSnapshot TEXT,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }
}

internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS local_saved_gallery_filters (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                serializedFilter TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }
}

internal val MIGRATION_3_4 = object : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS local_saved_image_filters (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                serializedFilter TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }
}
