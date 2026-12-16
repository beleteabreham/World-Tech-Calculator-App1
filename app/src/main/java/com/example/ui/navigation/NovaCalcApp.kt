package com.example.ui.navigation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ToolSection
import com.example.ui.auth.signOut
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.ToolDialogScreen
import com.example.ui.screens.ToolsGridScreen
import com.example.ui.state.AppDestination
import com.example.ui.state.NovaCalcViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.LocalNovaColors

private data class NavTab(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navTabs = listOf(
    NavTab(AppDestination.CALCULATOR, "Calc", Icons.Rounded.Calculate, Icons.Outlined.Calculate),
    NavTab(AppDestination.CONVERTERS, "Convert", Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz),
    NavTab(AppDestination.FINANCE, "Finance", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavTab(AppDestination.TOOLS, "Tools", Icons.Rounded.Build, Icons.Outlined.Build),
    NavTab(AppDestination.HISTORY, "History", Icons.Rounded.History, Icons.Outlined.History)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovaCalcApp(viewModel: NovaCalcViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val novaColors = LocalNovaColors.current

    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeTool by viewModel.activeTool.collectAsStateWithLifecycle()
    val calcState by viewModel.calculatorState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfileState.collectAsStateWithLifecycle()
    val appearanceMode by viewModel.appearanceMode.collectAsStateWithLifecycle()

    var showSearchBar by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val historyCount = (historyState as? UiState.Success)?.data?.size ?: 0

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back button behavior for search bar or non-home tabs
    BackHandler(enabled = showSearchBar || destination != AppDestination.CALCULATOR) {
        if (showSearchBar) {
            showSearchBar = false
            viewModel.updateSearchQuery("")
        } else {
            viewModel.selectDestination(AppDestination.CALCULATOR)
        }
    }

    val copyToClipboard: (String) -> Unit = { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Nova Calc", text))
        viewModel.emitToast("Copied to clipboard")
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = novaColors.sidebarSurface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.tertiary
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "A",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    navTabs.forEach { tab ->
                        val selected = destination == tab.destination
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectDestination(tab.destination) },
                            icon = {
                                TabIconWithBadge(
                                    tab = tab,
                                    selected = selected,
                                    historyCount = historyCount
                                )
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_${tab.destination.name.lowercase()}")
                        )
                    }
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!useRail) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(
                                                            MaterialTheme.colorScheme.primary,
                                                            MaterialTheme.colorScheme.tertiary
                                                        )
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "A",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = destination.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            actions = {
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
                                        contentDescription = "Search tools"
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.toggleQuickAppearance() },
                                    modifier = Modifier.testTag("toggle_theme_button")
                                ) {
                                    Icon(
                                        imageVector = if (appearanceMode == "LIGHT") Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                        contentDescription = "Toggle appearance"
                                    )
                                }
                                IconButton(
                                    onClick = { showSettings = true },
                                    modifier = Modifier.testTag("open_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = "Account and preferences"
                                    )
                                }
                            }
                        )

                        if (showSearchBar) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { q ->
                                    viewModel.updateSearchQuery(q)
                                    if (q.isNotBlank() && destination !in setOf(
                                            AppDestination.CONVERTERS,
                                            AppDestination.FINANCE,
                                            AppDestination.TOOLS
                                        )
                                    ) {
                                        viewModel.selectDestination(AppDestination.CONVERTERS)
                                    }
                                },
                                placeholder = { Text("Find a tool… (loan, length, tax, BMI)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .testTag("global_search_input")
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = novaColors.sidebarSurface,
                            modifier = Modifier.border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(0.dp)
                            )
                        ) {
                            navTabs.forEach { tab ->
                                val selected = destination == tab.destination
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDestination(tab.destination) },
                                    icon = {
                                        TabIconWithBadge(
                                            tab = tab,
                                            selected = selected,
                                            historyCount = historyCount
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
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
                ) {
                    when (destination) {
                        AppDestination.CALCULATOR -> CalculatorScreen(
                            state = calcState,
                            angleUnit = userProfile?.angleUnit ?: "DEG",
                            onToggleAngleUnit = { viewModel.toggleAngleUnit() },
                            onToggleScientific = { viewModel.toggleScientificMode(it) },
                            onToken = { viewModel.appendToken(it) },
                            onClear = { viewModel.clearCalculator() },
                            onDelete = { viewModel.deleteLastChar() },
                            onToggleSign = { viewModel.toggleSign() },
                            onEquals = { viewModel.evaluateAndSave() },
                            onCopyResult = copyToClipboard,
                            onOpenTool = { viewModel.openTool(it) }
                        )
                        AppDestination.CONVERTERS -> ToolsGridScreen(
                            section = ToolSection.CONVERTERS,
                            searchQuery = searchQuery,
                            onOpenTool = { viewModel.openTool(it) }
                        )
                        AppDestination.FINANCE -> ToolsGridScreen(
                            section = ToolSection.FINANCE,
                            searchQuery = searchQuery,
                            onOpenTool = { viewModel.openTool(it) }
                        )
                        AppDestination.TOOLS -> ToolsGridScreen(
                            section = ToolSection.MORE_TOOLS,
                            searchQuery = searchQuery,
                            onOpenTool = { viewModel.openTool(it) }
                        )
                        AppDestination.HISTORY -> HistoryScreen(
                            historyState = historyState,
                            onCopyResult = copyToClipboard,
                            onDeleteRecord = { viewModel.deleteCalculation(it) },
                            onClearAll = { viewModel.clearAllHistory() },
                            onExportCsv = { viewModel.exportHistoryCsv(context) }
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
                    toolName = tool.name,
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
            profile = userProfile,
            currentAppearance = appearanceMode,
            onSavePreferences = { mode, currency, angle ->
                viewModel.updateUserPreferences(mode, currency, angle)
            },
            onSignOut = {
                showSettings = false
                signOut(credentialManager = credentialManager, scope = scope)
            },
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: NavTab,
    selected: Boolean,
    historyCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab.destination == AppDestination.HISTORY && historyCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (historyCount > 99) "99+" else historyCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
