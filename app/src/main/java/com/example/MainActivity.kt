package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.TeleMarketViewModel
import com.example.ui.components.TelegramBotPreviewSheet
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GrowthScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TeleCyan
import com.example.ui.theme.TeleMarketTheme

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_CATALOG = "catalog"
const val ROUTE_GROWTH = "growth"
const val ROUTE_AI = "ai"
const val ROUTE_SETTINGS = "settings"

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // REQUIRED: Initialize Firebase App Check with launch intent before UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            TeleMarketTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    TeleMarketApp()
                }
            }
        }
    }
}

@Composable
private fun TeleMarketApp(vm: TeleMarketViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: ROUTE_DASHBOARD
    val snackbarHostState = remember { SnackbarHostState() }

    val config by vm.config.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val sources by vm.sources.collectAsStateWithLifecycle()
    val leads by vm.leads.collectAsStateWithLifecycle()
    val subscriptions by vm.subscriptions.collectAsStateWithLifecycle()
    val admins by vm.admins.collectAsStateWithLifecycle()
    val campaigns by vm.campaigns.collectAsStateWithLifecycle()
    val sales by vm.sales.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val metrics by vm.metrics.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val relevanceState by vm.relevanceState.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    var growthTab by remember { mutableIntStateOf(0) }
    var showBotPreview by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.toastEvent.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val destinations = remember {
        listOf(
            NavDestination(ROUTE_DASHBOARD, "Dashboard", Icons.Filled.Analytics, Icons.Outlined.Analytics),
            NavDestination(ROUTE_CATALOG, "Catalog", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
            NavDestination(ROUTE_GROWTH, "Growth", Icons.Filled.Campaign, Icons.Outlined.Campaign),
            NavDestination(ROUTE_AI, "AI Lab", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
            NavDestination(ROUTE_SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
        )
    }

    val navigateTo: (String, Int) -> Unit = { route, tab ->
        if (route == ROUTE_GROWTH) growthTab = tab
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(ROUTE_DASHBOARD) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route, growthTab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TeleCyan,
                                    selectedTextColor = TeleCyan,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route, growthTab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                metrics = metrics,
                                config = config,
                                logs = logs,
                                onNavigate = navigateTo,
                                onOpenBotPreview = { showBotPreview = true },
                                onPollLeads = { vm.pollTelegramLeads() },
                            )
                        }
                        composable(ROUTE_CATALOG) {
                            CatalogScreen(
                                products = products,
                                onSaveProduct = vm::saveProduct,
                                onToggleActive = vm::toggleProductActive,
                                onDeleteProduct = vm::deleteProduct,
                                onTrackClick = vm::recordProductClick,
                                onRecordSale = vm::recordSale,
                            )
                        }
                        composable(ROUTE_GROWTH) {
                            GrowthScreen(
                                selectedTab = growthTab,
                                onSelectTab = { growthTab = it },
                                products = products,
                                campaigns = campaigns,
                                sources = sources,
                                leads = leads,
                                subscriptions = subscriptions,
                                relevanceState = relevanceState,
                                isBusy = isBusy,
                                hasBotToken = config.hasBotToken,
                                onSaveCampaign = vm::saveCampaign,
                                onToggleCampaign = vm::toggleCampaignStatus,
                                onDispatchCampaign = vm::dispatchCampaignNow,
                                onDeleteCampaign = vm::deleteCampaign,
                                onSaveSource = vm::saveSource,
                                onToggleSourceAuth = vm::toggleSourceAuthorized,
                                onDeleteSource = vm::deleteSource,
                                onClassifySnippet = vm::classifyDiscussionSnippet,
                                onRegisterLead = vm::registerLead,
                                onToggleLeadConsent = vm::toggleLeadConsent,
                                onPollTelegramLeads = vm::pollTelegramLeads,
                            )
                        }
                        composable(ROUTE_AI) {
                            AiStudioScreen(
                                products = products,
                                aiState = aiState,
                                onRunAi = vm::runAiTool,
                                onClearOutput = vm::clearAiOutput,
                                onSaveAsCampaign = {
                                    vm.saveCampaign(it)
                                    navigateTo(ROUTE_GROWTH, 0)
                                },
                            )
                        }
                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                config = config,
                                metrics = metrics,
                                admins = admins,
                                sales = sales,
                                isBusy = isBusy,
                                onSaveConnection = vm::saveConnectionSettings,
                                onSaveAutomation = vm::saveAutomationSettings,
                                onVerifyBot = vm::verifyTelegramBot,
                                onRegisterWebhook = vm::registerWebhook,
                                onSyncSupabase = vm::syncSupabaseProducts,
                                onAddAdmin = vm::addAdmin,
                                onDeleteAdmin = vm::removeAdmin,
                                onClearLogs = vm::clearLogs,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBotPreview) {
        TelegramBotPreviewSheet(
            products = products,
            botUsername = config.botUsername,
            hasToken = config.hasBotToken,
            defaultAdminId = config.adminNumericIds,
            onDismiss = { showBotPreview = false },
            onSendTestToTelegram = { chatId ->
                vm.sendBotPreviewToAdmin(chatId)
            },
        )
    }
}
