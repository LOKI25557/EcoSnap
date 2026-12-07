package com.ecosnap.app.presentation.navigation

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.ecosnap.app.core.theme.EcoColors
import com.ecosnap.app.domain.model.WasteCategory
import com.ecosnap.app.presentation.screens.*
import com.ecosnap.app.presentation.viewmodel.*

sealed class BottomTab(val route: String, val label: String, val icon: ImageVector) {
    data object Home : BottomTab("home", "Home", Icons.Default.Home)
    data object Scan : BottomTab("scan", "Scan", Icons.Default.CameraAlt)
    data object Centers : BottomTab("centers", "Centers", Icons.Default.Map)
    data object Impact : BottomTab("impact", "Impact", Icons.Default.BarChart)
    data object Profile : BottomTab("profile", "Profile", Icons.Default.Person)
}

object EcoRoutes {
    const val AUTH = "auth"
    const val PICKUPS = "pickups?recordId={recordId}&category={category}"
    const val REPORTS = "reports"
    const val NOTIFICATIONS = "notifications"

    fun pickupsRoute(recordId: String = "", category: WasteCategory = WasteCategory.PLASTIC): String =
        "pickups?recordId=${Uri.encode(recordId)}&category=${Uri.encode(category.name)}"
}

@Composable
fun EcoSnapRoot(sessionViewModel: AppSessionViewModel = hiltViewModel()) {
    val entryState by sessionViewModel.entryState.collectAsStateWithLifecycle()

    when (entryState) {
        AppEntryState.Loading -> SplashScreen()
        AppEntryState.Onboarding -> OnboardingScreen(onFinish = sessionViewModel::completeOnboarding)
        AppEntryState.MainApp -> EcoSnapMainShell(sessionViewModel = sessionViewModel)
    }
}

