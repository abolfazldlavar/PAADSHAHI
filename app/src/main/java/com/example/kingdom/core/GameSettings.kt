package com.example.kingdom.core

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val soundEnabled: Boolean = true,
    val sfxVolume: Float = 0.8f,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.45f,
    val dayNightEnabled: Boolean = true,
    val fogOfWarEnabled: Boolean = true,
    val showGridOverlay: Boolean = false,
    val showWildlife: Boolean = true,
    val showParticles: Boolean = true,
    val autoSaveEnabled: Boolean = true,
    val cameraPanSensitivity: Float = 1.0f,
    val showFloatingNumbers: Boolean = true,
)
