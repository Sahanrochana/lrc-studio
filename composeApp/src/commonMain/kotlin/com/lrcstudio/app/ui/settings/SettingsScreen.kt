package com.lrcstudio.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lrcstudio.app.data.repository.AppSettings
import com.lrcstudio.app.data.repository.SettingsRepository
import com.lrcstudio.app.theme.AccentPreset
import com.lrcstudio.app.theme.LocalSnapSurface
import com.lrcstudio.app.ui.components.ColorPickerDialog
import com.lrcstudio.app.ui.components.parseHexColor
import com.lrcstudio.app.ui.components.toHex
import com.lrcstudio.app.ui.picker.rememberDirectoryPickerLauncher
import com.lrcstudio.app.util.fabBottomPadding
import com.lrcstudio.app.util.treeUriToDisplayPath
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsRepository: SettingsRepository,
    onNavigateToDeveloper: () -> Unit = {}
) {
    val settings by settingsRepository.settings.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val topBarSurface = LocalSnapSurface.current
    var showElrcBetaWarning by remember { mutableStateOf(false) }
    var pendingRichsyncMode by remember { mutableStateOf("elrc") }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = topBarSurface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                title = {
                    Text("Settings", style = MaterialTheme.typography.headlineMedium)
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .padding(bottom = fabBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f)
                            )
                        )
                    )
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Text("BEYOND", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text("Make it yours", style = MaterialTheme.typography.headlineSmall)
                Text("Customize your lyrics studio", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SettingsSection("Appearance") {
                SettingsRow(
                    title = "Dark theme",
                    subtitle = "Use dark color scheme",
                    trailing = {
                        AccentSwitch(
                            checked = settings.isDarkTheme,
                            onCheckedChange = { settingsRepository.setDarkTheme(it) }
                        )
                    }
                )
                AccentColorPicker(
                    selected = AccentPreset.fromName(settings.accentColorName),
                    customAccentColor = settings.customAccentColor,
                    onSelect = {
                        settingsRepository.setCustomAccentColor(null)
                        settingsRepository.setAccentColor(it.label)
                    },
                    onCustomSelect = { settingsRepository.setCustomAccentColor(it) }
                )
            }

            SettingsSection("Audio & playback") {
                SettingsRow(
                    title = "Keep screen on",
                    subtitle = "Prevent screen timeout while editing or previewing lyrics",
                    trailing = {
                        AccentSwitch(
                            checked = settings.keepScreenOn,
                            onCheckedChange = { settingsRepository.setKeepScreenOn(it) }
                        )
                    }
                )
            }

            SettingsSection("Lyrics preview (beta)") {
                SettingsRow(
                    title = "Braccato lyrics preview",
                    subtitle = "Replace the editor preview with the modern word-by-word renderer",
                    trailing = {
                        AccentSwitch(
                            checked = settings.braccatoPreview,
                            onCheckedChange = { settingsRepository.toggleBraccatoPreview() }
                        )
                    }
                )
                SettingsRow(
                    title = "Untagged lines on the left",
                    subtitle = "Braccato: centre lines without a v1/v2/Group tag, or align them left",
                    trailing = {
                        AccentSwitch(
                            checked = settings.braccatoUntaggedLeft,
                            onCheckedChange = { settingsRepository.toggleBraccatoUntaggedLeft() }
                        )
                    }
                )
            }

            SettingsSection("Swipe gestures") {
                var activationSlider by remember(settings.swipeActivationThresholdDp) {
                    mutableFloatStateOf(settings.swipeActivationThresholdDp.toFloat())
                }
                SettingsRow(
                    title = "Activation threshold",
                    subtitle = "${activationSlider.toInt()} dp — how far to swipe before Clear/Time triggers",
                    trailing = {
                        Text(
                            "${activationSlider.toInt()}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.width(36.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
                Slider(
                    value = activationSlider,
                    onValueChange = { activationSlider = it },
                    onValueChangeFinished = {
                        settingsRepository.setSwipeActivationThresholdDp(activationSlider.toInt())
                    },
                    valueRange = 50f..150f,
                    steps = 9,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    colors = SliderDefaults.colors(
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        thumbColor = MaterialTheme.colorScheme.primary,
                    )
                )
                var deleteSlider by remember(settings.swipeDeleteThresholdDp) {
                    mutableFloatStateOf(settings.swipeDeleteThresholdDp.toFloat())
                }
                SettingsRow(
                    title = "Delete offset",
                    subtitle = "${deleteSlider.toInt()} dp extra beyond activation for Delete",
                    trailing = {
                        Text(
                            "${deleteSlider.toInt()}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.width(36.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
                Slider(
                    value = deleteSlider,
                    onValueChange = { deleteSlider = it },
                    onValueChangeFinished = {
                        settingsRepository.setSwipeDeleteThresholdDp(deleteSlider.toInt())
                    },
                    valueRange = 20f..120f,
                    steps = 9,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    colors = SliderDefaults.colors(
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        thumbColor = MaterialTheme.colorScheme.primary,
                    )
                )
                SettingsRow(
                    title = "Swipe gestures",
                    subtitle = "Enable swipe-to-delete/clear/timestamp on lyric cards",
                    trailing = {
                        AccentSwitch(
                            checked = settings.swipeGesturesEnabled,
                            onCheckedChange = { settingsRepository.toggleSwipeGestures() }
                        )
                    }
                )
            }

            SettingsSection("Editor controls") {
                SettingsRow(
                    title = "Snap button",
                    subtitle = "Show snap-to-current-position button",
                    trailing = {
                        AccentSwitch(
                            checked = settings.showSnapButton,
                            onCheckedChange = { settingsRepository.toggleSnapButton() }
                        )
                    }
                )
                SettingsRow(
                    title = "Compact controls",
                    subtitle = "Stack speed and timestamp buttons vertically",
                    trailing = {
                        AccentSwitch(
                            checked = settings.compactControls,
                            onCheckedChange = { settingsRepository.toggleCompactControls() }
                        )
                    }
                )
                SettingsRow(
                    title = "Clear / Delete button",
                    subtitle = "Show clear-timestamp / delete-line button",
                    trailing = {
                        AccentSwitch(
                            checked = settings.showClearDeleteButton,
                            onCheckedChange = { settingsRepository.toggleClearDeleteButton() }
                        )
                    }
                )
                SettingsRow(
                    title = "Instant delete",
                    subtitle = "Skip confirmation dialog when swiping to delete",
                    trailing = {
                        AccentSwitch(
                            checked = settings.swipeInstantDelete,
                            onCheckedChange = { settingsRepository.toggleSwipeInstantDelete() }
                        )
                    }
                )
                SettingsRow(
                    title = "Undo / Redo buttons",
                    subtitle = "Show floating undo and redo buttons in the editor",
                    trailing = {
                        AccentSwitch(
                            checked = settings.showUndoRedo,
                            onCheckedChange = { settingsRepository.toggleUndoRedo() }
                        )
                    }
                )
            }

            SettingsSection("Landscape layout") {
                SettingsRow(
                    title = "Invert landscape sides",
                    subtitle = "Swap lyrics and controls sides in landscape mode",
                    trailing = {
                        AccentSwitch(
                            checked = settings.invertLandscapeSides,
                            onCheckedChange = { settingsRepository.toggleInvertLandscapeSides() }
                        )
                    }
                )
                var splitRatio by remember(settings.landscapeSplitRatio) {
                    mutableFloatStateOf(settings.landscapeSplitRatio)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Split ratio",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        val lyricsPct = (splitRatio * 100).toInt()
                        Text(
                            text = "Lyrics ${lyricsPct}% / Controls ${100 - lyricsPct}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = {
                            splitRatio = 0.5f
                            settingsRepository.setLandscapeSplitRatio(0.5f)
                        }
                    ) {
                        Text("Reset", color = MaterialTheme.colorScheme.primary)
                    }
                }
                Slider(
                    value = splitRatio,
                    onValueChange = { splitRatio = it },
                    onValueChangeFinished = { settingsRepository.setLandscapeSplitRatio(splitRatio) },
                    valueRange = 0.40f..0.60f,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    colors = SliderDefaults.colors(
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        thumbColor = MaterialTheme.colorScheme.primary,
                    )
                )
            }

            SettingsSection("Export & storage") {
                val pickDirectory = rememberDirectoryPickerLauncher { path ->
                    if (path != null) {
                        settingsRepository.setLrcSaveDirectory(path)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LRC save folder",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        var expanded by remember { mutableStateOf(false) }
                        val displayPath = settings.lrcSaveDirectory?.let { treeUriToDisplayPath(it) }
                        Text(
                            text = displayPath
                                ?: "Not set — will ask each time",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (expanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { expanded = !expanded }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (settings.lrcSaveDirectory != null) {
                            TextButton(onClick = { settingsRepository.setLrcSaveDirectory(null) }) {
                                Text("Clear")
                            }
                        }
                        Button(
                            onClick = { pickDirectory() },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Choose")
                        }
                    }
                }
            }

            if (ShowCutoutSetting() || settings.showPlatformSpecific) {
                SettingsSection("Display") {
                    SettingsRow(
                        title = "Ignore camera cutout",
                        subtitle = "Don't add padding for the front camera notch in landscape editor",
                        trailing = {
                            AccentSwitch(
                                checked = settings.ignoreCutout,
                                onCheckedChange = { settingsRepository.toggleIgnoreCutout() }
                            )
                        }
                    )
                }
            }

            SettingsSection("Word-level sync") {
                val modeIndex = when {
                    !settings.isEnhancedLrcEnabled -> 0
                    settings.richsyncFormat == "ttml" -> 2
                    else -> 1
                }
                val modeLabel = when (modeIndex) {
                    0 -> "Off"
                    1 -> "ELRC"
                    else -> "TTML"
                }
                var modeMenuExpanded by remember { mutableStateOf(false) }
                SettingsRow(
                    title = "Word-level sync",
                    subtitle = "Off: line timestamps only. ELRC: <mm:ss.xx> word tags in .lrc. " +
                        "TTML: richsync for Unison and Apple-style players.",
                    trailing = {
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { modeMenuExpanded = true }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = modeLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Choose word-level sync format",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = modeMenuExpanded,
                                onDismissRequest = { modeMenuExpanded = false }
                            ) {
                                listOf("Off" to "off", "ELRC" to "elrc", "TTML" to "ttml")
                                    .forEachIndexed { index, (label, mode) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            trailingIcon = {
                                                if (index == modeIndex) {
                                                    Icon(Icons.Default.Check, contentDescription = null)
                                                }
                                            },
                                            onClick = {
                                                modeMenuExpanded = false
                                                if (index != modeIndex) {
                                                    if (modeIndex == 0) {
                                                        pendingRichsyncMode = mode
                                                        showElrcBetaWarning = true
                                                    } else {
                                                        settingsRepository.setRichsyncMode(mode)
                                                    }
                                                }
                                            }
                                        )
                                    }
                            }
                        }
                    }
                )
                if (settings.isEnhancedLrcEnabled) {
                    SettingsRow(
                        title = "Interpolate punctuation",
                        subtitle = "Auto-assign timestamps for standalone punctuation marks (.,!?;:、。！？) at export",
                        trailing = {
                            AccentSwitch(
                                checked = settings.skipStandalonePunctuation,
                                onCheckedChange = { settingsRepository.toggleSkipStandalonePunctuation() }
                            )
                        }
                    )
                }
                SettingsRow(
                    title = "About Richsync",
                    subtitle = "Richsync adds word-level timing: ELRC writes <mm:ss.xx> tags inside .lrc, " +
                        "TTML writes timed <span> elements used by Apple Music and Unison."
                )
            }

            SettingsSection("About") {
                var versionTapCount by remember { mutableIntStateOf(0) }
                val scope = rememberCoroutineScope()
                LaunchedEffect(versionTapCount) {
                    if (versionTapCount >= 7) {
                        val wasUnlocked = settings.devSettingsUnlocked
                        settingsRepository.toggleDevSettingsUnlocked()
                        versionTapCount = 0
                        scope.launch {
                            val msg = if (wasUnlocked) "Developer settings hidden" else "Developer settings activated"
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .clickable { versionTapCount++ },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Version",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "1.0.0",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SettingsRow(
                    title = "BEYOND LRC Studio",
                    subtitle = "Every word. Perfectly timed."
                )
                if (settings.devSettingsUnlocked) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToDeveloper() }
                            .padding(horizontal = 12.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Developer settings",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "›",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showElrcBetaWarning) {
        AlertDialog(
            onDismissRequest = { showElrcBetaWarning = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Richsync (Beta)", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "Word-level sync is a beta feature. " +
                    "ELRC writes <mm:ss.xx> word tags into .lrc files, TTML writes timed spans " +
                    "for Unison and Apple-style players. Before publishing your lyrics, " +
                    "verify that the target platform supports the chosen format " +
                    "and check the sync quality."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showElrcBetaWarning = false
                        settingsRepository.setRichsyncMode(pendingRichsyncMode)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Enable")
                }
            },
            dismissButton = {
                TextButton(onClick = { showElrcBetaWarning = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
            Column(modifier = Modifier.padding(6.dp)) {
                content()
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        trailing()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentColorPicker(
    selected: AccentPreset,
    customAccentColor: String?,
    onSelect: (AccentPreset) -> Unit,
    onCustomSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showColorPicker by remember { mutableStateOf(false) }
    val customColor = remember(customAccentColor) {
        customAccentColor?.let { parseHexColor(it) }
    }
    val isCustom = customAccentColor != null

    Column(modifier = modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(
            text = "Accent color",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AccentColorOption(AccentPreset.Purple, selected == AccentPreset.Purple && !isCustom, onClick = { onSelect(AccentPreset.Purple) })
            AccentColorOption(AccentPreset.Blue, selected == AccentPreset.Blue && !isCustom, onClick = { onSelect(AccentPreset.Blue) })
            AccentColorOption(AccentPreset.Green, selected == AccentPreset.Green && !isCustom, onClick = { onSelect(AccentPreset.Green) })
            AccentColorOption(AccentPreset.Orange, selected == AccentPreset.Orange && !isCustom, onClick = { onSelect(AccentPreset.Orange) })
            AccentColorOption(AccentPreset.Pink, selected == AccentPreset.Pink && !isCustom, onClick = { onSelect(AccentPreset.Pink) })
            AccentColorOption(AccentPreset.Teal, selected == AccentPreset.Teal && !isCustom, onClick = { onSelect(AccentPreset.Teal) })
            CustomColorOption(
                color = customColor,
                isSelected = isCustom,
                onClick = { showColorPicker = true }
            )
        }
    }

    if (showColorPicker) {
        ColorPickerDialog(
            initialColor = customColor ?: AccentPreset.Purple.lightPrimary,
            onColorSelected = { color ->
                onCustomSelect(color.toHex())
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

@Composable
private fun CustomColorOption(
    color: Color?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .let { mod ->
                    if (color != null) mod.background(color)
                    else mod.background(Color.Gray.copy(alpha = 0.3f))
                }
                .let { mod ->
                    if (isSelected) mod.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    else mod.border(1.dp, (color ?: Color.Gray).copy(alpha = 0.3f), CircleShape)
                }
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            } else if (color == null) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Custom color",
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Custom",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AccentSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    )
}

@Composable
private fun AccentColorOption(
    preset: AccentPreset,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(preset.lightPrimary)
                .then(
                    if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    else Modifier.border(1.dp, preset.lightPrimary.copy(alpha = 0.3f), CircleShape)
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = preset.lightOnPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = preset.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
