package com.vaultx.app.feature.shell

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.vaultx.app.core.storage.AppSettings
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

/** Top-level destinations (spec 24). Routes carry ids only, never secrets. */
enum class TopLevel(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    Home("home", R.string.nav_home, Icons.Filled.Home),
    Vault("vault", R.string.nav_vault, Icons.Filled.Lock),
    Generate("generate", R.string.nav_generate, Icons.Filled.Refresh),
    Security("security", R.string.nav_security, Icons.Filled.CheckCircle),
    Settings("settings", R.string.nav_settings, Icons.Filled.Settings),
}

private const val EDITOR = "editor?id={id}"
private const val DETAIL = "entry/{id}"
private const val NOTE_EDITOR = "noteEditor?id={id}"
private const val NOTE_DETAIL = "note/{id}"

/** Bottom bar on compact widths, rail from 600dp (spec 5.3). Bars hide on secondary pages. */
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

    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val expanded = LocalConfiguration.current.screenWidthDp >= 600
    val route = backStack?.destination?.route
    val showBars = TopLevel.entries.any { it.route == route }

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

    Row(Modifier.fillMaxSize()) {
        if (expanded && showBars) {
            NavigationRail {
                Spacer(Modifier.weight(1f))
                TopLevel.entries.forEach { item ->
                    NavigationRailItem(
                        selected(item),
                        { go(item) },
                        icon = { Icon(item.icon, null) },
                        label = { Text(stringResource(item.label)) },
                    )
                }
                Spacer(Modifier.weight(1f))
            }
        }
        Scaffold(
            modifier = Modifier.weight(1f),
            bottomBar = {
                if (!expanded && showBars) {
                    NavigationBar {
                        TopLevel.entries.forEach { item ->
                            NavigationBarItem(
                                selected(item),
                                { go(item) },
                                icon = { Icon(item.icon, null) },
                                label = { Text(stringResource(item.label), maxLines = 1) },
                            )
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(nav, startDestination = TopLevel.Home.route, modifier = Modifier.padding(padding)) {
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
                        onOpen = ::openDetail,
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
