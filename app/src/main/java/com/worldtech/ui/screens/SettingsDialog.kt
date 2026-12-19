package com.worldtech.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.worldtech.R
import com.worldtech.data.ai.AiPersonalizationConfig
import com.worldtech.util.AppSettingsState
import com.worldtech.util.StorageStats

private enum class SettingsTab(val labelRes: Int) {
    ALL(R.string.settings_tab_all),
    GENERAL(R.string.settings_section_general),
    APPEARANCE(R.string.settings_section_appearance),
    AI(R.string.settings_section_ai),
    CALCULATOR(R.string.settings_section_calculator),
    ALERTS(R.string.settings_section_notifications),
    PRIVACY(R.string.settings_section_privacy),
    STORAGE(R.string.settings_section_storage),
    ABOUT(R.string.settings_section_about)
}

@Composable
fun SettingsDialog(
    displayName: String,
    email: String,
    isOfflineMode: Boolean,
    appSettings: AppSettingsState,
    aiPersonalization: AiPersonalizationConfig,
    storageStats: StorageStats,
    onSaveAllSettings: (AppSettingsState, AiPersonalizationConfig) -> Unit,
    onClearAiChats: () -> Unit,
    onClearCalcHistory: () -> Unit,
    onClearTranslationCache: () -> Unit,
    onClearAppCache: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onSignInForCloud: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current

    var selectedTabName by rememberSaveable { mutableStateOf(SettingsTab.ALL.name) }
    val selectedTab = SettingsTab.entries.firstOrNull { it.name == selectedTabName } ?: SettingsTab.ALL

    var draftSettings by remember(appSettings) { mutableStateOf(appSettings) }
    var draftAiConfig by remember(aiPersonalization) { mutableStateOf(aiPersonalization) }
    var currencyError by remember { mutableStateOf<String?>(null) }

    var activeLegalTab by remember { mutableStateOf<LegalPolicyTab?>(null) }
    var showFeedbackDialog by rememberSaveable { mutableStateOf(false) }
    var pendingClearTarget by remember { mutableStateOf<String?>(null) }

    activeLegalTab?.let { tab ->
        LegalPolicyDialog(
            initialTab = tab,
            onDismiss = { activeLegalTab = null }
        )
    }

    if (showFeedbackDialog) {
        FeedbackDialog(
            onDismiss = { showFeedbackDialog = false },
            onShowMessage = onShowMessage
        )
    }

    pendingClearTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingClearTarget = null },
            title = { Text(stringResource(R.string.settings_confirm_clear_title)) },
            text = {
                Text(
                    when (target) {
                        "AI" -> stringResource(R.string.settings_confirm_clear_ai_body)
                        else -> stringResource(R.string.settings_confirm_clear_calc_body)
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (target) {
                            "AI" -> onClearAiChats()
                            else -> onClearCalcHistory()
                        }
                        pendingClearTarget = null
                    }
                ) {
                    Text(stringResource(R.string.history_clear_confirm_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClearTarget = null }) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .safeDrawingPadding()
                .padding(16.dp)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close_button))
                    }
                }

                // Category Filter Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTabName = tab.name },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }

                // Scrollable Sections
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedTab == SettingsTab.ALL || selectedTab == SettingsTab.GENERAL) {
                        GeneralSettingsSection(
                            draftSettings = draftSettings,
                            currencyError = currencyError,
                            onUpdateSettings = { draftSettings = it },
                            onClearCurrencyError = { currencyError = null }
                        )
                    }

                    if (selectedTab == SettingsTab.ALL || selectedTab == SettingsTab.APPEARANCE) {
                        AppearanceSettingsSection(
                            draftSettings = draftSettings,
                            onUpdateSettings = { draftSettings = it }
                        )
                    }

                    if (selectedTab == SettingsTab.ALL || selectedTab == SettingsTab.AI) {
                        AiSettingsSection(
                            draftAiConfig = draftAiConfig,
                            onUpdateAiConfig = { draftAiConfig = it }
                        )
                    }

                    if (selectedTab == SettingsTab.ALL || selectedTab == SettingsTab.CALCULATOR) {
                        CalculatorSettingsSection(
                            draftSettings = draftSettings,
                            onUpdateSettings = { draftSettings = it }
                        )
                    }

                    if (selectedTab == SettingsTab.ALL || selectedTab == SettingsTab.ALERTS) {
                        NotificationSettingsSection(
                            draftSettings = draftSettings,
                            onUpdateSettings = { draftSettings = it },
                            onShowMessage = onShowMessage
                        )
                    }

                    PrivacyAndStorageAndAboutSections(
                        isOfflineMode = isOfflineMode,
                        displayName = displayName,
                        email = email,
                        storageStats = storageStats,
                        showPrivacy = selectedTab == SettingsTab.ALL || selectedTab == SettingsTab.PRIVACY,
                        showStorage = selectedTab == SettingsTab.ALL || selectedTab == SettingsTab.STORAGE,
                        showAbout = selectedTab == SettingsTab.ALL || selectedTab == SettingsTab.ABOUT,
                        onRequestClearAi = { pendingClearTarget = "AI" },
                        onRequestClearCalc = { pendingClearTarget = "CALC" },
                        onClearTranslationCache = onClearTranslationCache,
                        onClearAppCache = onClearAppCache,
                        onOpenLegal = { activeLegalTab = it },
                        onOpenFeedback = { showFeedbackDialog = true },
                        onOpenSupport = {
                            onDismiss()
                            onNavigateToSupport()
                        },
                        onSignInForCloud = onSignInForCloud,
                        onSignOut = onSignOut
                    )
                }

                Button(
                    onClick = {
                        val cleanCurrency = draftSettings.defaultCurrency.trim().uppercase()
                        if (!Regex("^[A-Z]{3}$").matches(cleanCurrency)) {
                            currencyError = context.getString(R.string.settings_currency_error)
                            selectedTabName = SettingsTab.GENERAL.name
                        } else {
                            onSaveAllSettings(
                                draftSettings.copy(defaultCurrency = cleanCurrency),
                                draftAiConfig
                            )
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_preferences_button")
                ) {
                    Text(stringResource(R.string.settings_save))
                }
            }
        }
    }
}
