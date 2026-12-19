package com.worldtech.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.worldtech.BuildConfig
import com.worldtech.R
import com.worldtech.data.ai.AiModelChoice
import com.worldtech.data.ai.AiPersonalizationConfig
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.data.ai.AiResponseLength
import com.worldtech.data.ai.AiResponseStyle
import com.worldtech.data.ai.OpenAiService
import com.worldtech.ui.theme.LocalWorldtechColors
import com.worldtech.util.AppSettingsState
import com.worldtech.util.LanguageManager
import com.worldtech.util.MeasurementSystem
import com.worldtech.util.NotificationHelper
import com.worldtech.util.NumberFormattingStyle
import com.worldtech.util.StorageStats

@Composable
internal fun SettingsCategoryCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current
    Surface(
        color = worldtechColors.panelInner,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            content()
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = worldtechColors.mutedText
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun GeneralSettingsSection(
    draftSettings: AppSettingsState,
    currencyError: String?,
    onUpdateSettings: (AppSettingsState) -> Unit,
    onClearCurrencyError: () -> Unit
) {
    var langExpanded by remember { mutableStateOf(false) }

    SettingsCategoryCard(
        icon = Icons.Rounded.Tune,
        title = stringResource(R.string.settings_section_general)
    ) {
        // Language
        val selectedOption = LanguageManager.supportedLanguages
            .firstOrNull { it.code == draftSettings.languageCode }
            ?: LanguageManager.supportedLanguages.first()
        Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.labelLarge)
        ExposedDropdownMenuBox(
            expanded = langExpanded,
            onExpandedChange = { langExpanded = !langExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = "${selectedOption.nativeName} (${selectedOption.englishName})",
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = langExpanded) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .testTag("settings_language_dropdown")
            )
            ExposedDropdownMenu(
                expanded = langExpanded,
                onDismissRequest = { langExpanded = false }
            ) {
                LanguageManager.supportedLanguages.forEach { option ->
                    DropdownMenuItem(
                        text = { Text("${option.nativeName} • ${option.englishName}") },
                        onClick = {
                            onUpdateSettings(draftSettings.copy(languageCode = option.code))
                            langExpanded = false
                        }
                    )
                }
            }
        }

        // Default Startup Screen
        Text(stringResource(R.string.settings_startup_screen), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "CALCULATOR" to stringResource(R.string.nav_calc_short),
                "TOOLS" to stringResource(R.string.nav_tools_short),
                "AI" to stringResource(R.string.nav_ai_short),
                "HISTORY" to stringResource(R.string.nav_history_short),
                "SUPPORT" to stringResource(R.string.nav_support_short)
            ).forEach { (tabId, label) ->
                FilterChip(
                    selected = draftSettings.defaultStartupTab == tabId,
                    onClick = { onUpdateSettings(draftSettings.copy(defaultStartupTab = tabId)) },
                    label = { Text(label) }
                )
            }
        }

        // Default Currency
        OutlinedTextField(
            value = draftSettings.defaultCurrency,
            onValueChange = {
                onUpdateSettings(draftSettings.copy(defaultCurrency = it.uppercase().take(3)))
                onClearCurrencyError()
            },
            label = { Text(stringResource(R.string.settings_currency)) },
            singleLine = true,
            isError = currencyError != null,
            supportingText = currencyError?.let { err -> { Text(err) } },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("ETB", "USD", "EUR", "GBP").forEach { code ->
                FilterChip(
                    selected = draftSettings.defaultCurrency.equals(code, ignoreCase = true),
                    onClick = {
                        onUpdateSettings(draftSettings.copy(defaultCurrency = code))
                        onClearCurrencyError()
                    },
                    label = { Text(code) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceSettingsSection(
    draftSettings: AppSettingsState,
    onUpdateSettings: (AppSettingsState) -> Unit
) {
    SettingsCategoryCard(
        icon = Icons.Rounded.Palette,
        title = stringResource(R.string.settings_section_appearance)
    ) {
        Text(stringResource(R.string.settings_appearance), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "DARK" to stringResource(R.string.settings_dark),
                "LIGHT" to stringResource(R.string.settings_light),
                "SYSTEM" to stringResource(R.string.settings_system)
            ).forEach { (mode, label) ->
                FilterChip(
                    selected = draftSettings.appearanceMode == mode,
                    onClick = { onUpdateSettings(draftSettings.copy(appearanceMode = mode)) },
                    label = { Text(label) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun AiSettingsSection(
    draftAiConfig: AiPersonalizationConfig,
    onUpdateAiConfig: (AiPersonalizationConfig) -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current
    var modelMenuExpanded by remember { mutableStateOf(false) }
    var newMemoryNote by remember { mutableStateOf("") }
    val selectableModels = remember { AiModelChoice.selectableChoices() }

    SettingsCategoryCard(
        icon = Icons.Rounded.AutoAwesome,
        title = stringResource(R.string.settings_section_ai)
    ) {
        // AI Provider / Model
        Text(stringResource(R.string.settings_ai_model), style = MaterialTheme.typography.labelLarge)
        ExposedDropdownMenuBox(
            expanded = modelMenuExpanded,
            onExpandedChange = { modelMenuExpanded = !modelMenuExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            val selectedModelTitle = stringResource(draftAiConfig.modelChoice.displayNameRes)
            val selectedModelDesc = stringResource(draftAiConfig.modelChoice.subtitleRes)
            OutlinedTextField(
                value = selectedModelTitle,
                onValueChange = {},
                readOnly = true,
                supportingText = { Text(selectedModelDesc) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelMenuExpanded) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .testTag("settings_ai_model_dropdown")
            )
            ExposedDropdownMenu(
                expanded = modelMenuExpanded,
                onDismissRequest = { modelMenuExpanded = false }
            ) {
                selectableModels.forEach { model ->
                    DropdownMenuItem(
                        text = {
                            Text("${stringResource(model.displayNameRes)} — ${stringResource(model.subtitleRes)}")
                        },
                        onClick = {
                            onUpdateAiConfig(draftAiConfig.copy(modelChoice = model))
                            modelMenuExpanded = false
                        }
                    )
                }
            }
        }
        if (!OpenAiService.isConfigured()) {
            Text(
                text = stringResource(R.string.settings_openai_hint),
                style = MaterialTheme.typography.bodySmall,
                color = worldtechColors.mutedText
            )
        }

        // Default Reasoning Mode
        Text(stringResource(R.string.settings_ai_default_mode), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AiReasoningMode.entries.forEach { mode ->
                FilterChip(
                    selected = draftAiConfig.defaultMode == mode,
                    onClick = { onUpdateAiConfig(draftAiConfig.copy(defaultMode = mode)) },
                    label = { Text(stringResource(mode.badgeTitleRes)) }
                )
            }
        }

        // Response Length
        Text(stringResource(R.string.ai_prefs_length), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AiResponseLength.entries.forEach { len ->
                FilterChip(
                    selected = draftAiConfig.responseLength == len,
                    onClick = { onUpdateAiConfig(draftAiConfig.copy(responseLength = len)) },
                    label = { Text(stringResource(len.labelRes)) }
                )
            }
        }

        // Response Style
        Text(stringResource(R.string.ai_prefs_style), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AiResponseStyle.entries.forEach { style ->
                FilterChip(
                    selected = draftAiConfig.responseStyle == style,
                    onClick = { onUpdateAiConfig(draftAiConfig.copy(responseStyle = style)) },
                    label = { Text(stringResource(style.labelRes)) }
                )
            }
        }

        SettingsSwitchRow(
            title = stringResource(R.string.ai_prefs_memory_toggle),
            checked = draftAiConfig.memoryEnabled,
            onCheckedChange = { onUpdateAiConfig(draftAiConfig.copy(memoryEnabled = it)) }
        )
        SettingsSwitchRow(
            title = stringResource(R.string.ai_prefs_verify_math),
            checked = draftAiConfig.autoVerifyMath,
            onCheckedChange = { onUpdateAiConfig(draftAiConfig.copy(autoVerifyMath = it)) }
        )
        SettingsSwitchRow(
            title = stringResource(R.string.ai_prefs_tts_auto),
            checked = draftAiConfig.ttsAutoSpeak,
            onCheckedChange = { onUpdateAiConfig(draftAiConfig.copy(ttsAutoSpeak = it)) }
        )

        if (draftAiConfig.memoryEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newMemoryNote,
                    onValueChange = { newMemoryNote = it.take(180) },
                    label = { Text(stringResource(R.string.ai_prefs_add_memory_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val trimmed = newMemoryNote.trim()
                        if (trimmed.isNotEmpty()) {
                            val updated = (draftAiConfig.memoryNotes + trimmed).distinct().take(20)
                            onUpdateAiConfig(draftAiConfig.copy(memoryNotes = updated))
                            newMemoryNote = ""
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.ai_prefs_add_memory_btn))
                }
            }
            if (draftAiConfig.memoryNotes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    draftAiConfig.memoryNotes.forEach { note ->
                        FilterChip(
                            selected = true,
                            onClick = {
                                onUpdateAiConfig(
                                    draftAiConfig.copy(memoryNotes = draftAiConfig.memoryNotes.filterNot { it == note })
                                )
                            },
                            label = { Text("$note ×") }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalculatorSettingsSection(
    draftSettings: AppSettingsState,
    onUpdateSettings: (AppSettingsState) -> Unit
) {
    SettingsCategoryCard(
        icon = Icons.Rounded.Calculate,
        title = stringResource(R.string.settings_section_calculator)
    ) {
        Text(stringResource(R.string.settings_calc_precision), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(2, 4, 6, 8, 12).forEach { digits ->
                FilterChip(
                    selected = draftSettings.decimalPrecision == digits,
                    onClick = { onUpdateSettings(draftSettings.copy(decimalPrecision = digits)) },
                    label = { Text("$digits") }
                )
            }
        }

        Text(stringResource(R.string.settings_calc_formatting), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NumberFormattingStyle.entries.forEach { style ->
                FilterChip(
                    selected = draftSettings.numberFormatting == style,
                    onClick = { onUpdateSettings(draftSettings.copy(numberFormatting = style)) },
                    label = { Text("${stringResource(style.labelRes)} (${style.example})") }
                )
            }
        }

        Text(stringResource(R.string.settings_calc_default_view), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = !draftSettings.defaultScientificCalc,
                onClick = { onUpdateSettings(draftSettings.copy(defaultScientificCalc = false)) },
                label = { Text(stringResource(R.string.calc_basic)) }
            )
            FilterChip(
                selected = draftSettings.defaultScientificCalc,
                onClick = { onUpdateSettings(draftSettings.copy(defaultScientificCalc = true)) },
                label = { Text(stringResource(R.string.calc_scientific)) }
            )
        }

        Text(stringResource(R.string.settings_angle), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "DEG" to stringResource(R.string.settings_deg),
                "RAD" to stringResource(R.string.settings_rad)
            ).forEach { (unit, label) ->
                FilterChip(
                    selected = draftSettings.angleUnit == unit,
                    onClick = { onUpdateSettings(draftSettings.copy(angleUnit = unit)) },
                    label = { Text(label) }
                )
            }
        }

        Text(stringResource(R.string.settings_calc_measurement), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MeasurementSystem.entries.forEach { sys ->
                FilterChip(
                    selected = draftSettings.measurementSystem == sys,
                    onClick = { onUpdateSettings(draftSettings.copy(measurementSystem = sys)) },
                    label = { Text(stringResource(sys.labelRes)) }
                )
            }
        }

        SettingsSwitchRow(
            title = stringResource(R.string.settings_calc_autosave),
            checked = draftSettings.autoSaveHistory,
            onCheckedChange = { onUpdateSettings(draftSettings.copy(autoSaveHistory = it)) }
        )
    }
}

@Composable
internal fun NotificationSettingsSection(
    draftSettings: AppSettingsState,
    onUpdateSettings: (AppSettingsState) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val worldtechColors = LocalWorldtechColors.current
    val permNeededMsg = stringResource(R.string.notifications_permission_needed)
    val testSentMsg = stringResource(R.string.notifications_test_sent)
    val blockedMsg = stringResource(R.string.notifications_blocked_open_settings)
    var reminderEnabled by remember { mutableStateOf(NotificationHelper.isDailyReminderEnabled(context)) }
    var pendingAction by remember { mutableStateOf<String?>(null) }
    var showNotifSettingsCta by remember { mutableStateOf(false) }

    val deliverTestNotification: () -> Unit = {
        val sent = NotificationHelper.showTestNotification(context)
        if (sent) {
            showNotifSettingsCta = false
            onShowMessage(testSentMsg)
        } else {
            showNotifSettingsCta = true
            onShowMessage(blockedMsg)
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val act = pendingAction
        pendingAction = null
        if (granted) {
            if (act == "REMINDER") {
                reminderEnabled = true
                NotificationHelper.setDailyReminderEnabled(context, true)
            } else if (act == "TEST") {
                deliverTestNotification()
            }
        } else {
            showNotifSettingsCta = true
            onShowMessage(permNeededMsg)
        }
    }

    SettingsCategoryCard(
        icon = Icons.Rounded.NotificationsActive,
        title = stringResource(R.string.settings_section_notifications)
    ) {
        SettingsSwitchRow(
            title = stringResource(R.string.notifications_daily_reminder),
            checked = reminderEnabled,
            onCheckedChange = { checked ->
                if (!checked) {
                    reminderEnabled = false
                    NotificationHelper.setDailyReminderEnabled(context, false)
                } else if (NotificationHelper.hasNotificationPermission(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    reminderEnabled = true
                    NotificationHelper.setDailyReminderEnabled(context, true)
                    if (!NotificationHelper.areSystemNotificationsEnabled(context)) {
                        showNotifSettingsCta = true
                        onShowMessage(blockedMsg)
                    }
                } else {
                    pendingAction = "REMINDER"
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_notif_updates),
            checked = draftSettings.appUpdatesNotifications,
            onCheckedChange = { onUpdateSettings(draftSettings.copy(appUpdatesNotifications = it)) }
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_notif_announcements),
            checked = draftSettings.announcementsNotifications,
            onCheckedChange = { onUpdateSettings(draftSettings.copy(announcementsNotifications = it)) }
        )
        OutlinedButton(
            onClick = {
                if (NotificationHelper.hasNotificationPermission(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    deliverTestNotification()
                } else {
                    pendingAction = "TEST"
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.notifications_test_btn))
        }
        Text(
            text = stringResource(R.string.notifications_test_desc),
            style = MaterialTheme.typography.bodySmall,
            color = worldtechColors.mutedText
        )
        val systemBlockedWithPerm = (NotificationHelper.hasNotificationPermission(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) &&
            !NotificationHelper.areSystemNotificationsEnabled(context)
        if (showNotifSettingsCta || systemBlockedWithPerm) {
            Text(
                text = blockedMsg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            OutlinedButton(
                onClick = { NotificationHelper.openAppNotificationSettings(context) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(stringResource(R.string.notifications_open_settings_btn))
            }
        }
    }
}

@Composable
internal fun PrivacyAndStorageAndAboutSections(
    isOfflineMode: Boolean,
    displayName: String,
    email: String,
    storageStats: StorageStats,
    showPrivacy: Boolean,
    showStorage: Boolean,
    showAbout: Boolean,
    onRequestClearAi: () -> Unit,
    onRequestClearCalc: () -> Unit,
    onClearTranslationCache: () -> Unit,
    onClearAppCache: () -> Unit,
    onOpenLegal: (LegalPolicyTab) -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenSupport: () -> Unit,
    onSignInForCloud: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val worldtechColors = LocalWorldtechColors.current

    if (showPrivacy) {
        SettingsCategoryCard(
            icon = Icons.Rounded.Security,
            title = stringResource(R.string.settings_section_privacy)
        ) {
            val googleAccountFallback = stringResource(R.string.settings_google_account)
            Text(
                text = if (isOfflineMode) stringResource(R.string.offline_mode_badge)
                else "${displayName.ifBlank { googleAccountFallback }} (${email})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (isOfflineMode) {
                Text(
                    text = stringResource(R.string.offline_sync_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = worldtechColors.mutedText
                )
                OutlinedButton(
                    onClick = onSignInForCloud,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_sign_in_button")
                ) {
                    Text(stringResource(R.string.sign_in_for_cloud))
                }
            } else {
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Text(stringResource(R.string.sign_out))
                }
            }

            OutlinedButton(
                onClick = onRequestClearAi,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_clear_ai_history_button")
            ) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_clear_ai_chats))
            }

            OutlinedButton(
                onClick = onRequestClearCalc,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_clear_calc_history_button")
            ) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_clear_calc_history))
            }

            OutlinedButton(
                onClick = {
                    runCatching {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        context.startActivity(intent)
                    }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_app_permissions_btn))
            }
        }
    }

    if (showStorage) {
        SettingsCategoryCard(
            icon = Icons.Rounded.Storage,
            title = stringResource(R.string.settings_section_storage)
        ) {
            Text(
                text = stringResource(
                    R.string.settings_storage_summary,
                    storageStats.formatBytes(storageStats.databaseBytes),
                    storageStats.formatBytes(storageStats.cacheBytes)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedButton(
                onClick = onClearAppCache,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_clear_cache_button")
            ) {
                Text(stringResource(R.string.settings_clear_temp_cache))
            }
            OutlinedButton(
                onClick = onClearTranslationCache,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_clear_translations_button")
            ) {
                Text(stringResource(R.string.settings_clear_translation_cache))
            }
        }
    }

    if (showAbout) {
        SettingsCategoryCard(
            icon = Icons.Rounded.Info,
            title = stringResource(R.string.settings_section_about)
        ) {
            Text(
                text = "${stringResource(R.string.app_name)} • v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.legal_copyright_footer),
                style = MaterialTheme.typography.bodySmall,
                color = worldtechColors.mutedText
            )
            Text(
                text = stringResource(R.string.legal_disclaimer_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedButton(
                onClick = { onOpenLegal(LegalPolicyTab.PRIVACY) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_legal_button")
            ) {
                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.legal_section_title))
            }
            OutlinedButton(
                onClick = onOpenFeedback,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.support_feedback_btn))
            }
            OutlinedButton(
                onClick = onOpenSupport,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.support_donations_title))
            }
        }
    }
}
