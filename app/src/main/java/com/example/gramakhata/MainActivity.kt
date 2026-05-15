package com.example.gramakhata

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.gramakhata.ui.*
import com.example.gramakhata.ui.theme.GramaKhataTheme
import com.example.gramakhata.viewmodel.KhataViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GramaKhataTheme {
                val navController = rememberNavController()
                val viewModel: KhataViewModel = viewModel()

                NavHost(navController = navController, startDestination = "login") {

                    composable("login") {
                        LoginScreen(onLoginSuccess = {
                            navController.navigate("dashboard") {
                                popUpTo("login") { inclusive = true }
                            }
                        })
                    }

                    composable("dashboard") {
                        DashboardScreen(
                            viewModel = viewModel,
                            onNavigateToCustomerDetail = { customerId ->
                                navController.navigate("customer/$customerId")
                            },
                            onNavigateToSettings = { navController.navigate("settings") },
                            onNavigateToProfile = { navController.navigate("profile") }
                        )
                    }

                    composable("customer/{customerId}") { backStackEntry ->
                        val customerId = backStackEntry.arguments?.getString("customerId")?.toIntOrNull() ?: return@composable
                        CustomerDetailScreen(
                            customerId = customerId,
                            viewModel = viewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable("settings") {
                        SettingsScreen(onNavigateBack = { navController.popBackStack() })
                    }

                    composable("profile") {
                        ProfileScreen(
                            viewModel = viewModel,
                            onNavigateBack = { navController.popBackStack() },
                            onLogout = {
                                navController.navigate("login") {
                                    popUpTo("dashboard") { inclusive = true }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}