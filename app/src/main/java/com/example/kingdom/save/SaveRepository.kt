package com.example.kingdom.save

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.kingdom.core.GameConstants
import com.example.kingdom.core.GameSettings
import com.example.kingdom.core.GraphicsQuality
import com.example.kingdom.store.PaymentGateway
import com.example.kingdom.store.StoreState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kingdomSettingsStore by preferencesDataStore(name = "kingdom_settings")

data class SaveSlotSummary(
    val slotId: Int,
    val title: String,
    val schemaVersion: Int,
    val dayNumber: Int,
    val population: Int,
    val gold: Int,
    val buildingsCount: Int,
    val updatedAtMillis: Long,
)

class SaveRepository(
    private val context: Context,
    private val dao: SaveSlotDao,
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(KingdomSaveDto::class.java)

    val saveSummaries: Flow<List<SaveSlotSummary>> = dao.observeSlots().map { entities ->
        entities.map {
            SaveSlotSummary(
                slotId = it.slotId,
                title = it.title,
                schemaVersion = it.schemaVersion,
                dayNumber = it.dayNumber,
                population = it.population,
                gold = it.gold,
                buildingsCount = it.buildingsCount,
                updatedAtMillis = it.updatedAtMillis,
            )
        }
    }

    val settingsFlow: Flow<GameSettings> = context.kingdomSettingsStore.data.map { prefs ->
        GameSettings(
            graphicsQuality = runCatching {
                GraphicsQuality.valueOf(prefs[KEY_GFX] ?: GraphicsQuality.HIGH.name)
            }.getOrDefault(GraphicsQuality.HIGH),
            soundEnabled = prefs[KEY_SOUND] ?: true,
            sfxVolume = prefs[KEY_SFX_VOL] ?: 0.8f,
            musicEnabled = prefs[KEY_MUSIC] ?: true,
            musicVolume = prefs[KEY_MUSIC_VOL] ?: 0.45f,
            dayNightEnabled = prefs[KEY_DAY_NIGHT] ?: true,
            fogOfWarEnabled = prefs[KEY_FOG] ?: true,
            showGridOverlay = prefs[KEY_GRID] ?: false,
            showWildlife = prefs[KEY_WILDLIFE] ?: true,
            showParticles = prefs[KEY_PARTICLES] ?: true,
            autoSaveEnabled = prefs[KEY_AUTO_SAVE] ?: true,
            cameraPanSensitivity = prefs[KEY_PAN_SENS] ?: 1.0f,
            showFloatingNumbers = prefs[KEY_FLOATING] ?: true,
        )
    }

    val storeStateFlow: Flow<StoreState> = context.kingdomSettingsStore.data.map { prefs ->
        val pendingCsv = prefs[KEY_STORE_PENDING_SKUS] ?: ""
        StoreState(
            adsRemoved = prefs[KEY_STORE_ADS_REMOVED] ?: false,
            cheatsUnlocked = prefs[KEY_STORE_CHEATS_UNLOCKED] ?: false,
            selectedGateway = PaymentGateway.BAZAAR,
            ownedNonConsumables = prefs[KEY_STORE_OWNED] ?: emptySet(),
            vaultGold = prefs[KEY_STORE_VAULT_GOLD] ?: 0,
            pendingItemSkus = if (pendingCsv.isBlank()) emptyList() else pendingCsv.split(',').filter { it.isNotBlank() },
            processedPurchaseTokens = prefs[KEY_STORE_TOKENS] ?: emptySet(),
            totalPurchases = prefs[KEY_STORE_TOTAL_PURCHASES] ?: 0,
        )
    }

    suspend fun saveGame(slotId: Int, title: String, dto: KingdomSaveDto) {
        val json = adapter.toJson(dto)
        dao.upsertSlot(
            SaveSlotEntity(
                slotId = slotId,
                title = title,
                schemaVersion = dto.schemaVersion,
                dayNumber = dto.dayNumber,
                population = dto.population,
                gold = dto.resources.gold,
                buildingsCount = dto.buildings.size,
                updatedAtMillis = System.currentTimeMillis(),
                payloadJson = json,
            )
        )
    }

    suspend fun loadGame(slotId: Int): KingdomSaveDto? {
        val entity = dao.getSlot(slotId) ?: return null
        return runCatching {
            val dto = adapter.fromJson(entity.payloadJson) ?: return null
            if (dto.schemaVersion < GameConstants.SAVE_SCHEMA_VERSION) {
                dto.copy(schemaVersion = GameConstants.SAVE_SCHEMA_VERSION)
            } else dto
        }.getOrNull()
    }

    suspend fun deleteSlot(slotId: Int) {
        dao.deleteSlot(slotId)
    }

    suspend fun updateSettings(settings: GameSettings) {
        context.kingdomSettingsStore.edit { prefs ->
            prefs[KEY_GFX] = settings.graphicsQuality.name
            prefs[KEY_SOUND] = settings.soundEnabled
            prefs[KEY_SFX_VOL] = settings.sfxVolume
            prefs[KEY_MUSIC] = settings.musicEnabled
            prefs[KEY_MUSIC_VOL] = settings.musicVolume
            prefs[KEY_DAY_NIGHT] = settings.dayNightEnabled
            prefs[KEY_FOG] = settings.fogOfWarEnabled
            prefs[KEY_GRID] = settings.showGridOverlay
            prefs[KEY_WILDLIFE] = settings.showWildlife
            prefs[KEY_PARTICLES] = settings.showParticles
            prefs[KEY_AUTO_SAVE] = settings.autoSaveEnabled
            prefs[KEY_PAN_SENS] = settings.cameraPanSensitivity
            prefs[KEY_FLOATING] = settings.showFloatingNumbers
        }
    }

    suspend fun updateStoreState(state: StoreState) {
        context.kingdomSettingsStore.edit { prefs ->
            prefs[KEY_STORE_ADS_REMOVED] = state.adsRemoved
            prefs[KEY_STORE_CHEATS_UNLOCKED] = state.cheatsUnlocked
            prefs[KEY_STORE_GATEWAY] = state.selectedGateway.name
            prefs[KEY_STORE_OWNED] = state.ownedNonConsumables
            prefs[KEY_STORE_VAULT_GOLD] = state.vaultGold.coerceAtLeast(0)
            prefs[KEY_STORE_PENDING_SKUS] = state.pendingItemSkus.joinToString(",")
            prefs[KEY_STORE_TOKENS] = state.processedPurchaseTokens
            prefs[KEY_STORE_TOTAL_PURCHASES] = state.totalPurchases.coerceAtLeast(0)
        }
    }

    companion object {
        private val KEY_GFX = stringPreferencesKey("graphics_quality")
        private val KEY_SOUND = booleanPreferencesKey("sound_enabled")
        private val KEY_SFX_VOL = floatPreferencesKey("sfx_volume")
        private val KEY_MUSIC = booleanPreferencesKey("music_enabled")
        private val KEY_MUSIC_VOL = floatPreferencesKey("music_volume")
        private val KEY_DAY_NIGHT = booleanPreferencesKey("day_night_enabled")
        private val KEY_FOG = booleanPreferencesKey("fog_of_war_enabled")
        private val KEY_GRID = booleanPreferencesKey("show_grid_overlay")
        private val KEY_WILDLIFE = booleanPreferencesKey("show_wildlife")
        private val KEY_PARTICLES = booleanPreferencesKey("show_particles")
        private val KEY_AUTO_SAVE = booleanPreferencesKey("auto_save_enabled")
        private val KEY_PAN_SENS = floatPreferencesKey("camera_pan_sensitivity")
        private val KEY_FLOATING = booleanPreferencesKey("show_floating_numbers")

        private val KEY_STORE_ADS_REMOVED = booleanPreferencesKey("store_ads_removed")
        private val KEY_STORE_CHEATS_UNLOCKED = booleanPreferencesKey("store_cheats_unlocked")
        private val KEY_STORE_GATEWAY = stringPreferencesKey("store_gateway")
        private val KEY_STORE_OWNED = stringSetPreferencesKey("store_owned_non_consumables")
        private val KEY_STORE_VAULT_GOLD = intPreferencesKey("store_vault_gold")
        private val KEY_STORE_PENDING_SKUS = stringPreferencesKey("store_pending_skus")
        private val KEY_STORE_TOKENS = stringSetPreferencesKey("store_processed_tokens")
        private val KEY_STORE_TOTAL_PURCHASES = intPreferencesKey("store_total_purchases")
    }
}
