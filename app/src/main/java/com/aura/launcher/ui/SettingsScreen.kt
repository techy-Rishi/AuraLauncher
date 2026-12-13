package com.aura.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.launcher.data.LauncherSettings
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onPickGalleryWallpaper: () -> Unit,
    onChangePin: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onClose: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Aura Customization Studio", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Wallpaper Studio
            SectionCard(title = "Wallpaper Engine (No-Root Bypass)") {
                Button(
                    onClick = onPickGalleryWallpaper,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pick Custom Wallpaper from Gallery")
                }

                Spacer(Modifier.height(14.dp))
                Text("Built-in HD Gradients", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(BuiltInWallpapers) { idx, preset ->
                        val selected = !settings.useCustomWallpaper && settings.presetIndex == idx
                        Box(
                            contentAlignment = Alignment.BottomCenter,
                            modifier = Modifier
                                .size(width = 74.dp, height = 104.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(preset.colors))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onUpdateSettings(settings.copy(useCustomWallpaper = false, presetIndex = idx))
                                }
                                .padding(6.dp)
                        ) {
                            Text(
                                preset.name,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Wallpaper Dimness: ${(settings.wallpaperDim * 100).roundToInt()}%")
                Slider(
                    value = settings.wallpaperDim,
                    onValueChange = { onUpdateSettings(settings.copy(wallpaperDim = it)) },
                    valueRange = 0f..0.7f
                )

                Text("Wallpaper Blur (Android 12+): ${settings.wallpaperBlur.roundToInt()} dp")
                Slider(
                    value = settings.wallpaperBlur,
                    onValueChange = { onUpdateSettings(settings.copy(wallpaperBlur = it)) },
                    valueRange = 0f..25f
                )
            }

            // 2. Layout & Design
            SectionCard(title = "Layout & Glass UI") {
                ToggleRow(
                    title = "Dark Mode Theme",
                    checked = settings.darkMode,
                    onCheckedChange = { onUpdateSettings(settings.copy(darkMode = it)) }
                )
                ToggleRow(
                    title = "Show Home Clock & Battery",
                    checked = settings.showClock,
                    onCheckedChange = { onUpdateSettings(settings.copy(showClock = it)) }
                )
                ToggleRow(
                    title = "Show App Labels",
                    checked = settings.showLabels,
                    onCheckedChange = { onUpdateSettings(settings.copy(showLabels = it)) }
                )

                Spacer(Modifier.height(10.dp))
                Text("App Drawer Columns")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    listOf(4, 5, 6).forEach { cols ->
                        FilterChip(
                            selected = settings.gridColumns == cols,
                            onClick = { onUpdateSettings(settings.copy(gridColumns = cols)) },
                            label = { Text("$cols Columns") }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Icon Size: ${settings.iconSizeDp.roundToInt()} dp")
                Slider(
                    value = settings.iconSizeDp,
                    onValueChange = { onUpdateSettings(settings.copy(iconSizeDp = it)) },
                    valueRange = 42f..64f
                )
            }

            // 3. Privacy & Default Setup
            SectionCard(title = "Privacy & System") {
                OutlinedButton(
                    onClick = onChangePin,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (settings.pinCode.isEmpty()) "Set Privacy PIN" else "Change 4-Digit PIN")
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onSetDefaultLauncher,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Set Aura as Default Home App")
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
