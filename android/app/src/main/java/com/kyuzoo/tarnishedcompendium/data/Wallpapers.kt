package com.kyuzoo.tarnishedcompendium.data

import android.content.Context
import java.io.File

object WallpaperOptions {
    const val DEFAULT = "default"
    const val CUSTOM = "custom"
    const val CUSTOM_FILE = "custom_wallpaper"

    val PRESETS: List<String> = listOf("erdtree", "crimson", "glintstone")
    val BACKUP_IDS: Set<String> = setOf(DEFAULT) + PRESETS
    val STORED_IDS: Set<String> = BACKUP_IDS + CUSTOM
}

fun customWallpaperFile(context: Context): File = File(context.filesDir, WallpaperOptions.CUSTOM_FILE)
