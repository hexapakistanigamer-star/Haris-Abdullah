package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.security.configureAppCheck
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.DebateScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.HarisMunazraTheme
import com.example.ui.viewmodel.MunazraViewModel
import kotlinx.coroutines.launch

const val ROUTE_ARENA = "arena"
const val ROUTE_DEBATE = "debate"
const val ROUTE_VAULT = "vault"

private data class NavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavItem(
        route = ROUTE_ARENA,
        labelRes = R.string.nav_arena,
        selectedIcon = Icons.Rounded.Balance,
        unselectedIcon = Icons.Outlined.Balance,
        testTag = "nav_arena"
    ),
    NavItem(
        route = ROUTE_DEBATE,
        labelRes = R.string.nav_debate,
        selectedIcon = Icons.Rounded.Forum,
        unselectedIcon = Icons.Outlined.Forum,
        testTag = "nav_debate"
    ),
    NavItem(
        route = ROUTE_VAULT,
        labelRes = R.string.nav_vault,
        selectedIcon = Icons.Rounded.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
        testTag = "nav_vault"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check before rendering Compose UI or creating ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            HarisMunazraTheme {
                val viewModel: MunazraViewModel = viewModel(
                    factory = MunazraViewModel.Factory(application)
                )
                HarisMunazraApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun HarisMunazraApp(viewModel: MunazraViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_ARENA

    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val savedSessions by viewModel.savedSessions.collectAsStateWithLifecycle()
    val bookmarkedMessages by viewModel.bookmarkedMessages.collectAsStateWithLifecycle()
    val vaultSearchQuery by viewModel.vaultSearchQuery.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentRoute == item.route
                            val label = stringResource(item.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(item.testTag)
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentRoute == item.route
                            val label = stringResource(item.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_ARENA,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_ARENA) {
                        ArenaScreen(
                            selectedMode = selectedMode,
                            selectedLanguage = selectedLanguage,
                            topics = viewModel.curatedTopics,
                            onSelectMode = viewModel::setDebateMode,
                            onSelectLanguage = viewModel::setDebateLanguage,
                            onLaunchCustomDebate = { prompt ->
                                viewModel.startNewBlankDebate()
                                viewModel.submitDebateArgument(prompt)
                                navigateToTab(ROUTE_DEBATE)
                            },
                            onLaunchTopic = { topic ->
                                viewModel.launchTopicDebate(topic)
                                navigateToTab(ROUTE_DEBATE)
                            }
                        )
                    }

                    composable(ROUTE_DEBATE) {
                        DebateScreen(
                            messages = messages,
                            aiState = aiState,
                            selectedMode = selectedMode,
                            selectedLanguage = selectedLanguage,
                            onSelectMode = viewModel::setDebateMode,
                            onSelectLanguage = viewModel::setDebateLanguage,
                            onSendArgument = viewModel::submitDebateArgument,
                            onRetry = viewModel::retryLastFailedArgument,
                            onNewDebate = viewModel::startNewBlankDebate,
                            onToggleBookmark = viewModel::toggleBookmark,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }

                    composable(ROUTE_VAULT) {
                        VaultScreen(
                            sessions = savedSessions,
                            bookmarkedMessages = bookmarkedMessages,
                            primarySources = viewModel.primaryCompendium,
                            searchQuery = vaultSearchQuery,
                            onSearchQueryChange = viewModel::updateVaultSearchQuery,
                            onOpenSession = { session ->
                                viewModel.openSavedSession(session)
                                navigateToTab(ROUTE_DEBATE)
                            },
                            onDeleteSession = viewModel::deleteSession,
                            onRemoveBookmark = viewModel::toggleBookmark,
                            onDebateSource = { source ->
                                viewModel.launchSourceDebate(source)
                                navigateToTab(ROUTE_DEBATE)
                            },
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }
                }
            }
        }
    }
}
