package ca.gbc.restaurantguide.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import ca.gbc.restaurantguide.data.SAMPLE_RESTAURANTS

/**
 * The app's SQLite database (file `restaurant_guide.db`), created by Room.
 * Use [getInstance] so the whole app shares a single connection.
 */
@Database(
    entities = [
        RestaurantEntity::class,
        PhoneEntity::class,
        TagEntity::class,
        RestaurantTagCrossRef::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun restaurantDao(): RestaurantDao
    abstract fun tagDao(): TagDao
    abstract fun phoneDao(): PhoneDao

    companion object {
        private const val DATABASE_NAME = "restaurant_guide.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addCallback(SeedCallback)
                    .build()
                    .also { instance = it }
            }
    }

    /**
     * onCreate runs only once, when the database file is first created (first install,
     * or after "Clear data"). It writes the sample restaurants directly with SQL, on the
     * same background thread that is opening the database, so the very first query
     * already sees them.
     */
    private object SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            val tagIds = mutableMapOf<String, Long>() // lowercase tag name -> id
            val now = System.currentTimeMillis()

            SAMPLE_RESTAURANTS.forEachIndexed { index, sample ->
                val restaurantId = db.insert("restaurants", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                    put("name", sample.name)
                    put("address", sample.address)
                    put("description", sample.description)
                    put("rating", sample.rating)
                    put("createdAt", now + index) // keeps the list order for "Newest" sorting
                })

                for (phone in sample.phones) {
                    db.insert("phones", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                        put("restaurantId", restaurantId)
                        put("number", phone)
                    })
                }

                for (tag in sample.tags) {
                    val tagId = tagIds.getOrPut(tag.lowercase()) {
                        db.insert("tags", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                            put("name", tag)
                        })
                    }
                    db.insert("restaurant_tags", SQLiteDatabase.CONFLICT_IGNORE, ContentValues().apply {
                        put("restaurantId", restaurantId)
                        put("tagId", tagId)
                    })
                }
            }
        }
    }
}
