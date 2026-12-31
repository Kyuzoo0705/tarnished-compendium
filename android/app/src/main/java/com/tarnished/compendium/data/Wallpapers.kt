package com.tarnished.compendium.data

import android.content.Context
import java.io.File

object WallpaperOptions {
    const val LEGACY_DEFAULT = "default"
    const val GRACE = "grace"
    const val DEFAULT = GRACE
    const val CUSTOM = "custom"
    const val CUSTOM_FILE = "custom_wallpaper"

    val PRESETS: List<String> = listOf(GRACE, "erdtree", "crimson", "glintstone")
    /** Presets accepted from backup files; "default" is the pre-Grace export id and maps to Grace chart. */
    val BACKUP_IDS: Set<String> = setOf(LEGACY_DEFAULT) + PRESETS.toSet()
    val STORED_IDS: Set<String> = BACKUP_IDS + CUSTOM
}

fun customWallpaperFile(context: Context): File = File(context.filesDir, WallpaperOptions.CUSTOM_FILE)
