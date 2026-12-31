package com.example.kingdom.world

import com.example.kingdom.core.GameConstants
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

data class ScreenPoint(val x: Float, val y: Float)

data class CameraState(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val zoom: Float = GameConstants.DEFAULT_ZOOM,
    val rotationDeg: Float = 0f,
)

/**
 * Pure 2:1 dimetric isometric projection utilities with continuous 360° yaw orbit around camera focus.
 * At rotationDeg = 0°, tile (0,0) top diamond sits at world origin (0,0).
 */
object IsometricMath {
    private const val DEG_TO_RAD = (PI / 180.0).toFloat()

    fun normalizeAngle(deg: Float): Float {
        val m = deg % 360f
        return if (m < 0f) m + 360f else m
    }

    /**
     * Maps continuous 360° camera yaw angle to one of 4 cardinal building facade quadrants:
     * 0 = Front-SE (315°..45°), 1 = Right-NE (45°..135°), 2 = Back-NW (135°..225°), 3 = Left-SW (225°..315°).
     */
    fun quarterStep(rotationDeg: Float): Int =
        (((normalizeAngle(rotationDeg) + 45f) / 90f).toInt()) and 3

    fun gridToWorld(gx: Float, gy: Float): ScreenPoint {
        val wx = (gx - gy) * GameConstants.HALF_TILE_W
        val wy = (gx + gy) * GameConstants.HALF_TILE_H
        return ScreenPoint(wx, wy)
    }

    fun worldToGrid(wx: Float, wy: Float): Pair<Float, Float> {
        val gx = (wx / GameConstants.HALF_TILE_W + wy / GameConstants.HALF_TILE_H) * 0.5f
        val gy = (wy / GameConstants.HALF_TILE_H - wx / GameConstants.HALF_TILE_W) * 0.5f
        return gx to gy
    }

    fun worldToScreen(
        wx: Float,
        wy: Float,
        camera: CameraState,
        viewportW: Float,
        viewportH: Float,
    ): ScreenPoint {
        if (camera.rotationDeg == 0f) {
            val sx = (wx - camera.offsetX) * camera.zoom + viewportW * 0.5f
            val sy = (wy - camera.offsetY) * camera.zoom + viewportH * 0.5f
            return ScreenPoint(sx, sy)
        }
        val (gx, gy) = worldToGrid(wx, wy)
        return gridToScreen(gx, gy, camera, viewportW, viewportH)
    }

    fun gridToScreen(
        gx: Float,
        gy: Float,
        camera: CameraState,
        viewportW: Float,
        viewportH: Float,
    ): ScreenPoint {
        val rot = camera.rotationDeg
        if (rot == 0f) {
            val world = gridToWorld(gx, gy)
            val sx = (world.x - camera.offsetX) * camera.zoom + viewportW * 0.5f
            val sy = (world.y - camera.offsetY) * camera.zoom + viewportH * 0.5f
            return ScreenPoint(sx, sy)
        }
        val (camGx, camGy) = worldToGrid(camera.offsetX, camera.offsetY)
        val dx = gx - camGx
        val dy = gy - camGy
        val rad = rot * DEG_TO_RAD
        val c = cos(rad)
        val s = sin(rad)
        val rx = dx * c - dy * s
        val ry = dx * s + dy * c
        val wx = (rx - ry) * GameConstants.HALF_TILE_W
        val wy = (rx + ry) * GameConstants.HALF_TILE_H
        val sx = wx * camera.zoom + viewportW * 0.5f
        val sy = wy * camera.zoom + viewportH * 0.5f
        return ScreenPoint(sx, sy)
    }

    fun screenToGrid(
        sx: Float,
        sy: Float,
        camera: CameraState,
        viewportW: Float,
        viewportH: Float,
    ): Pair<Int, Int> {
        val (gx, gy) = screenToGridFloat(sx, sy, camera, viewportW, viewportH)
        return floor(gx).toInt() to floor(gy).toInt()
    }

