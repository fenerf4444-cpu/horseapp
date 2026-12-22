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
    val menuMusicEnabled: Boolean = true,
    val menuMusicVolume: Float = 0.48f,
    val announcerEnabled: Boolean = true,
    val announcerPace: com.example.domain.AnnouncerPace = com.example.domain.AnnouncerPace.HEYECANLI,
    val hapticsEnabled: Boolean = true,
    val difficultyPreset: com.example.domain.DifficultyPreset = com.example.domain.DifficultyPreset.DENGELI,
    val defaultControlMode: String = "MANUEL",
    val defaultCameraMode: String = "CHASE",
    val showStyleGuides: Boolean = true,
    val cinematicFinishCam: Boolean = true,
    val lightingPreference: com.example.domain.LightingPreference = com.example.domain.LightingPreference.OTOMATIK,
    val simplifiedControls: Boolean = false,
    val reducedMotion: Boolean = false,
    val largeTextMode: Boolean = false,
    val lowQuality3D: Boolean = false,
    val keepScreenOn: Boolean = true,
    val jockeyNickname: String = "Çırak Jokey",
    val customCoatHex: String = "",
    val customSilkHex: String = ""
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val MASTER_VOL = floatPreferencesKey("master_vol")
        val FX_VOL = floatPreferencesKey("fx_vol")
        val CROWD_VOL = floatPreferencesKey("crowd_vol")
        val MENU_MUSIC_ON = booleanPreferencesKey("menu_music_on")
        val MENU_MUSIC_VOL = floatPreferencesKey("menu_music_vol")
        val ANNOUNCER = booleanPreferencesKey("announcer")
        val ANNOUNCER_PACE = stringPreferencesKey("announcer_pace")
        val HAPTICS = booleanPreferencesKey("haptics")
        val DIFFICULTY_PRESET = stringPreferencesKey("difficulty_preset")
        val DEFAULT_CONTROL_MODE = stringPreferencesKey("default_control_mode")
        val DEFAULT_CAMERA_MODE = stringPreferencesKey("default_camera_mode")
        val SHOW_STYLE_GUIDES = booleanPreferencesKey("show_style_guides")
        val CINEMATIC_FINISH_CAM = booleanPreferencesKey("cinematic_finish_cam")
        val LIGHTING_PREF = stringPreferencesKey("lighting_pref")
        val SIMPLIFIED = booleanPreferencesKey("simplified")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val LOW_QUALITY = booleanPreferencesKey("low_quality")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val NICKNAME = stringPreferencesKey("nickname")
        val CUSTOM_COAT_HEX = stringPreferencesKey("custom_coat_hex")
        val CUSTOM_SILK_HEX = stringPreferencesKey("custom_silk_hex")
    }

    private fun readFromPrefs(prefs: androidx.datastore.preferences.core.Preferences): GameSettings {
        val paceStr = prefs[Keys.ANNOUNCER_PACE] ?: com.example.domain.AnnouncerPace.HEYECANLI.name
        val diffStr = prefs[Keys.DIFFICULTY_PRESET] ?: com.example.domain.DifficultyPreset.DENGELI.name
        val lightStr = prefs[Keys.LIGHTING_PREF] ?: com.example.domain.LightingPreference.OTOMATIK.name
        return GameSettings(
            masterVolume = prefs[Keys.MASTER_VOL] ?: 0.85f,
            effectsVolume = prefs[Keys.FX_VOL] ?: 0.85f,
            crowdVolume = prefs[Keys.CROWD_VOL] ?: 0.70f,
            menuMusicEnabled = prefs[Keys.MENU_MUSIC_ON] ?: true,
            menuMusicVolume = prefs[Keys.MENU_MUSIC_VOL] ?: 0.48f,
            announcerEnabled = prefs[Keys.ANNOUNCER] ?: true,
            announcerPace = runCatching { com.example.domain.AnnouncerPace.valueOf(paceStr) }
                .getOrDefault(com.example.domain.AnnouncerPace.HEYECANLI),
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            difficultyPreset = runCatching { com.example.domain.DifficultyPreset.valueOf(diffStr) }
                .getOrDefault(com.example.domain.DifficultyPreset.DENGELI),
            defaultControlMode = prefs[Keys.DEFAULT_CONTROL_MODE] ?: "MANUEL",
            defaultCameraMode = prefs[Keys.DEFAULT_CAMERA_MODE] ?: "CHASE",
            showStyleGuides = prefs[Keys.SHOW_STYLE_GUIDES] ?: true,
            cinematicFinishCam = prefs[Keys.CINEMATIC_FINISH_CAM] ?: true,
            lightingPreference = runCatching { com.example.domain.LightingPreference.valueOf(lightStr) }
                .getOrDefault(com.example.domain.LightingPreference.OTOMATIK),
            simplifiedControls = prefs[Keys.SIMPLIFIED] ?: false,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            largeTextMode = prefs[Keys.LARGE_TEXT] ?: false,
            lowQuality3D = prefs[Keys.LOW_QUALITY] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            jockeyNickname = prefs[Keys.NICKNAME] ?: "Çırak Jokey",
            customCoatHex = prefs[Keys.CUSTOM_COAT_HEX] ?: "",
            customSilkHex = prefs[Keys.CUSTOM_SILK_HEX] ?: ""
        )
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        readFromPrefs(prefs)
    }

    suspend fun updateSettings(transform: (GameSettings) -> GameSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = readFromPrefs(prefs)
            val next = transform(current)
            prefs[Keys.MASTER_VOL] = next.masterVolume
            prefs[Keys.FX_VOL] = next.effectsVolume
            prefs[Keys.CROWD_VOL] = next.crowdVolume
            prefs[Keys.MENU_MUSIC_ON] = next.menuMusicEnabled
            prefs[Keys.MENU_MUSIC_VOL] = next.menuMusicVolume
            prefs[Keys.ANNOUNCER] = next.announcerEnabled
            prefs[Keys.ANNOUNCER_PACE] = next.announcerPace.name
            prefs[Keys.HAPTICS] = next.hapticsEnabled
            prefs[Keys.DIFFICULTY_PRESET] = next.difficultyPreset.name
            prefs[Keys.DEFAULT_CONTROL_MODE] = next.defaultControlMode
            prefs[Keys.DEFAULT_CAMERA_MODE] = next.defaultCameraMode
            prefs[Keys.SHOW_STYLE_GUIDES] = next.showStyleGuides
            prefs[Keys.CINEMATIC_FINISH_CAM] = next.cinematicFinishCam
            prefs[Keys.LIGHTING_PREF] = next.lightingPreference.name
            prefs[Keys.SIMPLIFIED] = next.simplifiedControls
            prefs[Keys.REDUCED_MOTION] = next.reducedMotion
            prefs[Keys.LARGE_TEXT] = next.largeTextMode
            prefs[Keys.LOW_QUALITY] = next.lowQuality3D
            prefs[Keys.KEEP_SCREEN_ON] = next.keepScreenOn
            prefs[Keys.NICKNAME] = next.jockeyNickname.take(24)
            prefs[Keys.CUSTOM_COAT_HEX] = next.customCoatHex.take(12)
            prefs[Keys.CUSTOM_SILK_HEX] = next.customSilkHex.take(12)
        }
    }
}
