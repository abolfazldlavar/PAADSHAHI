package com.example.kingdom.core

object GameConstants {
    // 72x72 expansive medieval world partitioned into 9x9 chunks of 8x8 tiles (5,184 tiles)
    const val MAP_SIZE = 72
    const val CHUNK_SIZE = 8
    const val CHUNKS_PER_SIDE = MAP_SIZE / CHUNK_SIZE

    // 2:1 dimetric isometric base tile dimensions in logical pixel-art units
    const val TILE_WIDTH = 64f
    const val TILE_HEIGHT = 32f
    const val HALF_TILE_W = TILE_WIDTH / 2f
    const val HALF_TILE_H = TILE_HEIGHT / 2f

    // Camera zoom bounds (wider zoom-out for larger 72x72 kingdom map)
    const val MIN_ZOOM = 0.35f
    const val MAX_ZOOM = 2.6f
    const val DEFAULT_ZOOM = 1.0f

    // Simulation timing
    const val ECONOMY_TICK_SECONDS = 2.0f
    const val DAY_DURATION_SECONDS = 120.0f
    const val MAX_DT = 0.1f

    // Save schema version for migration compatibility
    const val SAVE_SCHEMA_VERSION = 2
    const val MAX_SAVE_SLOTS = 3
    const val AUTO_SAVE_INTERVAL_SECONDS = 45.0f
}
