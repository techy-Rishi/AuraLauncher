package com.aura.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.launcher.data.AppInfo
import com.aura.launcher.data.AppRepository
import com.aura.launcher.data.LauncherPrefs
import com.aura.launcher.data.LauncherSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DrawerTab { ALL, LOCKED, HIDDEN }

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AuraLauncherApp(
    apps: List<AppInfo>,
    batteryLevel: Int,
    onRefreshApps: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { LauncherPrefs(context) }

    var settings by remember { mutableStateOf(prefs.load()) }
    var customWallpaper by remember { mutableStateOf<ImageBitmap?>(null) }

    var showDrawer by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(DrawerTab.ALL) }
    var hiddenUnlocked by remember { mutableStateOf(false) }

    var selectedAppForMenu by remember { mutableStateOf<AppInfo?>(null) }
    var pinDialogTitle by remember { mutableStateOf<String?>(null) }
    var isSettingPin by remember { mutableStateOf(false) }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun updateSettings(newSettings: LauncherSettings) {
        settings = newSettings
        prefs.save(newSettings)
    }

    LaunchedEffect(Unit) {
        customWallpaper = AppRepository.loadSavedWallpaper(context)
    }

    // Auto-populate dock on first launch with first 4 apps if empty
    LaunchedEffect(apps) {
        if (settings.dockApps.isEmpty() && apps.isNotEmpty()) {
            updateSettings(settings.copy(dockApps = apps.take(4).map { it.packageName }))
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = AppRepository.saveWallpaperFromUri(context, uri)
                if (bmp != null) {
                    customWallpaper = bmp
                    updateSettings(settings.copy(useCustomWallpaper = true))
                }
            }
        }
    }

    fun requirePin(title: String, action: () -> Unit) {
        pinDialogTitle = title
        isSettingPin = settings.pinCode.isEmpty()
        pendingPinAction = action
    }

    fun handleAppClick(app: AppInfo) {
        if (app.packageName in settings.lockedApps) {
            requirePin("Unlock ${app.label}") {
                AppRepository.launchApp(context, app.packageName)
            }
        } else {
            AppRepository.launchApp(context, app.packageName)
        }
    }

    // Prevent Back button from exiting the launcher on Home Screen
    BackHandler(enabled = true) {
        when {
            selectedAppForMenu != null -> selectedAppForMenu = null
            showSettings -> showSettings = false
            showDrawer -> {
                showDrawer = false
                searchQuery = ""
                hiddenUnlocked = false
                activeTab = DrawerTab.ALL
            }
        }
    }

    val colorScheme = if (settings.darkMode) {
        darkColorScheme(
            primary = Color(0xFF818CF8),
            surface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFF1E293B)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF4F46E5),
            surface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFFE2E8F0)
        )
    }

    MaterialTheme(colorScheme = colorScheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Layer 1: Internal Wallpaper Engine
            WallpaperLayer(
                useCustom = settings.useCustomWallpaper,
                customBitmap = customWallpaper,
                presetIndex = settings.presetIndex,
                dimAlpha = settings.wallpaperDim,
                blurDp = settings.wallpaperBlur
            )

            // Layer 2: Home Screen
            HomeScreenContent(
                apps = apps,
                settings = settings,
                batteryLevel = batteryLevel,
                onOpenDrawer = {
                    activeTab = DrawerTab.ALL
                    showDrawer = true
                },
                onOpenSearch = {
                    activeTab = DrawerTab.ALL
                    showDrawer = true
                },
                onOpenSettings = { showSettings = true },
                onAppClick = ::handleAppClick,
                onAppLongClick = { selectedAppForMenu = it }
            )

            // Layer 3: Full App Drawer Overlay
            AnimatedVisibility(
                visible = showDrawer && !showSettings,
                enter = slideInVertically { it / 3 } + fadeIn(),
                exit = slideOutVertically { it / 3 } + fadeOut()
            ) {
                AppDrawerOverlay(
                    apps = apps,
                    settings = settings,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    activeTab = activeTab,
                    onSelectTab = { tab ->
                        if (tab == DrawerTab.HIDDEN && !hiddenUnlocked) {
                            requirePin("Access Hidden Apps") {
                                hiddenUnlocked = true
                                activeTab = DrawerTab.HIDDEN
                            }
                        } else {
                            activeTab = tab
                        }
                    },
                    onAppClick = ::handleAppClick,
                    onAppLongClick = { selectedAppForMenu = it },
                    onClose = {
                        showDrawer = false
                        searchQuery = ""
                        hiddenUnlocked = false
                        activeTab = DrawerTab.ALL
                    }
                )
            }

            // Layer 4: Settings & Wallpaper Studio
            AnimatedVisibility(
                visible = showSettings,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                SettingsScreen(
                    settings = settings,
                    onUpdateSettings = ::updateSettings,
                    onPickGalleryWallpaper = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onChangePin = {
                        pinDialogTitle = "Set New 4-Digit PIN"
                        isSettingPin = true
                        pendingPinAction = {}
                    },
                    onSetDefaultLauncher = { AppRepository.openDefaultLauncherSettings(context) },
                    onClose = { showSettings = false }
                )
            }

            // App Action Bottom Sheet (Long-Press Menu)
            selectedAppForMenu?.let { app ->
                ModalBottomSheet(onDismissRequest = { selectedAppForMenu = null }) {
                    val isPinned = app.packageName in settings.dockApps
                    val isHidden = app.packageName in settings.hiddenApps
                    val isLocked = app.packageName in settings.lockedApps

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .navigationBarsPadding()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(app.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(16.dp))

                        ActionSheetItem(
                            icon = Icons.Rounded.PushPin,
                            label = if (isPinned) "Remove from Dock" else "Pin to Home Dock (Max 5)"
                        ) {
                            val updatedDock = if (isPinned) {
                                settings.dockApps - app.packageName
                            } else {
                                (settings.dockApps + app.packageName).takeLast(5)
                            }
                            updateSettings(settings.copy(dockApps = updatedDock))
                            selectedAppForMenu = null
                        }

                        ActionSheetItem(
                            icon = if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            label = if (isLocked) "Remove PIN Lock" else "Lock App with PIN"
                        ) {
                            selectedAppForMenu = null
                            requirePin(if (isLocked) "Unlock Setting" else "Confirm PIN to Lock") {
                                val updated = if (isLocked) settings.lockedApps - app.packageName
                                else settings.lockedApps + app.packageName
                                updateSettings(settings.copy(lockedApps = updated))
                            }
                        }

                        ActionSheetItem(
                            icon = if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            label = if (isHidden) "Unhide App" else "Hide App from Drawer"
                        ) {
                            selectedAppForMenu = null
                            val toggleHide = {
                                val updatedHidden = if (isHidden) settings.hiddenApps - app.packageName
                                else settings.hiddenApps + app.packageName
                                val updatedDock = if (!isHidden) settings.dockApps - app.packageName else settings.dockApps
                                updateSettings(settings.copy(hiddenApps = updatedHidden, dockApps = updatedDock))
                            }
                            if (settings.pinCode.isEmpty()) {
                                requirePin("Set PIN for Hidden Space") { toggleHide() }
                            } else {
                                toggleHide()
                            }
                        }

                        ActionSheetItem(icon = Icons.Rounded.Info, label = "App Info") {
                            selectedAppForMenu = null
                            AppRepository.openAppInfo(context, app.packageName)
                        }

                        ActionSheetItem(
                            icon = Icons.Rounded.Delete,
                            label = "Uninstall",
                            tint = MaterialTheme.colorScheme.error
                        ) {
                            selectedAppForMenu = null
                            AppRepository.uninstallApp(context, app.packageName)
                            onRefreshApps()
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            // PIN Verification / Creation Modal
            pinDialogTitle?.let { title ->
                PinDialog(
                    title = title,
                    existingPin = settings.pinCode,
                    isSettingNewPin = isSettingPin,
                    onSuccess = { enteredPin ->
                        if (isSettingPin || settings.pinCode.isEmpty()) {
                            updateSettings(settings.copy(pinCode = enteredPin))
                        }
                        pinDialogTitle = null
                        val action = pendingPinAction
                        pendingPinAction = null
                        action?.invoke()
                    },
                    onDismiss = {
                        pinDialogTitle = null
                        pendingPinAction = null
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeScreenContent(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    batteryLevel: Int,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit
) {
    var timeText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("hh:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, dd MMM", Locale.getDefault())
        while (true) {
            val now = Date()
            timeText = timeFmt.format(now)
            dateText = dateFmt.format(now)
            delay(5000)
        }
    }

    val dockAppInfos = remember(apps, settings.dockApps) {
        val map = apps.associateBy { it.packageName }
        settings.dockApps.mapNotNull { map[it] }
    }

    var dragDelta by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .combinedClickable(
                onClick = {},
                onLongClick = onOpenSettings
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragDelta = 0f },
                    onVerticalDrag = { _, dragAmount -> dragDelta += dragAmount },
                    onDragEnd = {
                        if (dragDelta < -90f) onOpenDrawer()
                        else if (dragDelta > 90f) onOpenSearch()
                    }
                )
            }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Utility Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live Battery Glass Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    Icons.Rounded.BatteryStd,
                    contentDescription = "Battery",
                    tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("$batteryLevel%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(36.dp))

        // Clock Widget
        if (settings.showClock) {
            Text(
                text = timeText,
                color = Color.White,
                fontSize = 68.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-2).sp
            )
            Text(
                text = dateText,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(Modifier.weight(1f))

        // Glass Search Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black.copy(alpha = 0.38f))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                .clickable { onOpenSearch() }
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.width(12.dp))
            Text(
                "Search apps or swipe up...",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 15.sp,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Rounded.Apps,
                contentDescription = "All Apps",
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.clickable { onOpenDrawer() }
            )
        }

        Spacer(Modifier.height(14.dp))

        // Customizable Glassmorphic Bottom Dock
        if (dockAppInfos.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockAppInfos.forEach { app ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                            .padding(4.dp)
                    ) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(settings.iconSizeDp.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppDrawerOverlay(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    activeTab: DrawerTab,
    onSelectTab: (DrawerTab) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onClose: () -> Unit
) {
    val filteredApps = remember(apps, searchQuery, activeTab, settings.hiddenApps, settings.lockedApps) {
        val baseList = when (activeTab) {
            DrawerTab.ALL -> apps.filter { it.packageName !in settings.hiddenApps }
            DrawerTab.LOCKED -> apps.filter { it.packageName in settings.lockedApps && it.packageName !in settings.hiddenApps }
            DrawerTab.HIDDEN -> apps.filter { it.packageName in settings.hiddenApps }
        }
        if (searchQuery.isBlank()) baseList
        else baseList.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }

    val drawerBg = if (settings.darkMode) Color(0xE80B1120) else Color(0xEBFFFFFF)
    val contentColor = if (settings.darkMode) Color.White else Color(0xFF0F172A)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(drawerBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Search Input
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search apps...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close Drawer", tint = contentColor)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Filter Chips: All | Locked | Hidden
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = activeTab == DrawerTab.ALL,
                onClick = { onSelectTab(DrawerTab.ALL) },
                label = { Text("All Apps") }
            )
            FilterChip(
                selected = activeTab == DrawerTab.LOCKED,
                onClick = { onSelectTab(DrawerTab.LOCKED) },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Locked") }
            )
            FilterChip(
                selected = activeTab == DrawerTab.HIDDEN,
                onClick = { onSelectTab(DrawerTab.HIDDEN) },
                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Hidden") }
            )
        }

        Spacer(Modifier.height(12.dp))

        if (filteredApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (activeTab == DrawerTab.HIDDEN) "No hidden apps.\nLong-press any app to hide it."
                    else "No apps found.",
                    color = contentColor.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(settings.gridColumns),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isLocked = app.packageName in settings.lockedApps
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        Box {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(settings.iconSizeDp.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            if (isLocked) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF4F46E5))
                                        .padding(3.dp)
                                )
                            }
                        }
                        if (settings.showLabels) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = app.label,
                                color = contentColor,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionSheetItem(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(Modifier.width(16.dp))
        Text(label, color = tint, style = MaterialTheme.typography.bodyLarge)
    }
}
