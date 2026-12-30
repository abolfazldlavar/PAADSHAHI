package com.example.kingdom.save

import com.example.kingdom.core.GameConstants
import com.example.kingdom.core.GameMode
import com.example.kingdom.core.MapTemplate
import com.example.kingdom.core.RationLevel
import com.example.kingdom.core.ResourceStock

data class SavedBuildingDto(
    val id: Int,
    val type: String,
    val faction: String,
    val x: Int,
    val y: Int,
    val hp: Int,
    val maxHp: Int,
    val level: Int,
    val buildProgress: Float,
    val isOpen: Boolean = true,
)

data class SavedUnitDto(
    val id: Int,
    val type: String,
    val faction: String,
    val x: Float,
    val y: Float,
    val hp: Int,
    val maxHp: Int,
)

data class SavedQuestDto(
    val id: String,
    val current: Int,
    val completed: Boolean,
    val claimed: Boolean,
)

data class KingdomSaveDto(
    val schemaVersion: Int = GameConstants.SAVE_SCHEMA_VERSION,
    val mapSeed: Long,
    val gameMode: String = GameMode.WAR.name,
    val mapTemplate: String = MapTemplate.RIVER_VALLEY.name,
    val resources: ResourceStock,
    val population: Int,
    val happiness: Int,
    val honour: Int = 50,
    val fearFactor: Int = 0,
    val taxLevel: String,
    val rationLevel: String = RationLevel.NORMAL.name,
    val dayNumber: Int,
    val timeOfDay: Float,
    val enemyWavesDefeated: Int,
    val waveIndex: Int,
    val nextWaveTimer: Float,
    val buildingsConstructed: Int,
    val unitsTrained: Int,
    val enemiesDefeated: Int,
    val tradesCompleted: Int,
    val unlockedTechIds: List<String>,
    val unlockedAchievementIds: List<String>,
    val quests: List<SavedQuestDto>,
    val buildings: List<SavedBuildingDto>,
    val units: List<SavedUnitDto>,
    val exploredCoords: List<Int>,
    val felledStumps: List<Int> = emptyList(),
)
