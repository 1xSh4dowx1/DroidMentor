package com.example.droidmentor.navigation

import androidx.compose.runtime.Composable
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

/**
 * App navigation graph. Shared file: keep changes small and frequent.
 *
 * TODO(C, next milestone): decide [startDestination] from the "last active chat" (needs the
 *  DataStore owner to be agreed with B). When it exists, the back stack must still be
 *  Title -> Chat History -> Active Chat so that "back" behaves as in Figure 1.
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
            ChatHistoryScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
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
        ) {
            val service = LocalContext.current.appContainer.chatService
            val vm: ActiveChatViewModel = viewModel(factory = ActiveChatViewModel.Factory(service))
            ActiveChatScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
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
