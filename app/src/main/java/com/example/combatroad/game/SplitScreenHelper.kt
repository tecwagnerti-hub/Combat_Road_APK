package com.example.combatroad.game

import com.example.combatroad.model.*

object SplitScreenHelper {
    val SPLIT_PLAYER_ACCENTS: List<Int> = listOf(
        0xFF06B6D4.toInt(),
        0xFFF43F5E.toInt(),
        0xFFF59E0B.toInt(),
        0xFF10B981.toInt()
    )

    data class ViewportRect(
        val playerIndex: Int,
        val normLeft: Float,
        val normTop: Float,   // GL bottom-up normalized 0..1
        val normWidth: Float,
        val normHeight: Float,
        val flipped180: Boolean
    )

    fun buildGlViewports(config: SplitScreenConfig): List<ViewportRect> {
        val count = config.playerCount.coerceIn(2, 4)
        return when (count) {
            2 -> listOf(
                // Top viewport is P2 (flipped180 if tabletop no-gamepad), Bottom is P1
                ViewportRect(0, 0f, 0f, 1f, 0.5f, false),
                ViewportRect(1, 0f, 0.5f, 1f, 0.5f, config.mobileTabletopNoGamepad)
            )
            3 -> listOf(
                ViewportRect(0, 0f, 0.5f, 1f, 0.5f, false),
                ViewportRect(1, 0f, 0f, 0.5f, 0.5f, false),
                ViewportRect(2, 0.5f, 0f, 0.5f, 0.5f, false)
            )
            else -> listOf(
                ViewportRect(0, 0f, 0.5f, 0.5f, 0.5f, false),
                ViewportRect(1, 0.5f, 0.5f, 0.5f, 0.5f, false),
                ViewportRect(2, 0f, 0f, 0.5f, 0.5f, false),
                ViewportRect(3, 0.5f, 0f, 0.5f, 0.5f, false)
            )
        }
    }

    fun toComposeTopDown(glViewports: List<ViewportRect>): List<ViewportRect> {
        return glViewports.map { it.copy(normTop = 1f - it.normTop - it.normHeight) }
    }
}
