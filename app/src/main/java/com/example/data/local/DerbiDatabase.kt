package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "tjk_cache")
data class TjkCacheEntity(
    @PrimaryKey val cacheKey: String, // e.g. "2026-12-02_YARISLAR" or "2026-12-02_VELIEFENDI_FULL"
    val programDate: String,
    val hipKey: String,
    val payloadType: String,
    val rawJson: String,
    val retrievedAtMillis: Long
)

@Entity(tableName = "career_save")
data class CareerSaveEntity(
    @PrimaryKey val id: Int = 1,
    val schemaVersion: Int = 1,
    val jsonBlob: String,
    val updatedAtMillis: Long
)

@Dao
interface TjkCacheDao {
    @Query("SELECT * FROM tjk_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun getByKey(key: String): TjkCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TjkCacheEntity)

    @Query("DELETE FROM tjk_cache WHERE retrievedAtMillis < :cutoffMillis")
    suspend fun purgeOlderThan(cutoffMillis: Long)
}

@Dao
interface CareerSaveDao {
    @Query("SELECT * FROM career_save WHERE id = 1 LIMIT 1")
    fun observeSave(): Flow<CareerSaveEntity?>

    @Query("SELECT * FROM career_save WHERE id = 1 LIMIT 1")
    suspend fun getSaveOnce(): CareerSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CareerSaveEntity)
}

@Database(
    entities = [TjkCacheEntity::class, CareerSaveEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DerbiDatabase : RoomDatabase() {
    abstract fun tjkCacheDao(): TjkCacheDao
    abstract fun careerSaveDao(): CareerSaveDao

    companion object {
        @Volatile
        private var INSTANCE: DerbiDatabase? = null

        fun getInstance(context: Context): DerbiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DerbiDatabase::class.java,
                    "derbi_arena_db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}

private val Context.settingsDataStore by preferencesDataStore(name = "derbi_settings")

data class GameSettings(
    val masterVolume: Float = 0.85f,
    val effectsVolume: Float = 0.85f,
    val crowdVolume: Float = 0.70f,
    val announcerEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val simplifiedControls: Boolean = false,
    val reducedMotion: Boolean = false,
    val largeTextMode: Boolean = false,
    val lowQuality3D: Boolean = false,
    val keepScreenOn: Boolean = true,
    val jockeyNickname: String = "Çırak Jokey"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val MASTER_VOL = floatPreferencesKey("master_vol")
        val FX_VOL = floatPreferencesKey("fx_vol")
        val CROWD_VOL = floatPreferencesKey("crowd_vol")
        val ANNOUNCER = booleanPreferencesKey("announcer")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SIMPLIFIED = booleanPreferencesKey("simplified")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val LOW_QUALITY = booleanPreferencesKey("low_quality")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val NICKNAME = stringPreferencesKey("nickname")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            masterVolume = prefs[Keys.MASTER_VOL] ?: 0.85f,
            effectsVolume = prefs[Keys.FX_VOL] ?: 0.85f,
            crowdVolume = prefs[Keys.CROWD_VOL] ?: 0.70f,
            announcerEnabled = prefs[Keys.ANNOUNCER] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            simplifiedControls = prefs[Keys.SIMPLIFIED] ?: false,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            largeTextMode = prefs[Keys.LARGE_TEXT] ?: false,
            lowQuality3D = prefs[Keys.LOW_QUALITY] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            jockeyNickname = prefs[Keys.NICKNAME] ?: "Çırak Jokey"
        )
    }

    suspend fun updateSettings(transform: (GameSettings) -> GameSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = GameSettings(
                masterVolume = prefs[Keys.MASTER_VOL] ?: 0.85f,
                effectsVolume = prefs[Keys.FX_VOL] ?: 0.85f,
                crowdVolume = prefs[Keys.CROWD_VOL] ?: 0.70f,
                announcerEnabled = prefs[Keys.ANNOUNCER] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
                simplifiedControls = prefs[Keys.SIMPLIFIED] ?: false,
                reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
                largeTextMode = prefs[Keys.LARGE_TEXT] ?: false,
                lowQuality3D = prefs[Keys.LOW_QUALITY] ?: false,
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
                jockeyNickname = prefs[Keys.NICKNAME] ?: "Çırak Jokey"
            )
            val next = transform(current)
            prefs[Keys.MASTER_VOL] = next.masterVolume
            prefs[Keys.FX_VOL] = next.effectsVolume
            prefs[Keys.CROWD_VOL] = next.crowdVolume
            prefs[Keys.ANNOUNCER] = next.announcerEnabled
            prefs[Keys.HAPTICS] = next.hapticsEnabled
            prefs[Keys.SIMPLIFIED] = next.simplifiedControls
            prefs[Keys.REDUCED_MOTION] = next.reducedMotion
            prefs[Keys.LARGE_TEXT] = next.largeTextMode
            prefs[Keys.LOW_QUALITY] = next.lowQuality3D
            prefs[Keys.KEEP_SCREEN_ON] = next.keepScreenOn
            prefs[Keys.NICKNAME] = next.jockeyNickname.take(24)
        }
    }
}
