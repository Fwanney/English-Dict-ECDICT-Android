package com.ecdict.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.ecdict.app.ui.screen.bookmark.BookmarkCollectionScreen
import com.ecdict.app.ui.screen.bookmark.BookmarkScreen
import com.ecdict.app.ui.screen.categories.CategoriesScreen
import com.ecdict.app.ui.screen.categories.CategoryWordsScreen
import com.ecdict.app.ui.screen.detail.DetailScreen
import com.ecdict.app.ui.screen.history.HistoryScreen
import com.ecdict.app.ui.screen.home.HomeScreen
import com.ecdict.app.ui.screen.search.SearchScreen
import com.ecdict.app.ui.screen.settings.SettingsScreen

@Composable
fun AppNavigation(
    navController: NavHostController,
    onWordClick: (String) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HomeScreen(onWordClick = onWordClick)
        }
        composable(Screen.Search.route) {
            SearchScreen(onWordClick = onWordClick)
        }
        composable(
            route = Screen.Detail.route,
            arguments = listOf(navArgument("word") { type = NavType.StringType })
        ) {
            DetailScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Categories.route) {
            CategoriesScreen(onTagClick = { tag ->
                navController.navigate(Screen.CategoryWords.createRoute(tag))
            })
        }
        composable(
            route = Screen.CategoryWords.route,
            arguments = listOf(navArgument("tag") { type = NavType.StringType })
        ) {
            CategoryWordsScreen(
                onWordClick = onWordClick,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.History.route) {
            HistoryScreen(onWordClick = onWordClick)
        }
        composable(Screen.Bookmarks.route) {
            BookmarkScreen(
                onCollectionClick = { collectionId ->
                    navController.navigate(Screen.BookmarkCollection.createRoute(collectionId))
                }
            )
        }
        composable(
            route = Screen.BookmarkCollection.route,
            arguments = listOf(navArgument("collectionId") { type = NavType.StringType })
        ) {
            BookmarkCollectionScreen(
                onWordClick = onWordClick,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen()
        }
    }
}
