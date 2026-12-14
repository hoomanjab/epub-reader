package com.epubreader.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.epubreader.ui.screen.LibraryScreen
import com.epubreader.ui.screen.QuotesScreen
import com.epubreader.ui.screen.ReaderScreen
import com.epubreader.ui.screen.SettingsScreen
import com.epubreader.ui.screen.BookDetailScreen
import com.epubreader.ui.screen.AddBookScreen
import javax.inject.Inject
import dagger.hilt.android.EntryPoint
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.android.components.ActivityRetainedComponent

@HiltAndroidApp
class EpubReaderApplication : android.app.Application()

@EntryPoint
@InstallIn(ActivityRetainedComponent::class)
interface AppEntryPoint {
    val libraryViewModel: com.epubreader.library.viewmodel.LibraryViewModel
    val settingsViewModel: com.epubreader.settings.viewmodel.SettingsViewModel
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val entryPoint = hiltEntryPoint<AppEntryPoint>()
    
    NavHost(navController, startDestination = "library") {
        composable("library") {
            LibraryScreen(
                viewModel = entryPoint.libraryViewModel,
                onBookClick = { book -> navController.navigate("book/$book.id") },
                onAddBookClick = { navController.navigate("add_book") },
                onSettingsClick = { navController.navigate("settings") },
                onQuotesClick = { navController.navigate("quotes") }
            )
        }
        composable(
            route = "book/{bookId}",
            arguments = listOf(androidx.navigation.navArgument("bookId") { type = androidx.navigation.NavType.StringType() })
        ) { backStackEntry ->
            val bookId = backStackEntry.getString() ?: ""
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
            route = "reader/{bookId}",
            arguments = listOf(
                androidx.navigation.navArgument("bookId") { type = androidx.navigation.NavType.StringType() },
                androidx.navigation.navArgument("quoteId") { type = androidx.navigation.NavType.StringType(); nullable = true }
            )
        ) { backStackEntry ->
            val bookId = backStackEntry.getString() ?: ""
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
                onNavigateToQuote = { quote -> navController.navigate("reader/${quote.bookId}?quoteId=${quote.id}") }
            )
        }
        composable("settings") {
            SettingsScreen(
                viewModel = entryPoint.settingsViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}