@Composable
fun EcoSnapMainShell(sessionViewModel: AppSessionViewModel) {
    val navController = rememberNavController()
    val tabs = listOf(BottomTab.Home, BottomTab.Scan, BottomTab.Centers, BottomTab.Impact, BottomTab.Profile)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopTab = currentDestination?.route in tabs.map { it.route }

    val user by sessionViewModel.currentUser.collectAsStateWithLifecycle()
    val isDarkTheme by sessionViewModel.isDarkTheme.collectAsStateWithLifecycle()
    val authUiState by sessionViewModel.authUiState.collectAsStateWithLifecycle()

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (isTopTab) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .height(68.dp)
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            if (tab == BottomTab.Scan) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        onClick = { navigateTab(tab.route) },
                                        modifier = Modifier.size(46.dp),
                                        shape = CircleShape,
                                        color = if (selected) EcoColors.PrimaryDarkGreen else EcoColors.PrimaryGreen,
                                        shadowElevation = 4.dp
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(tab.icon, contentDescription = tab.label, tint = Color.White, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                    Text(
                                        tab.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (selected) EcoColors.PrimaryGreen else EcoColors.TextMuted
                                    )
                                }
                            } else {
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(22.dp))
                                    },
                                    label = {
                                        Text(tab.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = EcoColors.PrimaryGreen,
                                        selectedTextColor = EcoColors.PrimaryGreen,
                                        unselectedIconColor = EcoColors.TextMuted,
                                        unselectedTextColor = EcoColors.TextMuted,
                                        indicatorColor = EcoColors.SoftGreenBg
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomTab.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(BottomTab.Home.route) {
                val homeVm: HomeViewModel = hiltViewModel()
                val homeState by homeVm.uiState.collectAsStateWithLifecycle()
                HomeScreen(
                    user = user,
                    state = homeState,
                    onOpenScanner = { navigateTab(BottomTab.Scan.route) },
                    onOpenMap = { navigateTab(BottomTab.Centers.route) },
                    onOpenAnalytics = { navigateTab(BottomTab.Impact.route) },
                    onOpenPickups = { navController.navigate(EcoRoutes.pickupsRoute()) },
                    onOpenReports = { navController.navigate(EcoRoutes.REPORTS) },
                    onOpenNotifications = { navController.navigate(EcoRoutes.NOTIFICATIONS) }
                )
            }

            composable(BottomTab.Scan.route) {
                val scanVm: ScannerViewModel = hiltViewModel()
                val scanState by scanVm.uiState.collectAsStateWithLifecycle()
                CameraScannerScreen(
                    state = scanState,
                    onAnalyzeUri = scanVm::analyzeImageUri,
                    onLiveBarcodeDetected = scanVm::onLiveBarcodeDetected,
                    onDismissBarcode = scanVm::clearBarcodeBanner,
                    onResetScan = scanVm::resetScan,
                    onNavigateToPickup = { recordId, cat ->
                        navController.navigate(EcoRoutes.pickupsRoute(recordId, cat))
                    },
                    onNavigateCenter = scanVm::launchCenterNavigation
                )
            }

            composable(BottomTab.Centers.route) {
                val mapVm: MapViewModel = hiltViewModel()
                val mapState by mapVm.uiState.collectAsStateWithLifecycle()
                MapCentersScreen(
                    state = mapState,
                    onFilterChange = mapVm::setFilter,
                    onSearchChange = mapVm::setSearchQuery,
                    onSelectFacility = mapVm::selectFacility,
                    onSelectReport = mapVm::selectReport,
                    onNavigateTo = mapVm::navigateTo,
                    onRefreshLocation = mapVm::loadMapData,
                    onSubmitReview = mapVm::submitReview
                )
            }

            composable(BottomTab.Impact.route) {
                val analyticsVm: AnalyticsViewModel = hiltViewModel()
                val analyticsState by analyticsVm.uiState.collectAsStateWithLifecycle()
                AnalyticsScreen(
                    state = analyticsState,
                    onSaveGoals = { daily, weekly, monthly, plastic, paper, weeklyDivert, onDone ->
                        analyticsVm.saveGoalTargets(
                            user = user,
                            dailyRaw = daily,
                            weeklyRaw = weekly,
                            monthlyRaw = monthly,
                            plasticRaw = plastic,
                            paperRaw = paper,
                            weeklyDivertRaw = weeklyDivert,
                            onSuccess = onDone
                        )
                    },
                    onResetGoals = { onDone ->
                        analyticsVm.resetGoalTargets(user = user, onSuccess = onDone)
                    },
                    onClearGoalError = analyticsVm::clearGoalError,
                    onClearHistory = analyticsVm::clearScanHistory
                )
            }

            composable(BottomTab.Profile.route) {
                val profileVm: ProfileViewModel = hiltViewModel()
                val profileState by profileVm.uiState.collectAsStateWithLifecycle()
                ProfileScreen(
                    user = user,
                    state = profileState,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = sessionViewModel::setDarkTheme,
                    onToggleReminder = profileVm::toggleReminder,
                    onSaveAvatar = { pickedUri, onDone ->
                        profileVm.saveAvatar(user = user, pickedUriString = pickedUri, onSuccess = onDone)
                    },
                    onRemoveAvatar = { onDone ->
                        profileVm.removeAvatar(user = user, onSuccess = onDone)
                    },
                    onClearAvatarError = profileVm::clearAvatarError,
                    onSaveGoals = { daily, weekly, monthly, plastic, paper, weeklyDivert, onDone ->
                        profileVm.saveGoalTargets(
                            user = user,
                            dailyRaw = daily,
                            weeklyRaw = weekly,
                            monthlyRaw = monthly,
                            plasticRaw = plastic,
                            paperRaw = paper,
                            weeklyDivertRaw = weeklyDivert,
                            onSuccess = onDone
                        )
                    },
                    onResetGoals = { onDone ->
                        profileVm.resetGoalTargets(user = user, onSuccess = onDone)
                    },
                    onClearGoalError = profileVm::clearGoalError,
                    onExportJson = { profileVm.exportJson(user) },
                    onExportCsv = profileVm::exportCsv,
                    onCreateBackup = { profileVm.createBackup(user) },
                    onRestoreBackup = profileVm::restoreBackupUri,
                    onSyncNow = profileVm::triggerSyncNow,
                    onOpenAuth = {
                        sessionViewModel.clearAuthMessages()
                        navController.navigate(EcoRoutes.AUTH)
                    },
                    onLogout = sessionViewModel::logout,
                    onOpenPickups = { navController.navigate(EcoRoutes.pickupsRoute()) },
                    onOpenReports = { navController.navigate(EcoRoutes.REPORTS) },
                    onOpenNotifications = { navController.navigate(EcoRoutes.NOTIFICATIONS) }
                )
            }

            composable(EcoRoutes.AUTH) {
                val (loading, error, info) = authUiState
                AuthScreen(
                    isLoading = loading,
                    errorMessage = error,
                    infoMessage = info,
                    onLogin = { e, p ->
                        sessionViewModel.login(e, p) { navController.popBackStack() }
                    },
                    onRegister = { e, p, n ->
                        sessionViewModel.register(e, p, n) { navController.popBackStack() }
                    },
                    onResetPassword = sessionViewModel::resetPassword,
                    onContinueAsGuest = {
                        sessionViewModel.continueAsGuest { navController.popBackStack() }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = EcoRoutes.PICKUPS,
                arguments = listOf(
                    navArgument("recordId") { type = NavType.StringType; defaultValue = "" },
                    navArgument("category") { type = NavType.StringType; defaultValue = WasteCategory.PLASTIC.name }
                )
            ) { backStack ->
                val opsVm: OperationsViewModel = hiltViewModel()
                val pickups by opsVm.pickups.collectAsStateWithLifecycle()
                val recordId = backStack.arguments?.getString("recordId").orEmpty()
                val catStr = backStack.arguments?.getString("category").orEmpty()
                PickupRequestsScreen(
                    pickups = pickups,
                    initialWasteRecordId = recordId,
                    initialCategory = WasteCategory.fromPersistedString(catStr),
                    onCreatePickup = opsVm::submitPickup,
                    onCancelPickup = opsVm::cancelPickup,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(EcoRoutes.REPORTS) {
                val opsVm: OperationsViewModel = hiltViewModel()
                val reports by opsVm.reports.collectAsStateWithLifecycle()
                CommunityReportsScreen(
                    reports = reports,
                    onSubmitReport = opsVm::submitReport,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(EcoRoutes.NOTIFICATIONS) {
                val opsVm: OperationsViewModel = hiltViewModel()
                val notifications by opsVm.notifications.collectAsStateWithLifecycle()
                NotificationsScreen(
                    notifications = notifications,
                    onMarkRead = opsVm::markNotificationRead,
                    onMarkAllRead = opsVm::markAllNotificationsRead,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
