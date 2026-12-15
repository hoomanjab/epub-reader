package com.epubreader.ui.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.epubreader.ui.screen.AddBookScreen
import com.epubreader.ui.screen.BookDetailScreen
import com.epubreader.ui.screen.LibraryScreen
import com.epubreader.ui.screen.QuotesScreen
import com.epubreader.ui.screen.ReaderScreen
import com.epubreader.ui.screen.SettingsScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "library") {
        composable("library") {
            LibraryScreen(
                viewModel = hiltViewModel(),
                onBookClick = { book -> navController.navigate("book/${book.id}") },
                onAddBookClick = { navController.navigate("add_book") },
                onSettingsClick = { navController.navigate("settings") },
                onQuotesClick = { navController.navigate("quotes") }
            )
        }

        composable(
            route = "book/{bookId}",
            arguments = listOf(navArgument("bookId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId").orEmpty()
            BookDetailScreen(
                bookId = bookId,
                onReadClick = { book -> navController.navigate("reader/${book.id}") },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable("add_book") {
            AddBookScreen(
                onBookAdded = { navController.popBackStack() },
                onCancel = { navController.popBackStack() }
            )
        }

        composable(
            route = "reader/{bookId}?quoteId={quoteId}",
            arguments = listOf(
                navArgument("bookId") { type = NavType.StringType },
                navArgument("quoteId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId").orEmpty()
            val quoteId = backStackEntry.arguments?.getString("quoteId")
            ReaderScreen(
                bookId = bookId,
                quoteId = quoteId,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable("quotes") {
            QuotesScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToBook = { bookId -> navController.navigate("book/$bookId") },
                onNavigateToQuote = { quote ->
                    navController.navigate("reader/${quote.bookId}?quoteId=${quote.id}")
                }
            )
        }

        composable("settings") {
            SettingsScreen(
                viewModel = hiltViewModel(),
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
