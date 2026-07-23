package com.nextalk

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nextalk.ui.AuthScreen
import com.nextalk.ui.ChatScreen
import com.nextalk.ui.DashboardScreen
import com.nextalk.ui.theme.MyApplicationTheme
import com.nextalk.viewmodel.AuthViewModel
import com.nextalk.viewmodel.ChatViewModel
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val authViewModel: AuthViewModel = viewModel()
                    val chatViewModel: ChatViewModel = viewModel()
                    val navController = rememberNavController()

                    NavHost(navController = navController, startDestination = "auth") {
                        composable("auth") {
                            AuthScreen(
                                authViewModel = authViewModel,
                                onAuthSuccess = {
                                    navController.navigate("dashboard") {
                                        popUpTo("auth") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("dashboard") {
                            DashboardScreen(
                                chatViewModel = chatViewModel,
                                onUserClick = { user ->
                                    val safeName = URLEncoder.encode(user.username.ifEmpty { "User" }, StandardCharsets.UTF_8.toString())
                                    val safePhoto = URLEncoder.encode(user.photoUrl.ifEmpty { "empty" }, StandardCharsets.UTF_8.toString())
                                    navController.navigate("chat/${user.id}/$safeName/$safePhoto")
                                },
                                onSignOut = {
                                    authViewModel.signOut()
                                    navController.navigate("auth") {
                                        popUpTo("dashboard") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable(
                            route = "chat/{userId}/{userName}/{userPhoto}",
                            arguments = listOf(
                                navArgument("userId") { type = NavType.StringType },
                                navArgument("userName") { type = NavType.StringType },
                                navArgument("userPhoto") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val userId = backStackEntry.arguments?.getString("userId") ?: ""
                            val userName = java.net.URLDecoder.decode(backStackEntry.arguments?.getString("userName") ?: "User", StandardCharsets.UTF_8.toString())
                            val photoUrl = java.net.URLDecoder.decode(backStackEntry.arguments?.getString("userPhoto") ?: "", StandardCharsets.UTF_8.toString())
                            val actualPhotoUrl = if (photoUrl == "empty") "" else photoUrl

                            ChatScreen(
                                chatViewModel = chatViewModel,
                                otherUserId = userId,
                                otherUserName = userName,
                                otherUserPhoto = actualPhotoUrl,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