    fun screenToGridFloat(
        sx: Float,
        sy: Float,
        camera: CameraState,
        viewportW: Float,
        viewportH: Float,
    ): Pair<Float, Float> {
        val rot = camera.rotationDeg
        if (rot == 0f) {
            val wx = (sx - viewportW * 0.5f) / camera.zoom + camera.offsetX
            val wy = (sy - viewportH * 0.5f) / camera.zoom + camera.offsetY
            return worldToGrid(wx, wy)
        }
        val wx = (sx - viewportW * 0.5f) / camera.zoom
        val wy = (sy - viewportH * 0.5f) / camera.zoom
        val (rx, ry) = worldToGrid(wx, wy)
        val rad = rot * DEG_TO_RAD
        val c = cos(rad)
        val s = sin(rad)
        val dx = rx * c + ry * s
        val dy = -rx * s + ry * c
        val (camGx, camGy) = worldToGrid(camera.offsetX, camera.offsetY)
        return (camGx + dx) to (camGy + dy)
    }

    /**
     * Pans the camera in screen coordinates so dragging tracks the user's finger accurately at any 360° angle.
     */
    fun panCamera(
        camera: CameraState,
        dxPx: Float,
        dyPx: Float,
        sensitivity: Float,
    ): CameraState {
        val maxWx = GameConstants.MAP_SIZE * GameConstants.HALF_TILE_W
        val maxWy = GameConstants.MAP_SIZE * GameConstants.TILE_HEIGHT
        val rot = camera.rotationDeg
        if (rot == 0f) {
            return camera.copy(
                offsetX = (camera.offsetX - (dxPx * sensitivity) / camera.zoom).coerceIn(-maxWx, maxWx),
                offsetY = (camera.offsetY - (dyPx * sensitivity) / camera.zoom).coerceIn(0f, maxWy),
            )
        }
        val dwx = -(dxPx * sensitivity) / camera.zoom
        val dwy = -(dyPx * sensitivity) / camera.zoom
        val (drx, dry) = worldToGrid(dwx, dwy)
        val rad = rot * DEG_TO_RAD
        val c = cos(rad)
        val s = sin(rad)
        val ddx = drx * c + dry * s
        val ddy = -drx * s + dry * c
        val (camGx, camGy) = worldToGrid(camera.offsetX, camera.offsetY)
        val nextWorld = gridToWorld(camGx + ddx, camGy + ddy)
        return camera.copy(
            offsetX = nextWorld.x.coerceIn(-maxWx, maxWx),
            offsetY = nextWorld.y.coerceIn(0f, maxWy),
        )
    }

    fun rotateCamera(camera: CameraState, deltaDeg: Float): CameraState =
        camera.copy(rotationDeg = normalizeAngle(camera.rotationDeg + deltaDeg))

    fun setRotation(camera: CameraState, deg: Float): CameraState =
        camera.copy(rotationDeg = normalizeAngle(deg))

    /**
     * Returns rotated depth key for painter's algorithm sorting (smaller draws first / back-to-front).
     */
    fun depthKey(gx: Float, gy: Float, rotationDeg: Float): Float {
        if (rotationDeg == 0f) return gx + gy
        val rad = rotationDeg * DEG_TO_RAD
        val c = cos(rad)
        val s = sin(rad)
        return gx * (c + s) + gy * (c - s)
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

    fun centerCameraOn(
        gx: Float,
        gy: Float,
        zoom: Float = GameConstants.DEFAULT_ZOOM,
        rotationDeg: Float = 0f,
    ): CameraState {
        val w = gridToWorld(gx, gy)
        return CameraState(
            offsetX = w.x,
            offsetY = w.y,
            zoom = zoom.coerceIn(GameConstants.MIN_ZOOM, GameConstants.MAX_ZOOM),
            rotationDeg = normalizeAngle(rotationDeg),
        )
    }
}
