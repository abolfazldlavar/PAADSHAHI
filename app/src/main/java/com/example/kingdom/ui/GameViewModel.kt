package com.example.kingdom.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.kingdom.ai.KingdomAi
import com.example.kingdom.audio.KingdomAudio
import com.example.kingdom.audio.MusicTheme
import com.example.kingdom.audio.SoundEffect
import com.example.kingdom.buildings.BuildingCatalog
import com.example.kingdom.core.AchievementItem
import com.example.kingdom.core.AnimalEntity
import com.example.kingdom.core.BuildingCategory
import com.example.kingdom.core.BuildingEntity
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.FallingTreeAnim
import com.example.kingdom.core.FloatingText
import com.example.kingdom.core.FogState
import com.example.kingdom.core.FormationType
import com.example.kingdom.core.GameConstants
import com.example.kingdom.core.GameMode
import com.example.kingdom.core.GamePath
import com.example.kingdom.core.GameSettings
import com.example.kingdom.core.GameSpeed
import com.example.kingdom.core.GridPoint
import com.example.kingdom.core.KeepUpgradeBranch
import com.example.kingdom.core.KingdomEvent
import com.example.kingdom.core.MapTemplate
import com.example.kingdom.core.MatchOutcome
import com.example.kingdom.core.ProjectileEntity
import com.example.kingdom.core.QuestItem
import com.example.kingdom.core.RationLevel
import com.example.kingdom.core.ResourceStock
import com.example.kingdom.core.ResourceType
import com.example.kingdom.core.StoryCampaign
import com.example.kingdom.core.StoryPanel
import com.example.kingdom.core.TacticalOrderMode
import com.example.kingdom.core.TaxLevel
import com.example.kingdom.core.TechItem
import com.example.kingdom.core.TerrainType
import com.example.kingdom.core.TileData
import com.example.kingdom.core.UnitEntity
import com.example.kingdom.core.UnitOrderType
import com.example.kingdom.core.UnitType
import com.example.kingdom.core.WorkerTaskState
import com.example.kingdom.core.WorldChunk
import com.example.kingdom.core.WorldStats
import com.example.kingdom.diplomacy.DiplomacyAction
import com.example.kingdom.diplomacy.DiplomacySystem
import com.example.kingdom.diplomacy.DiplomaticStatus
import com.example.kingdom.diplomacy.NeighborKingdom
import com.example.kingdom.economy.EconomySystem
import com.example.kingdom.military.CombatSystem
import com.example.kingdom.military.Pathfinder
import com.example.kingdom.military.UnitCatalog
import com.example.kingdom.progression.ProgressionSystem
import com.example.kingdom.save.KingdomDatabase
import com.example.kingdom.save.KingdomSaveDto
import com.example.kingdom.save.SaveRepository
import com.example.kingdom.save.SaveSlotSummary
import com.example.kingdom.save.SavedBuildingDto
import com.example.kingdom.save.SavedKingdomDto
import com.example.kingdom.save.SavedQuestDto
import com.example.kingdom.save.SavedUnitDto
import com.example.kingdom.store.CheatCode
import com.example.kingdom.store.PaymentGateway
import com.example.kingdom.store.StoreBillingManager
import com.example.kingdom.store.StoreCatalog
import com.example.kingdom.store.StoreReward
import com.example.kingdom.store.StoreState
import com.example.kingdom.world.ActiveWorldEvent
import com.example.kingdom.world.CameraState
import com.example.kingdom.world.IsometricMath
import com.example.kingdom.world.WorldEventSystem
import com.example.kingdom.world.WorldMapGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot

enum class AppScreen { MENU, GAME }

enum class ActivePanel { NONE, BUILD, ARMY, INFO, MARKET, TECH, QUESTS, PAUSE, SAVES, SETTINGS, HELP, ADVISOR, LEDGER, ABOUT, STOCKPILE, GRANARY, ARMOURY, KEEP, STORE, GALLERY, DIPLOMACY, ONLINE }

