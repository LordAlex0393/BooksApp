package com.example.bookapp

import LoginScreen
import SignUpScreen
import WelcomeScreen
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.bookapp.models.Book
import com.example.bookapp.models.Genre
import com.example.bookapp.models.UserSession
import com.example.bookapp.pages.AllReviewsScreen
import com.example.bookapp.pages.BookListScreen
import com.example.bookapp.pages.BookScreen
import com.example.bookapp.pages.LibraryScreen
import com.example.bookapp.pages.ProfileScreen
import com.example.bookapp.repositories.BookRepository
import com.example.bookapp.repositories.SupabaseClient
import com.example.bookapp.ui.theme.BookAppTheme
import com.example.bookapp.viewModel.LibraryViewModel
import com.example.bookapp.viewModelFactory.LibraryViewModelFactory
import io.github.jan.supabase.postgrest.from

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BookAppTheme { App() } }
    }
}

@Composable
fun App() {
    val navController = rememberNavController()
    val sharedRepository = remember { BookRepository() }
    val sharedLibraryViewModel: LibraryViewModel = viewModel(
        factory = LibraryViewModelFactory(sharedRepository)
    )
    val currentUser = UserSession.currentUser.value

    LaunchedEffect(currentUser?.id) {
        currentUser?.id?.let { userId ->
            sharedLibraryViewModel.loadUserLists(userId, forceRefresh = true)
        }
    }

    NavHost(navController = navController, startDestination = "welcome") {
        composable("welcome") { WelcomeScreen(navController) }
        composable("login") { LoginScreen(navController) }
        composable("signup") { SignUpScreen(navController) }

        composable(
            "library",
            enterTransition = { fadeIn(animationSpec = tween(800)) },
            exitTransition = { fadeOut(animationSpec = tween(800)) },
            popEnterTransition = { fadeIn(animationSpec = tween(800)) },
            popExitTransition = { fadeOut(animationSpec = tween(800)) }
        ) {
            LibraryScreen(
                navController = navController,
                viewModel = sharedLibraryViewModel
            )
        }

        composable(
            "profile",
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() }
        ) {
            ProfileScreen(
                navController = navController,
                sharedLibraryViewModel = sharedLibraryViewModel
            )
        }

        composable(
            "book/{bookId}",
            arguments = listOf(navArgument("bookId") { type = NavType.StringType })
        ) { backStackEntry ->
            BookScreen(
                navController = navController,
                bookId = backStackEntry.arguments?.getString("bookId")!!,
                libraryViewModel = sharedLibraryViewModel
            )
        }

        composable("book/{bookId}/reviews") { backStackEntry ->
            AllReviewsScreen(
                navController = navController,
                bookId = backStackEntry.arguments?.getString("bookId")!!
            )
        }

        composable("list/{listId}") { backStackEntry ->
            BookListScreen(
                navController = navController,
                listId = backStackEntry.arguments?.getString("listId")!!,
                sharedLibraryViewModel = sharedLibraryViewModel
            )
        }
    }

    LaunchedEffect(Unit) {
        try {
            SupabaseClient.client.from("genres").select().decodeList<Genre>()
            SupabaseClient.client.from("books").select().decodeList<Book>()
        } catch (e: Exception) {
        }
    }
}
