package com.worldtech.ui.navigation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.worldtech.R
import com.worldtech.ui.auth.signOut
import com.worldtech.ui.screens.AiAssistantScreen
import com.worldtech.ui.screens.CalculatorScreen
import com.worldtech.ui.screens.FinanceTrendsScreen
import com.worldtech.ui.screens.HistoryScreen
import com.worldtech.ui.screens.SettingsDialog
import com.worldtech.ui.screens.SupportScreen
import com.worldtech.ui.screens.ToolDialogScreen
import com.worldtech.ui.screens.ToolsGridScreen
import com.worldtech.ui.state.AppDestination
import com.worldtech.ui.state.WorldtechCalcViewModel
import com.worldtech.ui.state.UiState
import com.worldtech.ui.theme.LocalWorldtechColors
import com.worldtech.util.LanguageManager
import com.worldtech.util.SampledDrawableImage

private data class NavTab(
    val destination: AppDestination,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navTabs = listOf(
    NavTab(AppDestination.CALCULATOR, R.string.nav_calc_short, Icons.Rounded.Calculate, Icons.Outlined.Calculate),
    NavTab(AppDestination.TOOLS, R.string.nav_tools_short, Icons.Rounded.Build, Icons.Outlined.Build),
    NavTab(AppDestination.AI, R.string.nav_ai_short, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavTab(AppDestination.HISTORY, R.string.nav_history_short, Icons.Rounded.History, Icons.Outlined.History),
    NavTab(AppDestination.SUPPORT, R.string.nav_support_short, Icons.Rounded.VolunteerActivism, Icons.Outlined.VolunteerActivism)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldtechCalcApp(
    viewModel: WorldtechCalcViewModel,
    onExitOfflineToSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val worldtechColors = LocalWorldtechColors.current

    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val trendsOrigin by viewModel.trendsOrigin.collectAsStateWithLifecycle()
    val effectiveNavDestination = if (destination == AppDestination.FINANCE_TRENDS) trendsOrigin else destination
    val activeTool by viewModel.activeTool.collectAsStateWithLifecycle()
    val appearanceMode by viewModel.appearanceMode.collectAsStateWithLifecycle()
    val languageCode by viewModel.languageCode.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val aiPersonalization by viewModel.aiPersonalization.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    var showSearchBar by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showTopLangMenu by remember { mutableStateOf(false) }
    var showLangOnboarding by rememberSaveable {
        mutableStateOf(!LanguageManager.isLanguageOnboardingShown(context))
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val isImeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    val copiedMsg = stringResource(R.string.copied_to_clipboard)
    val appName = stringResource(R.string.app_name)

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = showSearchBar || destination != AppDestination.CALCULATOR) {
        when {
            showSearchBar -> {
                showSearchBar = false
                viewModel.updateSearchQuery("")
            }
            destination == AppDestination.FINANCE_TRENDS -> viewModel.navigateBackFromTrends()
            else -> viewModel.selectDestination(AppDestination.CALCULATOR)
        }
    }

    val copyToClipboard: (String) -> Unit = remember(context, appName, copiedMsg, viewModel) {
        { text: String ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(appName, text))
            viewModel.emitToast(copiedMsg)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = worldtechColors.sidebarSurface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    SampledDrawableImage(
                        resId = R.drawable.img_gold_launcher_1797390231844,
                        contentDescription = appName,
                        maxDimension = 192,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    )

                    navTabs.forEach { tab ->
                        val selected = effectiveNavDestination == tab.destination
                        val tabLabel = stringResource(tab.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectDestination(tab.destination) },
                            icon = {
                                TabIconWithBadge(
                                    tab = tab,
                                    label = tabLabel,
                                    selected = selected,
                                    viewModel = viewModel
                                )
                            },
                            label = { Text(tabLabel, maxLines = 1) },
                            modifier = Modifier.testTag("nav_${tab.destination.name.lowercase()}")
                        )
                    }
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            navigationIcon = {
                                if (destination == AppDestination.FINANCE_TRENDS) {
                                    IconButton(
                                        onClick = { viewModel.navigateBackFromTrends() },
                                        modifier = Modifier.testTag("trends_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = stringResource(R.string.trends_back_cd),
                                            tint = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                            },
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!useRail && destination != AppDestination.FINANCE_TRENDS) {
                                        SampledDrawableImage(
                                            resId = R.drawable.img_gold_launcher_1797390231844,
                                            contentDescription = appName,
                                            maxDimension = 192,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                                    RoundedCornerShape(10.dp)
                                                )
                                        )
                                    }
                                    Text(
                                        text = stringResource(destination.titleRes),
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (!isOnline || viewModel.isOfflineMode) {
                                        Surface(
                                            color = worldtechColors.accentTintBg,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (!isOnline) stringResource(R.string.offline_status_label)
                                                else stringResource(R.string.guest_status_label),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            actions = {
                                Box {
                                    IconButton(
                                        onClick = {
                                            showTopLangMenu = true
                                            if (showLangOnboarding) {
                                                showLangOnboarding = false
                                                LanguageManager.markLanguageOnboardingShown(context)
                                            }
                                        },
                                        modifier = Modifier.testTag("topbar_language_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Language,
                                            contentDescription = stringResource(R.string.settings_language),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showTopLangMenu,
                                        onDismissRequest = { showTopLangMenu = false }
                                    ) {
                                        LanguageManager.supportedLanguages.forEach { option ->
                                            val isSelected = option.code == languageCode
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = "${option.nativeName} (${option.englishName})",
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    showTopLangMenu = false
                                                    showLangOnboarding = false
                                                    LanguageManager.markLanguageOnboardingShown(context)
                                                    viewModel.updateLanguageCode(option.code)
                                                }
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        showSearchBar = !showSearchBar
                                        if (!showSearchBar) {
                                            viewModel.updateSearchQuery("")
                                        }
                                    },
                                    modifier = Modifier.testTag("toggle_search_button")
                                ) {
                                    Icon(
                                        imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = stringResource(R.string.search_tools_cd)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.toggleQuickAppearance() },
                                    modifier = Modifier.testTag("toggle_theme_button")
                                ) {
                                    Icon(
                                        imageVector = if (appearanceMode == "LIGHT") Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                        contentDescription = stringResource(R.string.toggle_appearance_cd)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.refreshStorageStats()
                                        showSettings = true
                                    },
                                    modifier = Modifier.testTag("open_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = stringResource(R.string.account_settings_cd)
                                    )
                                }
                            }
                        )

                        AnimatedVisibility(visible = showLangOnboarding && !isImeOpen) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = worldtechColors.panelInner,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .testTag("language_onboarding_tooltip")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Language,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.language_onboarding_message),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = {
                                                showLangOnboarding = false
                                                LanguageManager.markLanguageOnboardingShown(context)
                                            },
                                            modifier = Modifier.testTag("language_onboarding_dismiss")
                                        ) {
                                            Text(stringResource(R.string.language_onboarding_got_it))
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Button(
                                            onClick = {
                                                showLangOnboarding = false
                                                LanguageManager.markLanguageOnboardingShown(context)
                                                showTopLangMenu = true
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("language_onboarding_change")
                                        ) {
                                            Text(stringResource(R.string.language_onboarding_change_btn))
                                        }
                                    }
                                }
                            }
                        }

                        if (showSearchBar) {
                            GlobalSearchBar(
                                viewModel = viewModel,
                                currentDestination = destination
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useRail && !isImeOpen) {
                        NavigationBar(
                            containerColor = worldtechColors.sidebarSurface,
                            modifier = Modifier.border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(0.dp)
                            )
                        ) {
                            navTabs.forEach { tab ->
                                val selected = effectiveNavDestination == tab.destination
                                val tabLabel = stringResource(tab.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDestination(tab.destination) },
                                    icon = {
                                        TabIconWithBadge(
                                            tab = tab,
                                            label = tabLabel,
                                            selected = selected,
                                            viewModel = viewModel
                                        )
                                    },
                                    label = { Text(tabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("nav_${tab.destination.name.lowercase()}")
                                )
                            }
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                ) {
                    when (destination) {
                        AppDestination.CALCULATOR -> CalculatorRoute(
                            viewModel = viewModel,
                            isOnline = isOnline,
                            onCopyResult = copyToClipboard
                        )
                        AppDestination.TOOLS -> ToolsRoute(viewModel = viewModel)
                        AppDestination.AI -> AiRoute(
                            viewModel = viewModel,
                            isOnline = isOnline,
                            languageCode = languageCode,
                            onRequireEmailLogin = onExitOfflineToSignIn,
                            onCopyText = copyToClipboard
                        )
                        AppDestination.HISTORY -> HistoryRoute(
                            viewModel = viewModel,
                            onCopyResult = copyToClipboard
                        )
                        AppDestination.SUPPORT -> SupportScreen(
                            currentLanguageCode = languageCode,
                            appUpdatesNotifications = appSettings.appUpdatesNotifications,
                            announcementsNotifications = appSettings.announcementsNotifications,
                            onSelectLanguage = { viewModel.updateLanguageCode(it) },
                            onToggleAppUpdatesNotifications = { viewModel.toggleAppUpdatesNotifications(it) },
                            onToggleAnnouncementsNotifications = { viewModel.toggleAnnouncementsNotifications(it) },
                            onCopyLink = copyToClipboard,
                            onShowMessage = { viewModel.emitToast(it) }
                        )
                        AppDestination.FINANCE_TRENDS -> FinanceTrendsRoute(
                            viewModel = viewModel,
                            onCopyResult = copyToClipboard
                        )
                    }
                }
            }
        }
    }

    activeTool?.let { tool ->
        ToolDialogScreen(
            tool = tool,
            defaultCurrency = viewModel.currentDefaultCurrency(),
            onDismiss = { viewModel.closeTool() },
            onCopyResult = copyToClipboard,
            onSaveCalculation = { summary, primary, note ->
                viewModel.saveCalculationToCloud(
                    category = tool.firestoreCategory,
                    toolId = tool.id,
                    toolName = context.getString(tool.nameRes),
                    expression = summary,
                    result = primary,
                    note = note
                )
            }
        )
    }

    if (showSettings) {
        SettingsDialog(
            displayName = viewModel.userDisplayName,
            email = viewModel.userEmail,
            isOfflineMode = viewModel.isOfflineMode,
            appSettings = appSettings,
            aiPersonalization = aiPersonalization,
            storageStats = storageStats,
            onSaveAllSettings = { updatedSettings, updatedAi ->
                viewModel.updateExtendedAppSettings(updatedSettings)
                viewModel.saveAiPersonalization(updatedAi)
            },
            onClearAiChats = { viewModel.clearAllAiChats() },
            onClearCalcHistory = { viewModel.clearAllHistory() },
            onClearTranslationCache = { viewModel.clearTranslationCache() },
            onClearAppCache = { viewModel.clearAppCache() },
            onNavigateToSupport = { viewModel.selectDestination(AppDestination.SUPPORT) },
            onSignInForCloud = {
                showSettings = false
                onExitOfflineToSignIn()
            },
            onSignOut = {
                showSettings = false
                signOut(credentialManager = CredentialManager.create(context), scope = scope)
            },
            onShowMessage = { viewModel.emitToast(it) },
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun GlobalSearchBar(
    viewModel: WorldtechCalcViewModel,
    currentDestination: AppDestination
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    OutlinedTextField(
        value = searchQuery,
        onValueChange = { q ->
            viewModel.updateSearchQuery(q)
            if (q.isNotBlank() && currentDestination != AppDestination.TOOLS) {
                viewModel.selectDestination(AppDestination.TOOLS)
            }
        },
        placeholder = { Text(stringResource(R.string.search_tools_hint)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.clear_search_cd)
                    )
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("global_search_input")
    )
}

@Composable
private fun CalculatorRoute(
    viewModel: WorldtechCalcViewModel,
    isOnline: Boolean,
    onCopyResult: (String) -> Unit
) {
    val calcState by viewModel.calculatorState.collectAsStateWithLifecycle()
    val angleUnit = viewModel.currentAngleUnitString()
    CalculatorScreen(
        state = calcState,
        angleUnit = angleUnit,
        isOfflineMode = viewModel.isOfflineMode,
        isOnline = isOnline,
        onToggleAngleUnit = remember(viewModel) { { viewModel.toggleAngleUnit() } },
        onToggleScientific = remember(viewModel) { { viewModel.toggleScientificMode(it) } },
        onToken = remember(viewModel) { { viewModel.appendToken(it) } },
        onClear = remember(viewModel) { { viewModel.clearCalculator() } },
        onDelete = remember(viewModel) { { viewModel.deleteLastChar() } },
        onToggleSign = remember(viewModel) { { viewModel.toggleSign() } },
        onEquals = remember(viewModel) { { viewModel.evaluateAndSave() } },
        onCopyResult = onCopyResult,
        onAskAi = remember(viewModel) { { viewModel.askAiAboutCurrentCalculation() } },
        onOpenTool = remember(viewModel) { { viewModel.openTool(it) } }
    )
}

@Composable
private fun ToolsRoute(viewModel: WorldtechCalcViewModel) {
    val selectedToolSection by viewModel.selectedToolSection.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    ToolsGridScreen(
        selectedSection = selectedToolSection,
        searchQuery = searchQuery,
        onSelectSection = { viewModel.selectToolSection(it) },
        onOpenTool = { viewModel.openTool(it) },
        onOpenTranslator = { viewModel.openTranslatorTab() },
        onOpenFinanceTrends = { viewModel.openFinanceTrends() }
    )
}

@Composable
private fun AiRoute(
    viewModel: WorldtechCalcViewModel,
    isOnline: Boolean,
    languageCode: String,
    onRequireEmailLogin: () -> Unit,
    onCopyText: (String) -> Unit
) {
    val context = LocalContext.current
    val aiConversations by viewModel.aiConversations.collectAsStateWithLifecycle()
    val activeAiConversationId by viewModel.activeAiConversationId.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val pendingAttachments by viewModel.pendingAttachments.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val aiDraftPrompt by viewModel.aiDraftPrompt.collectAsStateWithLifecycle()
    val aiReasoningMode by viewModel.aiReasoningMode.collectAsStateWithLifecycle()
    val aiPersonalization by viewModel.aiPersonalization.collectAsStateWithLifecycle()
    val aiTrialStatus by viewModel.aiTrialStatus.collectAsStateWithLifecycle()
    val openTranslatorRequested by viewModel.aiOpenTranslatorRequested.collectAsStateWithLifecycle()
    val translatorState by viewModel.translatorState.collectAsStateWithLifecycle()
    val recentTranslations by viewModel.recentTranslations.collectAsStateWithLifecycle()

    AiAssistantScreen(
        conversations = aiConversations,
        activeConversationId = activeAiConversationId,
        messages = aiMessages,
        pendingAttachments = pendingAttachments,
        aiState = aiState,
        draftPrompt = aiDraftPrompt,
        reasoningMode = aiReasoningMode,
        personalization = aiPersonalization,
        trialStatus = aiTrialStatus,
        openTranslatorInitially = openTranslatorRequested,
        onConsumeOpenTranslatorRequest = { viewModel.consumeOpenTranslatorRequest() },
        translatorState = translatorState,
        recentTranslations = recentTranslations,
        isOnline = isOnline,
        languageCode = languageCode,
        onConsumeDraftPrompt = { viewModel.consumeAiDraftPrompt() },
        onSelectReasoningMode = { viewModel.selectAiReasoningMode(it) },
        onSelectConversation = { viewModel.selectAiConversation(it) },
        onCreateNewConversation = { viewModel.startNewAiConversation() },
        onRenameConversation = { id, title -> viewModel.renameAiConversation(id, title) },
        onToggleArchiveConversation = { id, archived -> viewModel.toggleArchiveAiConversation(id, archived) },
        onDeleteConversation = { viewModel.deleteAiConversation(it) },
        onSavePersonalization = { viewModel.saveAiPersonalization(it) },
        onRequireEmailLogin = onRequireEmailLogin,
        onAddAttachment = { viewModel.addAiAttachment(it) },
        onRemoveAttachment = { viewModel.removeAiAttachment(it) },
        onSendPrompt = { prompt ->
            val langLabel = LanguageManager.displayLanguageForAi(context, languageCode)
            viewModel.sendAiMessage(prompt, langLabel)
        },
        onStopGeneration = { viewModel.stopAiGeneration() },
        onRegenerateLastResponse = {
            val langLabel = LanguageManager.displayLanguageForAi(context, languageCode)
            viewModel.regenerateLastAiResponse(langLabel)
        },
        onEditAndResendMessage = { msgId, newPrompt ->
            val langLabel = LanguageManager.displayLanguageForAi(context, languageCode)
            viewModel.editAndResendAiMessage(msgId, newPrompt, langLabel)
        },
        onCopyText = onCopyText,
        onSaveToHistory = { msgId, question, answer ->
            viewModel.saveAiMessageToHistory(msgId, question, answer)
        },
        onTranslatorSourceChange = { viewModel.updateTranslatorSource(it) },
        onTranslatorTargetChange = { viewModel.updateTranslatorTarget(it) },
        onTranslatorCustomTargetChange = { viewModel.updateTranslatorCustomLanguage(it) },
        onTranslatorInputChange = { viewModel.updateTranslatorInput(it) },
        onSwapTranslatorLanguages = { viewModel.swapTranslatorLanguages() },
        onRunTranslation = { viewModel.runTranslation() },
        onSelectCachedTranslation = { viewModel.loadCachedTranslation(it) },
        onShowMessage = { viewModel.emitToast(it) }
    )
}

@Composable
private fun HistoryRoute(
    viewModel: WorldtechCalcViewModel,
    onCopyResult: (String) -> Unit
) {
    val context = LocalContext.current
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    HistoryScreen(
        historyState = historyState,
        onCopyResult = onCopyResult,
        onDeleteRecord = { viewModel.deleteCalculation(it) },
        onClearAll = { viewModel.clearAllHistory() },
        onExportCsv = { viewModel.exportHistoryCsv(context) },
        onOpenFinanceTrends = { viewModel.openFinanceTrends() }
    )
}

@Composable
private fun FinanceTrendsRoute(
    viewModel: WorldtechCalcViewModel,
    onCopyResult: (String) -> Unit
) {
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    FinanceTrendsScreen(
        historyState = historyState,
        currencyCode = viewModel.currentDefaultCurrency(),
        monthlyBudgetTarget = appSettings.monthlyBudgetTarget,
        onSaveBudgetTarget = { viewModel.updateMonthlyBudgetTarget(it) },
        onOpenFinanceTools = { viewModel.openFinanceToolsSection() },
        onCopyResult = onCopyResult,
        onBack = { viewModel.navigateBackFromTrends() }
    )
}

@Composable
private fun TabIconWithBadge(
    tab: NavTab,
    label: String,
    selected: Boolean,
    viewModel: WorldtechCalcViewModel
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab.destination == AppDestination.HISTORY) {
        val historyState by viewModel.historyState.collectAsStateWithLifecycle()
        val historyCount = (historyState as? UiState.Success)?.data?.size ?: 0
        if (historyCount > 0) {
            BadgedBox(
                badge = {
                    Badge {
                        Text(if (historyCount > 99) "99+" else historyCount.toString())
                    }
                }
            ) {
                Icon(imageVector = icon, contentDescription = label)
            }
        } else {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
