package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOutUser
import com.example.data.model.AppStatus
import com.example.data.model.UiState
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.UserPreferencesStore
import com.example.data.preferences.UserSettings
import com.example.data.repository.StoreRepository
import com.example.i18n.LocalLanguage
import com.example.i18n.LocalStrings
import com.example.i18n.stringsFor
import com.example.ui.components.StoreTopBar
import com.example.ui.navigation.StoreRoutes
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AppDetailScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ContactScreen
import com.example.ui.screens.DeveloperPortalScreen
import com.example.ui.screens.DeveloperProfileScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalPoliciesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SafetyGuideScreen
import com.example.ui.screens.SubmitOrEditAppScreen
import com.example.ui.theme.AayushAppStoreTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AppDetailViewModel
import com.example.ui.viewmodel.DeveloperProfileViewModel
import com.example.ui.viewmodel.MainStoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefsStore = UserPreferencesStore(applicationContext)
        setContent {
            val settings by prefsStore.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
            val scope = rememberCoroutineScope()
            val useDevanagari = settings.language == AppLanguage.HINDI || settings.language == AppLanguage.MARATHI

            CompositionLocalProvider(
                LocalStrings provides stringsFor(settings.language),
                LocalLanguage provides settings.language
            ) {
                AayushAppStoreTheme(darkTheme = settings.darkTheme, isHindi = useDevanagari) {
                    AppRoot(
                        settings = settings,
                        onSelectLanguage = { lang ->
                            scope.launch { prefsStore.setLanguage(lang) }
                        },
                        onToggleTheme = {
                            scope.launch { prefsStore.setDarkTheme(!settings.darkTheme) }
                        },
                        onSetDarkTheme = { dark ->
                            scope.launch { prefsStore.setDarkTheme(dark) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppRoot(
    settings: UserSettings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleTheme: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            language = settings.language,
            darkTheme = settings.darkTheme,
            onSelectLanguage = onSelectLanguage,
            onToggleTheme = onToggleTheme,
            onAuthSuccess = {}
        )
    } else {
        key(user.uid) {
            AuthenticatedStoreShell(
                firebaseUser = user,
                settings = settings,
                onSelectLanguage = onSelectLanguage,
                onToggleTheme = onToggleTheme,
                onSetDarkTheme = onSetDarkTheme
            )
        }
    }
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun AuthenticatedStoreShell(
    firebaseUser: FirebaseUser,
    settings: UserSettings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleTheme: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current

    val viewModel: MainStoreViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as Application
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MainStoreViewModel(StoreRepository(db), firebaseUser.uid, firebaseUser)
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val approvedAppsState by viewModel.approvedApps.collectAsStateWithLifecycle()
    val categories by viewModel.activeCategories.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val recentViews by viewModel.recentViews.collectAsStateWithLifecycle()
    val developerProfileState by viewModel.developerProfile.collectAsStateWithLifecycle()
    val developerAppsState by viewModel.developerApps.collectAsStateWithLifecycle()
    val userReports by viewModel.userReports.collectAsStateWithLifecycle()
    val userDownloads by viewModel.userDownloads.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val exploreApps by viewModel.filteredExploreApps.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val favoriteIds = remember(favorites) { favorites.map { it.appId }.toSet() }
    val currentUserProfile = (userProfileState as? UiState.Success)?.data
    val isSuspended = currentUserProfile?.suspended == true

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: StoreRoutes.HOME

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val topTabs = remember(strings) {
        listOf(
            BottomNavTab(StoreRoutes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
            BottomNavTab(StoreRoutes.EXPLORE, strings.navExplore, Icons.Filled.Explore, Icons.Outlined.Explore),
            BottomNavTab(StoreRoutes.FAVORITES, strings.navFavorites, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
            BottomNavTab(StoreRoutes.DEVELOPER_PORTAL, strings.navDeveloper, Icons.Filled.Code, Icons.Outlined.Code),
            BottomNavTab(StoreRoutes.PROFILE, strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    val isTopTab = topTabs.any { it.route == currentRoute }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                StoreTopBar(
                    title = when {
                        currentRoute.startsWith("app_detail") -> strings.aboutApp
                        currentRoute.startsWith("developer_profile") -> strings.developerPortal
                        currentRoute == StoreRoutes.SUBMIT_APP -> strings.submitNewApp
                        currentRoute.startsWith("edit_app") -> strings.editAppListing
                        currentRoute == StoreRoutes.ADMIN -> strings.adminPanelTitle
                        currentRoute == StoreRoutes.ABOUT -> strings.aboutStoreTitle
                        currentRoute == StoreRoutes.SAFETY_GUIDE -> strings.safetyGuideTitle
                        currentRoute == StoreRoutes.LEGAL -> strings.termsTitle
                        currentRoute == StoreRoutes.CONTACT -> strings.contactTitle
                        else -> strings.appName
                    },
                    language = settings.language,
                    darkTheme = settings.darkTheme,
                    onSelectLanguage = onSelectLanguage,
                    onToggleTheme = onToggleTheme,
                    onBack = if (!isTopTab) {
                        { navController.popBackStack() }
                    } else null
                )
            },
            bottomBar = {
                if (!useRail && isTopTab) {
                    NavigationBar {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && isTopTab) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = StoreRoutes.HOME,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    composable(StoreRoutes.HOME) {
                        HomeScreen(
                            appsState = approvedAppsState,
                            categories = categories,
                            favoriteIds = favoriteIds,
                            recentViews = recentViews,
                            onOpenSearch = { navigateTopTab(StoreRoutes.EXPLORE) },
                            onSelectCategory = { slug ->
                                viewModel.setCategoryFilter(slug)
                                navigateTopTab(StoreRoutes.EXPLORE)
                            },
                            onOpenApp = { appId -> navController.navigate(StoreRoutes.appDetail(appId)) },
                            onToggleFavorite = { app, isFav -> viewModel.toggleFavorite(app, isFav) },
                            onOpenDeveloperPortal = { navigateTopTab(StoreRoutes.DEVELOPER_PORTAL) },
                            onOpenAbout = { navController.navigate(StoreRoutes.ABOUT) },
                            onOpenSafety = { navController.navigate(StoreRoutes.SAFETY_GUIDE) },
                            onOpenLegal = { navController.navigate(StoreRoutes.LEGAL) },
                            onOpenContact = { navController.navigate(StoreRoutes.CONTACT) }
                        )
                    }

                    composable(StoreRoutes.EXPLORE) {
                        ExploreScreen(
                            apps = exploreApps,
                            categories = categories,
                            filterState = filterState,
                            favoriteIds = favoriteIds,
                            onQueryChange = viewModel::setSearchQuery,
                            onCategorySelect = viewModel::setCategoryFilter,
                            onSortSelect = viewModel::setSort,
                            onSizeSelect = viewModel::setSizeFilter,
                            onLoadMore = viewModel::loadMoreExplore,
                            onOpenApp = { appId -> navController.navigate(StoreRoutes.appDetail(appId)) },
                            onToggleFavorite = { app, isFav -> viewModel.toggleFavorite(app, isFav) }
                        )
                    }

                    composable(StoreRoutes.FAVORITES) {
                        FavoritesScreen(
                            favorites = favorites,
                            onOpenApp = { appId -> navController.navigate(StoreRoutes.appDetail(appId)) }
                        )
                    }

                    composable(StoreRoutes.DEVELOPER_PORTAL) {
                        DeveloperPortalScreen(
                            developerState = developerProfileState,
                            developerAppsState = developerAppsState,
                            isSuspended = isSuspended,
                            onRegisterDeveloper = viewModel::registerDeveloper,
                            onUpdateDeveloper = viewModel::updateDeveloperProfile,
                            onOpenSubmitApp = { navController.navigate(StoreRoutes.SUBMIT_APP) },
                            onOpenEditApp = { appId -> navController.navigate(StoreRoutes.editApp(appId)) },
                            onOpenAppDetail = { appId -> navController.navigate(StoreRoutes.appDetail(appId)) },
                            onArchiveApp = viewModel::archiveApp,
                            onDeleteApp = viewModel::deleteApp,
                            onShowMessage = viewModel::showToast
                        )
                    }

                    composable(StoreRoutes.SUBMIT_APP) {
                        val dev = (developerProfileState as? UiState.Success)?.data
                        if (dev != null) {
                            SubmitOrEditAppScreen(
                                existingApp = null,
                                categories = categories,
                                onSubmit = { form, onDone ->
                                    viewModel.submitNewApp(dev, form) { res ->
                                        onDone(res.map { })
                                    }
                                },
                                onDoneNavigateBack = { navController.popBackStack() },
                                onShowMessage = viewModel::showToast
                            )
                        }
                    }

                    composable(
                        route = StoreRoutes.EDIT_APP,
                        arguments = listOf(navArgument("appId") { type = NavType.StringType })
                    ) { entry ->
                        val appId = entry.arguments?.getString("appId").orEmpty()
                        val dev = (developerProfileState as? UiState.Success)?.data
                        val devApps = (developerAppsState as? UiState.Success)?.data ?: emptyList()
                        val existing = devApps.firstOrNull { it.id == appId }
                        if (dev != null && existing != null) {
                            SubmitOrEditAppScreen(
                                existingApp = existing,
                                categories = categories,
                                onSubmit = { form, onDone ->
                                    val versionChanged = form.versionCode.toLong() != existing.versionCode ||
                                        form.versionName != existing.versionName
                                    viewModel.updateAppListing(appId, dev, form, versionChanged, onDone)
                                },
                                onDoneNavigateBack = { navController.popBackStack() },
                                onShowMessage = viewModel::showToast
                            )
                        }
                    }

                    composable(StoreRoutes.PROFILE) {
                        ProfileScreen(
                            profileState = userProfileState,
                            isAdmin = isAdmin,
                            isEmailVerified = firebaseUser.isEmailVerified,
                            language = settings.language,
                            darkTheme = settings.darkTheme,
                            downloads = userDownloads,
                            reports = userReports,
                            onSetLanguage = onSelectLanguage,
                            onSetDarkTheme = onSetDarkTheme,
                            onSaveProfile = { uname, dname, bio, onDone ->
                                viewModel.updateUserProfile(
                                    username = uname,
                                    displayName = dname,
                                    bio = bio,
                                    languagePref = settings.language.code,
                                    themePref = if (settings.darkTheme) "dark" else "light",
                                    onComplete = onDone
                                )
                            },
                            onOpenAdminPanel = {
                                if (isAdmin) navController.navigate(StoreRoutes.ADMIN)
                            },
                            onOpenAbout = { navController.navigate(StoreRoutes.ABOUT) },
                            onOpenSafety = { navController.navigate(StoreRoutes.SAFETY_GUIDE) },
                            onOpenLegal = { navController.navigate(StoreRoutes.LEGAL) },
                            onOpenContact = { navController.navigate(StoreRoutes.CONTACT) },
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            },
                            onDeleteAccount = {
                                viewModel.deleteAccount(
                                    onSuccess = { signOutUser(credentialManager, scope) },
                                    onError = viewModel::showToast
                                )
                            },
                            onShowMessage = viewModel::showToast
                        )
                    }

                    composable(StoreRoutes.ADMIN) {
                        if (isAdmin) {
                            val adminVm: AdminViewModel = viewModel(
                                key = "admin_${firebaseUser.uid}",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY]) as Application
                                        val dbId = app.getString(R.string.firestore_database_id)
                                        val db = FirebaseFirestore.getInstance(dbId)
                                        AdminViewModel(
                                            StoreRepository(db),
                                            firebaseUser.uid,
                                            firebaseUser.email ?: StoreRepository.BOOTSTRAP_ADMIN_EMAIL
                                        )
                                    }
                                }
                            )
                            val adminApps by adminVm.allApps.collectAsStateWithLifecycle()
                            val adminReports by adminVm.allReports.collectAsStateWithLifecycle()
                            val adminUsers by adminVm.allUsers.collectAsStateWithLifecycle()
                            val adminDevs by adminVm.allDevelopers.collectAsStateWithLifecycle()
                            val adminDownloads by adminVm.allDownloads.collectAsStateWithLifecycle()
                            val adminLogs by adminVm.moderationLogs.collectAsStateWithLifecycle()

                            AdminPanelScreen(
                                appsState = adminApps,
                                reports = adminReports,
                                users = adminUsers,
                                developers = adminDevs,
                                downloads = adminDownloads,
                                logs = adminLogs,
                                categories = categories,
                                onModerateApp = adminVm::moderateApp,
                                onToggleHighlights = adminVm::toggleHighlights,
                                onToggleUserSuspended = adminVm::toggleUserSuspended,
                                onToggleDeveloperVerified = adminVm::toggleDeveloperVerified,
                                onUpdateReport = adminVm::updateReport,
                                onSaveCategory = adminVm::saveCategory,
                                onShowMessage = viewModel::showToast
                            )
                        }
                    }

                    composable(
                        route = StoreRoutes.APP_DETAIL,
                        arguments = listOf(navArgument("appId") { type = NavType.StringType })
                    ) { entry ->
                        val appId = entry.arguments?.getString("appId").orEmpty()
                        val detailVm: AppDetailViewModel = viewModel(
                            key = "detail_${firebaseUser.uid}_$appId",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) as Application
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(dbId)
                                    AppDetailViewModel(StoreRepository(db), appId, firebaseUser.uid)
                                }
                            }
                        )
                        val appState by detailVm.appState.collectAsStateWithLifecycle()
                        val reviews by detailVm.reviews.collectAsStateWithLifecycle()
                        val versions by detailVm.versions.collectAsStateWithLifecycle()

                        AppDetailScreen(
                            appState = appState,
                            reviews = reviews,
                            versions = versions,
                            currentUserId = firebaseUser.uid,
                            currentUserProfile = currentUserProfile,
                            isFavorite = appId in favoriteIds,
                            onLoadedRecentView = detailVm::onAppLoadedForRecentView,
                            onOpenDeveloperProfile = { devId ->
                                navController.navigate(StoreRoutes.developerProfile(devId))
                            },
                            onToggleFavorite = { app ->
                                viewModel.toggleFavorite(app, app.id in favoriteIds)
                            },
                            onRecordDownloadAndOpen = detailVm::recordDownloadAndOpen,
                            onSubmitReview = { app, rating, comment, onDone ->
                                detailVm.submitReview(currentUserProfile, app, rating, comment, onDone)
                            },
                            onDeleteMyReview = detailVm::deleteMyReview,
                            onReportReview = { reviewUid, reporterName, onDone ->
                                detailVm.reportReview(reviewUid, reporterName, "Inappropriate review", onDone)
                            },
                            onSubmitAppReport = { app, reason, details, onDone ->
                                viewModel.submitContactOrReport(
                                    reporterName = currentUserProfile?.displayName ?: firebaseUser.displayName ?: "User",
                                    targetType = "app",
                                    targetId = app.id,
                                    targetTitle = app.name,
                                    reason = reason,
                                    details = details,
                                    onComplete = onDone
                                )
                            },
                            onShowMessage = viewModel::showToast
                        )
                    }

                    composable(
                        route = StoreRoutes.DEVELOPER_PROFILE,
                        arguments = listOf(navArgument("developerId") { type = NavType.StringType })
                    ) { entry ->
                        val devId = entry.arguments?.getString("developerId").orEmpty()
                        val devVm: DeveloperProfileViewModel = viewModel(
                            key = "dev_${firebaseUser.uid}_$devId",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) as Application
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(dbId)
                                    DeveloperProfileViewModel(StoreRepository(db), devId)
                                }
                            }
                        )
                        val devState by devVm.developerState.collectAsStateWithLifecycle()
                        val allApproved = (approvedAppsState as? UiState.Success)?.data ?: emptyList()
                        val devApps = allApproved.filter { it.developerId == devId }

                        DeveloperProfileScreen(
                            developerState = devState,
                            developerApprovedApps = devApps,
                            favoriteIds = favoriteIds,
                            onOpenApp = { appId -> navController.navigate(StoreRoutes.appDetail(appId)) },
                            onToggleFavorite = { app, isFav -> viewModel.toggleFavorite(app, isFav) }
                        )
                    }

                    composable(StoreRoutes.ABOUT) {
                        AboutScreen()
                    }

                    composable(StoreRoutes.SAFETY_GUIDE) {
                        SafetyGuideScreen()
                    }

                    composable(StoreRoutes.LEGAL) {
                        LegalPoliciesScreen()
                    }

                    composable(StoreRoutes.CONTACT) {
                        ContactScreen(
                            reporterName = currentUserProfile?.displayName ?: firebaseUser.displayName ?: "User",
                            onSendContact = { subject, message, onDone ->
                                viewModel.submitContactOrReport(
                                    reporterName = currentUserProfile?.displayName ?: firebaseUser.displayName ?: "User",
                                    targetType = "contact",
                                    targetId = "aayush_app_store",
                                    targetTitle = "Contact Inquiry",
                                    reason = subject,
                                    details = message,
                                    onComplete = onDone
                                )
                            },
                            onShowMessage = viewModel::showToast
                        )
                    }
                }
            }
        }
    }
}
