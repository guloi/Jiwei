package com.kus.jiwei.main

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kus.jiwei.pages.deck.DeckPage
import com.kus.jiwei.pages.settings.AppearancePage
import com.kus.jiwei.pages.settings.SettingsPage
import com.kus.jiwei.pages.subject.SubjectPage
import com.kus.jiwei.pages.word.WordPage
import com.kus.jiwei.pages.word.WordSearchPage
import com.kus.jiwei.ui.theme.JiweiMotion
import com.kus.jiwei.ui.theme.LocalAppSettings

private object JiweiRoutes {
    const val MAIN = "main"
    const val SETTINGS = "settings"
    const val APPEARANCE = "appearance"
    const val SEARCH_ROUTE = "search/{type}/{fileName}"
    const val BOOKMARKS_ROUTE = "bookmarks/{type}/{fileName}"

    fun subject(type: String): String = "subject/${Uri.encode(type)}"
    fun deck(type: String, fileName: String): String =
        "deck/${Uri.encode(type)}/${Uri.encode(fileName)}"
    fun word(type: String, fileName: String, wordIndex: Int): String =
        "word/${Uri.encode(type)}/${Uri.encode(fileName)}/$wordIndex"
    fun search(type: String, fileName: String): String =
        "search/${Uri.encode(type)}/${Uri.encode(fileName)}"
    fun bookmarks(type: String, fileName: String): String =
        "bookmarks/${Uri.encode(type)}/${Uri.encode(fileName)}"
}

@Composable
fun JiweiNavHost() {
    val navController = rememberNavController()
    val pageTransition = LocalAppSettings.current.appearance.pageTransition

    NavHost(
        navController = navController,
        startDestination = JiweiRoutes.MAIN,
        modifier = Modifier.fillMaxSize(),
        enterTransition = {
            if (!pageTransition) {
                EnterTransition.None
            } else {
                fadeIn(tween(JiweiMotion.FastDurationMs)) +
                    slideInHorizontally(
                        animationSpec = tween(
                            durationMillis = JiweiMotion.MediumDurationMs,
                            easing = JiweiMotion.EmphasizedEasing,
                        ),
                    ) { it }
            }
        },
        exitTransition = {
            if (!pageTransition) {
                ExitTransition.None
            } else {
                fadeOut(tween(JiweiMotion.FastDurationMs)) +
                    slideOutHorizontally(
                        animationSpec = tween(
                            durationMillis = JiweiMotion.MediumDurationMs,
                            easing = JiweiMotion.StandardEasing,
                        ),
                    ) { -it / 3 }
            }
        },
        popEnterTransition = {
            if (!pageTransition) {
                EnterTransition.None
            } else {
                fadeIn(tween(JiweiMotion.FastDurationMs)) +
                    slideInHorizontally(
                        animationSpec = tween(
                            durationMillis = JiweiMotion.MediumDurationMs,
                            easing = JiweiMotion.DecelerateEasing,
                        ),
                    ) { -it / 3 }
            }
        },
        popExitTransition = {
            if (!pageTransition) {
                ExitTransition.None
            } else {
                fadeOut(tween(JiweiMotion.FastDurationMs)) +
                    slideOutHorizontally(
                        animationSpec = tween(
                            durationMillis = JiweiMotion.MediumDurationMs,
                            easing = JiweiMotion.StandardEasing,
                        ),
                    ) { it }
            }
        },
    ) {
        composable(JiweiRoutes.MAIN) {
            MainScreen(
                onOpenSubject = { type ->
                    navController.navigate(JiweiRoutes.subject(type))
                },
                onOpenAppearance = {
                    navController.navigate(JiweiRoutes.APPEARANCE)
                },
            )
        }

        composable(JiweiRoutes.SETTINGS) {
            SettingsPage(
                onBack = { navController.popBackStack() },
                onOpenAppearance = { navController.navigate(JiweiRoutes.APPEARANCE) },
            )
        }

        composable(JiweiRoutes.APPEARANCE) {
            AppearancePage(onBack = { navController.popBackStack() })
        }

        composable(
            route = JiweiRoutes.SEARCH_ROUTE,
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("fileName") { type = NavType.StringType },
            ),
        ) { entry ->
            val type = entry.stringArg("type")
            val fileName = entry.stringArg("fileName")
            WordSearchPage(
                type = type,
                fileName = fileName,
                initialBookmarkMode = false,
                onBack = { navController.popBackStack() },
                onOpenWord = { wordIndex ->
                    navController.navigate(JiweiRoutes.word(type, fileName, wordIndex))
                },
            )
        }

        composable(
            route = JiweiRoutes.BOOKMARKS_ROUTE,
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("fileName") { type = NavType.StringType },
            ),
        ) { entry ->
            val type = entry.stringArg("type")
            val fileName = entry.stringArg("fileName")
            WordSearchPage(
                type = type,
                fileName = fileName,
                initialBookmarkMode = true,
                onBack = { navController.popBackStack() },
                onOpenWord = { wordIndex ->
                    navController.navigate(JiweiRoutes.word(type, fileName, wordIndex))
                },
            )
        }

        composable(
            route = "subject/{type}",
            arguments = listOf(navArgument("type") { type = NavType.StringType }),
        ) { entry ->
            val type = entry.stringArg("type")
            SubjectPage(
                type = type,
                onBack = { navController.popBackStack() },
                onOpenDeck = { fileName ->
                    navController.navigate(JiweiRoutes.deck(type, fileName))
                },
            )
        }

        composable(
            route = "deck/{type}/{fileName}",
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("fileName") { type = NavType.StringType },
            ),
        ) { entry ->
            val type = entry.stringArg("type")
            val fileName = entry.stringArg("fileName")
            DeckPage(
                type = type,
                fileName = fileName,
                onBack = { navController.popBackStack() },
                onOpenWord = { wordIndex ->
                    navController.navigate(JiweiRoutes.word(type, fileName, wordIndex))
                },
                onDeleted = { subjectEmpty ->
                    if (subjectEmpty) {
                        navController.navigate(JiweiRoutes.MAIN) {
                            popUpTo(JiweiRoutes.MAIN) { inclusive = false }
                            launchSingleTop = true
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
                onOpenSearch = {
                    navController.navigate(JiweiRoutes.search(type, fileName))
                },
                onOpenBookmarks = {
                    navController.navigate(JiweiRoutes.bookmarks(type, fileName))
                },
            )
        }

        composable(
            route = "word/{type}/{fileName}/{wordIndex}",
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("fileName") { type = NavType.StringType },
                navArgument("wordIndex") { type = NavType.IntType },
            ),
        ) { entry ->
            val type = entry.stringArg("type")
            val fileName = entry.stringArg("fileName")
            val wordIndex = entry.arguments?.getInt("wordIndex") ?: 0
            WordPage(
                type = type,
                fileName = fileName,
                wordIndex = wordIndex,
                onBack = { navController.popBackStack() },
                onNavigateWord = { newIndex ->
                    navController.navigate(JiweiRoutes.word(type, fileName, newIndex)) {
                        popUpTo(entry.destination.id) { inclusive = true }
                    }
                },
                onOpenSettings = { navController.navigate(JiweiRoutes.SETTINGS) },
                onOpenSearch = {
                    navController.navigate(JiweiRoutes.search(type, fileName))
                },
            )
        }
    }
}

private fun NavBackStackEntry.stringArg(name: String): String =
    Uri.decode(arguments?.getString(name).orEmpty())
