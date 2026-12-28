package com.example.kingdom

import androidx.test.core.app.ApplicationProvider
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.GridPoint
import com.example.kingdom.core.UnitType
import com.example.kingdom.core.WorkerTaskState
import com.example.kingdom.ui.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HouseWorkersTest {

    private fun findValidPlacement(vm: GameViewModel, type: BuildingType): GridPoint {
        val state = vm.uiState.value
        val keep = state.buildings.first { it.faction == Faction.PLAYER && it.type == BuildingType.KEEP }
        for (r in 1..10) {
            for (dy in -r..r) {
                for (dx in -r..r) {
                    val x = keep.x + dx
                    val y = keep.y + dy
                    if (vm.canPlaceBuildingAt(type, x, y)) {
                        return GridPoint(x, y)
                    }
                }
            }
        }
        error("No valid tile found for $type")
    }

    @Test
    fun placingHouseSpawnsTwoIdleWorkersReadyForJobs() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = GameViewModel(app)
        vm.startNewGame()

        // Unlock build order: Stockpile -> Granary -> House
        val stockpilePos = findValidPlacement(vm, BuildingType.STOCKPILE)
        vm.startBuildPlacement(BuildingType.STOCKPILE)
        vm.handleMapTap(stockpilePos.x, stockpilePos.y)
        vm.confirmBuildPlacement()

        val granaryPos = findValidPlacement(vm, BuildingType.GRANARY)
        vm.startBuildPlacement(BuildingType.GRANARY)
        vm.handleMapTap(granaryPos.x, granaryPos.y)
        vm.confirmBuildPlacement()

        val beforeState = vm.uiState.value
        val idleWorkersBefore = beforeState.units.count {
            it.faction == Faction.PLAYER && it.type == UnitType.WORKER && it.assignedBuildingId == null
        }
        val popBefore = beforeState.stats.population

        val housePos = findValidPlacement(vm, BuildingType.HOUSE)
        vm.startBuildPlacement(BuildingType.HOUSE)
        vm.handleMapTap(housePos.x, housePos.y)
        vm.confirmBuildPlacement()

        val afterState = vm.uiState.value
        val idleWorkersAfter = afterState.units.filter {
            it.faction == Faction.PLAYER && it.type == UnitType.WORKER && it.assignedBuildingId == null
        }

        assertEquals(idleWorkersBefore + 2, idleWorkersAfter.size)
        assertEquals(popBefore + 2, afterState.stats.population)
        assertTrue(idleWorkersAfter.all { it.workerState == WorkerTaskState.IDLE })
        assertTrue(afterState.buildings.any { it.type == BuildingType.HOUSE && it.faction == Faction.PLAYER })
    }
}
