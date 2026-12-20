package com.vaultx.app.feature.shell

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.app.appViewModel
import androidx.compose.ui.Alignment
import com.vaultx.app.core.design.LocalReducedMotion
import com.vaultx.app.core.design.adaptiveContentWidth
import com.vaultx.app.core.design.rememberAdaptiveLayoutSpec
import com.vaultx.app.core.design.VaultHairlineDivider
import com.vaultx.app.core.design.VaultIcons
import com.vaultx.app.core.design.VaultMotion
import com.vaultx.app.core.storage.AppSettings
import com.vaultx.app.core.update.GitHubUpdateParser
import com.vaultx.app.core.update.UpdateUiState
import com.vaultx.app.feature.backup.BackupScreen
import com.vaultx.app.feature.backup.BackupViewModel
import com.vaultx.app.feature.categories.CategoriesScreen
import com.vaultx.app.feature.generator.GeneratorScreen
import com.vaultx.app.feature.home.HomeScreen
import com.vaultx.app.feature.notes.NoteDetailScreen
import com.vaultx.app.feature.notes.NoteEditorScreen
import com.vaultx.app.feature.securitycenter.SecurityScreen
import com.vaultx.app.feature.settings.AboutScreen
import com.vaultx.app.feature.settings.ChangeMasterPasswordScreen
import com.vaultx.app.feature.settings.SettingsScreen
import com.vaultx.app.feature.trash.RecentlyDeletedScreen
import com.vaultx.app.feature.vault.EntryDetailScreen
import com.vaultx.app.feature.vault.EntryEditorScreen
import com.vaultx.app.feature.vault.VaultListScreen
import com.vaultx.app.feature.vault.VaultViewModel

/** Top-level destinations. Routes carry ids only, never secrets. */
enum class TopLevel(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    Home("home", R.string.nav_home, VaultIcons.Home, VaultIcons.HomeFilled),
    Vault("vault", R.string.nav_vault, VaultIcons.LockKeyhole, VaultIcons.LockKeyholeFilled),
    Generate("generate", R.string.nav_generate, VaultIcons.Key, VaultIcons.KeyFilled),
    Security("security", R.string.nav_security, VaultIcons.Security, VaultIcons.SecurityFilled),
    Settings("settings", R.string.nav_settings, VaultIcons.Settings2, VaultIcons.Settings2Filled),
}

private const val EDITOR = "editor?id={id}"
private const val DETAIL = "entry/{id}"
private const val NOTE_EDITOR = "noteEditor?id={id}"
private const val NOTE_DETAIL = "note/{id}"

// Authenticated destinations where the update banner should stay hidden to avoid
// interfering with sensitive security or editing flows.
private val UPDATE_BANNER_EXCLUDED_ROUTES = setOf("changePassword", EDITOR, NOTE_EDITOR)

