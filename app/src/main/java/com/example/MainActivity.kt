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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.CloudRegion
import com.example.data.CloudRigRepository
import com.example.ui.components.CreateCloudPhoneSheet
import com.example.ui.screens.ActivityLogsAndSettingsScreen
import com.example.ui.screens.CloudConsoleScreen
import com.example.ui.screens.FleetDashboardScreen
import com.example.ui.screens.MacroStudioScreen
import com.example.ui.theme.CloudRigTheme
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.CloudRigViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_FLEET = "fleet"
private const val ROUTE_MACROS = "macros"
private const val ROUTE_LOGS = "logs"
private const val ROUTE_CONSOLE = "console/{phoneId}"

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val topTabs = listOf(
    TopTab(ROUTE_FLEET, "เครื่องคลาวด์", Icons.Filled.Devices, Icons.Outlined.Devices),
    TopTab(ROUTE_MACROS, "มาโคร 24/7", Icons.Filled.Bolt, Icons.Outlined.Bolt),
    TopTab(ROUTE_LOGS, "บันทึก & ตั้งค่า", Icons.Filled.History, Icons.Outlined.History),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CloudRigTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            CloudRigMainShell(
                currentUserId = user.uid,
                user = user,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudRigMainShell(
    currentUserId: String,
    user: FirebaseUser,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CloudRigViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CloudRigViewModel(
                    repository = CloudRigRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = user.displayName ?: "CloudRig Operator",
                )
            }
        }
    )

    val phonesState by viewModel.phonesState.collectAsStateWithLifecycle()
    val macrosState by viewModel.macrosState.collectAsStateWithLifecycle()
    val logsState by viewModel.logsState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val liveTickSeconds by viewModel.liveTickSeconds.collectAsStateWithLifecycle()
    val selectedPhoneIds by viewModel.selectedPhoneIds.collectAsStateWithLifecycle()
    val isBatchMode by viewModel.isBatchMode.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_FLEET
    val isConsoleRoute = currentRoute.startsWith("console/")

    var showCreatePhoneSheet by remember { mutableStateOf(false) }
    var showCreateMacroDialog by remember { mutableStateOf(false) }

    val phonesList = (phonesState as? UiState.Success)?.data.orEmpty()
    val macrosList = (macrosState as? UiState.Success)?.data.orEmpty()
    val userProfile = (profileState as? UiState.Success)?.data

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!isConsoleRoute) {
                    TopAppBar(
                        title = {
                            val titleText = when (currentRoute) {
                                ROUTE_MACROS -> "Automation & Macro 24/7"
                                ROUTE_LOGS -> "ประวัติฟาร์ม & ตั้งค่า"
                                else -> "CloudRig Console"
                            }
                            Text(titleText, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianSurface),
                        modifier = Modifier.statusBarsPadding(),
                    )
                }
            },
            bottomBar = {
                if (!useRail && !isConsoleRoute) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = CyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == ROUTE_FLEET) {
                    ExtendedFloatingActionButton(
                        onClick = { showCreatePhoneSheet = true },
                        containerColor = ElectricCyan,
                        contentColor = ObsidianBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("fab_add_cloud_phone"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(" เพิ่ม Cloud Phone", style = MaterialTheme.typography.labelLarge)
                    }
                } else if (currentRoute == ROUTE_MACROS) {
                    ExtendedFloatingActionButton(
                        onClick = { showCreateMacroDialog = true },
                        containerColor = ElectricCyan,
                        contentColor = ObsidianBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("fab_add_macro"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(" สร้างมาโคร", style = MaterialTheme.typography.labelLarge)
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && !isConsoleRoute) {
                    NavigationRail(containerColor = ObsidianSurface) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = CyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_FLEET,
                    ) {
                        composable(ROUTE_FLEET) {
                            FleetDashboardScreen(
                                phonesState = phonesState,
                                liveTickSeconds = liveTickSeconds,
                                isBatchMode = isBatchMode,
                                selectedPhoneIds = selectedPhoneIds,
                                formatUptime = viewModel::formatUptime,
                                onToggleBatchMode = viewModel::toggleBatchMode,
                                onTogglePhoneSelection = viewModel::togglePhoneSelection,
                                onSelectAllPhones = viewModel::selectAllPhones,
                                onBatchStatusChange = viewModel::batchUpdateStatus,
                                onOpenCreateSheet = { showCreatePhoneSheet = true },
                                onOpenConsole = { phone ->
                                    navController.navigate("console/${phone.id}")
                                },
                                onChangeStatus = { phone, status ->
                                    viewModel.setPhoneStatus(phone, status)
                                },
                            )
                        }

                        composable(ROUTE_MACROS) {
                            MacroStudioScreen(
                                macrosState = macrosState,
                                phones = phonesList,
                                showCreateDialog = showCreateMacroDialog,
                                onDismissCreateDialog = { showCreateMacroDialog = false },
                                onOpenCreateDialog = { showCreateMacroDialog = true },
                                onCreateMacro = viewModel::createMacro,
                                onToggleMacro = viewModel::toggleMacro,
                                onExecuteMacro = { macro -> viewModel.executeMacro(macro, phonesList) },
                                onDeleteMacro = viewModel::deleteMacro,
                            )
                        }

                        composable(ROUTE_LOGS) {
                            ActivityLogsAndSettingsScreen(
                                logsState = logsState,
                                profileState = profileState,
                                phones = phonesList,
                                userEmail = user.email,
                                onAddLootMilestone = viewModel::addLootMilestoneLog,
                                onUpdatePreferences = viewModel::updatePreferences,
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                },
                            )
                        }

                        composable(
                            route = ROUTE_CONSOLE,
                            arguments = listOf(navArgument("phoneId") { type = NavType.StringType }),
                        ) { entry ->
                            val phoneId = entry.arguments?.getString("phoneId").orEmpty()
                            val phone = phonesList.firstOrNull { it.id == phoneId }
                            if (phone == null) {
                                LaunchedEffect(phoneId) {
                                    navController.popBackStack()
                                }
                            } else {
                                CloudConsoleScreen(
                                    phone = phone,
                                    macros = macrosList,
                                    uptimeText = viewModel.formatUptime(
                                        phone.totalUptimeMinutes,
                                        phone.status == com.example.data.PhoneStatus.RUNNING.id,
                                        liveTickSeconds,
                                    ),
                                    onBack = { navController.popBackStack() },
                                    onStatusChange = { status -> viewModel.setPhoneStatus(phone, status) },
                                    onTriggerAction = { actionLabel, cat ->
                                        viewModel.triggerConsoleAction(phone, actionLabel, cat)
                                    },
                                    onSaveConfig = { name, game, genre, tier, region, mode, res, fps, eco, autoRestart, antiAfk, macroName ->
                                        viewModel.updatePhoneConfiguration(
                                            phoneId = phone.id,
                                            name = name,
                                            gameTitle = game,
                                            gameGenre = genre,
                                            tier = tier,
                                            region = region,
                                            farmMode = mode,
                                            resolution = res,
                                            fpsLimit = fps,
                                            ecoMode = eco,
                                            autoRestart = autoRestart,
                                            antiAfkIntervalSec = antiAfk,
                                            activeMacroName = macroName,
                                        )
                                    },
                                    onDeletePhone = {
                                        viewModel.deleteCloudPhone(phone) {
                                            navController.popBackStack()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePhoneSheet) {
        CreateCloudPhoneSheet(
            defaultRegion = CloudRegion.fromCode(userProfile?.preferredRegion ?: CloudRegion.TH_1.code),
            defaultEcoMode = userProfile?.ecoAfkDefault ?: true,
            defaultAutoRestart = userProfile?.autoReconnectDefault ?: true,
            nextNodeNumber = phonesList.size + 1,
            onDismiss = { showCreatePhoneSheet = false },
            onCreate = viewModel::createCloudPhone,
        )
    }
}
