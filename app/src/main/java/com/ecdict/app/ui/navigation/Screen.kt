package com.ecdict.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String) {
    object Home : Screen("home", "首页")
    object Search : Screen("search", "搜索")
    object Detail : Screen("detail/{word}", "单词详情") {
        fun createRoute(word: String) = "detail/$word"
    }
    object CategoryWords : Screen("category/{tag}", "分类单词") {
        fun createRoute(tag: String) = "category/$tag"
    }
    object History : Screen("history", "历史")
    object Bookmarks : Screen("bookmarks", "收藏")
    object BookmarkCollection : Screen("bookmark_collection/{collectionId}", "收藏栏") {
        fun createRoute(collectionId: String) = "bookmark_collection/$collectionId"
    }
    object Categories : Screen("categories", "分类")
    object Settings : Screen("settings", "设置")
}

data class BottomNavItem(
    val screen: Screen,
    val icon: ImageVector,
    val label: String
)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Home, Icons.Default.Home, "首页"),
    BottomNavItem(Screen.Search, Icons.Default.Search, "搜索"),
    BottomNavItem(Screen.Categories, Icons.Default.Category, "分类"),
    BottomNavItem(Screen.Bookmarks, Icons.Default.Bookmark, "收藏"),
    BottomNavItem(Screen.Settings, Icons.Default.Settings, "设置")
)