/** Bottom bar on compact widths, rail from 600dp. Bars hide on secondary pages. */
@Composable
fun MainShell(onVaultWiped: () -> Unit = {}) {
    val context = LocalContext.current
    val app = context.applicationContext as VaultXApplication
    val vm = appViewModel { VaultViewModel(it.vaultService) }
    val entries by vm.entries.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val customCategories by vm.customCategories.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val updateState by app.updateCheckerController.state.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        app.checkForUpdatesOnce()
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                app.checkForUpdatesOnce()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val adaptive = rememberAdaptiveLayoutSpec()
    val expanded = adaptive.useNavigationRail
    val route = backStack?.destination?.route
    val showBars = TopLevel.entries.any { it.route == route }
    val reduced = LocalReducedMotion.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    fun go(item: TopLevel) = nav.navigate(item.route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    fun selected(item: TopLevel) = backStack?.destination?.hierarchy?.any { it.route == item.route } == true
    fun openDetail(id: String) = nav.navigate("entry/$id")
    fun openEditor(id: String? = null) = nav.navigate(if (id == null) "editor" else "editor?id=$id")
    fun openNoteDetail(id: String) = nav.navigate("note/$id")
    fun openNoteEditor(id: String? = null) = nav.navigate(if (id == null) "noteEditor" else "noteEditor?id=$id")

    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    val railItemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (expanded && showBars) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Spacer(Modifier.weight(1f))
                TopLevel.entries.forEach { item ->
                    val isSel = selected(item)
                    NavigationRailItem(
                        selected = isSel,
                        onClick = { go(item) },
                        colors = railItemColors,
                        icon = { Icon(if (isSel) item.selectedIcon else item.icon, contentDescription = null) },
                        label = {
                            Text(
                                stringResource(item.label),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
                Spacer(Modifier.weight(1f))
            }
            VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
        Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!expanded && showBars) {
                    Column {
                        VaultHairlineDivider()
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                        ) {
                            TopLevel.entries.forEach { item ->
                                val isSel = selected(item)
                                NavigationBarItem(
                                    selected = isSel,
                                    onClick = { go(item) },
                                    colors = navItemColors,
                                    icon = {
                                        val iconScale by animateFloatAsState(
                                            targetValue = if (isSel) 1.04f else 1f,
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                                            label = "navIconScale",
                                        )
                                        Icon(
                                            if (isSel) item.selectedIcon else item.icon,
                                            contentDescription = null,
                                            modifier = Modifier.scale(iconScale),
                                        )
                                    },
                                    label = {
                                        Text(
                                            stringResource(item.label),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val availableUpdate = updateState as? UpdateUiState.Available
                val canShowUpdateBanner = route != null && route !in UPDATE_BANNER_EXCLUDED_ROUTES
                if (canShowUpdateBanner && availableUpdate != null) {
                    UpdateNoticeBanner(
                        release = availableUpdate.release,
                        onViewUpdate = {
                            val url = availableUpdate.release.htmlUrl
                            if (GitHubUpdateParser.isValidOfficialReleaseUrl(url, expectedTagName = availableUpdate.release.tagName)) {
                                app.skipNextAutoLock = true
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } catch (_: ActivityNotFoundException) {
                                    app.skipNextAutoLock = false
                                }
                            }
                        },
                        onDismiss = { app.updateCheckerController.dismissCurrent() },
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = nav,
                        startDestination = TopLevel.Home.route,
                        modifier = Modifier
                            .fillMaxHeight()
                            .adaptiveContentWidth(adaptive.contentMaxWidth),
                enterTransition = {
                    val isTab = TopLevel.entries.any { it.route == targetState.destination.route } &&
                        TopLevel.entries.any { it.route == initialState.destination.route }
                    if (isTab) VaultMotion.tabEnter(reduced) else VaultMotion.navEnter(reduced, isRtl)
                },
                exitTransition = {
                    val isTab = TopLevel.entries.any { it.route == targetState.destination.route } &&
                        TopLevel.entries.any { it.route == initialState.destination.route }
                    if (isTab) VaultMotion.tabExit(reduced) else VaultMotion.navExit(reduced, isRtl)
                },
                popEnterTransition = { VaultMotion.navPopEnter(reduced, isRtl) },
                popExitTransition = { VaultMotion.navPopExit(reduced, isRtl) },
            ) {
                composable(TopLevel.Home.route) {
                    HomeScreen(
                        profile = profile,
                        entries = entries,
                        notes = notes,
                        customCategories = customCategories,
                        settings = settings,
                        onSearch = { go(TopLevel.Vault) },
                        onAdd = { openEditor() },
                        onGenerate = { go(TopLevel.Generate) },
                        onBackup = { nav.navigate("backup") },
                        onOpenSecurity = { go(TopLevel.Security) },
                        onOpenVault = { go(TopLevel.Vault) },
                        onOpen = ::openDetail,
                        onOpenSettings = { go(TopLevel.Settings) },
                    )
                }
                composable(TopLevel.Vault.route) {
                    VaultListScreen(
                        entries = entries,
                        notes = notes,
                        customCategories = customCategories,
                        onOpen = ::openDetail,
                        onAdd = { openEditor() },
                        onOpenNote = ::openNoteDetail,
                        onAddNote = { openNoteEditor() },
                    )
                }
                composable(TopLevel.Generate.route) {
                    GeneratorScreen(onSaveToVault = { pw -> vm.handoffPassword = pw; openEditor() })
                }
                composable(TopLevel.Security.route) {
                    SecurityScreen(entries, onOpen = ::openDetail)
                }
                composable(TopLevel.Settings.route) {
                    SettingsScreen(
                        onOpenBackup = { nav.navigate("backup") },
                        onOpenCategories = { nav.navigate("categories") },
                        onOpenTrash = { nav.navigate("trash") },
                        onOpenChangePassword = { nav.navigate("changePassword") },
                        onOpenAbout = { nav.navigate("about") },
                        onLockNow = vm::lock,
                        onVaultWiped = onVaultWiped,
                        profileName = profile?.let { "${it.firstName} ${it.surname}".trim() },
                    )
                }
                composable("backup") {
                    BackupScreen(
                        appViewModel { BackupViewModel(it.vaultService, it.preferences) },
                        onBack = { nav.popBackStack() },
                    )
                }
                composable("categories") {
                    CategoriesScreen(vm, onBack = { nav.popBackStack() })
                }
                composable("trash") {
                    RecentlyDeletedScreen(vm, onBack = { nav.popBackStack() })
                }
                composable("changePassword") {
                    ChangeMasterPasswordScreen(onBack = { nav.popBackStack() })
                }
                composable("about") {
                    AboutScreen(onBack = { nav.popBackStack() })
                }
                composable(DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                    EntryDetailScreen(
                        vm,
                        e.arguments?.getString("id").orEmpty(),
                        onEdit = { openEditor(e.arguments?.getString("id")) },
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(EDITOR, arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                    EntryEditorScreen(
                        vm,
                        e.arguments?.getString("id"),
                        onDone = { nav.popBackStack() },
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(NOTE_DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                    NoteDetailScreen(
                        vm,
                        e.arguments?.getString("id").orEmpty(),
                        onEdit = { openNoteEditor(e.arguments?.getString("id")) },
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(NOTE_EDITOR, arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                    NoteEditorScreen(
                        vm,
                        e.arguments?.getString("id"),
                        onDone = { nav.popBackStack() },
                        onBack = { nav.popBackStack() },
                    )
                }
                }
            }
            }
        }
    }
}
