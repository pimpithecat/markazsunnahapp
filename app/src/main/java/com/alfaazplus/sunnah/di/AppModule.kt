package com.alfaazplus.sunnah.di

import android.app.Application
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.alfaazplus.sunnah.db.databases.HadithDatabase
import com.alfaazplus.sunnah.db.databases.HadithDatabaseLegacy
import com.alfaazplus.sunnah.db.databases.ScholarsDatabase
import com.alfaazplus.sunnah.db.databases.SearchIndexDatabase
import com.alfaazplus.sunnah.db.databases.UserDatabase
import com.alfaazplus.sunnah.db.databases.UserDatabaseLegacy
import com.alfaazplus.sunnah.repository.hadith.HadithRepository
import com.alfaazplus.sunnah.repository.hadith.SearchRepository
import com.alfaazplus.sunnah.repository.userdata.UserRepository
import dagger.Module
import kotlinx.coroutines.Dispatchers
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideAppDatabaseLegacy(app: Application): HadithDatabaseLegacy {
        return Room
            .databaseBuilder(app, HadithDatabaseLegacy::class.java, "sunnah_app_db")
            .fallbackToDestructiveMigration(false)
            .build()
    }

    @Provides
    @Singleton
    fun provideUserDatabaseLegacy(app: Application): UserDatabaseLegacy {
        return Room
            .databaseBuilder(app, UserDatabaseLegacy::class.java, "user_db")
            .build()
    }

    @Provides
    @Singleton
    fun provideScholarsDatabase(app: Application): ScholarsDatabase {
        ensureScholarsDatabaseFile(app)

        return Room
            .databaseBuilder(app, ScholarsDatabase::class.java, SCHOLARS_DB_NAME)
            .fallbackToDestructiveMigration(true)
            .build()
    }

    /**
     * Room 3's pre-packaged copy driver can leave an empty database behind when
     * the asset stream is not ready yet (fresh install after `pm clear`). Copy
     * the pre-built scholars database ourselves so the 25k+ narrators are
     * always available before Room opens the file.
     */
    private fun ensureScholarsDatabaseFile(app: Application) {
        val databaseFile = app.getDatabasePath(SCHOLARS_DB_NAME)
        if (databaseFile.exists() && databaseFile.length() >= MIN_SCHOLARS_DB_SIZE) {
            return
        }

        databaseFile.parentFile?.mkdirs()
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            val stale = java.io.File(databaseFile.path + suffix)
            if (stale.exists()) stale.delete()
        }

        app.assets.open(SCHOLARS_ASSET_NAME).use { input ->
            databaseFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
    }

    private const val SCHOLARS_DB_NAME = "scholars_db"
    private const val SCHOLARS_ASSET_NAME = "scholars_info.db"
    private const val MIN_SCHOLARS_DB_SIZE = 1_000_000L

    @Provides
    @Singleton
    fun provideUserDatabase(app: Application): UserDatabase {
        return Room
            .databaseBuilder(app, UserDatabase::class.java, "user_db_2")
            .build()
    }

    @Provides
    @Singleton
    fun provideHadithDatabase(app: Application): HadithDatabase {
        return Room
            .databaseBuilder(app, HadithDatabase::class.java, "sunnahapp_db")
            .fallbackToDestructiveMigration(false)
            .build()
    }

    @Provides
    @Singleton
    fun provideSearchDatabase(app: Application): SearchIndexDatabase {
        return Room
            .databaseBuilder(app, SearchIndexDatabase::class.java, "search_index")
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .fallbackToDestructiveMigration(true)
            .build()
    }

    @Provides
    @Singleton
    fun provideHadithRepository2(hadithDb: HadithDatabase, scholarsDb: ScholarsDatabase): HadithRepository {
        return HadithRepository(hadithDb, scholarsDb.scholarsDao)
    }

    @Provides
    @Singleton
    fun provideUserRepository(hadithDb: HadithDatabase, userDb: UserDatabase): UserRepository {
        return UserRepository(hadithDb.hadithDao, userDb.dao)
    }

    @Provides
    @Singleton
    fun provideSearchRepository(searchDb: SearchIndexDatabase, hadithRepo: HadithRepository): SearchRepository {
        return SearchRepository( searchDb, hadithRepo)
    }
}
