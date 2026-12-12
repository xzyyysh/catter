package f3l1x.catter.ui.settings

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import f3l1x.catter.BuildConfig
import f3l1x.catter.R
import f3l1x.catter.data.AppPreferences
import f3l1x.catter.data.LocalAppPreferences
import f3l1x.catter.data.ThemeMode
import f3l1x.catter.service.download.SaveLocation
import f3l1x.catter.ui.components.CatterDialog
import f3l1x.catter.ui.components.MarkdownText
import f3l1x.catter.ui.components.ProgressLine
import f3l1x.catter.ui.theme.DEFAULT_THEME_ID
import f3l1x.catter.ui.theme.ThemeVariant
import f3l1x.catter.ui.theme.Themes
import f3l1x.catter.update.UpdateChecker
import f3l1x.catter.util.Logger
import io.tabler.icons.TablerIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val GITHUB_URL = "https://github.com/xzyyysh/catter"

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val preferences = LocalAppPreferences.current
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val preset = Themes.current(preferences.themePreset)

    var showThemePicker by remember { mutableStateOf(false) }
    val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 20.dp, bottom = 16.dp),
        )

        AppearanceCard(
            themeMode = preferences.themeMode,
            dynamicColor = preferences.dynamicColor,
            dynamicSupported = dynamicSupported,
            amoled = preferences.amoled,
            preset = preset,
            onThemeMode = preferences::updateThemeMode,
            onDynamicColor = preferences::updateDynamicColor,
            onAmoled = preferences::updateAmoled,
            onOpenTheme = { showThemePicker = true },
        )

        Spacer(Modifier.height(12.dp))
        StorageCard(preferences)
        Spacer(Modifier.height(12.dp))
        AboutCard(preferences)
        Spacer(Modifier.height(12.dp))
        DebugCard(preferences)
        Spacer(Modifier.height(navigationInset + 88.dp))
    }

    if (showThemePicker) {
        ThemePickerDialog(
            selectedId = preferences.themePreset,
            onSelect = { id ->
                preferences.updateThemePreset(if (id == DEFAULT_THEME_ID) null else id)
                showThemePicker = false
            },
            onDismissRequest = { showThemePicker = false },
        )
    }
}

@Composable
private fun AppearanceCard(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    dynamicSupported: Boolean,
    amoled: Boolean,
    preset: ThemeVariant,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onAmoled: (Boolean) -> Unit,
    onOpenTheme: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = TablerIcons["palette"],
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.settings_appearance),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            ThemePresetRow(preset = preset, onClick = onOpenTheme)

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            ThemeModeSelector(
                selected = themeMode,
                enabled = !amoled && preset.id == DEFAULT_THEME_ID,
                onSelect = onThemeMode,
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            SettingSwitchRow(
                title = stringResource(R.string.settings_material_you),
                subtitle = stringResource(
                    if (dynamicSupported) {
                        R.string.settings_material_you_description
                    } else {
                        R.string.settings_material_you_unsupported
                    },
                ),
                checked = dynamicColor && dynamicSupported,
                enabled = dynamicSupported && !amoled && preset.id == DEFAULT_THEME_ID,
                onCheckedChange = onDynamicColor,
            )

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            SettingSwitchRow(
                title = stringResource(R.string.settings_amoled),
                subtitle = stringResource(R.string.settings_amoled_description),
                checked = amoled,
                enabled = true,
                onCheckedChange = onAmoled,
            )
        }
    }
}

