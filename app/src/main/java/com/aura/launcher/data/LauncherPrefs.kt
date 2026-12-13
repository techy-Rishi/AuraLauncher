package com.aura.launcher.data

import android.content.Context

data class LauncherSettings(
    val useCustomWallpaper: Boolean = false,
    val presetIndex: Int = 0,
    val wallpaperDim: Float = 0.25f,
    val wallpaperBlur: Float = 0f,
    val gridColumns: Int = 4,
    val iconSizeDp: Float = 52f,
    val showLabels: Boolean = true,
    val showClock: Boolean = true,
    val darkMode: Boolean = true,
    val hiddenApps: Set<String> = emptySet(),
    val lockedApps: Set<String> = emptySet(),
    val dockApps: List<String> = emptyList(),
    val pinCode: String = ""
)

class LauncherPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("aura_launcher_prefs", Context.MODE_PRIVATE)

    fun load(): LauncherSettings {
        val dockRaw = prefs.getString("dock_apps", "") ?: ""
        val dockList = if (dockRaw.isBlank()) emptyList() else dockRaw.split(",").filter { it.isNotBlank() }

        return LauncherSettings(
            useCustomWallpaper = prefs.getBoolean("use_custom_wallpaper", false),
            presetIndex = prefs.getInt("preset_index", 0),
            wallpaperDim = prefs.getFloat("wallpaper_dim", 0.25f),
            wallpaperBlur = prefs.getFloat("wallpaper_blur", 0f),
            gridColumns = prefs.getInt("grid_columns", 4),
            iconSizeDp = prefs.getFloat("icon_size_dp", 52f),
            showLabels = prefs.getBoolean("show_labels", true),
            showClock = prefs.getBoolean("show_clock", true),
            darkMode = prefs.getBoolean("dark_mode", true),
            hiddenApps = prefs.getStringSet("hidden_apps", emptySet())?.toSet() ?: emptySet(),
            lockedApps = prefs.getStringSet("locked_apps", emptySet())?.toSet() ?: emptySet(),
            dockApps = dockList,
            pinCode = prefs.getString("pin_code", "") ?: ""
        )
    }

    fun save(settings: LauncherSettings) {
        prefs.edit()
            .putBoolean("use_custom_wallpaper", settings.useCustomWallpaper)
            .putInt("preset_index", settings.presetIndex)
            .putFloat("wallpaper_dim", settings.wallpaperDim)
            .putFloat("wallpaper_blur", settings.wallpaperBlur)
            .putInt("grid_columns", settings.gridColumns)
            .putFloat("icon_size_dp", settings.iconSizeDp)
            .putBoolean("show_labels", settings.showLabels)
            .putBoolean("show_clock", settings.showClock)
            .putBoolean("dark_mode", settings.darkMode)
            .putStringSet("hidden_apps", settings.hiddenApps)
            .putStringSet("locked_apps", settings.lockedApps)
            .putString("dock_apps", settings.dockApps.joinToString(","))
            .putString("pin_code", settings.pinCode)
            .apply()
    }
}
