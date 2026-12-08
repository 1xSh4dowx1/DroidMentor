package com.example.droidmentor.data.room

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * The database where the conversations are stored. Its schema is exported to app/schemas, so that
 * its evolution is versioned and migrations can be tested.
 */
@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class DroidMentorDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao

    companion object {
        /**
         * The name of the database file.
         */
        const val NAME = "droid-mentor.db"
    }
}