data class GameUiState(
    val screen: AppScreen = AppScreen.MENU,
    val hasActiveMatch: Boolean = false,
    val selectedPath: GamePath = GamePath.WAR,
    val selectedMode: GameMode = GameMode.WAR,
    val selectedMap: MapTemplate = MapTemplate.RIVER_VALLEY,
    val activePanel: ActivePanel = ActivePanel.BUILD,
    val speed: GameSpeed = GameSpeed.NORMAL,
    val outcome: MatchOutcome = MatchOutcome.ONGOING,
    val tiles: Array<Array<TileData>> = emptyArray(),
    val chunks: List<WorldChunk> = emptyList(),
    val buildings: List<BuildingEntity> = emptyList(),
    val units: List<UnitEntity> = emptyList(),
    val animals: List<AnimalEntity> = emptyList(),
    val projectiles: List<ProjectileEntity> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val fallingTrees: List<FallingTreeAnim> = emptyList(),
    val felledStumps: Set<Int> = emptySet(),
    val gateAnimProgress: Map<Int, Float> = emptyMap(),
    val resources: ResourceStock = ResourceStock(),
    val storageCap: Int = 500,
    val stats: WorldStats = WorldStats(),
    val camera: CameraState = IsometricMath.centerCameraOn(13.5f, 56.5f, 1.05f),
    val pendingBuildType: BuildingType? = null,
    val pendingBuildPos: GridPoint? = null,
    val isMoveMode: Boolean = false,
    val isRotateBarOpen: Boolean = false,
    val movingBuildingId: Int? = null,
    val pendingMovePos: GridPoint? = null,
    val isDemolishMode: Boolean = false,
    val selectedBuildCategory: BuildingCategory = BuildingCategory.INDUSTRY,
    val selectedBuildingId: Int? = null,
    val selectedUnitIds: Set<Int> = emptySet(),
    val selectedFormation: FormationType = FormationType.LINE,
    val tacticalCommandMode: TacticalOrderMode = TacticalOrderMode.NONE,
    val events: List<KingdomEvent> = emptyList(),
    val techs: List<TechItem> = ProgressionSystem.initialTechs(),
    val quests: List<QuestItem> = ProgressionSystem.initialQuests(),
    val achievements: List<AchievementItem> = ProgressionSystem.initialAchievements(),
    val storyPanel: StoryPanel? = null,
    val storyChapterIndex: Int = 0,
    val renderTick: Long = 0L,
    val mapSeed: Long = 20261227L,
    val nextWaveSecondsLeft: Int = 95,
    val statusBannerFa: String? = null,
    val statusBannerTick: Long = 0L,
    val neighborKingdoms: List<NeighborKingdom> = DiplomacySystem.initialKingdoms(),
    val activeWorldEvent: ActiveWorldEvent? = null,
) {
    val selectedBuilding: BuildingEntity?
        get() = selectedBuildingId?.let { id -> buildings.firstOrNull { it.id == id } }

    val hasMarket: Boolean
        get() = buildings.any { it.faction == Faction.PLAYER && it.type == BuildingType.MARKET && it.isComplete }

    val unlockedTechIds: Set<String>
        get() = techs.filter { it.unlocked }.map { it.id }.toSet()
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val saveRepo = SaveRepository(
        context = application,
        dao = KingdomDatabase.getInstance(application).saveSlotDao(),
    )
    private val audio = KingdomAudio(application)

    private val _selectedMusicTrack = MutableStateFlow<MusicTheme?>(null)
    val selectedMusicTrack: StateFlow<MusicTheme?> = _selectedMusicTrack.asStateFlow()

    fun activeMusicTrack(): MusicTheme = audio.activeMusicTheme()

    fun selectMusicTrack(theme: MusicTheme?) {
        audio.play(SoundEffect.CLICK)
        _selectedMusicTrack.value = theme
        audio.setManualMusicTrack(theme)
    }

    val saveSummaries: StateFlow<List<SaveSlotSummary>> = saveRepo.saveSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<GameSettings> = saveRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettings())

    val storeState: StateFlow<StoreState> = saveRepo.storeStateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreState())

    private val _pendingBillingSku = MutableStateFlow<String?>(null)
    val pendingBillingSku: StateFlow<String?> = _pendingBillingSku.asStateFlow()

    private val _pendingBillingGateway = MutableStateFlow(PaymentGateway.BAZAAR)
    val pendingBillingGateway: StateFlow<PaymentGateway> = _pendingBillingGateway.asStateFlow()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var nextIdCounter = 100
    private var gameLoopJob: Job? = null
    private var elapsedGameSeconds = 0f
    private var economyTimer = 0f
    private var aiAmbientTimer = 0f
    private var fogTimer = 0f
    private var autoSaveTimer = 0f
    private var waveIndex = 0
    private var nextWaveTimer = 95f
    private var bannerTimer = 0f
    private var ecoRegrowthTimer = 0f
    private var wildlifeRegrowthTimer = 0f
    private val recentlyFelledForests = mutableMapOf<Long, Float>()
    private val felledForestSeeds = mutableListOf<GridPoint>()

    init {
        audio.setMusicTheme(MusicTheme.ROYAL_COURT, playWorldAmbience = false)
        viewModelScope.launch {
            settings.collectLatest { s ->
                audio.updateSettings(s.soundEnabled, s.sfxVolume, s.musicEnabled, s.musicVolume)
            }
        }
    }

    fun onAppBackground() {
        audio.pauseAll()
    }

    fun onAppForeground() {
        audio.resumeAll()
    }

    fun stopAllAudio() {
        audio.stopMusic()
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }

    private fun nextId(): Int = ++nextIdCounter

    fun selectPath(path: GamePath) {
        audio.play(SoundEffect.CLICK)
        val defaultMode = GameMode.forPath(path).first()
        _uiState.update { it.copy(selectedPath = path, selectedMode = defaultMode) }
    }

    fun selectMode(mode: GameMode) {
        audio.play(SoundEffect.CLICK)
        _uiState.update { it.copy(selectedPath = mode.path, selectedMode = mode) }
    }

    fun selectMap(template: MapTemplate) {
        audio.play(SoundEffect.CLICK)
        _uiState.update { it.copy(selectedMap = template) }
    }

    fun startStoryChapter(mode: GameMode, chapterIndex: Int) {
        val chapter = StoryCampaign.getChapter(chapterIndex, mode)
        startNewGame(mode = mode, template = chapter.mapTemplate, chapterIndex = chapterIndex)
    }

    fun startNewGame(
        mode: GameMode = _uiState.value.selectedMode,
        template: MapTemplate = _uiState.value.selectedMap,
        chapterIndex: Int = 0,
    ) {
        val isPeaceful = mode == GameMode.SANDBOX || mode == GameMode.ECONOMIC || mode == GameMode.PEACE_STORY
        val theme = when {
            mode == GameMode.SIEGE -> MusicTheme.FINAL_ASSAULT
            mode == GameMode.ECONOMIC -> MusicTheme.CARAVAN
            isPeaceful -> MusicTheme.PEACE
            else -> MusicTheme.WAR
        }
        val amb = when (template) {
            MapTemplate.RIVER_VALLEY, MapTemplate.TWO_RIVERS, MapTemplate.EMERALD_DELTA,
            MapTemplate.ROYAL_ISLAND, MapTemplate.TWIN_BRIDGES -> com.example.kingdom.audio.AmbienceTheme.RIVER_MARSH
            MapTemplate.SAND_CITADEL, MapTemplate.LION_HEART_PASS, MapTemplate.HIGHLAND_CASCADES -> com.example.kingdom.audio.AmbienceTheme.CASTLE_LIFE
            else -> com.example.kingdom.audio.AmbienceTheme.WORLD
        }
        audio.setMusicTheme(theme = theme, playWorldAmbience = true, ambienceTheme = amb)
        audio.play(SoundEffect.HORN)
        val seed = System.currentTimeMillis()
        val tiles = WorldMapGenerator.generate(seed, template)
        val chunks = WorldMapGenerator.buildChunks()
        nextIdCounter = 100
        elapsedGameSeconds = 0f
        economyTimer = 0f
        aiAmbientTimer = 0f
        fogTimer = 0f
        autoSaveTimer = 0f
        waveIndex = 0
        nextWaveTimer = when (mode) {
            GameMode.SURVIVAL -> 55f
            GameMode.SIEGE -> 65f
            GameMode.PEACE_DEFENSE -> 130f
            else -> 95f
        }

        val pStart = WorldMapGenerator.playerStart
        val eStart = WorldMapGenerator.enemyStart
        val initialBuildings = mutableListOf(
            makeBuilding(BuildingType.KEEP, Faction.PLAYER, pStart.x, pStart.y, 1f),
        )

        if (mode == GameMode.SIEGE) {
            // Give player starter stone fortifications & stairs right away
            initialBuildings.addAll(
                listOf(
                    makeBuilding(BuildingType.WALL, Faction.PLAYER, pStart.x + 4, pStart.y - 1, 1f),
                    makeBuilding(BuildingType.WALL, Faction.PLAYER, pStart.x + 4, pStart.y, 1f),
                    makeBuilding(BuildingType.STAIRS, Faction.PLAYER, pStart.x + 3, pStart.y - 1, 1f),
                    makeBuilding(BuildingType.WATCHTOWER, Faction.PLAYER, pStart.x + 4, pStart.y - 2, 1f),
                )
            )
        }

        if (!isPeaceful) {
            initialBuildings.addAll(
                listOf(
                    makeBuilding(BuildingType.KEEP, Faction.ENEMY, eStart.x, eStart.y, 1f),
                    makeBuilding(BuildingType.WATCHTOWER, Faction.ENEMY, eStart.x - 3, eStart.y + 1, 1f),
                    makeBuilding(BuildingType.WATCHTOWER, Faction.ENEMY, eStart.x - 1, eStart.y + 3, 1f),
                    makeBuilding(BuildingType.WALL, Faction.ENEMY, eStart.x - 3, eStart.y, 1f),
                    makeBuilding(BuildingType.WALL, Faction.ENEMY, eStart.x - 2, eStart.y + 2, 1f),
                    makeBuilding(BuildingType.WALL, Faction.ENEMY, eStart.x, eStart.y + 3, 1f),
                    makeBuilding(BuildingType.STAIRS, Faction.ENEMY, eStart.x - 2, eStart.y + 1, 1f),
                    makeBuilding(BuildingType.GATE, Faction.ENEMY, eStart.x - 1, eStart.y + 2, 1f),
                    makeBuilding(BuildingType.BARRACKS, Faction.ENEMY, eStart.x + 2, eStart.y + 1, 1f),
                    makeBuilding(BuildingType.STOCKPILE, Faction.ENEMY, eStart.x + 2, eStart.y + 2, 1f),
                    makeBuilding(BuildingType.ARMOURY, Faction.ENEMY, eStart.x + 1, eStart.y + 2, 1f),
                    makeBuilding(BuildingType.SIEGE_WORKSHOP, Faction.ENEMY, eStart.x - 2, eStart.y + 3, 1f),
                )
            )
            if (mode == GameMode.SIEGE) {
                initialBuildings.add(makeBuilding(BuildingType.ROUND_TOWER, Faction.ENEMY, eStart.x - 3, eStart.y + 3, 1f))
            }
        }

        // Neutral trade crossroads & villages
        initialBuildings.addAll(
            listOf(
                makeBuilding(BuildingType.MARKET, Faction.NEUTRAL, WorldMapGenerator.tradePost.x, WorldMapGenerator.tradePost.y, 1f),
                makeBuilding(BuildingType.HOUSE, Faction.NEUTRAL, WorldMapGenerator.westVillage.x, WorldMapGenerator.westVillage.y, 1f),
                makeBuilding(BuildingType.GRANARY, Faction.NEUTRAL, WorldMapGenerator.southOasis.x, WorldMapGenerator.southOasis.y, 1f),
            )
        )

        val initialUnits = mutableListOf(
            makeUnit(UnitType.WORKER, Faction.PLAYER, pStart.x - 1f, pStart.y + 1f),
            makeUnit(UnitType.WORKER, Faction.PLAYER, pStart.x + 1f, pStart.y + 1f),
            makeUnit(UnitType.WORKER, Faction.PLAYER, pStart.x.toFloat(), pStart.y + 2f),
            makeUnit(UnitType.SWORDSMAN, Faction.PLAYER, pStart.x + 2f, pStart.y - 1f),
            makeUnit(UnitType.SWORDSMAN, Faction.PLAYER, pStart.x + 3f, pStart.y - 1f),
            makeUnit(UnitType.ARCHER, Faction.PLAYER, pStart.x + 1f, pStart.y - 2f),
            makeUnit(UnitType.CARAVAN, Faction.NEUTRAL, WorldMapGenerator.tradePost.x.toFloat(), WorldMapGenerator.tradePost.y.toFloat()),
        )
        if (!isPeaceful) {
            initialUnits.addAll(
                listOf(
                    makeUnit(UnitType.SWORDSMAN, Faction.ENEMY, eStart.x - 2f, eStart.y + 2f),
                    makeUnit(UnitType.ARCHER, Faction.ENEMY, eStart.x - 1f, eStart.y + 1f),
                    makeUnit(UnitType.SPEARMAN, Faction.ENEMY, eStart.x + 1f, eStart.y + 2f),
                    makeUnit(UnitType.CATAPULT, Faction.ENEMY, eStart.x - 3f, eStart.y + 4f),
                    makeUnit(UnitType.BATTERING_RAM, Faction.ENEMY, eStart.x - 2f, eStart.y + 4f),
                    makeUnit(UnitType.SIEGE_LADDER, Faction.ENEMY, eStart.x - 1f, eStart.y + 4f),
                )
            )
        }

        val animals = WorldMapGenerator.spawnWildlife(tiles, ::nextId, seed)
        val revealed = updateFogOfWar(tiles, initialBuildings, initialUnits, true)

        val startStock = when (mode) {
            GameMode.SANDBOX -> ResourceStock(gold = 1500, wood = 320, stone = 280, iron = 120, pitch = 80, bread = 100, fish = 60, meat = 60, apple = 60, cheese = 60)
            GameMode.ECONOMIC -> ResourceStock(gold = 260, wood = 80, stone = 35, iron = 12, bread = 32, fish = 16, apple = 14)
            GameMode.SIEGE -> ResourceStock(gold = 280, wood = 95, stone = 60, iron = 22, pitch = 12, bread = 35, meat = 20)
            else -> ResourceStock()
        }

        val isStoryMode = mode == GameMode.STORY || mode == GameMode.PEACE_STORY

        _uiState.value = GameUiState(
            screen = AppScreen.GAME,
            hasActiveMatch = true,
            selectedPath = mode.path,
            selectedMode = mode,
            selectedMap = template,
            activePanel = ActivePanel.BUILD,
            selectedBuildCategory = BuildingCategory.INDUSTRY,
            speed = GameSpeed.NORMAL,
            outcome = MatchOutcome.ONGOING,
            tiles = revealed,
            chunks = chunks,
            buildings = initialBuildings,
            units = initialUnits,
            animals = animals,
            resources = startStock,
            storageCap = EconomySystem.calculateStorageCap(initialBuildings),
            stats = WorldStats(
                population = 6,
                maxPopulation = EconomySystem.calculateMaxPopulation(initialBuildings),
                soldiers = 3,
                happiness = 82,
                honour = if (mode == GameMode.SANDBOX) 500 else 50,
            ),
            camera = IsometricMath.centerCameraOn(pStart.x + 0.5f, pStart.y + 0.5f, 1.08f),
            techs = ProgressionSystem.initialTechs(),
            quests = ProgressionSystem.initialQuests(),
            achievements = ProgressionSystem.initialAchievements(),
            storyPanel = if (isStoryMode) StoryCampaign.getChapter(chapterIndex, mode) else null,
            storyChapterIndex = chapterIndex,
            events = listOf(KingdomEvent(nextId(), "${mode.titleFa} در نقشه «${template.titleFa}» آغاز شد.", 0f)),
            mapSeed = seed,
            nextWaveSecondsLeft = nextWaveTimer.toInt(),
            statusBannerFa = "ابتدا «انبار منابع» و سپس «انبار آذوقه» را بسازید.",
        )
        bannerTimer = 6f
        ensureLoopRunning()
    }

    fun dismissStoryPanel() {
        audio.play(SoundEffect.CLICK)
        _uiState.update { it.copy(storyPanel = null) }
    }

    fun continueMatch() {
        audio.play(SoundEffect.CLICK)
        val cur = _uiState.value
        if (cur.hasActiveMatch) {
            val isPeaceful = cur.selectedMode == GameMode.SANDBOX || cur.selectedMode == GameMode.ECONOMIC || cur.selectedMode == GameMode.PEACE_STORY
            val theme = when {
                cur.selectedMode == GameMode.SIEGE -> MusicTheme.FINAL_ASSAULT
                cur.selectedMode == GameMode.ECONOMIC -> MusicTheme.CARAVAN
                isPeaceful -> MusicTheme.PEACE
                else -> MusicTheme.WAR
            }
            val amb = when (cur.selectedMap) {
                MapTemplate.RIVER_VALLEY, MapTemplate.TWO_RIVERS, MapTemplate.EMERALD_DELTA,
                MapTemplate.ROYAL_ISLAND, MapTemplate.TWIN_BRIDGES -> com.example.kingdom.audio.AmbienceTheme.RIVER_MARSH
                MapTemplate.SAND_CITADEL, MapTemplate.LION_HEART_PASS, MapTemplate.HIGHLAND_CASCADES -> com.example.kingdom.audio.AmbienceTheme.CASTLE_LIFE
                else -> com.example.kingdom.audio.AmbienceTheme.WORLD
            }
            audio.setMusicTheme(theme, playWorldAmbience = true, ambienceTheme = amb)
            _uiState.update { it.copy(screen = AppScreen.GAME, activePanel = ActivePanel.BUILD) }
            ensureLoopRunning()
        } else {
            viewModelScope.launch {
                val latest = saveSummaries.value.maxByOrNull { it.updatedAtMillis }
                if (latest != null) loadFromSlot(latest.slotId) else startNewGame()
            }
        }
    }

    fun returnToMenu() {
        audio.play(SoundEffect.CLICK)
        audio.setMusicTheme(MusicTheme.ROYAL_COURT, playWorldAmbience = false)
        _uiState.update { it.copy(screen = AppScreen.MENU, activePanel = ActivePanel.NONE) }
    }

    fun setPanel(panel: ActivePanel) {
        audio.play(SoundEffect.CLICK)
        _uiState.update { state ->
            val next = if (state.activePanel == panel && panel != ActivePanel.NONE) ActivePanel.NONE else panel
            state.copy(
                activePanel = next,
                pendingBuildType = if (next == ActivePanel.BUILD) state.pendingBuildType else null,
                isMoveMode = false,
                movingBuildingId = null,
                pendingMovePos = null,
                isDemolishMode = false,
            )
        }
    }

    fun openBuildCategory(category: BuildingCategory) {
        audio.play(SoundEffect.CLICK)
        _uiState.update { state ->
            state.copy(
                activePanel = ActivePanel.BUILD,
                selectedBuildCategory = category,
                pendingBuildType = null,
                isMoveMode = false,
                movingBuildingId = null,
                pendingMovePos = null,
                isDemolishMode = false,
            )
        }
    }

    fun closePanel() {
        audio.play(SoundEffect.CLICK)
        _uiState.update {
            it.copy(
                activePanel = ActivePanel.NONE,
                pendingBuildType = null,
                pendingBuildPos = null,
                isMoveMode = false,
                movingBuildingId = null,
                pendingMovePos = null,
                isDemolishMode = false,
            )
        }
    }

    fun setSpeed(speed: GameSpeed) {
        audio.play(SoundEffect.CLICK)
        _uiState.update { it.copy(speed = speed) }
    }

    fun togglePause() {
        audio.play(SoundEffect.CLICK)
        _uiState.update { state ->
            state.copy(activePanel = if (state.activePanel == ActivePanel.PAUSE) ActivePanel.NONE else ActivePanel.PAUSE)
        }
    }

    fun buildOrderBlockMessage(type: BuildingType, buildings: List<BuildingEntity> = _uiState.value.buildings): String? {
        if (type == BuildingType.KEEP) return null
        val playerBuildings = buildings.filter { it.faction == Faction.PLAYER }
        val hasStockpile = playerBuildings.any { it.type == BuildingType.STOCKPILE }
        val hasGranary = playerBuildings.any { it.type == BuildingType.GRANARY }
        return when {
            !hasStockpile && type != BuildingType.STOCKPILE -> "ابتدا باید «انبار منابع» بسازید."
            hasStockpile && !hasGranary && type != BuildingType.GRANARY && type != BuildingType.STOCKPILE -> "حالا باید «انبار آذوقه» بسازید."
            else -> null
        }
    }

    fun startBuildPlacement(type: BuildingType) {
        audio.play(SoundEffect.CLICK)
        val blockMsg = buildOrderBlockMessage(type)
        if (blockMsg != null) {
            showBanner(blockMsg)
            return
        }
        val spec = BuildingCatalog.of(type)
        if (!spec.canAfford(_uiState.value.resources)) {
            showBanner("منابع کافی برای ساخت «${type.titleFa}» وجود ندارد.")
            return
        }
        _uiState.update {
            it.copy(
                pendingBuildType = type,
                pendingBuildPos = null,
                isMoveMode = false,
                movingBuildingId = null,
                pendingMovePos = null,
                isDemolishMode = false,
                selectedBuildingId = null,
                selectedUnitIds = emptySet(),
            )
        }
        val hint = when {
            spec.requiredTerrain == TerrainType.STONE_DEPOSIT -> "معدن سنگ فقط روی «رگه سنگ» (خانه طلایی‌رنگ) ساخته می‌شود."
            spec.requiredTerrain == TerrainType.IRON_DEPOSIT -> "معدن آهن فقط روی «رگه آهن» (خانه آبی‌رنگ) ساخته می‌شود."
            spec.needsWaterAdjacent -> "کنار دریاچه یا رودخانه را لمس کنید و سپس «تایید ساخت» را بزنید."
            else -> "محل ساخت «${type.titleFa}» را لمس کنید و سپس «تایید ساخت» را بزنید."
        }
        showBanner(hint)
    }

    fun confirmBuildPlacement() {
        val state = _uiState.value
        val type = state.pendingBuildType ?: return
        val pos = state.pendingBuildPos ?: run {
            showBanner("ابتدا یک خانه روی نقشه لمس کنید.")
            return
        }
        tryPlaceBuilding(type, pos.x, pos.y)
    }

    fun cancelBuildPlacement() {
        audio.play(SoundEffect.CLICK)
        _uiState.update { it.copy(pendingBuildType = null, pendingBuildPos = null) }
    }

    fun toggleMoveMode() {
        audio.play(SoundEffect.CLICK)
        _uiState.update { state ->
            if (state.isMoveMode || state.movingBuildingId != null) {
                state.copy(isMoveMode = false, movingBuildingId = null, pendingMovePos = null)
            } else {
                state.copy(
                    isMoveMode = true,
                    movingBuildingId = null,
                    pendingMovePos = null,
                    isDemolishMode = false,
                    pendingBuildType = null,
                    pendingBuildPos = null,
                    selectedUnitIds = emptySet(),
                )
            }
        }
        if (_uiState.value.isMoveMode) {
            showBanner("ساختمانی که می‌خواهید جابه‌جا کنید را لمس کنید.")
        }
    }

    fun startMovingBuilding(buildingId: Int) {
        val b = _uiState.value.buildings.firstOrNull { it.id == buildingId } ?: return
        if (b.faction != Faction.PLAYER) return
        if (BuildingCatalog.isKeep(b.type)) {
            showBanner("دژ اصلی قابل جابه‌جایی نیست.")
            return
        }
        audio.play(SoundEffect.CLICK)
        _uiState.update {
            it.copy(
                isMoveMode = false,
                movingBuildingId = buildingId,
                pendingMovePos = null,
                isDemolishMode = false,
                pendingBuildType = null,
                pendingBuildPos = null,
                activePanel = ActivePanel.NONE,
                selectedBuildingId = null,
                selectedUnitIds = emptySet(),
            )
        }
        showBanner("مقصد جدید «${b.type.titleFa}» را لمس کنید و سپس «تایید» را بزنید.")
    }

    fun confirmMoveBuilding() {
        val state = _uiState.value
        val movingId = state.movingBuildingId ?: return
        val dest = state.pendingMovePos ?: run {
            showBanner("ابتدا یک خانه جدید روی نقشه لمس کنید.")
            return
        }
        if (!canMoveBuildingTo(movingId, dest.x, dest.y)) {
            val b = state.buildings.firstOrNull { it.id == movingId }
            val spec = b?.let { BuildingCatalog.of(it.type) }
            val msg = when {
                spec?.requiredTerrain == TerrainType.STONE_DEPOSIT -> "معدن سنگ فقط روی «رگه سنگ» قرار می‌گیرد."
                spec?.requiredTerrain == TerrainType.IRON_DEPOSIT -> "معدن آهن فقط روی «رگه آهن» قرار می‌گیرد."
                spec?.needsWaterAdjacent == true -> "اسکله ماهیگیری باید نزدیک آب باشد."
                else -> "انتقال ساختمان به این خانه مجاز نیست."
            }
            showBanner(msg)
            return
        }
        audio.play(SoundEffect.BUILD)
        _uiState.update { cur ->
            val moved = cur.buildings.firstOrNull { it.id == movingId }
            val nextBuildings = cur.buildings.map {
                if (it.id == movingId) it.copy(x = dest.x, y = dest.y) else it
            }
            val nextUnits = cur.units.map { u ->
                if (u.assignedBuildingId == movingId) {
                    u.copy(workerState = WorkerTaskState.WALK_TO_JOB, path = emptyList(), workTargetTile = null)
                } else u
            }
            val revealed = updateFogOfWar(cur.tiles, nextBuildings, nextUnits, true)
            cur.copy(
                buildings = nextBuildings,
                units = nextUnits,
                tiles = revealed,
                isMoveMode = false,
                movingBuildingId = null,
                pendingMovePos = null,
                floatingTexts = if (moved != null) {
                    cur.floatingTexts + FloatingText(nextId(), "جابه‌جا شد!", dest.x + 0.5f, dest.y + 0.5f, 1.4f, 1.4f, true)
                } else cur.floatingTexts,
            )
        }
        showBanner("ساختمان با موفقیت جابه‌جا شد.")
    }

    fun cancelMoveMode() {
        audio.play(SoundEffect.CLICK)
        _uiState.update { it.copy(isMoveMode = false, movingBuildingId = null, pendingMovePos = null) }
    }

    fun toggleDemolishMode() {
        audio.play(SoundEffect.CLICK)
        _uiState.update { state ->
            val next = !state.isDemolishMode
            state.copy(
                isDemolishMode = next,
                isMoveMode = false,
                movingBuildingId = null,
                pendingMovePos = null,
                pendingBuildType = null,
                pendingBuildPos = null,
                selectedUnitIds = emptySet(),
            )
        }
        if (_uiState.value.isDemolishMode) {
            showBanner("برای حذف، روی یکی از ساختمان‌های خود لمس کنید.")
        }
    }

    fun panCamera(dxPx: Float, dyPx: Float) {
        val sens = settings.value.cameraPanSensitivity
        _uiState.update { state ->
            state.copy(camera = IsometricMath.panCamera(state.camera, dxPx, dyPx, sens))
        }
    }

    fun zoomCamera(scaleFactor: Float) {
        _uiState.update { state ->
            state.copy(camera = state.camera.copy(zoom = (state.camera.zoom * scaleFactor).coerceIn(GameConstants.MIN_ZOOM, GameConstants.MAX_ZOOM)))
        }
    }

    fun rotateCameraBy(deltaDeg: Float) {
        if (deltaDeg == 0f) return
        _uiState.update { state ->
            state.copy(camera = IsometricMath.rotateCamera(state.camera, deltaDeg))
        }
    }

    fun setCameraRotation(deg: Float) {
        _uiState.update { state ->
            state.copy(camera = IsometricMath.setRotation(state.camera, deg))
        }
    }

    fun resetCameraRotation() {
        audio.play(SoundEffect.CLICK)
        _uiState.update { state ->
            state.copy(camera = IsometricMath.setRotation(state.camera, 0f))
        }
    }

    fun toggleRotateBar() {
        audio.play(SoundEffect.CLICK)
        _uiState.update { state -> state.copy(isRotateBarOpen = !state.isRotateBarOpen) }
    }

    fun centerOnTile(gx: Int, gy: Int) {
        _uiState.update { state ->
            state.copy(camera = IsometricMath.centerCameraOn(gx + 0.5f, gy + 0.5f, state.camera.zoom, state.camera.rotationDeg))
        }
    }

    fun centerOnPlayerKeep() {
        audio.play(SoundEffect.CLICK)
        val keep = _uiState.value.buildings.firstOrNull { it.faction == Faction.PLAYER && BuildingCatalog.isKeep(it.type) }
        if (keep != null) centerOnTile(keep.x, keep.y)
    }

    fun handleMapTap(gx: Int, gy: Int) {
        if (!WorldMapGenerator.isInBounds(gx, gy)) return
        val state = _uiState.value

        if (state.isDemolishMode) {
            val clicked = state.buildings.firstOrNull { it.x == gx && it.y == gy && it.faction == Faction.PLAYER }
            if (clicked != null) {
                demolishBuildingById(clicked.id)
            } else {
                showBanner("روی یکی از ساختمان‌های خود برای حذف لمس کنید.")
            }
            return
        }

        if (state.movingBuildingId != null) {
            audio.play(SoundEffect.CLICK)
            _uiState.update { it.copy(pendingMovePos = GridPoint(gx, gy)) }
            return
        }

        if (state.isMoveMode) {
            val clicked = state.buildings.firstOrNull { it.x == gx && it.y == gy && it.faction == Faction.PLAYER }
            if (clicked != null) {
                startMovingBuilding(clicked.id)
            } else {
                showBanner("روی یکی از ساختمان‌های خود برای جابه‌جایی لمس کنید.")
            }
            return
        }

        val pending = state.pendingBuildType
        if (pending != null) {
            audio.play(SoundEffect.CLICK)
            _uiState.update { it.copy(pendingBuildPos = GridPoint(gx, gy)) }
            return
        }

        if (state.selectedUnitIds.isNotEmpty()) {
            val clickedEnemyUnit = state.units.firstOrNull {
                it.faction == Faction.ENEMY && hypot(it.x - (gx + 0.5f), it.y - (gy + 0.5f)) < 1.15f
            }
            val clickedEnemyBuilding = state.buildings.firstOrNull {
                it.faction == Faction.ENEMY && it.x == gx && it.y == gy
            }
            val clickedPlayerUnit = state.units.firstOrNull {
                it.faction == Faction.PLAYER && it.type.isCombat && hypot(it.x - (gx + 0.5f), it.y - (gy + 0.5f)) < 0.9f
            }
            if (state.tacticalCommandMode == TacticalOrderMode.PATROL) {
                issuePatrolOrder(gx, gy)
                return
            }
            if (clickedEnemyUnit != null) {
                _uiState.update { it.copy(tacticalCommandMode = TacticalOrderMode.NONE) }
                issueAttackUnitOrder(clickedEnemyUnit.id)
                return
            }
            if (clickedEnemyBuilding != null) {
                _uiState.update { it.copy(tacticalCommandMode = TacticalOrderMode.NONE) }
                issueAttackBuildingOrder(clickedEnemyBuilding.id)
                return
            }
            if (state.tacticalCommandMode == TacticalOrderMode.ATTACK) {
                _uiState.update { it.copy(tacticalCommandMode = TacticalOrderMode.NONE) }
                issueMoveOrder(gx, gy, isAttackMove = true)
                return
            }
            if (clickedPlayerUnit != null && clickedPlayerUnit.id !in state.selectedUnitIds) {
                selectUnits(setOf(clickedPlayerUnit.id))
                return
            }
            issueMoveOrder(gx, gy)
            return
        }

        val unit = state.units.firstOrNull {
            it.faction == Faction.PLAYER && it.type.isCombat && hypot(it.x - (gx + 0.5f), it.y - (gy + 0.5f)) < 1.0f
        }
        if (unit != null) { selectUnits(setOf(unit.id)); return }

        val building = state.buildings.firstOrNull { it.x == gx && it.y == gy }
        if (building != null) {
            if (building.faction == Faction.PLAYER && BuildingCatalog.isGate(building.type) && building.isComplete) {
                toggleGateById(building.id)
                _uiState.update { it.copy(selectedBuildingId = building.id, selectedUnitIds = emptySet(), activePanel = ActivePanel.INFO) }
                return
            }
            audio.play(SoundEffect.CLICK)
            val targetPanel = if (building.faction == Faction.PLAYER) {
                when {
                    building.type == BuildingType.STOCKPILE -> ActivePanel.STOCKPILE
                    building.type == BuildingType.GRANARY -> ActivePanel.GRANARY
                    building.type == BuildingType.ARMOURY -> ActivePanel.ARMOURY
                    BuildingCatalog.isKeep(building.type) -> ActivePanel.KEEP
                    else -> ActivePanel.INFO
                }
            } else {
                ActivePanel.INFO
            }
            _uiState.update { it.copy(selectedBuildingId = building.id, selectedUnitIds = emptySet(), activePanel = targetPanel) }
            return
        }

        _uiState.update { it.copy(selectedBuildingId = null, selectedUnitIds = emptySet(), tacticalCommandMode = TacticalOrderMode.NONE) }
    }

    fun toggleGateById(gateId: Int) {
        val state = _uiState.value
        val gate = state.buildings.firstOrNull { it.id == gateId && BuildingCatalog.isGate(it.type) } ?: return
        val nextOpen = !gate.isOpen
        audio.play(SoundEffect.GATE)
        _uiState.update { cur ->
            val nextBuildings = cur.buildings.map { if (it.id == gateId) it.copy(isOpen = nextOpen) else it }
            // Anti-trap safety: when closing a gate, nudge any unit standing inside the gate tile to a free walkable neighbor
            val nextUnits = if (!nextOpen) {
                cur.units.map { u ->
                    if (u.x.toInt() == gate.x && u.y.toInt() == gate.y) {
                        val safe = findFreeAdjacentTile(gate.x, gate.y, cur.tiles, nextBuildings, exclude = setOf(GridPoint(gate.x, gate.y)))
                        val destGoal = u.path.lastOrNull()
                        val rerouted = if (destGoal != null && destGoal != GridPoint(gate.x, gate.y)) {
                            Pathfinder.findPath(safe, destGoal, cur.tiles, nextBuildings, u.faction, maxExpansions = 250)
                        } else emptyList()
                        u.copy(x = safe.x + 0.5f, y = safe.y + 0.5f, path = rerouted)
                    } else u
                }
            } else cur.units

            val nextProgress = cur.gateAnimProgress.toMutableMap().apply {
                putIfAbsent(gateId, if (gate.isOpen) 1f else 0f)
            }
            cur.copy(
                buildings = nextBuildings,
                units = nextUnits,
                gateAnimProgress = nextProgress,
                floatingTexts = cur.floatingTexts + FloatingText(
                    nextId(),
                    if (nextOpen) "دروازه باز شد" else "دروازه بسته شد",
                    gate.x + 0.5f,
                    gate.y + 0.2f,
                    1.3f,
                    1.3f,
                    nextOpen,
                ),
            )
        }
        showBanner(if (nextOpen) "دروازه شهر باز شد (عبور و مرور آزاد)." else "دروازه شهر بسته شد (مسیر مسدود).")
    }

    fun selectAllCombatUnits() {
        audio.play(SoundEffect.CLICK)
        val ids = _uiState.value.units.filter { it.faction == Faction.PLAYER && it.type.isCombat }.map { it.id }.toSet()
        if (ids.isEmpty()) { showBanner("هنوز هیچ واحد رزمی ندارید."); return }
        selectUnits(ids)
        showBanner("${ids.size} واحد رزمی انتخاب شدند.")
    }

    fun deselectAllUnits() {
        audio.play(SoundEffect.CLICK)
        _uiState.update { cur ->
            cur.copy(
                selectedUnitIds = emptySet(),
                tacticalCommandMode = TacticalOrderMode.NONE,
                units = cur.units.map { if (it.selected) it.copy(selected = false) else it },
            )
        }
        showBanner("انتخاب همه نیروها لغو شد.")
    }

    fun setFormation(formation: FormationType) {
        audio.play(SoundEffect.MARCH)
        _uiState.update { it.copy(selectedFormation = formation) }
        val state = _uiState.value
        val selectedUnits = state.units.filter { it.id in state.selectedUnitIds }
        if (selectedUnits.isNotEmpty()) {
            val avgX = selectedUnits.map { it.x }.average().toInt().coerceIn(2, GameConstants.MAP_SIZE - 3)
            val avgY = selectedUnits.map { it.y }.average().toInt().coerceIn(2, GameConstants.MAP_SIZE - 3)
            issueMoveOrder(avgX, avgY, formationOverride = formation)
            showBanner("آرایش نظامی «${formation.titleFa}» اجرا شد.")
        }
    }

    fun setTacticalCommandMode(mode: TacticalOrderMode) {
        audio.play(SoundEffect.CLICK)
        _uiState.update { it.copy(tacticalCommandMode = if (it.tacticalCommandMode == mode) TacticalOrderMode.NONE else mode) }
    }

    fun commandAttackNearestEnemy() {
        val state = _uiState.value
        if (state.selectedUnitIds.isEmpty()) return
        val selectedUnits = state.units.filter { it.id in state.selectedUnitIds }
        if (selectedUnits.isEmpty()) return
        val avgX = selectedUnits.map { it.x }.average().toFloat()
        val avgY = selectedUnits.map { it.y }.average().toFloat()
        val nearestEnemy = state.units
            .filter { it.faction == Faction.ENEMY }
            .minByOrNull { hypot(it.x - avgX, it.y - avgY) }
        if (nearestEnemy != null) {
            _uiState.update { it.copy(tacticalCommandMode = TacticalOrderMode.NONE) }
            issueAttackUnitOrder(nearestEnemy.id)
            return
        }
        val nearestEnemyBld = state.buildings
            .filter { it.faction == Faction.ENEMY }
            .minByOrNull { hypot((it.x + 0.5f) - avgX, (it.y + 0.5f) - avgY) }
        if (nearestEnemyBld != null) {
            _uiState.update { it.copy(tacticalCommandMode = TacticalOrderMode.NONE) }
            issueAttackBuildingOrder(nearestEnemyBld.id)
            return
        }
        setTacticalCommandMode(TacticalOrderMode.ATTACK)
        showBanner("نقطه حمله را روی نقشه لمس کنید.")
    }

    fun commandRetreatSelectedUnits() {
        val state = _uiState.value
        if (state.selectedUnitIds.isEmpty()) return
        val keep = state.buildings.firstOrNull { it.faction == Faction.PLAYER && BuildingCatalog.isKeep(it.type) }
            ?: return
        audio.play(SoundEffect.HORN)
        _uiState.update { it.copy(tacticalCommandMode = TacticalOrderMode.NONE) }
        issueMoveOrder((keep.x + 1).coerceIn(2, GameConstants.MAP_SIZE - 3), (keep.y + 2).coerceIn(2, GameConstants.MAP_SIZE - 3))
        showBanner("فرمان عقب‌نشینی نیروها به سمت دژ اصلی صادر شد.")
    }

    fun commandPatrolToggle() {
        val next = if (_uiState.value.tacticalCommandMode == TacticalOrderMode.PATROL) TacticalOrderMode.NONE else TacticalOrderMode.PATROL
        audio.play(SoundEffect.CLICK)
        _uiState.update { it.copy(tacticalCommandMode = next) }
        showBanner(
            if (next == TacticalOrderMode.PATROL) "حالت گشت‌زنی: مقصد دوم را روی نقشه لمس کنید."
            else "حالت گشت‌زنی لغو شد."
        )
    }

    fun recruitUnit(type: UnitType) {
        val state = _uiState.value
        val spec = UnitCatalog.of(type)
        val requiredBuilding = spec.trainedAt ?: return
        val trainer = state.buildings.firstOrNull { it.faction == Faction.PLAYER && it.type == requiredBuilding && it.isComplete }
        if (trainer == null) {
            showBanner("ابتدا باید «${requiredBuilding.titleFa}» بسازید.")
            return
        }
        if (!spec.canAfford(state.resources, state.stats.honour)) {
            showBanner("منابع یا افتخار کافی برای «${type.titleFa}» وجود ندارد.")
            return
        }
        audio.play(SoundEffect.SWORD)
        val spawnPos = findFreeAdjacentTile(trainer.x, trainer.y, state.tiles, state.buildings)
        val newUnit = makeUnit(type, Faction.PLAYER, spawnPos.x.toFloat(), spawnPos.y.toFloat())
        _uiState.update { cur ->
            val nextUnits = cur.units + newUnit
            val nextStats = cur.stats.copy(
                unitsTrained = cur.stats.unitsTrained + 1,
                honour = (cur.stats.honour - spec.honourCost).coerceAtLeast(0),
                soldiers = nextUnits.count { it.faction == Faction.PLAYER && it.type.isCombat },
            )
            cur.copy(
                resources = spec.deductFrom(cur.resources),
                units = nextUnits,
                stats = nextStats,
                quests = ProgressionSystem.evaluateQuests(cur.quests, cur.buildings, nextUnits, nextStats),
                floatingTexts = cur.floatingTexts + FloatingText(nextId(), "+۱ ${type.titleFa}", newUnit.x, newUnit.y, 1.3f, 1.3f, true),
            )
        }
        showBanner("«${type.titleFa}» آماده نبرد شد!")
    }

    fun upgradeSelectedBuilding() {
        val state = _uiState.value
        val b = state.selectedBuilding ?: return
        if (b.faction != Faction.PLAYER || !b.isComplete) return
        val spec = BuildingCatalog.of(b.type)
        if (!spec.canUpgrade || b.level >= spec.maxLevel) { showBanner("به حداکثر سطح رسیده است."); return }
        val goldCost = BuildingCatalog.upgradeCostGold(b.type, b.level)
        val stoneCost = BuildingCatalog.upgradeCostStone(b.type, b.level)
        if (state.resources.gold < goldCost || state.resources.stone < stoneCost) {
            showBanner("برای ارتقا به $goldCost طلا و $stoneCost سنگ نیاز است.")
            return
        }
        audio.play(SoundEffect.BUILD)
        val newMaxHp = (b.maxHp * 1.35f).toInt()
        _uiState.update { cur ->
            cur.copy(
                resources = cur.resources.copy(gold = cur.resources.gold - goldCost, stone = cur.resources.stone - stoneCost),
                buildings = cur.buildings.map { if (it.id == b.id) it.copy(level = it.level + 1, maxHp = newMaxHp, hp = newMaxHp) else it },
                floatingTexts = cur.floatingTexts + FloatingText(nextId(), "سطح ${b.level + 1}!", b.x + 0.5f, b.y + 0.5f, 1.5f, 1.5f, true),
            )
        }
        showBanner("«${b.type.titleFa}» به سطح ${b.level + 1} ارتقا یافت!")
    }

    fun repairSelectedBuilding() {
        val state = _uiState.value
        val b = state.selectedBuilding ?: return
        if (b.faction != Faction.PLAYER || !b.isComplete || b.hp >= b.maxHp) return
        val (goldCost, woodCost, stoneCost) = repairCostFor(b)
        val r = state.resources
        if (r.gold < goldCost || r.wood < woodCost || r.stone < stoneCost) {
            showBanner("برای تعمیر به $goldCost طلا، $woodCost چوب و $stoneCost سنگ نیاز است.")
            return
        }
        audio.play(SoundEffect.HAMMER)
        _uiState.update { cur ->
            cur.copy(
                resources = cur.resources.copy(
                    gold = cur.resources.gold - goldCost,
                    wood = cur.resources.wood - woodCost,
                    stone = cur.resources.stone - stoneCost,
                ),
                buildings = cur.buildings.map { if (it.id == b.id) it.copy(hp = it.maxHp) else it },
                floatingTexts = cur.floatingTexts + FloatingText(nextId(), "تعمیر شد!", b.x + 0.5f, b.y + 0.5f, 1.4f, 1.4f, true),
            )
        }
        showBanner("«${b.type.titleFa}» به‌طور کامل تعمیر شد!")
    }

    fun performDiplomacyAction(kingdomId: String, action: DiplomacyAction) {
        val state = _uiState.value
        val outcome = DiplomacySystem.applyAction(
            kingdoms = state.neighborKingdoms,
            kingdomId = kingdomId,
            action = action,
            resources = state.resources,
            storageCap = state.storageCap,
            hasDiplomacyTech = "royal_diplomacy" in state.unlockedTechIds,
        )
        if (outcome.success) {
            audio.play(if (action == DiplomacyAction.DECLARE_WAR) SoundEffect.HORN else SoundEffect.BELL)
        }
        _uiState.update { cur ->
            cur.copy(
                neighborKingdoms = outcome.kingdoms,
                resources = outcome.resources,
                events = (listOf(KingdomEvent(nextId(), outcome.messageFa, elapsedGameSeconds, outcome.isWarning)) + cur.events).take(14),
            )
        }
        showBanner(outcome.messageFa)
    }

    companion object {
        /** Proportional repair cost (gold, wood, stone) scaled to missing HP ratio. */
        fun repairCostFor(b: BuildingEntity): Triple<Int, Int, Int> {
            val missingRatio = ((b.maxHp - b.hp).coerceAtLeast(0).toFloat() / b.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
            if (missingRatio <= 0f) return Triple(0, 0, 0)
            val gold = (12 + (missingRatio * 38f).toInt())
            val wood = (4 + (missingRatio * 14f).toInt())
            val stone = if (BuildingCatalog.isWallOrTower(b.type) || BuildingCatalog.isKeep(b.type)) {
                (4 + (missingRatio * 18f).toInt())
            } else {
                (missingRatio * 8f).toInt()
            }
            return Triple(gold, wood, stone)
        }
    }

    fun upgradeKeepBranch(branch: KeepUpgradeBranch) {
        val state = _uiState.value
        val keep = state.selectedBuilding?.takeIf { it.faction == Faction.PLAYER && BuildingCatalog.isKeep(it.type) }
            ?: state.buildings.firstOrNull { it.faction == Faction.PLAYER && BuildingCatalog.isKeep(it.type) }
            ?: return
        val currentLvl = when (branch) {
            KeepUpgradeBranch.FORTIFICATION -> keep.fortUpgradeLevel
            KeepUpgradeBranch.TREASURY -> keep.treasuryUpgradeLevel
            KeepUpgradeBranch.GRAND_HALL -> keep.hallUpgradeLevel
        }
        if (currentLvl >= 3) {
            showBanner("این بخش از دژ به حداکثر سطح رسیده است.")
            return
        }
        val r = state.resources
        if (r.gold < branch.goldCost || r.stone < branch.stoneCost || r.wood < branch.woodCost) {
            showBanner("برای «${branch.titleFa}» به ${branch.goldCost} طلا، ${branch.stoneCost} سنگ و ${branch.woodCost} چوب نیاز است.")
            return
        }
        audio.play(SoundEffect.BUILD)
        _uiState.update { cur ->
            val updatedBuildings = cur.buildings.map { b ->
                if (b.id != keep.id) b else when (branch) {
                    KeepUpgradeBranch.FORTIFICATION -> b.copy(
                        fortUpgradeLevel = b.fortUpgradeLevel + 1,
                        maxHp = b.maxHp + 350,
                        hp = b.hp + 350,
                    )
                    KeepUpgradeBranch.TREASURY -> b.copy(treasuryUpgradeLevel = b.treasuryUpgradeLevel + 1)
                    KeepUpgradeBranch.GRAND_HALL -> b.copy(hallUpgradeLevel = b.hallUpgradeLevel + 1)
                }
            }
            cur.copy(
                resources = cur.resources.copy(
                    gold = cur.resources.gold - branch.goldCost,
                    stone = cur.resources.stone - branch.stoneCost,
                    wood = cur.resources.wood - branch.woodCost,
                ),
                buildings = updatedBuildings,
                storageCap = EconomySystem.calculateStorageCap(updatedBuildings),
                stats = cur.stats.copy(maxPopulation = EconomySystem.calculateMaxPopulation(updatedBuildings)),
                floatingTexts = cur.floatingTexts + FloatingText(nextId(), "${branch.titleFa}!", keep.x + 0.5f, keep.y + 0.5f, 1.6f, 1.6f, true),
            )
        }
        showBanner("ارتقای «${branch.titleFa}» برای دژ انجام شد!")
    }

    fun demolishSelectedBuilding() {
        val b = _uiState.value.selectedBuilding ?: return
        demolishBuildingById(b.id)
    }

    private fun demolishBuildingById(buildingId: Int) {
        val state = _uiState.value
        val b = state.buildings.firstOrNull { it.id == buildingId } ?: return
        val playerKeepCount = state.buildings.count { it.faction == Faction.PLAYER && BuildingCatalog.isKeep(it.type) }
        if (b.faction != Faction.PLAYER || (BuildingCatalog.isKeep(b.type) && playerKeepCount <= 1)) {
            showBanner("آخرین دژ اصلی قابل تخریب نیست.")
            return
        }
        audio.play(SoundEffect.BUILD)
        val spec = BuildingCatalog.of(b.type)
        _uiState.update { cur ->
            val nextBuildings = cur.buildings.filterNot { it.id == b.id }
            val nextMaxPop = EconomySystem.calculateMaxPopulation(nextBuildings)
            cur.copy(
                buildings = nextBuildings,
                units = cur.units.map { if (it.assignedBuildingId == b.id) it.copy(assignedBuildingId = null, workerState = WorkerTaskState.IDLE, carryingLabelFa = null, workTargetTile = null) else it },
                selectedBuildingId = if (cur.selectedBuildingId == b.id) null else cur.selectedBuildingId,
                activePanel = if (cur.activePanel == ActivePanel.INFO) ActivePanel.BUILD else cur.activePanel,
                stats = cur.stats.copy(
                    maxPopulation = nextMaxPop,
                    population = cur.stats.population.coerceAtMost(nextMaxPop),
                ),
                resources = cur.resources
                    .add(ResourceType.WOOD, spec.woodCost / 2, cur.storageCap)
                    .add(ResourceType.STONE, spec.stoneCost / 2, cur.storageCap),
                floatingTexts = cur.floatingTexts + FloatingText(nextId(), "حذف شد", b.x + 0.5f, b.y + 0.5f, 1.3f, 1.3f, false),
            )
        }
        showBanner("«${b.type.titleFa}» حذف شد (نیمی از مصالح بازگشت).")
    }

    fun setTaxLevel(level: TaxLevel) {
        audio.play(SoundEffect.CLICK)
        _uiState.update { it.copy(stats = it.stats.copy(taxLevel = level)) }
        showBanner("مالیات: ${level.titleFa}")
    }

    fun setRationLevel(level: RationLevel) {
        audio.play(SoundEffect.CLICK)
        _uiState.update { it.copy(stats = it.stats.copy(rationLevel = level)) }
        showBanner("جیره غذایی: ${level.titleFa}")
    }

    fun tradeResource(type: ResourceType, amount: Int, isBuy: Boolean) {
        val state = _uiState.value
        if (!state.hasMarket) { showBanner("برای تجارت ابتدا «بازار» بسازید."); return }
        val updated = if (isBuy) EconomySystem.buyResource(state.resources, type, amount, state.storageCap)
        else EconomySystem.sellResource(state.resources, type, amount)
        if (updated == null) { showBanner(if (isBuy) "طلای کافی ندارید." else "موجودی کافی ندارید."); return }
        audio.play(SoundEffect.COIN)
        _uiState.update { cur ->
            val nextStats = cur.stats.copy(tradesCompleted = cur.stats.tradesCompleted + 1)
            cur.copy(
                resources = updated,
                stats = nextStats,
                quests = ProgressionSystem.evaluateQuests(cur.quests, cur.buildings, cur.units, nextStats),
            )
        }
        showBanner(if (isBuy) "$amount ${type.titleFa} خریداری شد." else "$amount ${type.titleFa} فروخته شد.")
    }

    fun unlockTech(techId: String) {
        val state = _uiState.value
        val tech = state.techs.firstOrNull { it.id == techId } ?: return
        if (tech.unlocked) return
        val r = state.resources
        if (r.gold < tech.goldCost || r.wood < tech.woodCost || r.stone < tech.stoneCost || r.iron < tech.ironCost) {
            showBanner("منابع کافی برای پژوهش ندارید.")
            return
        }
        audio.play(SoundEffect.COIN)
        _uiState.update { cur ->
            cur.copy(
                resources = cur.resources.copy(
                    gold = cur.resources.gold - tech.goldCost,
                    wood = cur.resources.wood - tech.woodCost,
                    stone = cur.resources.stone - tech.stoneCost,
                    iron = cur.resources.iron - tech.ironCost,
                ),
                techs = cur.techs.map { if (it.id == techId) it.copy(unlocked = true) else it },
            )
        }
        showBanner("فناوری «${tech.titleFa}» کشف شد!")
    }

    fun claimQuestReward(questId: String) {
        val state = _uiState.value
        val q = state.quests.firstOrNull { it.id == questId } ?: return
        if (!q.completed || q.claimed) return
        audio.play(SoundEffect.COIN)
        _uiState.update { cur ->
            cur.copy(
                resources = cur.resources.add(ResourceType.GOLD, q.rewardGold, Int.MAX_VALUE).add(ResourceType.STONE, q.rewardStone, cur.storageCap),
                quests = cur.quests.map { if (it.id == questId) it.copy(claimed = true) else it },
            )
        }
    }

    fun saveToSlot(slotId: Int) {
        val state = _uiState.value
        if (!state.hasActiveMatch) return
        audio.play(SoundEffect.CLICK)
        val dto = buildSaveDto(state)
        viewModelScope.launch(Dispatchers.IO) {
            saveRepo.saveGame(slotId, "${state.selectedMode.titleFa} • روز ${state.stats.dayNumber}", dto)
            showBanner("بازی در اسلات $slotId ذخیره شد.")
        }
    }

    fun loadFromSlot(slotId: Int) {
        viewModelScope.launch {
            val dto = saveRepo.loadGame(slotId)
            if (dto == null) { showBanner("اسلات $slotId خالی است."); return@launch }
            applySaveDto(dto)
            showBanner("بازی از اسلات $slotId بازیابی شد.")
            ensureLoopRunning()
        }
    }

    fun deleteSlot(slotId: Int) {
        viewModelScope.launch(Dispatchers.IO) { saveRepo.deleteSlot(slotId) }
    }

    fun buildCurrentSaveDto(): KingdomSaveDto? {
        val state = _uiState.value
        return if (state.hasActiveMatch) buildSaveDto(state) else null
    }

    fun importCloudSaveDto(dto: KingdomSaveDto) {
        applySaveDto(dto)
        showBanner("ذخیره ابری با موفقیت بازیابی شد.")
        ensureLoopRunning()
    }

    fun updateSettings(newSettings: GameSettings) {
        val cleaned = newSettings.copy(
            fogOfWarEnabled = true,
            dayNightEnabled = true,
            showWildlife = true,
        )
        viewModelScope.launch(Dispatchers.IO) { saveRepo.updateSettings(cleaned) }
    }

    fun selectPaymentGateway(gateway: PaymentGateway) {
        audio.play(SoundEffect.CLICK)
        val updated = storeState.value.copy(selectedGateway = gateway)
        viewModelScope.launch(Dispatchers.IO) { saveRepo.updateStoreState(updated) }
    }

    fun rememberPendingBillingIntent(sku: String, gateway: PaymentGateway) {
        _pendingBillingSku.value = sku
        _pendingBillingGateway.value = gateway
    }

    fun clearPendingBillingIntent() {
        _pendingBillingSku.value = null
    }

    fun verifyAndFinishNativeBilling(
        sku: String,
        signedData: String,
        signature: String,
        gateway: PaymentGateway = PaymentGateway.BAZAAR,
    ): Boolean {
        val verified = StoreBillingManager.verifyPurchaseSignature(gateway, signedData, signature)
        _pendingBillingSku.value = null
        if (!verified) {
            showBanner("اعتبارسنجی امضای خرید کافه‌بازار ناموفق بود.")
            return false
        }
        val token = StoreBillingManager.extractPurchaseToken(signedData)
        if (token.isNotBlank() && storeState.value.hasProcessedToken(token)) {
            showBanner("این تراکنش قبلاً ثبت و اعمال شده است.")
            return false
        }
        val product = StoreCatalog.bySku(sku)
        completeStorePurchase(sku = sku, purchaseToken = token)
        if (product?.isConsumable == true && token.isNotBlank()) {
            StoreBillingManager.consumePurchaseToken(getApplication(), token)
        }
        return true
    }

    fun completeStorePurchase(sku: String, isSandbox: Boolean = false, purchaseToken: String = ""): String {
        val product = StoreCatalog.bySku(sku) ?: return "محصول یافت نشد."
        val current = storeState.value
        if (purchaseToken.isNotBlank() && current.hasProcessedToken(purchaseToken)) {
            return "این تراکنش قبلاً ثبت شده است."
        }
        if (!product.isConsumable && current.isOwned(product.sku)) {
            return "این قابلیت قبلاً خریداری شده است."
        }
        val reward = product.reward
        val activeMatch = _uiState.value.hasActiveMatch
        val nextOwned = if (!product.isConsumable) current.ownedNonConsumables + product.sku else current.ownedNonConsumables
        val nextTokens = if (purchaseToken.isNotBlank()) current.processedPurchaseTokens + purchaseToken else current.processedPurchaseTokens

        val hasMatchItems = reward.wood > 0 || reward.stone > 0 || reward.iron > 0 || reward.pitch > 0 ||
            reward.bread > 0 || reward.apple > 0 || reward.cheese > 0 || reward.meat > 0 ||
            reward.fish > 0 || reward.ale > 0 || reward.weaponsEach > 0 || reward.spawnUnits.isNotEmpty()

        val nextVaultGold = if (!activeMatch && reward.gold > 0) current.vaultGold + reward.gold else current.vaultGold
        val nextPendingSkus = if (!activeMatch && hasMatchItems) current.pendingItemSkus + product.sku else current.pendingItemSkus

        val updatedStore = current.copy(
            adsRemoved = current.adsRemoved || reward.removeAds,
            cheatsUnlocked = current.cheatsUnlocked || reward.unlockCheats,
            ownedNonConsumables = nextOwned,
            vaultGold = nextVaultGold,
            pendingItemSkus = nextPendingSkus,
            processedPurchaseTokens = nextTokens,
            totalPurchases = current.totalPurchases + 1,
        )
        viewModelScope.launch(Dispatchers.IO) { saveRepo.updateStoreState(updatedStore) }

        if (activeMatch) {
            applyStoreRewardToCurrentMatch(reward, product.titleFa)
        }
        audio.play(SoundEffect.VICTORY)
        val message = when {
            activeMatch -> "${product.titleFa} فعال شد و پاداش به بازی فعلی اضافه گردید."
            reward.gold > 0 || hasMatchItems -> "${product.titleFa} خریداری شد؛ پاداش در خزانه ذخیره شد و درون بازی قابل دریافت است."
            else -> "${product.titleFa} با موفقیت فعال شد!"
        }
        showBanner(message)
        return message
    }

    fun claimVaultRewards(): String {
        val current = storeState.value
        if (!_uiState.value.hasActiveMatch) {
            return "برای دریافت پاداش‌ها ابتدا وارد یک بازی شوید."
        }
        if (current.vaultGold <= 0 && current.pendingItemSkus.isEmpty()) {
            return "پاداشی در خزانه فروشگاه منتظر دریافت نیست."
        }
        val vaultGold = current.vaultGold
        val pendingSkus = current.pendingItemSkus
        if (vaultGold > 0) {
            applyStoreRewardToCurrentMatch(StoreReward(gold = vaultGold), "طلای خزانه فروشگاه")
        }
        for (sku in pendingSkus) {
            StoreCatalog.bySku(sku)?.let { prod ->
                applyStoreRewardToCurrentMatch(prod.reward.copy(gold = 0), prod.titleFa)
            }
        }
        val cleared = current.copy(vaultGold = 0, pendingItemSkus = emptyList())
        viewModelScope.launch(Dispatchers.IO) { saveRepo.updateStoreState(cleared) }
        audio.play(SoundEffect.COIN)
        val msg = "همه پاداش‌های خزانه فروشگاه به بازی اضافه شد!"
        showBanner(msg)
        return msg
    }

    private fun applyStoreRewardToCurrentMatch(reward: StoreReward, sourceTitleFa: String) {
        _uiState.update { cur ->
            val cap = maxOf(cur.storageCap, 2500)
            var res = cur.resources.copy(
                gold = cur.resources.gold + reward.gold,
                wood = (cur.resources.wood + reward.wood).coerceAtMost(cap + reward.wood),
                stone = (cur.resources.stone + reward.stone).coerceAtMost(cap + reward.stone),
                iron = (cur.resources.iron + reward.iron).coerceAtMost(cap + reward.iron),
                pitch = (cur.resources.pitch + reward.pitch).coerceAtMost(cap + reward.pitch),
                bread = (cur.resources.bread + reward.bread).coerceAtMost(cap + reward.bread),
                apple = (cur.resources.apple + reward.apple).coerceAtMost(cap + reward.apple),
                cheese = (cur.resources.cheese + reward.cheese).coerceAtMost(cap + reward.cheese),
                meat = (cur.resources.meat + reward.meat).coerceAtMost(cap + reward.meat),
                fish = (cur.resources.fish + reward.fish).coerceAtMost(cap + reward.fish),
                ale = (cur.resources.ale + reward.ale).coerceAtMost(cap + reward.ale),
                spears = cur.resources.spears + reward.weaponsEach,
                bows = cur.resources.bows + reward.weaponsEach,
                crossbows = cur.resources.crossbows + reward.weaponsEach,
                maces = cur.resources.maces + reward.weaponsEach,
                pikes = cur.resources.pikes + reward.weaponsEach,
                swords = cur.resources.swords + reward.weaponsEach,
                armor = cur.resources.armor + reward.weaponsEach,
            )
            val units = cur.units.toMutableList()
            val keep = cur.buildings.firstOrNull { it.faction == Faction.PLAYER && it.type == BuildingType.KEEP }
            val spawnBase = keep?.let { GridPoint(it.x, it.y) } ?: WorldMapGenerator.playerStart
            if (cur.tiles.isNotEmpty()) {
                for (uType in reward.spawnUnits) {
                    val pos = findFreeAdjacentTile(spawnBase.x, spawnBase.y, cur.tiles, cur.buildings)
                    units.add(makeUnit(uType, Faction.PLAYER, pos.x.toFloat(), pos.y.toFloat()))
                }
            }
            val floating = cur.floatingTexts.toMutableList()
            floating.add(
                FloatingText(
                    id = nextId(),
                    text = "پاداش: $sourceTitleFa",
                    x = spawnBase.x + 0.5f,
                    y = spawnBase.y + 0.2f,
                    life = 2.4f,
                    maxLife = 2.4f,
                    isPositive = true,
                )
            )
            val events = listOf(KingdomEvent(nextId(), "دریافت از فروشگاه: $sourceTitleFa", elapsedGameSeconds)) + cur.events
            cur.copy(
                resources = res,
                units = units,
                stats = cur.stats.copy(soldiers = units.count { it.faction == Faction.PLAYER && it.type.isCombat }),
                floatingTexts = floating,
                events = events.take(14),
            )
        }
    }

    /**
     * Strictly enforced cheat code executor.
     * Refuses EVERY code while [StoreState.cheatsUnlocked] is false.
     */
    fun applyCheatCode(rawCode: String): Pair<Boolean, String> {
        if (!storeState.value.cheatsUnlocked) {
            val lockedMsg = "کدهای تقلب قفل است! ابتدا از فروشگاه «فعال‌سازی کدهای تقلب» را خریداری کنید."
            showBanner(lockedMsg)
            return false to lockedMsg
        }
        val cheat = CheatCode.find(rawCode)
            ?: return false to "کد تقلب نامعتبر است. یکی از کدهای لیست را دقیق وارد کنید."
        if (!_uiState.value.hasActiveMatch) {
            return false to "برای اجرای کد «${cheat.titleFa}» ابتدا وارد یک بازی شوید."
        }

        _uiState.update { cur ->
            val keep = cur.buildings.firstOrNull { it.faction == Faction.PLAYER && it.type == BuildingType.KEEP }
            val spawnBase = keep?.let { GridPoint(it.x, it.y) } ?: WorldMapGenerator.playerStart
            var res = cur.resources
            var stats = cur.stats
            var units = cur.units
            var buildings = cur.buildings
            var tiles = cur.tiles

            when (cheat) {
                CheatCode.GOLD500 -> {
                    res = res.copy(gold = res.gold + 500)
                }
                CheatCode.WOODSTONE -> {
                    res = res.copy(
                        wood = res.wood + 250,
                        stone = res.stone + 200,
                        iron = res.iron + 80,
                        pitch = res.pitch + 50,
                    )
                }
                CheatCode.FULLFOOD -> {
                    res = res.copy(
                        bread = res.bread + 120,
                        apple = res.apple + 120,
                        cheese = res.cheese + 120,
                        meat = res.meat + 120,
                        fish = res.fish + 120,
                        ale = res.ale + 120,
                    )
                }
                CheatCode.ARMYUP -> {
                    val spawned = listOf(
                        UnitType.SWORDSMAN, UnitType.SWORDSMAN, UnitType.SWORDSMAN, UnitType.SWORDSMAN,
                        UnitType.ARCHER, UnitType.ARCHER, UnitType.ARCHER, UnitType.ARCHER,
                        UnitType.CAVALRY, UnitType.CAVALRY,
                        UnitType.CATAPULT,
                    )
                    val mutable = units.toMutableList()
                    for (uType in spawned) {
                        val pos = findFreeAdjacentTile(spawnBase.x, spawnBase.y, tiles, buildings)
                        mutable.add(makeUnit(uType, Faction.PLAYER, pos.x.toFloat(), pos.y.toFloat()))
                    }
                    units = mutable
                    stats = stats.copy(soldiers = units.count { it.faction == Faction.PLAYER && it.type.isCombat })
                }
                CheatCode.ARMOURYMAX -> {
                    res = res.copy(
                        spears = res.spears + 20,
                        bows = res.bows + 20,
                        crossbows = res.crossbows + 20,
                        maces = res.maces + 20,
                        pikes = res.pikes + 20,
                        swords = res.swords + 20,
                        armor = res.armor + 20,
                    )
                }
                CheatCode.HEALALL -> {
                    units = units.map { u -> if (u.faction == Faction.PLAYER) u.copy(hp = u.maxHp) else u }
                    buildings = buildings.map { b -> if (b.faction == Faction.PLAYER) b.copy(hp = b.maxHp) else b }
                }
                CheatCode.HAPPY100 -> {
                    stats = stats.copy(happiness = 100, honour = stats.honour + 100)
                }
                CheatCode.REVEALMAP -> {
                    tiles = Array(tiles.size) { y ->
                        Array(tiles[y].size) { x ->
                            tiles[y][x].copy(fog = FogState.VISIBLE)
                        }
                    }
                }
            }

            val events = listOf(KingdomEvent(nextId(), "کد تقلب فعال شد: ${cheat.titleFa}", elapsedGameSeconds)) + cur.events
            val floating = cur.floatingTexts + FloatingText(
                id = nextId(),
                text = "★ ${cheat.titleFa}",
                x = spawnBase.x + 0.5f,
                y = spawnBase.y + 0.1f,
                life = 2.4f,
                maxLife = 2.4f,
                isPositive = true,
            )
            cur.copy(
                resources = res,
                stats = stats,
                units = units,
                buildings = buildings,
                tiles = tiles,
                events = events.take(14),
                floatingTexts = floating,
            )
        }
        audio.play(SoundEffect.COIN)
        val okMsg = "کد «${cheat.titleFa}» با موفقیت اجرا شد! (${cheat.descFa})"
        showBanner(okMsg)
        return true to okMsg
    }

    fun canPlaceBuildingAt(type: BuildingType, gx: Int, gy: Int): Boolean {
        val state = _uiState.value
        if (buildOrderBlockMessage(type, state.buildings) != null) return false
        if (!WorldMapGenerator.isInBounds(gx, gy)) return false
        val spec = BuildingCatalog.of(type)
        val tile = state.tiles[gy][gx]
        val terrainOk = spec.requiredTerrain?.let { tile.terrain == it } ?: tile.terrain.buildable
        if (!terrainOk) return false
        if (state.buildings.any { it.x == gx && it.y == gy }) return false
        if (!spec.canAfford(state.resources)) return false
        val nearOwn = state.buildings.any { it.faction == Faction.PLAYER && hypot((it.x - gx).toFloat(), (it.y - gy).toFloat()) <= 14f }
        if (!nearOwn) return false
        if (spec.needsWaterAdjacent) {
            val nearWater = (-1..1).any { dy ->
                (-1..1).any { dx ->
                    val t = state.tiles.getOrNull(gy + dy)?.getOrNull(gx + dx)?.terrain
                    t == TerrainType.LAKE || t == TerrainType.WATER || t == TerrainType.WATERFALL
                }
            }
            if (!nearWater) return false
        }
        if (type == BuildingType.PITCH_RIG) {
            val nearPitch = (-1..1).any { dy ->
                (-1..1).any { dx ->
                    state.tiles.getOrNull(gy + dy)?.getOrNull(gx + dx)?.terrain == TerrainType.PITCH_MARSH
                }
            }
            if (!nearPitch) return false
        }
        return true
    }

    fun canMoveBuildingTo(buildingId: Int, gx: Int, gy: Int): Boolean {
        val state = _uiState.value
        val b = state.buildings.firstOrNull { it.id == buildingId } ?: return false
        if (b.faction != Faction.PLAYER || BuildingCatalog.isKeep(b.type)) return false
        if (!WorldMapGenerator.isInBounds(gx, gy)) return false
        if (b.x == gx && b.y == gy) return false
        val spec = BuildingCatalog.of(b.type)
        val tile = state.tiles[gy][gx]
        val terrainOk = spec.requiredTerrain?.let { tile.terrain == it } ?: tile.terrain.buildable
        if (!terrainOk) return false
        if (state.buildings.any { it.id != buildingId && it.x == gx && it.y == gy }) return false
        val nearOwn = state.buildings.any { it.id != buildingId && it.faction == Faction.PLAYER && hypot((it.x - gx).toFloat(), (it.y - gy).toFloat()) <= 14f }
        if (!nearOwn) return false
        if (spec.needsWaterAdjacent) {
            val nearWater = (-1..1).any { dy ->
                (-1..1).any { dx ->
                    val t = state.tiles.getOrNull(gy + dy)?.getOrNull(gx + dx)?.terrain
                    t == TerrainType.LAKE || t == TerrainType.WATER || t == TerrainType.WATERFALL
                }
            }
            if (!nearWater) return false
        }
        if (b.type == BuildingType.PITCH_RIG) {
            val nearPitch = (-1..1).any { dy ->
                (-1..1).any { dx ->
                    state.tiles.getOrNull(gy + dy)?.getOrNull(gx + dx)?.terrain == TerrainType.PITCH_MARSH
                }
            }
            if (!nearPitch) return false
        }
        return true
    }

    private fun tryPlaceBuilding(type: BuildingType, gx: Int, gy: Int) {
        val blockMsg = buildOrderBlockMessage(type)
        if (blockMsg != null) {
            showBanner(blockMsg)
            return
        }
        val spec = BuildingCatalog.of(type)
        if (!canPlaceBuildingAt(type, gx, gy)) {
            val msg = when {
                spec.requiredTerrain == TerrainType.STONE_DEPOSIT -> "معدن سنگ فقط روی «رگه سنگ» قابل ساخت است."
                spec.requiredTerrain == TerrainType.IRON_DEPOSIT -> "معدن آهن فقط روی «رگه آهن» قابل ساخت است."
                type == BuildingType.PITCH_RIG -> "استخراج قیر باید درست کنار «مرداب قیر» ساخته شود."
                spec.needsWaterAdjacent -> "اسکله ماهیگیری باید درست کنار ساحل دریاچه یا رودخانه ساخته شود."
                else -> "ساخت در این نقطه مجاز نیست (باید روی زمین قابل ساخت و نزدیک قلمرو باشد)."
            }
            showBanner(msg)
            return
        }
        audio.play(if (type == BuildingType.FISHING_DOCK) SoundEffect.FISH else SoundEffect.BUILD)
        var newBuilding = makeBuilding(type, Faction.PLAYER, gx, gy, 0.1f)
        _uiState.update { cur ->
            var nextUnits = cur.units
            // Automatically dispatch BOTH a miner worker AND an ox cart for QUARRY, or idle worker for other job buildings
            if (type == BuildingType.QUARRY) {
                val spawnPos = findFreeAdjacentTile(gx, gy, cur.tiles, cur.buildings + newBuilding)
                val oxCart = makeUnit(UnitType.OX_CART, Faction.PLAYER, spawnPos.x.toFloat(), spawnPos.y.toFloat()).copy(
                    assignedBuildingId = newBuilding.id,
                    workerState = WorkerTaskState.WALK_TO_JOB,
                )
                nextUnits = nextUnits + oxCart
                val idleWorkerIdx = nextUnits.indexOfFirst {
                    it.faction == Faction.PLAYER && it.type == UnitType.WORKER && it.assignedBuildingId == null
                }
                if (idleWorkerIdx >= 0) {
                    val worker = nextUnits[idleWorkerIdx]
                    val targetTile = resolveWorkSite(newBuilding, cur.tiles)
                    val path = Pathfinder.findPath(
                        GridPoint(worker.x.toInt(), worker.y.toInt()),
                        targetTile,
                        cur.tiles,
                        cur.buildings + newBuilding,
                        Faction.PLAYER,
                        maxExpansions = 500,
                    )
                    newBuilding = newBuilding.copy(assignedWorkerId = worker.id)
                    nextUnits = nextUnits.toMutableList().also {
                        it[idleWorkerIdx] = worker.copy(
                            assignedBuildingId = newBuilding.id,
                            workerState = WorkerTaskState.WALK_TO_JOB,
                            path = path,
                            order = UnitOrderType.MOVE,
                        )
                    }
                }
            } else if (spec.workersRequired > 0) {
                val idleWorkerIdx = nextUnits.indexOfFirst {
                    it.faction == Faction.PLAYER && it.type == UnitType.WORKER && it.assignedBuildingId == null
                }
                if (idleWorkerIdx >= 0) {
                    val worker = nextUnits[idleWorkerIdx]
                    val targetTile = resolveWorkSite(newBuilding, cur.tiles)
                    val path = Pathfinder.findPath(
                        GridPoint(worker.x.toInt(), worker.y.toInt()),
                        targetTile,
                        cur.tiles,
                        cur.buildings + newBuilding,
                        Faction.PLAYER,
                        maxExpansions = 500,
                    )
                    newBuilding = newBuilding.copy(assignedWorkerId = worker.id)
                    nextUnits = nextUnits.toMutableList().also {
                        it[idleWorkerIdx] = worker.copy(
                            assignedBuildingId = newBuilding.id,
                            workerState = WorkerTaskState.WALK_TO_JOB,
                            path = path,
                            order = UnitOrderType.MOVE,
                        )
                    }
                }
            }
            val nextBuildings = cur.buildings + newBuilding
            var nextStats = cur.stats.copy(buildingsConstructed = cur.stats.buildingsConstructed + 1)
            val nextFloats = cur.floatingTexts.toMutableList()
            if (type == BuildingType.HOUSE) {
                val p1 = findFreeAdjacentTile(gx, gy, cur.tiles, nextBuildings)
                val p2 = findFreeAdjacentTile(gx, gy, cur.tiles, nextBuildings, exclude = setOf(p1))
                val w1 = makeUnit(UnitType.WORKER, Faction.PLAYER, p1.x.toFloat(), p1.y.toFloat()).copy(
                    assignedBuildingId = null,
                    workerState = WorkerTaskState.IDLE,
                )
                val w2 = makeUnit(UnitType.WORKER, Faction.PLAYER, p2.x.toFloat(), p2.y.toFloat()).copy(
                    assignedBuildingId = null,
                    workerState = WorkerTaskState.IDLE,
                )
                nextUnits = nextUnits + w1 + w2
                val newPop = cur.stats.population + 2
                nextStats = nextStats.copy(
                    population = newPop,
                    maxPopulation = maxOf(cur.stats.maxPopulation, newPop),
                    unemployed = cur.stats.unemployed + 2,
                )
                nextFloats.add(
                    FloatingText(
                        id = nextId(),
                        text = "+۲ کارگر",
                        x = gx + 0.5f,
                        y = gy + 0.3f,
                        life = 2.0f,
                        maxLife = 2.0f,
                        isPositive = true,
                    )
                )
            }
            val revealed = updateFogOfWar(cur.tiles, nextBuildings, nextUnits, true)
            val remaining = spec.deductFrom(cur.resources)
            val repeatWall = (type == BuildingType.WALL || type == BuildingType.WOOD_WALL) && spec.canAfford(remaining)
            cur.copy(
                resources = remaining,
                buildings = nextBuildings,
                units = nextUnits,
                tiles = revealed,
                stats = nextStats,
                floatingTexts = nextFloats,
                pendingBuildType = if (repeatWall) type else null,
                pendingBuildPos = null,
                quests = ProgressionSystem.evaluateQuests(cur.quests, nextBuildings, nextUnits, nextStats),
            )
        }
        if (type == BuildingType.QUARRY) {
            showBanner(
                if (newBuilding.assignedWorkerId != null) {
                    "«معدن سنگ» ساخته شد؛ کارگر استخراج و ارابه حمل سنگ اعزام شدند."
                } else {
                    "«معدن سنگ» ساخته شد؛ ارابه حمل سنگ اعزام شد (منتظر کارگر آزاد)."
                }
            )
        } else if (type == BuildingType.HOUSE) {
            showBanner("«خانه رعیت» ساخته شد و ۲ کارگر آماده به کار اضافه شدند.")
        } else if (spec.workersRequired > 0) {
            showBanner(
                if (newBuilding.assignedWorkerId != null) {
                    "«${type.titleFa}» ساخته شد و کارگر به‌صورت خودکار اعزام گردید."
                } else {
                    "«${type.titleFa}» ساخته شد، اما کارگر آزاد موجود نیست!"
                }
            )
        } else if (type == BuildingType.STOCKPILE) {
            showBanner("«انبار منابع» ساخته شد! حالا «انبار آذوقه» را بسازید.")
        } else if (type == BuildingType.GRANARY) {
            showBanner("«انبار آذوقه» ساخته شد! اکنون ساخت سایر ساختمان‌ها آزاد شد.")
        }
    }

    private fun selectUnits(ids: Set<Int>) {
        _uiState.update { cur ->
            cur.copy(selectedUnitIds = ids, selectedBuildingId = null, units = cur.units.map { it.copy(selected = it.id in ids) })
        }
    }

    private fun formationOffsets(count: Int, formation: FormationType): List<GridPoint> {
        if (count <= 1) return listOf(GridPoint(0, 0))
        return when (formation) {
            FormationType.LINE -> List(count) { i -> GridPoint(i - (count - 1) / 2, 0) }
            FormationType.SQUARE -> {
                val cols = kotlin.math.ceil(kotlin.math.sqrt(count.toDouble())).toInt().coerceAtLeast(2)
                val half = cols / 2
                List(count) { i -> GridPoint((i % cols) - half, (i / cols) - half) }
            }
            FormationType.WEDGE -> {
                val pts = mutableListOf<GridPoint>()
                var row = 0
                while (pts.size < count) {
                    val width = row * 2 + 1
                    for (c in 0 until width) {
                        if (pts.size < count) pts.add(GridPoint(c - row, row))
                    }
                    row++
                }
                pts
            }
            FormationType.COLUMN -> List(count) { i -> GridPoint(i % 2, (i / 2) - (count / 4)) }
        }
    }

    private fun issueMoveOrder(
        gx: Int,
        gy: Int,
        formationOverride: FormationType? = null,
        isAttackMove: Boolean = false,
    ) {
        val state = _uiState.value
        val selected = state.selectedUnitIds
        if (selected.isEmpty()) return
        val formation = formationOverride ?: state.selectedFormation
        val orderedIds = state.units.filter { it.id in selected }.map { it.id }
        val offsets = formationOffsets(orderedIds.size, formation)
        val slotMap = orderedIds.indices.associate { orderedIds[it] to offsets[it] }
        audio.play(if (isAttackMove) SoundEffect.HORN else SoundEffect.MARCH)
        val maxC = GameConstants.MAP_SIZE - 2
        val updated = state.units.map { u ->
            val off = slotMap[u.id]
            if (off != null) {
                val dest = GridPoint((gx + off.x).coerceIn(2, maxC), (gy + off.y).coerceIn(2, maxC))
                u.copy(
                    path = Pathfinder.findPath(
                        GridPoint(u.x.toInt(), u.y.toInt()),
                        dest,
                        state.tiles,
                        state.buildings,
                        u.faction,
                        allowWallClimb = CombatSystem.isInfantry(u.type),
                    ),
                    order = UnitOrderType.MOVE,
                    targetUnitId = null,
                    targetBuildingId = null,
                    patrolOrigin = null,
                    patrolTarget = null,
                )
            } else u
        }
        _uiState.update { it.copy(units = updated) }
        if (isAttackMove) showBanner("نیروها با آرایش «${formation.titleFa}» به سمت هدف حمله کردند.")
    }

    private fun issuePatrolOrder(gx: Int, gy: Int) {
        val state = _uiState.value
        val selected = state.selectedUnitIds
        if (selected.isEmpty()) return
        val selectedUnits = state.units.filter { it.id in selected }
        if (selectedUnits.isEmpty()) return
        val origin = GridPoint(
            selectedUnits.map { it.x }.average().toInt().coerceIn(2, GameConstants.MAP_SIZE - 2),
            selectedUnits.map { it.y }.average().toInt().coerceIn(2, GameConstants.MAP_SIZE - 2),
        )
        val formation = state.selectedFormation
        val orderedIds = selectedUnits.map { it.id }
        val offsets = formationOffsets(orderedIds.size, formation)
        val slotMap = orderedIds.indices.associate { orderedIds[it] to offsets[it] }
        audio.play(SoundEffect.MARCH)
        val maxC = GameConstants.MAP_SIZE - 2
        val updated = state.units.map { u ->
            val off = slotMap[u.id]
            if (off != null) {
                val dest = GridPoint((gx + off.x).coerceIn(2, maxC), (gy + off.y).coerceIn(2, maxC))
                val origPt = GridPoint((origin.x + off.x).coerceIn(2, maxC), (origin.y + off.y).coerceIn(2, maxC))
                u.copy(
                    path = Pathfinder.findPath(
                        GridPoint(u.x.toInt(), u.y.toInt()),
                        dest,
                        state.tiles,
                        state.buildings,
                        u.faction,
                        allowWallClimb = CombatSystem.isInfantry(u.type),
                    ),
                    order = UnitOrderType.PATROL,
                    targetUnitId = null,
                    targetBuildingId = null,
                    patrolOrigin = origPt,
                    patrolTarget = dest,
                )
            } else u
        }
        _uiState.update { it.copy(units = updated, tacticalCommandMode = TacticalOrderMode.NONE) }
        showBanner("دستور گشت‌زنی با آرایش «${formation.titleFa}» صادر شد.")
    }

    private fun issueAttackUnitOrder(targetId: Int) {
        val state = _uiState.value
        val target = state.units.firstOrNull { it.id == targetId } ?: return
        audio.play(SoundEffect.SWORD)
        val updated = state.units.map { u ->
            if (u.id in state.selectedUnitIds) {
                u.copy(
                    path = Pathfinder.findPath(
                        GridPoint(u.x.toInt(), u.y.toInt()),
                        GridPoint(target.x.toInt(), target.y.toInt()),
                        state.tiles,
                        state.buildings,
                        u.faction,
                        allowWallClimb = CombatSystem.isInfantry(u.type),
                    ),
                    order = UnitOrderType.ATTACK_UNIT,
                    targetUnitId = targetId,
                    targetBuildingId = null,
                )
            } else u
        }
        _uiState.update { it.copy(units = updated) }
        showBanner("فرمان حمله به دشمن صادر شد!")
    }

    private fun issueAttackBuildingOrder(targetBuildingId: Int) {
        val state = _uiState.value
        val target = state.buildings.firstOrNull { it.id == targetBuildingId } ?: return
        audio.play(SoundEffect.SWORD)
        val updated = state.units.map { u ->
            if (u.id in state.selectedUnitIds) {
                u.copy(
                    path = Pathfinder.findPath(
                        GridPoint(u.x.toInt(), u.y.toInt()),
                        GridPoint(target.x, target.y),
                        state.tiles,
                        state.buildings,
                        u.faction,
                        allowWallClimb = CombatSystem.isInfantry(u.type),
                    ),
                    order = UnitOrderType.ATTACK_BUILDING,
                    targetUnitId = null,
                    targetBuildingId = targetBuildingId,
                )
            } else u
        }
        _uiState.update { it.copy(units = updated) }
        showBanner("فرمان محاصره «${target.type.titleFa}» صادر شد!")
    }

    private fun ensureLoopRunning() {
        if (gameLoopJob?.isActive == true) return
        gameLoopJob = viewModelScope.launch {
            var lastTime = System.nanoTime()
            while (isActive) {
                delay(50L)
                val now = System.nanoTime()
                val rawDt = ((now - lastTime) / 1_000_000_000f).coerceIn(0.01f, GameConstants.MAX_DT)
                lastTime = now
                stepSimulation(rawDt)
            }
        }
    }

    private fun stepSimulation(rawDt: Float) {
        val cur = _uiState.value
        if (cur.screen != AppScreen.GAME || !cur.hasActiveMatch) return
        if (cur.activePanel == ActivePanel.PAUSE || cur.storyPanel != null || cur.outcome != MatchOutcome.ONGOING) return

        if (bannerTimer > 0f) {
            bannerTimer -= rawDt
            if (bannerTimer <= 0f) _uiState.update { it.copy(statusBannerFa = null) }
        }

        val dt = rawDt * cur.speed.multiplier
        if (dt <= 0f) return

        elapsedGameSeconds += dt
        economyTimer += dt
        aiAmbientTimer += dt
        fogTimer += dt
        autoSaveTimer += dt
        if (cur.selectedMode != GameMode.SANDBOX) nextWaveTimer -= dt

        var units = cur.units
        var resources = cur.resources
        var stats = cur.stats
        var storageCap = cur.storageCap
        val events = cur.events.toMutableList()
        val floats = cur.floatingTexts.mapNotNull { ft ->
            val nl = ft.life - dt
            if (nl <= 0f) null else ft.copy(life = nl, y = ft.y - dt * 0.45f)
        }.toMutableList()
        val nextStumps = cur.felledStumps.toMutableSet()
        val nextFallingTrees = mutableListOf<FallingTreeAnim>()
        for (ft in cur.fallingTrees) {
            val np = ft.progress + dt / 1.4f
            if (np >= 1f) {
                nextStumps.add(ft.y * GameConstants.MAP_SIZE + ft.x)
            } else {
                nextFallingTrees.add(ft.copy(progress = np))
            }
        }

        // Progress construction & arm 5-second NPC timer for completed HOUSEs
        val spawnedNpcUnits = mutableListOf<UnitEntity>()
        var buildings = cur.buildings.map { b ->
            var updated = if (b.buildProgress < 1f) {
                val dur = BuildingCatalog.of(b.type).buildTimeSeconds.coerceAtLeast(1f)
                val np = (b.buildProgress + dt / dur).coerceAtMost(1f)
                b.copy(buildProgress = np, hp = (b.maxHp * (0.4f + 0.6f * np)).toInt())
            } else b

            if (updated.faction == Faction.PLAYER && updated.isComplete && updated.type == BuildingType.HOUSE) {
                if (updated.npcSpawnTimer == -1f) {
                    updated = updated.copy(npcSpawnTimer = 5f)
                } else if (updated.npcSpawnTimer > 0f) {
                    val left = updated.npcSpawnTimer - dt
                    if (left <= 0f) {
                        updated = updated.copy(npcSpawnTimer = -2f)
                        val p1 = findFreeAdjacentTile(updated.x, updated.y, cur.tiles, cur.buildings)
                        val p2 = findFreeAdjacentTile(p1.x, p1.y, cur.tiles, cur.buildings)
                        spawnedNpcUnits.add(makeUnit(UnitType.WOMAN, Faction.PLAYER, p1.x.toFloat(), p1.y.toFloat()))
                        spawnedNpcUnits.add(makeUnit(UnitType.CHILD, Faction.PLAYER, p2.x.toFloat(), p2.y.toFloat()))
                        floats.add(FloatingText(nextId(), "خانواده جدید!", updated.x + 0.5f, updated.y + 0.5f, 1.8f, 1.8f, true))
                        showBanner("زن و کودک جدید در «خانه روستایی» ساکن شدند!")
                    } else {
                        updated = updated.copy(npcSpawnTimer = left)
                    }
                }
            }
            updated
        }
        if (spawnedNpcUnits.isNotEmpty()) {
            units = units + spawnedNpcUnits
            val maxPop = EconomySystem.calculateMaxPopulation(buildings)
            stats = stats.copy(
                maxPopulation = maxPop,
                population = (stats.population + spawnedNpcUnits.size).coerceAtMost(maxPop),
            )
        }

        val nt = stats.timeOfDay + dt / GameConstants.DAY_DURATION_SECONDS
        val dayAdvanced = nt >= 1f
        stats = stats.copy(timeOfDay = if (dayAdvanced) nt - 1f else nt, dayNumber = if (dayAdvanced) stats.dayNumber + 1 else stats.dayNumber)
        var activeWorldEvent = cur.activeWorldEvent
        if (dayAdvanced) {
            if (activeWorldEvent != null) {
                val left = activeWorldEvent.daysRemaining - 1
                activeWorldEvent = if (left > 0) activeWorldEvent.copy(daysRemaining = left) else null
            }
            if (activeWorldEvent == null) {
                val rolled = WorldEventSystem.rollSeasonalEvent(stats.season, stats.dayNumber, cur.mapSeed)
                if (rolled != null) {
                    val outcomeEv = WorldEventSystem.applyEventImmediate(
                        type = rolled,
                        resources = resources,
                        buildings = buildings,
                        storageCap = storageCap,
                        hasInfirmaryTech = "royal_infirmary" in cur.unlockedTechIds,
                        hasRoadsTech = "royal_roads" in cur.unlockedTechIds,
                    )
                    activeWorldEvent = outcomeEv.event
                    resources = outcomeEv.resources
                    buildings = outcomeEv.buildings
                    stats = stats.copy(happiness = (stats.happiness + outcomeEv.happinessDelta).coerceIn(5, 100))
                    events.add(0, KingdomEvent(nextId(), outcomeEv.messageFa, elapsedGameSeconds, isWarning = !rolled.isPositive))
                    showBanner(outcomeEv.messageFa)
                }
            }
        }

        val combat = CombatSystem.tick(dt, units, buildings, cur.projectiles, cur.tiles, cur.unlockedTechIds, ::nextId, ::nextId)
        units = combat.units
        buildings = combat.buildings

        // Clear dead worker references & ensure QUARRY has BOTH a working miner AND a stone-hauling ox cart
        val aliveIds = units.filter { it.faction == Faction.PLAYER }.map { it.id }.toSet()
        buildings = buildings.map { b ->
            if (b.assignedWorkerId != null && b.assignedWorkerId !in aliveIds) b.copy(assignedWorkerId = null) else b
        }
        val mutableUnits = units.toMutableList()
        buildings = buildings.map { b ->
            if (b.faction == Faction.PLAYER && b.type == BuildingType.QUARRY) {
                val hasCart = mutableUnits.any { it.faction == Faction.PLAYER && it.type == UnitType.OX_CART && it.assignedBuildingId == b.id }
                if (!hasCart) {
                    val spawnPos = findFreeAdjacentTile(b.x, b.y, cur.tiles, buildings)
                    val oxCart = makeUnit(UnitType.OX_CART, Faction.PLAYER, spawnPos.x.toFloat(), spawnPos.y.toFloat()).copy(
                        assignedBuildingId = b.id,
                        workerState = WorkerTaskState.WALK_TO_JOB,
                    )
                    mutableUnits.add(oxCart)
                }
            }
            if (b.faction == Faction.PLAYER && BuildingCatalog.of(b.type).workersRequired > 0 && b.assignedWorkerId == null) {
                val idleIdx = mutableUnits.indexOfFirst {
                    it.faction == Faction.PLAYER && it.type == UnitType.WORKER && it.assignedBuildingId == null
                }
                if (idleIdx >= 0) {
                    val w = mutableUnits[idleIdx]
                    val workSite = resolveWorkSite(b, cur.tiles)
                    val path = Pathfinder.findPath(
                        GridPoint(w.x.toInt(), w.y.toInt()),
                        workSite,
                        cur.tiles,
                        buildings,
                        Faction.PLAYER,
                        maxExpansions = 400,
                    )
                    mutableUnits[idleIdx] = w.copy(
                        assignedBuildingId = b.id,
                        workerState = WorkerTaskState.WALK_TO_JOB,
                        path = path,
                        order = UnitOrderType.MOVE,
                    )
                    b.copy(assignedWorkerId = w.id)
                } else b
            } else b
        }

        // Active Worker & Ox Cart Work/Delivery State Machine:
        // WALK_TO_JOB -> WORKING (3s animated gather/chop/mine) -> CARRY_TO_WAREHOUSE -> deposit & return!
        var currentTiles = cur.tiles
        var tilesMutated = false
        val buildingsById = buildings.associateBy { it.id }
        val playerCompleteBuildings = buildings.filter { it.faction == Faction.PLAYER && it.isComplete }
        for (i in mutableUnits.indices) {
            val u = mutableUnits[i]
            if (u.faction != Faction.PLAYER || (u.type != UnitType.WORKER && u.type != UnitType.OX_CART)) continue
            val jobId = u.assignedBuildingId ?: continue
            val job = buildingsById[jobId] ?: continue
            if (!job.isComplete) continue
            val targetWarehouseType = EconomySystem.warehouseTypeFor(job.type) ?: continue
            val warehouse = playerCompleteBuildings
                .filter { it.type == targetWarehouseType }
                .minByOrNull { hypot((it.x - job.x).toFloat(), (it.y - job.y).toFloat()) }
                ?: continue

            val workSite = u.workTargetTile?.takeIf { pt ->
                job.type != BuildingType.WOODCUTTER || currentTiles.getOrNull(pt.y)?.getOrNull(pt.x)?.terrain == TerrainType.FOREST
            } ?: resolveWorkSite(job, currentTiles)
            when (u.workerState) {
                WorkerTaskState.IDLE, WorkerTaskState.WALK_TO_JOB -> {
                    val distToWork = hypot(u.x - (workSite.x + 0.5f), u.y - (workSite.y + 0.5f))
                    if (distToWork <= 1.6f) {
                        mutableUnits[i] = u.copy(
                            workerState = WorkerTaskState.WORKING,
                            workTimer = if (u.type == UnitType.OX_CART) 2.6f else 3.0f,
                            workTargetTile = workSite,
                            path = emptyList(),
                            order = UnitOrderType.IDLE,
                        )
                    } else if (u.path.isEmpty()) {
                        val path = Pathfinder.findPath(
                            GridPoint(u.x.toInt(), u.y.toInt()),
                            workSite,
                            currentTiles,
                            buildings,
                            Faction.PLAYER,
                            maxExpansions = 450,
                        )
                        mutableUnits[i] = u.copy(
                            workerState = WorkerTaskState.WALK_TO_JOB,
                            workTargetTile = workSite,
                            path = path,
                            order = UnitOrderType.MOVE,
                        )
                    }
                }
                WorkerTaskState.WORKING -> {
                    val left = u.workTimer - dt
                    if (left <= 0f) {
                        // Woodcutter really fells the target FOREST tile into GRASS and yields exactly 5 wood!
                        var felledTree = false
                        if (job.type == BuildingType.WOODCUTTER) {
                            val cutTile = u.workTargetTile ?: workSite
                            val t = currentTiles.getOrNull(cutTile.y)?.getOrNull(cutTile.x)
                            if (t != null && t.terrain == TerrainType.FOREST) {
                                if (!tilesMutated) {
                                    currentTiles = Array(currentTiles.size) { ry -> currentTiles[ry].copyOf() }
                                    tilesMutated = true
                                }
                                val rem = t.resourceAmount - 50
                                currentTiles[cutTile.y][cutTile.x] = if (rem <= 0) {
                                    felledTree = true
                                    val felledKey = (cutTile.y.toLong() shl 16) or (cutTile.x.toLong() and 0xFFFF)
                                    recentlyFelledForests[felledKey] = 65f
                                    if (felledForestSeeds.size > 28) felledForestSeeds.removeAt(0)
                                    felledForestSeeds.add(cutTile)
                                    audio.play(SoundEffect.CHOP)
                                    nextFallingTrees.add(
                                        FallingTreeAnim(
                                            id = nextId(),
                                            x = cutTile.x,
                                            y = cutTile.y,
                                            variant = t.variant,
                                            progress = 0f,
                                            fallRight = u.x <= cutTile.x + 0.5f,
                                        ),
                                    )
                                    t.copy(terrain = TerrainType.GRASS, variant = 0, resourceAmount = 0)
                                } else {
                                    t.copy(resourceAmount = rem)
                                }
                                if (felledTree && settings.value.showFloatingNumbers) {
                                    floats.add(FloatingText(nextId(), "درخت قطع شد!", cutTile.x + 0.5f, cutTile.y + 0.2f, 1.5f, 1.5f, true))
                                }
                            }
                        }

                        val prod = EconomySystem.productionFor(job, currentTiles, cur.unlockedTechIds)
                            ?: if (felledTree) {
                                com.example.kingdom.economy.ProductionOutput(
                                    BuildingType.STOCKPILE,
                                    "چوب",
                                    5,
                                    resource = ResourceType.WOOD,
                                )
                            } else null
                        if (prod != null) {
                            val pathToWh = Pathfinder.findPath(
                                GridPoint(u.x.toInt(), u.y.toInt()),
                                GridPoint(warehouse.x, warehouse.y),
                                currentTiles,
                                buildings,
                                Faction.PLAYER,
                                maxExpansions = 500,
                            )
                            mutableUnits[i] = u.copy(
                                workerState = WorkerTaskState.CARRY_TO_WAREHOUSE,
                                workTimer = 0f,
                                workTargetTile = null,
                                carryingLabelFa = "+${prod.amount} ${prod.labelFa}",
                                carryingResource = prod.resource,
                                carryingWeapon = prod.weaponKey,
                                carryingAmount = prod.amount,
                                path = pathToWh,
                                order = UnitOrderType.MOVE,
                            )
                        } else {
                            mutableUnits[i] = u.copy(workTimer = 3.0f, workTargetTile = null)
                        }
                    } else {
                        mutableUnits[i] = u.copy(workTimer = left, animPhase = u.animPhase + dt * 11f)
                    }
                }
                WorkerTaskState.CARRY_TO_WAREHOUSE -> {
                    val distToWh = hypot(u.x - (warehouse.x + 0.5f), u.y - (warehouse.y + 0.5f))
                    if (distToWh <= 1.7f) {
                        // Deposit carried goods directly into matching warehouse stock!
                        val amt = u.carryingAmount
                        val resType = u.carryingResource
                        val wKey = u.carryingWeapon
                        if (resType != null && amt > 0) {
                            resources = resources.add(
                                resType,
                                amt,
                                if (resType == ResourceType.GOLD) Int.MAX_VALUE else storageCap,
                            )
                            if (resType == ResourceType.FISH) {
                                stats = stats.copy(fishCaught = stats.fishCaught + amt)
                            } else if (resType == ResourceType.STONE || resType == ResourceType.IRON) {
                                audio.play(SoundEffect.MINE)
                            }
                        } else if (wKey != null && amt > 0) {
                            resources = when (wKey) {
                                "swords" -> resources.copy(
                                    swords = (resources.swords + amt).coerceAtMost(storageCap),
                                    maces = (resources.maces + 1).coerceAtMost(storageCap),
                                )
                                "armor" -> resources.copy(armor = (resources.armor + amt).coerceAtMost(storageCap))
                                "bows" -> resources.copy(
                                    bows = (resources.bows + amt).coerceAtMost(storageCap),
                                    crossbows = (resources.crossbows + 1).coerceAtMost(storageCap),
                                )
                                "spears" -> resources.copy(
                                    spears = (resources.spears + amt).coerceAtMost(storageCap),
                                    pikes = (resources.pikes + 1).coerceAtMost(storageCap),
                                )
                                else -> resources
                            }
                        }
                        if (settings.value.showFloatingNumbers && u.carryingLabelFa != null) {
                            floats.add(FloatingText(nextId(), u.carryingLabelFa, warehouse.x + 0.5f, warehouse.y + 0.3f, 1.4f, 1.4f, true))
                        }
                        val nextSite = resolveWorkSite(job, currentTiles)
                        val backPath = Pathfinder.findPath(
                            GridPoint(u.x.toInt(), u.y.toInt()),
                            nextSite,
                            currentTiles,
                            buildings,
                            Faction.PLAYER,
                            maxExpansions = 450,
                        )
                        mutableUnits[i] = u.copy(
                            workerState = WorkerTaskState.WALK_TO_JOB,
                            workTargetTile = nextSite,
                            carryingLabelFa = null,
                            carryingResource = null,
                            carryingWeapon = null,
                            carryingAmount = 0,
                            path = backPath,
                            order = UnitOrderType.MOVE,
                        )
                    } else if (u.path.isEmpty()) {
                        val pathToWh = Pathfinder.findPath(
                            GridPoint(u.x.toInt(), u.y.toInt()),
                            GridPoint(warehouse.x, warehouse.y),
                            currentTiles,
                            buildings,
                            Faction.PLAYER,
                            maxExpansions = 500,
                        )
                        mutableUnits[i] = u.copy(path = pathToWh, order = UnitOrderType.MOVE)
                    }
                }
            }
        }
        units = mutableUnits

        if (settings.value.showFloatingNumbers) floats.addAll(combat.floatingTexts)
        if (combat.enemiesKilled > 0) stats = stats.copy(enemiesDefeated = stats.enemiesDefeated + combat.enemiesKilled)

        if (economyTimer >= GameConstants.ECONOMY_TICK_SECONDS) {
            economyTimer = 0f
            val eco = EconomySystem.tick(
                resources = resources,
                stats = stats,
                buildings = buildings,
                units = units,
                tiles = cur.tiles,
                unlockedTechIds = cur.unlockedTechIds,
                nextFloatingId = ::nextId,
                skipJobProduction = true,
                eventCropModifier = activeWorldEvent?.type?.cropModifier ?: 1.0f,
                diplomacyTradeBonus = DiplomacySystem.tradeGoldBonus(cur.neighborKingdoms),
            )
            resources = eco.resources
            stats = eco.stats
            storageCap = eco.storageCap
            if (settings.value.showFloatingNumbers) floats.addAll(eco.floatingTexts.take(4))
        }

        if (aiAmbientTimer >= 2.2f) {
            aiAmbientTimer = 0f
            val (ambientUnits, caravanGold) = KingdomAi.updateAmbientUnits(units, buildings, cur.tiles)
            units = ambientUnits
            if (caravanGold > 0) {
                audio.play(SoundEffect.COIN)
                resources = resources.add(ResourceType.GOLD, caravanGold, Int.MAX_VALUE)
                events.add(0, KingdomEvent(nextId(), "کاروان تجاری به بازار رسید! +$caravanGold طلا", elapsedGameSeconds))
            }
        }

        // Ecosystem tree regrowth in NEARBY EMPTY tiles (never the exact tile just felled!)
        val iter = recentlyFelledForests.entries.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            val rem = e.value - dt
            if (rem <= 0f) iter.remove() else e.setValue(rem)
        }
        ecoRegrowthTimer += dt
        if (ecoRegrowthTimer >= 16f) {
            ecoRegrowthTimer = 0f
            val regrown = tryRegrowForestTile(currentTiles, buildings)
            if (regrown != null) {
                if (!tilesMutated) {
                    currentTiles = Array(currentTiles.size) { ry -> currentTiles[ry].copyOf() }
                    tilesMutated = true
                }
                val t = currentTiles[regrown.y][regrown.x]
                currentTiles[regrown.y][regrown.x] = t.copy(
                    terrain = TerrainType.FOREST,
                    variant = (regrown.x + regrown.y) % 3,
                    resourceAmount = 100,
                )
                if (settings.value.showFloatingNumbers) {
                    floats.add(FloatingText(nextId(), "درخت جدید روئید", regrown.x + 0.5f, regrown.y + 0.2f, 1.5f, 1.5f, true))
                }
            }
        }

        // Ecosystem wildlife replenishment after hunting
        var animals = KingdomAi.updateWildlife(dt, cur.animals, currentTiles)
        wildlifeRegrowthTimer += dt
        if (wildlifeRegrowthTimer >= 18f) {
            wildlifeRegrowthTimer = 0f
            val cap = settings.value.graphicsQuality.maxWildlife
            if (animals.size < cap) {
                animals = KingdomAi.respawnEcosystemWildlife(animals, currentTiles, buildings, cap, ::nextId)
            }
        }

        var storyPanel = cur.storyPanel
        var storyChapter = cur.storyChapterIndex
        val isPeaceful = cur.selectedMode == GameMode.SANDBOX || cur.selectedMode == GameMode.ECONOMIC || cur.selectedMode == GameMode.PEACE_STORY
        if (cur.selectedMode == GameMode.STORY || cur.selectedMode == GameMode.PEACE_STORY) {
            val allChapters = StoryCampaign.chaptersFor(cur.selectedMode)
            val playerFoodBuilt = buildings.count { it.faction == Faction.PLAYER && it.type in setOf(BuildingType.FARM, BuildingType.BAKERY, BuildingType.FISHING_DOCK) }
            val nextIdx = storyChapter + 1
            if (nextIdx < allChapters.size) {
                val shouldAdvance = when (storyChapter) {
                    0 -> playerFoodBuilt >= 2
                    1 -> if (cur.selectedMode == GameMode.PEACE_STORY) resources.fish >= 35 else stats.soldiers >= 5
                    2 -> buildings.any { it.faction == Faction.PLAYER && it.type == BuildingType.MARKET }
                    else -> stats.dayNumber >= (storyChapter + 2) * 2
                }
                if (shouldAdvance) {
                    storyChapter = nextIdx
                    storyPanel = StoryCampaign.getChapter(storyChapter, cur.selectedMode)
                }
            }
        }

        if (!isPeaceful && nextWaveTimer <= 0f && !combat.enemyKeepDestroyed) {
            val aiDecision = KingdomAi.evaluateEnemyWave(cur.selectedMode, stats.dayNumber, waveIndex, buildings, cur.tiles, ::nextId)
            if (aiDecision.waveTriggered) {
                audio.play(SoundEffect.HORN)
                units = units + aiDecision.spawnedUnits
                waveIndex++
                val baseInterval = when (cur.selectedMode) {
                    GameMode.SURVIVAL -> (55f - waveIndex * 3f).coerceAtLeast(38f)
                    GameMode.PEACE_DEFENSE -> 125f
                    else -> (95f - waveIndex * 4f).coerceAtLeast(42f)
                }
                nextWaveTimer = (baseInterval * DiplomacySystem.raidIntervalMultiplier(cur.neighborKingdoms)).coerceAtLeast(30f)
                aiDecision.eventMessageFa?.let {
                    events.add(0, KingdomEvent(nextId(), it, elapsedGameSeconds, isWarning = true))
                    showBanner(it)
                }
            }
        }

        val tiles = if (fogTimer >= 0.4f || tilesMutated) {
            fogTimer = 0f
            updateFogOfWar(currentTiles, buildings, units, true)
        } else currentTiles

        val outcome = when {
            isPeaceful -> MatchOutcome.ONGOING
            combat.enemyKeepDestroyed -> { audio.play(SoundEffect.VICTORY); MatchOutcome.VICTORY }
            combat.playerKeepDestroyed -> { audio.play(SoundEffect.DEFEAT); MatchOutcome.DEFEAT }
            else -> MatchOutcome.ONGOING
        }

        // Smoothly interpolate gate open/close animations (~0.65s mechanical cycle)
        val nextGateProgress = cur.gateAnimProgress.toMutableMap()
        val liveGateIds = HashSet<Int>()
        for (b in buildings) {
            if (!BuildingCatalog.isGate(b.type)) continue
            liveGateIds.add(b.id)
            val target = if (b.isOpen) 1f else 0f
            val prev = nextGateProgress[b.id] ?: target
            val step = dt / 0.65f
            val next = when {
                prev < target -> (prev + step).coerceAtMost(target)
                prev > target -> (prev - step).coerceAtLeast(target)
                else -> target
            }
            nextGateProgress[b.id] = next
        }
        nextGateProgress.keys.retainAll(liveGateIds)

        // Remove stumps where a new building was placed
        for (b in buildings) {
            nextStumps.remove(b.y * GameConstants.MAP_SIZE + b.x)
        }

        _uiState.update {
            it.copy(
                tiles = tiles,
                buildings = buildings,
                units = units,
                animals = animals,
                projectiles = combat.projectiles,
                floatingTexts = floats.takeLast(24),
                fallingTrees = nextFallingTrees,
                felledStumps = nextStumps,
                gateAnimProgress = nextGateProgress,
                resources = resources,
                storageCap = storageCap,
                stats = stats,
                storyPanel = storyPanel,
                storyChapterIndex = storyChapter,
                quests = ProgressionSystem.evaluateQuests(cur.quests, buildings, units, stats),
                achievements = ProgressionSystem.evaluateAchievements(cur.achievements, stats, !combat.enemyKeepDestroyed),
                selectedUnitIds = cur.selectedUnitIds.intersect(units.map { u -> u.id }.toSet()),
                events = events.take(14),
                outcome = outcome,
                nextWaveSecondsLeft = nextWaveTimer.toInt().coerceAtLeast(0),
                activeWorldEvent = activeWorldEvent,
                renderTick = it.renderTick + 1L,
            )
        }

        if (settings.value.autoSaveEnabled && autoSaveTimer >= GameConstants.AUTO_SAVE_INTERVAL_SECONDS) {
            autoSaveTimer = 0f
            saveToSlot(1)
        }
    }

    private fun updateFogOfWar(
        tiles: Array<Array<TileData>>,
        buildings: List<BuildingEntity>,
        units: List<UnitEntity>,
        enabled: Boolean,
    ): Array<Array<TileData>> {
        if (!enabled) return tiles
        val next = Array(tiles.size) { y ->
            Array(tiles[y].size) { x ->
                val t = tiles[y][x]
                if (t.fog == FogState.VISIBLE) t.copy(fog = FogState.SHROUDED) else t
            }
        }
        for (b in buildings) if (b.faction == Faction.PLAYER) revealCircle(next, b.x, b.y, BuildingCatalog.of(b.type).visionRadius)
        for (u in units) if (u.faction == Faction.PLAYER) revealCircle(next, u.x.toInt(), u.y.toInt(), UnitCatalog.of(u.type).visionRadius)
        return next
    }

    private fun revealCircle(grid: Array<Array<TileData>>, cx: Int, cy: Int, r: Int) {
        for (y in (cy - r).coerceAtLeast(0)..(cy + r).coerceAtMost(grid.lastIndex)) {
            for (x in (cx - r).coerceAtLeast(0)..(cx + r).coerceAtMost(grid[y].lastIndex)) {
                if (hypot((x - cx).toFloat(), (y - cy).toFloat()) <= r + 0.3f) {
                    grid[y][x] = grid[y][x].copy(fog = FogState.VISIBLE)
                }
            }
        }
    }

    private fun resolveWorkSite(b: BuildingEntity, tiles: Array<Array<TileData>>): GridPoint {
        if (b.type == BuildingType.QUARRY || b.type == BuildingType.IRON_MINE || b.type == BuildingType.PITCH_RIG) {
            return GridPoint(b.x, b.y)
        }
        val targetTerrain = when (b.type) {
            BuildingType.WOODCUTTER -> TerrainType.FOREST
            else -> null
        } ?: return GridPoint(b.x, b.y)

        var best: GridPoint? = null
        var bestDist = Float.MAX_VALUE
        for (dy in -6..6) {
            for (dx in -6..6) {
                val nx = b.x + dx
                val ny = b.y + dy
                val tile = tiles.getOrNull(ny)?.getOrNull(nx) ?: continue
                if (tile.terrain == targetTerrain) {
                    val d = hypot(dx.toFloat(), dy.toFloat())
                    if (d < bestDist) {
                        bestDist = d
                        best = GridPoint(nx, ny)
                    }
                }
            }
        }
        return best ?: GridPoint(b.x, b.y)
    }

    /**
     * Picks an empty GRASS tile near an existing forest or recently felled site (radius 2..4),
     * strictly avoiding the exact felled tile itself so forests migrate & regrow naturally.
     */
    private fun tryRegrowForestTile(
        tiles: Array<Array<TileData>>,
        buildings: List<BuildingEntity>,
    ): GridPoint? {
        if (tiles.isEmpty()) return null
        val size = GameConstants.MAP_SIZE
        val blocked = buildings.map { (it.y.toLong() shl 16) or (it.x.toLong() and 0xFFFF) }.toHashSet()
        val rng = kotlin.random.Random(System.nanoTime())

        val seedPoint: GridPoint = if (felledForestSeeds.isNotEmpty() && rng.nextFloat() < 0.72f) {
            felledForestSeeds[rng.nextInt(felledForestSeeds.size)]
        } else {
            var found: GridPoint? = null
            for (attempt in 0 until 25) {
                val rx = rng.nextInt(3, size - 3)
                val ry = rng.nextInt(3, size - 3)
                if (tiles[ry][rx].terrain == TerrainType.FOREST) {
                    found = GridPoint(rx, ry)
                    break
                }
            }
            found ?: return null
        }

        for (attempt in 0 until 28) {
            val dx = rng.nextInt(-4, 5)
            val dy = rng.nextInt(-4, 5)
            if (dx == 0 && dy == 0) continue
            if (kotlin.math.abs(dx) + kotlin.math.abs(dy) < 2) continue
            val nx = (seedPoint.x + dx).coerceIn(2, size - 3)
            val ny = (seedPoint.y + dy).coerceIn(2, size - 3)
            val key = (ny.toLong() shl 16) or (nx.toLong() and 0xFFFF)
            val packed = ny * size + nx
            if (key in recentlyFelledForests || key in blocked || packed in _uiState.value.felledStumps) continue
            if (tiles[ny][nx].terrain == TerrainType.GRASS) {
                return GridPoint(nx, ny)
            }
        }
        return null
    }

    private fun findFreeAdjacentTile(
        cx: Int,
        cy: Int,
        tiles: Array<Array<TileData>>,
        buildings: List<BuildingEntity>,
        exclude: Set<GridPoint> = emptySet(),
    ): GridPoint {
        val blocked = buildings.map { GridPoint(it.x, it.y) }.toSet() + exclude
        for (r in 1..4) {
            for (dy in -r..r) for (dx in -r..r) {
                val nx = cx + dx; val ny = cy + dy
                if (WorldMapGenerator.isInBounds(nx, ny) && tiles[ny][nx].terrain.walkable && GridPoint(nx, ny) !in blocked) {
                    return GridPoint(nx, ny)
                }
            }
        }
        return GridPoint(cx, cy)
    }

    private fun makeBuilding(type: BuildingType, faction: Faction, x: Int, y: Int, progress: Float): BuildingEntity {
        val spec = BuildingCatalog.of(type)
        return BuildingEntity(nextId(), type, faction, x, y, if (progress >= 1f) spec.maxHp else (spec.maxHp * 0.4f).toInt(), spec.maxHp, 1, progress)
    }

    private fun makeUnit(type: UnitType, faction: Faction, x: Float, y: Float): UnitEntity {
        val spec = UnitCatalog.of(type)
        return UnitEntity(nextId(), type, faction, x + 0.5f, y + 0.5f, spec.maxHp, spec.maxHp)
    }

    private fun buildSaveDto(state: GameUiState): KingdomSaveDto {
        val explored = mutableListOf<Int>()
        for (y in state.tiles.indices) for (x in state.tiles[y].indices) {
            if (state.tiles[y][x].fog != FogState.UNEXPLORED) explored.add(y * GameConstants.MAP_SIZE + x)
        }
        return KingdomSaveDto(
            schemaVersion = GameConstants.SAVE_SCHEMA_VERSION,
            mapSeed = state.mapSeed,
            gameMode = state.selectedMode.name,
            mapTemplate = state.selectedMap.name,
            resources = state.resources,
            population = state.stats.population,
            happiness = state.stats.happiness,
            honour = state.stats.honour,
            fearFactor = state.stats.fearFactor,
            taxLevel = state.stats.taxLevel.name,
            rationLevel = state.stats.rationLevel.name,
            dayNumber = state.stats.dayNumber,
            timeOfDay = state.stats.timeOfDay,
            enemyWavesDefeated = state.stats.enemyWavesDefeated,
            waveIndex = waveIndex,
            nextWaveTimer = nextWaveTimer,
            buildingsConstructed = state.stats.buildingsConstructed,
            unitsTrained = state.stats.unitsTrained,
            enemiesDefeated = state.stats.enemiesDefeated,
            tradesCompleted = state.stats.tradesCompleted,
            unlockedTechIds = state.unlockedTechIds.toList(),
            unlockedAchievementIds = state.achievements.filter { it.unlocked }.map { it.id },
            quests = state.quests.map { SavedQuestDto(it.id, it.current, it.completed, it.claimed) },
            buildings = state.buildings.map {
                SavedBuildingDto(
                    it.id, it.type.name, it.faction.name, it.x, it.y, it.hp, it.maxHp, it.level, it.buildProgress, it.isOpen,
                    it.fortUpgradeLevel, it.treasuryUpgradeLevel, it.hallUpgradeLevel,
                )
            },
            units = state.units.map {
                SavedUnitDto(
                    it.id, it.type.name, it.faction.name, it.x, it.y, it.hp, it.maxHp,
                    it.morale, it.xp, it.rank,
                )
            },
            exploredCoords = explored,
            felledStumps = state.felledStumps.toList(),
            monthNumber = state.stats.monthNumber,
            yearNumber = state.stats.yearNumber,
            kingdoms = state.neighborKingdoms.map { SavedKingdomDto(it.id, it.relation, it.status.name) },
        )
    }

    private fun applySaveDto(dto: KingdomSaveDto) {
        val mode = runCatching { GameMode.valueOf(dto.gameMode) }.getOrDefault(GameMode.WAR)
        val template = runCatching { MapTemplate.valueOf(dto.mapTemplate) }.getOrDefault(MapTemplate.RIVER_VALLEY)
        val baseTiles = WorldMapGenerator.generate(dto.mapSeed, template)
        for (packed in dto.exploredCoords) {
            val y = packed / GameConstants.MAP_SIZE
            val x = packed % GameConstants.MAP_SIZE
            if (WorldMapGenerator.isInBounds(x, y)) baseTiles[y][x] = baseTiles[y][x].copy(fog = FogState.SHROUDED)
        }
        val buildings = dto.buildings.map {
            BuildingEntity(
                it.id,
                runCatching { BuildingType.valueOf(it.type) }.getOrDefault(BuildingType.HOUSE),
                runCatching { Faction.valueOf(it.faction) }.getOrDefault(Faction.PLAYER),
                it.x, it.y, it.hp, it.maxHp, it.level, it.buildProgress,
                fortUpgradeLevel = it.fortUpgradeLevel,
                treasuryUpgradeLevel = it.treasuryUpgradeLevel,
                hallUpgradeLevel = it.hallUpgradeLevel,
                isOpen = it.isOpen,
            )
        }
        val units = dto.units.map {
            UnitEntity(
                it.id,
                runCatching { UnitType.valueOf(it.type) }.getOrDefault(UnitType.SWORDSMAN),
                runCatching { Faction.valueOf(it.faction) }.getOrDefault(Faction.PLAYER),
                it.x, it.y, it.hp, it.maxHp,
                morale = it.morale,
                xp = it.xp,
                rank = it.rank,
            )
        }
        val savedKingdoms = dto.kingdoms.associateBy { it.id }
        val restoredKingdoms = DiplomacySystem.initialKingdoms().map { k ->
            val s = savedKingdoms[k.id]
            if (s != null) {
                k.copy(
                    relation = s.relation.coerceIn(-100, 100),
                    status = runCatching { DiplomaticStatus.valueOf(s.status) }.getOrDefault(k.status),
                )
            } else k
        }
        val restoredGateProgress = buildings
            .filter { BuildingCatalog.isGate(it.type) }
            .associate { it.id to (if (it.isOpen) 1f else 0f) }
        nextIdCounter = maxOf(buildings.maxOfOrNull { it.id } ?: 100, units.maxOfOrNull { it.id } ?: 100) + 10
        val animals = WorldMapGenerator.spawnWildlife(baseTiles, ::nextId, dto.mapSeed)
        waveIndex = dto.waveIndex
        nextWaveTimer = dto.nextWaveTimer
        val revealed = updateFogOfWar(baseTiles, buildings, units, settings.value.fogOfWarEnabled)
        val keep = buildings.firstOrNull { it.faction == Faction.PLAYER && it.type == BuildingType.KEEP }
        val questLookup = dto.quests.associateBy { it.id }
        _uiState.value = GameUiState(
            screen = AppScreen.GAME,
            hasActiveMatch = true,
            selectedMode = mode,
            selectedMap = template,
            activePanel = ActivePanel.BUILD,
            tiles = revealed,
            chunks = WorldMapGenerator.buildChunks(),
            buildings = buildings,
            units = units,
            animals = animals,
            resources = dto.resources,
            storageCap = EconomySystem.calculateStorageCap(buildings),
            stats = WorldStats(
                population = dto.population,
                maxPopulation = EconomySystem.calculateMaxPopulation(buildings),
                happiness = dto.happiness,
                honour = dto.honour,
                fearFactor = dto.fearFactor,
                taxLevel = runCatching { TaxLevel.valueOf(dto.taxLevel) }.getOrDefault(TaxLevel.LOW),
                rationLevel = runCatching { RationLevel.valueOf(dto.rationLevel) }.getOrDefault(RationLevel.NORMAL),
                dayNumber = dto.dayNumber,
                monthNumber = dto.monthNumber.coerceIn(1, 12),
                yearNumber = dto.yearNumber.coerceAtLeast(1),
                timeOfDay = dto.timeOfDay,
                enemyWavesDefeated = dto.enemyWavesDefeated,
                buildingsConstructed = dto.buildingsConstructed,
                unitsTrained = dto.unitsTrained,
                enemiesDefeated = dto.enemiesDefeated,
                tradesCompleted = dto.tradesCompleted,
                soldiers = units.count { it.faction == Faction.PLAYER && it.type.isCombat },
            ),
            camera = IsometricMath.centerCameraOn((keep?.x ?: 13) + 0.5f, (keep?.y ?: 56) + 0.5f, 1.05f),
            techs = ProgressionSystem.initialTechs().map { it.copy(unlocked = it.id in dto.unlockedTechIds) },
            quests = ProgressionSystem.initialQuests().map { q ->
                val s = questLookup[q.id]
                if (s != null) q.copy(current = s.current, completed = s.completed, claimed = s.claimed) else q
            },
            achievements = ProgressionSystem.initialAchievements().map { it.copy(unlocked = it.id in dto.unlockedAchievementIds) },
            mapSeed = dto.mapSeed,
            felledStumps = dto.felledStumps.toSet(),
            gateAnimProgress = restoredGateProgress,
            nextWaveSecondsLeft = nextWaveTimer.toInt(),
            neighborKingdoms = restoredKingdoms,
        )
    }

    private fun showBanner(messageFa: String) {
        bannerTimer = 3.2f
        _uiState.update { it.copy(statusBannerFa = messageFa, statusBannerTick = it.statusBannerTick + 1L) }
    }
}
