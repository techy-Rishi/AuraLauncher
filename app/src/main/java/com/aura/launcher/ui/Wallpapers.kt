package com.aura.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

data class WallpaperPreset(
    val name: String,
    val colors: List<Color>
)

val BuiltInWallpapers = listOf(
    WallpaperPreset("Aurora", listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF0EA5E9))),
    WallpaperPreset("Ember", listOf(Color(0xFF1A0B2E), Color(0xFF7C2D12), Color(0xFFEA580C), Color(0xFFF59E0B))),
    WallpaperPreset("Emerald", listOf(Color(0xFF022C22), Color(0xFF065F46), Color(0xFF0D9488), Color(0xFF34D399))),
    WallpaperPreset("Cyber", listOf(Color(0xFF09090B), Color(0xFF4C1D95), Color(0xFFBE185D), Color(0xFF38BDF8))),
    WallpaperPreset("Obsidian", listOf(Color(0xFF09090B), Color(0xFF18181B), Color(0xFF27272A), Color(0xFF3F3F46))),
    WallpaperPreset("Ocean", listOf(Color(0xFF082F49), Color(0xFF0369A1), Color(0xFF0284C7), Color(0xFF7DD3FC)))
)

@Composable
fun WallpaperLayer(
    useCustom: Boolean,
    customBitmap: ImageBitmap?,
    presetIndex: Int,
    dimAlpha: Float,
    blurDp: Float
) {
    val safeIndex = presetIndex.coerceIn(0, BuiltInWallpapers.lastIndex)
    val blurModifier = if (blurDp > 0.5f) Modifier.blur(blurDp.dp) else Modifier

    Box(modifier = Modifier.fillMaxSize()) {
        if (useCustom && customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = "Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
                    .background(Brush.linearGradient(BuiltInWallpapers[safeIndex].colors))
            )
        }

        // Dim overlay for icon & text contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimAlpha.coerceIn(0f, 0.75f)))
        )
    }
}
