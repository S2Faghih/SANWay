package ir.sanway.app.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.sanway.app.R
import ir.sanway.app.core.design.Spacing
import ir.sanway.app.feature.settings.domain.AppLanguage
import ir.sanway.app.feature.settings.domain.ThemeMode
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        uiState = uiState,
        onLanguageSelected = viewModel::onLanguageSelected,
        onThemeSelected = viewModel::onThemeSelected
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.settings_title)) })
        }
    ) { innerPadding ->
        if (!uiState.isLoaded) {
            Column(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Text(
                text = stringResource(R.string.settings_language),
                style = MaterialTheme.typography.titleLarge
            )
            Column(Modifier.selectableGroup()) {
                SettingsOption(
                    label = stringResource(R.string.settings_language_english),
                    selected = uiState.language == AppLanguage.English,
                    onSelect = { onLanguageSelected(AppLanguage.English) }
                )
                SettingsOption(
                    label = stringResource(R.string.settings_language_persian),
                    selected = uiState.language == AppLanguage.Persian,
                    onSelect = { onLanguageSelected(AppLanguage.Persian) }
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = Spacing.md))
            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.titleLarge
            )
            Column(Modifier.selectableGroup()) {
                SettingsOption(
                    label = stringResource(R.string.settings_theme_system),
                    selected = uiState.themeMode == ThemeMode.System,
                    onSelect = { onThemeSelected(ThemeMode.System) }
                )
                SettingsOption(
                    label = stringResource(R.string.settings_theme_light),
                    selected = uiState.themeMode == ThemeMode.Light,
                    onSelect = { onThemeSelected(ThemeMode.Light) }
                )
                SettingsOption(
                    label = stringResource(R.string.settings_theme_dark),
                    selected = uiState.themeMode == ThemeMode.Dark,
                    onSelect = { onThemeSelected(ThemeMode.Dark) }
                )
            }
        }
    }
}

@Composable
private fun SettingsOption(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
