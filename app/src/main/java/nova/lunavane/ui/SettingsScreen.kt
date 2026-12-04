package nova.lunavane.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import nova.lunavane.BootStartupNotice
import nova.lunavane.BootStartupSettings
import nova.lunavane.InfrastructureSnapshot
import nova.lunavane.MoonFileEntry
import nova.lunavane.R
import nova.lunavane.TunnelUiState
import nova.lunavane.WorldInfo
import nova.lunavane.WorldType
import nova.lunavane.ui.components.BrandMark
import nova.lunavane.ui.components.ClickableRow
import nova.lunavane.ui.components.DataRow
import nova.lunavane.ui.components.EmptyMessage
import nova.lunavane.ui.components.SectionCard
import nova.lunavane.ui.components.StatusPill
import nova.lunavane.ui.components.StatusTone

internal enum class SettingsPage {
    ROOT,
    ABOUT,
    LICENSES,
    INFRASTRUCTURE,
}

@Composable
internal fun SettingsScreen(
    page: SettingsPage,
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    dynamicColorSupported: Boolean,
    appVersion: String,
    bootSettings: BootStartupSettings,
    bootNotice: BootStartupNotice?,
    infrastructure: InfrastructureSnapshot,
    infrastructureMessage: String,
    tunnelState: TunnelUiState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onSetStartOnBoot: (Boolean) -> Unit,
    onSetAutoConnectOnBoot: (Boolean) -> Unit,
    onDismissBootNotice: () -> Unit,
    onImportPlanet: () -> Unit,
    onExportPlanet: () -> Unit,
    onUseOfficialPlanet: () -> Unit,
    onUseCustomPlanet: () -> Unit,
    onDeleteCustomPlanet: () -> Unit,
    onImportMoon: () -> Unit,
    onExportMoon: (String) -> Unit,
    onDeleteMoonFile: (String) -> Unit,
    onDeorbitMoon: (String) -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
) {
    when (page) {
        SettingsPage.ROOT -> SettingsRoot(
            themeMode = themeMode,
            dynamicColor = dynamicColor,
            dynamicColorSupported = dynamicColorSupported,
            appVersion = appVersion,
            bootSettings = bootSettings,
            bootNotice = bootNotice,
            onThemeModeChange = onThemeModeChange,
            onDynamicColorChange = onDynamicColorChange,
            onSetStartOnBoot = onSetStartOnBoot,
            onSetAutoConnectOnBoot = onSetAutoConnectOnBoot,
            onDismissBootNotice = onDismissBootNotice,
            onOpenPage = onOpenPage,
        )
        SettingsPage.ABOUT -> AboutPage(appVersion = appVersion)
        SettingsPage.LICENSES -> LicensesPage()
        SettingsPage.INFRASTRUCTURE -> InfrastructurePage(
            infrastructure = infrastructure,
            message = infrastructureMessage,
            tunnelState = tunnelState,
            onImportPlanet = onImportPlanet,
            onExportPlanet = onExportPlanet,
            onUseOfficialPlanet = onUseOfficialPlanet,
            onUseCustomPlanet = onUseCustomPlanet,
            onDeleteCustomPlanet = onDeleteCustomPlanet,
            onImportMoon = onImportMoon,
            onExportMoon = onExportMoon,
            onDeleteMoonFile = onDeleteMoonFile,
            onDeorbitMoon = onDeorbitMoon,
        )
    }
}

@Composable
private fun SettingsRoot(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    dynamicColorSupported: Boolean,
    appVersion: String,
    bootSettings: BootStartupSettings,
    bootNotice: BootStartupNotice?,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onSetStartOnBoot: (Boolean) -> Unit,
    onSetAutoConnectOnBoot: (Boolean) -> Unit,
    onDismissBootNotice: () -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val githubUrl = stringResource(R.string.project_github_url)
    val openUrl: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            SectionCard(title = stringResource(R.string.settings_appearance)) {
                ThemeModeRow(
                    label = stringResource(R.string.settings_theme_system),
                    selected = themeMode == ThemeMode.SYSTEM,
                    onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                )
                ThemeModeRow(
                    label = stringResource(R.string.settings_theme_light),
                    selected = themeMode == ThemeMode.LIGHT,
                    onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                )
                ThemeMod
