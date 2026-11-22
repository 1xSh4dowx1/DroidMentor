package com.example.droidmentor.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.droidmentor.container.appContainer
import com.example.droidmentor.ui.aboutScreen.AboutScreen
import com.example.droidmentor.ui.activeChatScreen.ActiveChatScreen
import com.example.droidmentor.ui.activeChatScreen.ActiveChatViewModel
import com.example.droidmentor.ui.chatHistoryScreen.ChatHistoryScreen
import com.example.droidmentor.ui.chatHistoryScreen.ChatHistoryViewModel
import com.example.droidmentor.ui.settingsScreen.SettingsScreen
import com.example.droidmentor.ui.settingsScreen.SettingsViewModel
import com.example.droidmentor.ui.titleScreen.TitleScreen
import kotlinx.coroutines.launch

/**
 * App navigation graph. Shared file: keep changes small and frequent.
 *
 * [startDestination] is chosen by [AppRoot]. When the app reopens straight into a conversation
 * there is no Chat History or Title below it, so "back" uses [backOr] to go to the screen that
 * Figure 1 shows next: Active Chat -> Chat History -> Title.
 */
@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = Routes.TITLE,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        composable(Routes.TITLE) {
            TitleScreen(
                onChatHistory = { navController.navigate(Routes.CHAT_HISTORY) },
                onSettings = { navController.navigate(Routes.SETTINGS) },
                onAbout = { navController.navigate(Routes.ABOUT) },
            )
        }

        composable(Routes.CHAT_HISTORY) {
            val repository = LocalContext.current.appContainer.conversationRepository
            val vm: ChatHistoryViewModel = viewModel(factory = ChatHistoryViewModel.Factory(repository))
            BackHandler { navController.backOr(Routes.TITLE) }
            ChatHistoryScreen(
                viewModel = vm,
                onBack = { navController.backOr(Routes.TITLE) },
                onNewChat = { navController.navigate(Routes.activeChat()) },
                onOpenChat = { chatId -> navController.navigate(Routes.activeChat(chatId)) },
            )
        }

        composable(
            route = Routes.ACTIVE_CHAT_PATTERN,
            arguments = listOf(
                navArgument(Routes.ARG_CHAT_ID) {
                    type = NavType.LongType
                    defaultValue = Routes.NEW_CHAT_ID
                },
            ),
        ) { entry ->
            val container = LocalContext.current.appContainer
            val vm: ActiveChatViewModel = viewModel(factory = ActiveChatViewModel.Factory(container.chatService))
            val chatId = entry.arguments?.getLong(Routes.ARG_CHAT_ID) ?: Routes.NEW_CHAT_ID
            val scope = rememberCoroutineScope()
            var leaving by remember { mutableStateOf(false) }

            // Remember which conversation is open, so the app can reopen it after being closed.
            // (A new conversation has no id yet: the chat code saves it once it creates it.)
            LaunchedEffect(chatId) {
                container.lastChatStore.setLastChatId(chatId.takeIf { it != Routes.NEW_CHAT_ID })
            }

            // Leaving the conversation (back arrow or system back) forgets it, then goes back.
            val leaveChat = {
                if (!leaving) {
                    leaving = true
                    scope.launch {
                        container.lastChatStore.setLastChatId(null)
                        navController.backOr(Routes.CHAT_HISTORY)
                    }
                }
                Unit
            }
            BackHandler(onBack = leaveChat)
            ActiveChatScreen(
                viewModel = vm,
                onBack = leaveChat,
            )
        }

        composable(Routes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.SETTINGS) {
            val repository = LocalContext.current.appContainer.settingsRepository
            val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(repository))
            SettingsScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

/**
 * Goes back, or, when this is the first screen of the app (it was opened straight from launch),
 * goes to [parent] instead of closing the app.
 */
private fun NavHostController.backOr(parent: String) {
    if (previousBackStackEntry != null) {
        popBackStack()
    } else {
        navigate(parent) { popUpTo(graph.id) { inclusive = true } }
    }
}