@Composable
private fun ThemePresetRow(preset: ThemeVariant, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(
                    R.string.settings_theme_value,
                    preset.family.label,
                    preset.name,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(
                preset.scheme.background,
                preset.scheme.surfaceContainerHigh,
                preset.scheme.primary,
            ).forEach { color ->
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }

        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = TablerIcons["chevron-right"],
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.alpha(if (enabled) 1f else 0.38f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}

@Composable
private fun ThemeModeSelector(
    selected: ThemeMode,
    enabled: Boolean,
    onSelect: (ThemeMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        ThemeMode.entries.forEach { mode ->
            val active = mode == selected
            val containerColor by animateColorAsState(
                targetValue = if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Transparent
                },
                animationSpec = tween(200),
                label = "theme_mode_container",
            )
            val contentColor by animateColorAsState(
                targetValue = if (active) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(200),
                label = "theme_mode_content",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(containerColor)
                    .clickable(enabled = enabled) { onSelect(mode) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(mode.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
private fun StorageCard(preferences: AppPreferences) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult

        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        val label = DocumentFile.fromTreeUri(context, uri)?.name
            ?: context.getString(R.string.settings_folder_fallback)
        preferences.updateSaveTree(uri.toString(), label)

        scope.launch(Dispatchers.IO) {
            val root = DocumentFile.fromTreeUri(context, uri) ?: return@launch
            if (root.findFile(SaveLocation.BASE_FOLDER) == null) {
                root.createDirectory(SaveLocation.BASE_FOLDER)
            }
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = TablerIcons["folder-open"],
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.settings_storage),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.settings_save_location),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = SaveLocation.label(preferences.saveTreeLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_save_location_description),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { picker.launch(null) }) {
                    Text(
                        text = stringResource(R.string.settings_choose_folder),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                if (preferences.saveTreeUri != null) {
                    TextButton(onClick = { preferences.updateSaveTree(null, null) }) {
                        Text(
                            text = stringResource(R.string.settings_use_default),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutCard(preferences: AppPreferences) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val checking by UpdateChecker.checking.collectAsState()
    val checkResult by UpdateChecker.checkResult.collectAsState()
    var showVersion by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = TablerIcons.InfoCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.settings_about),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            AboutRow(
                icon = TablerIcons["tag"],
                label = stringResource(R.string.settings_version),
                value = stringResource(R.string.settings_version_value, BuildConfig.VERSION_NAME),
                onClick = { showVersion = true },
            )
            Spacer(Modifier.height(10.dp))
            AboutRow(
                icon = TablerIcons["refresh"],
                label = stringResource(R.string.settings_check_updates),
                value = when {
                    checking -> stringResource(R.string.settings_checking)
                    checkResult != null -> checkResult.orEmpty()
                    else -> stringResource(R.string.settings_check_tap)
                },
                onClick = { UpdateChecker.checkNow(context) },
            )
            Spacer(Modifier.height(10.dp))
            AboutSwitchRow(
                icon = TablerIcons["clock"],
                label = stringResource(R.string.settings_check_auto),
                description = stringResource(R.string.settings_check_auto_description),
                checked = preferences.autoUpdateCheck,
                onCheckedChange = { enabled ->
                    preferences.updateAutoUpdateCheck(enabled)
                    UpdateChecker.setAutoCheck(enabled)
                },
            )
            Spacer(Modifier.height(10.dp))
            AboutRow(
                icon = TablerIcons.User,
                label = stringResource(R.string.settings_developer),
                value = stringResource(R.string.settings_developer_value),
            )
            Spacer(Modifier.height(10.dp))
            AboutRow(
                icon = TablerIcons.Github,
                label = stringResource(R.string.settings_github),
                value = stringResource(R.string.settings_github_value),
                onClick = { uriHandler.openUri(GITHUB_URL) },
            )
        }
    }

    if (showVersion) {
        VersionDialog(
            version = BuildConfig.VERSION_NAME,
            onDismissRequest = { showVersion = false },
        )
    }
}

@Composable
private fun VersionDialog(version: String, onDismissRequest: () -> Unit) {
    var notes by remember(version) { mutableStateOf<String?>(null) }
    var loading by remember(version) { mutableStateOf(true) }

    LaunchedEffect(version) {
        notes = runCatching { UpdateChecker.changelog(version) }
            .onFailure { Logger.w("changelog fetch failed: $version", it) }
            .getOrNull()
        loading = false
    }

    CatterDialog(
        title = stringResource(R.string.settings_version_dialog_title, version),
        onDismissRequest = onDismissRequest,
    ) {
        Spacer(Modifier.height(12.dp))
        when {
            loading -> ProgressLine(
                fraction = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )

            notes.isNullOrBlank() -> Text(
                text = stringResource(R.string.settings_no_changelog),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            else -> MarkdownText(
                markdown = notes.orEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
            )
        }
    }
}

@Composable
private fun DebugCard(preferences: AppPreferences) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = TablerIcons["bug"],
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.settings_debug),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            SettingSwitchRow(
                title = stringResource(R.string.settings_debug_logs),
                subtitle = stringResource(R.string.settings_debug_logs_description),
                checked = preferences.debugLogs,
                enabled = true,
                onCheckedChange = preferences::updateDebugLogs,
            )
        }
    }
}

@Composable
private fun AboutSwitchRow(
    icon: ImageVector,
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}

@Composable
private fun AboutRow(icon: ImageVector, label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = if (onClick != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}
