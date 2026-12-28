package com.example.kingdom.world

import com.example.kingdom.core.GameConstants
import kotlin.math.floor

data class ScreenPoint(val x: Float, val y: Float)

data class CameraState(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val zoom: Float = GameConstants.DEFAULT_ZOOM,
)

/**
 * Pure 2:1 dimetric isometric projection utilities.
 * Tile (0,0) top diamond sits at world origin (0,0).
 */
object IsometricMath {
    fun gridToWorld(gx: Float, gy: Float): ScreenPoint {
        val wx = (gx - gy) * GameConstants.HALF_TILE_W
        val wy = (gx + gy) * GameConstants.HALF_TILE_H
        return ScreenPoint(wx, wy)
    }

    fun worldToScreen(
        wx: Float,
        wy: Float,
        camera: CameraState,
        viewportW: Float,
        viewportH: Float,
    ): ScreenPoint {
        val sx = (wx - camera.offsetX) * camera.zoom + viewportW * 0.5f
        val sy = (wy - camera.offsetY) * camera.zoom + viewportH * 0.5f
        return ScreenPoint(sx, sy)
    }

    fun gridToScreen(
        gx: Float,
        gy: Float,
        camera: CameraState,
        viewportW: Float,
        viewportH: Float,
    ): ScreenPoint {
        val world = gridToWorld(gx, gy)
        return worldToScreen(world.x, world.y, camera, viewportW, viewportH)
    }

    fun screenToGrid(
        sx: Float,
        sy: Float,
        camera: CameraState,
        viewportW: Float,
        viewportH: Float,
    ): Pair<Int, Int> {
        val wx = (sx - viewportW * 0.5f) / camera.zoom + camera.offsetX
        val wy = (sy - viewportH * 0.5f) / camera.zoom + camera.offsetY
        val gx = (wx / GameConstants.HALF_TILE_W + wy / GameConstants.HALF_TILE_H) * 0.5f
        val gy = (wy / GameConstants.HALF_TILE_H - wx / GameConstants.HALF_TILE_W) * 0.5f
        return floor(gx).toInt() to floor(gy).toInt()
    }

    fun screenToGridFloat(
        sx: Float,
        sy: Float,
        camera: CameraState,
        viewportW: Float,
        viewportH: Float,
    ): Pair<Float, Float> {
        val wx = (sx - viewportW * 0.5f) / camera.zoom + camera.offsetX
        val wy = (sy - viewportH * 0.5f) / camera.zoom + camera.offsetY
        val gx = (wx / GameConstants.HALF_TILE_W + wy / GameConstants.HALF_TILE_H) * 0.5f
        val gy = (wy / GameConstants.HALF_TILE_H - wx / GameConstants.HALF_TILE_W) * 0.5f
        return gx to gy
    }

    /**
     * Returns inclusive range of chunk indices visible within the current viewport.
     */
    fun visibleChunkBounds(
        camera: CameraState,
        viewportW: Float,
        viewportH: Float,
    ): IntRange {
        return 0 until GameConstants.CHUNKS_PER_SIDE
    }

    fun isTileVisible(
        gx: Int,
        gy: Int,
        camera: CameraState,
        viewportW: Float,
        viewportH: Float,
        margin: Float = 110f,
    ): Boolean {
        val p = gridToScreen(gx.toFloat(), gy.toFloat(), camera, viewportW, viewportH)
        return p.x >= -margin && p.x <= viewportW + margin && p.y >= -margin && p.y <= viewportH + margin
    }

    fun centerCameraOn(gx: Float, gy: Float, zoom: Float = GameConstants.DEFAULT_ZOOM): CameraState {
        val w = gridToWorld(gx, gy)
        return CameraState(offsetX = w.x, offsetY = w.y, zoom = zoom.coerceIn(GameConstants.MIN_ZOOM, GameConstants.MAX_ZOOM))
    }
}
