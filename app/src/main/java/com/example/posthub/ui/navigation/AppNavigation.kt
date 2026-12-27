package com.example.posthub.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.posthub.ui.detail.PostDetailScreen
import com.example.posthub.ui.list.PostListScreen

object Routes {
    const val LIST = "list"
    const val DETAIL = "detail/{postId}"
    fun detailRoute(postId: Int): String = "detail/$postId"
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Routes.LIST
    ) {
        composable(Routes.LIST) {
            PostListScreen(
                onPostClick = { postId ->
                    navController.navigate(Routes.detailRoute(postId))
                }
            )
        }
        composable(
            route = Routes.DETAIL,
            arguments = listOf(
                navArgument("postId") {
                    type = NavType.IntType
                }
            )
        ) {
            PostDetailScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}