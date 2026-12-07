package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.BuildOutputType
import com.example.data.model.BuildStatus
import com.example.data.model.ProjectFramework

class BuildBoxTypeConverters {
    @TypeConverter
    fun fromFramework(value: ProjectFramework): String = value.name

    @TypeConverter
    fun toFramework(value: String): ProjectFramework =
        runCatching { ProjectFramework.valueOf(value) }.getOrDefault(ProjectFramework.FLUTTER)

    @TypeConverter
    fun fromBuildType(value: BuildOutputType): String = value.name

    @TypeConverter
    fun toBuildType(value: String): BuildOutputType =
        runCatching { BuildOutputType.valueOf(value) }.getOrDefault(BuildOutputType.RELEASE_APK)

    @TypeConverter
    fun fromBuildStatus(value: BuildStatus): String = value.name

    @TypeConverter
    fun toBuildStatus(value: String): BuildStatus =
        runCatching { BuildStatus.valueOf(value) }.getOrDefault(BuildStatus.SUCCESS)
}

@Database(
    entities = [ProjectEntity::class, BuildRunEntity::class, KeystoreEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(BuildBoxTypeConverters::class)
abstract class BuildBoxDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun buildRunDao(): BuildRunDao
    abstract fun keystoreDao(): KeystoreDao

    companion object {
        @Volatile
        private var INSTANCE: BuildBoxDatabase? = null

        fun getInstance(context: Context): BuildBoxDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BuildBoxDatabase::class.java,
                    "buildbox.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
