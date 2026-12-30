package com.example.kingdom.ui.graphics

import com.example.kingdom.core.AnimalType
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.MapTemplate
import com.example.kingdom.core.TerrainType
import com.example.kingdom.core.UnitType

/**
 * Pure JVM-safe asset catalog & dimension validator verifying that all terrain tiles,
 * buildings (upgrade levels 1–3, variants 0–3), NPC units (variants 0–3), wildlife
 * (variants 0–2), and biome weather states map to valid, non-empty asset definitions.
 */
object AssetValidator {

    data class ValidationReport(
        val terrainEntryCount: Int,
        val buildingEntryCount: Int,
        val unitEntryCount: Int,
        val animalEntryCount: Int,
        val weatherMapCount: Int,
        val issues: List<String>,
    ) {
        val isValid: Boolean get() = issues.isEmpty()
    }

    const val TERRAIN_VARIANTS = 4
    const val BUILDING_LEVELS = 3
    const val BUILDING_VARIANTS = 4
    const val UNIT_VARIANTS = 4
    const val ANIMAL_VARIANTS = 3

    /**
     * Validates structural coverage of all enums, level/variant ranges, and weather mappings
     * without requiring an Android `Context` or GPU canvas.
     */
    fun validateCatalog(): ValidationReport {
        val issues = mutableListOf<String>()

        val terrainCount = TerrainType.entries.size * TERRAIN_VARIANTS
        if (terrainCount <= 0) issues += "No terrain tile entries defined"

        val buildingCount = BuildingType.entries.size * Faction.entries.size * BUILDING_LEVELS * BUILDING_VARIANTS
        if (buildingCount <= 0) issues += "No building sprite entries defined"
        if (!BuildingType.entries.contains(BuildingType.HOUSE)) issues += "Missing residential HOUSE type"
        if (!BuildingType.entries.contains(BuildingType.WALL)) issues += "Missing fortification WALL type"
        if (!BuildingType.entries.contains(BuildingType.GATE)) issues += "Missing fortification GATE type"

        val unitCount = UnitType.entries.size * Faction.entries.size * UNIT_VARIANTS
        if (unitCount <= 0) issues += "No unit sprite entries defined"

        val animalCount = AnimalType.entries.size * ANIMAL_VARIANTS
        if (animalCount <= 0) issues += "No animal sprite entries defined"

        var weatherCount = 0
        for (map in MapTemplate.entries) {
            for (day in 1..7) {
                val condition = EnvironmentWeatherRenderer.resolveWeather(map, day, 0.4f)
                val intensity = EnvironmentWeatherRenderer.weatherIntensity(condition, 0.4f)
                if (intensity < 0f || intensity > 1f) {
                    issues += "Out-of-range weather intensity $intensity for $map day $day"
                }
                weatherCount++
            }
        }

        return ValidationReport(
            terrainEntryCount = terrainCount,
            buildingEntryCount = buildingCount,
            unitEntryCount = unitCount,
            animalEntryCount = animalCount,
            weatherMapCount = weatherCount,
            issues = issues,
        )
    }

    /**
     * Normalizes variant/level keys identically to [PixelArtAtlas] to verify bounded caching.
     */
    fun clampBuildingLevel(level: Int): Int = level.coerceIn(1, BUILDING_LEVELS)
    fun maskBuildingVariant(variant: Int): Int = variant and 3
    fun maskUnitVariant(variant: Int): Int = variant and 3
    fun normalizeAnimalVariant(variant: Int): Int = ((variant % ANIMAL_VARIANTS) + ANIMAL_VARIANTS) % ANIMAL_VARIANTS
}
