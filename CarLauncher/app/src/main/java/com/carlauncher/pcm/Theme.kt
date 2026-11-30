package com.carlauncher.pcm

import android.graphics.Color

/**
 * All colors in one place. Change ACCENT to recolor the highlights
 * (orange by default; e.g. #4AA8FF blue, #6FCF4A green, #FF5A5A red).
 */
object Theme {
    val ACCENT = Color.parseColor("#E39151")

    val BG = Color.parseColor("#09090D")
    val TOP_A = Color.parseColor("#14141A")
    val BAR_A = Color.parseColor("#1C1B21")
    val BAR_B = Color.parseColor("#0F0F13")
    val BAR_LINE = Color.parseColor("#2A2A2E")

    val CENTER_A = Color.parseColor("#323338")
    val CENTER_B = Color.parseColor("#232428")

    val TILE_A = Color.parseColor("#3B3B40")
    val TILE_B = Color.parseColor("#26262A")
    val TILE_SEL_A = Color.parseColor("#44444A")
    val TILE_SEL_B = Color.parseColor("#2A2A2F")
    val TILE_BORDER = Color.parseColor("#4A4A50")

    val ICON = Color.parseColor("#D4D3D8")
    val BAR_ICON = Color.parseColor("#BCBEC1")
    val CHEVRON = Color.parseColor("#9698A2")
    val TEXT = Color.parseColor("#E8E7EA")
    val DOT_OFF = Color.parseColor("#5C5B61")
}

object Config {
    /** Draws the launcher's own top bar (Home, clock, Back). Set to false if the head unit already has a system bar you want to keep alone. */
    const val SHOW_TOP_BAR = true
}
