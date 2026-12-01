package com.siteledger.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.siteledger.app.SiteLedgerApplication
import com.siteledger.app.auth.AuthViewModel
import com.siteledger.app.auth.BiometricAuthManager
import com.siteledger.app.ui.auth.BiometricLockScreen
import com.siteledger.app.ui.auth.LoginScreen
import com.siteledger.app.ui.ledger.ProjectDetailScreen
import com.siteledger.app.ui.ledger.ProjectDetailViewModel
import com.siteledger.app.ui.projects.ProjectsDashboardScreen
import com.siteledger.app.ui.projects.ProjectsViewModel

object Routes {
    const val LOGIN = "login"
    const val BIOMETRIC_LOCK = "biometric_lock"
    const val DASHBOARD = "dashboard"
    const val PROJECT_DETAIL = "project_detail/{projectId}"

    fun projectDetail(projectId: String) = "project_detail/$projectId"
}

@Composable
fun SiteLedgerNavHost(
    authViewModel: AuthViewModel,
    projectsViewModel: ProjectsViewModel,
    navController: NavHostController = rememberNavController()
) {
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val biometricAuthManager = remember { BiometricAuthManager() }
    val context = LocalContext.current
    val app = context.applicationContext as SiteLedgerApplication

    val startDestination = when {
        !authState.isAuthenticated -> Routes.LOGIN
        !authState.isUnlocked -> Routes.BIOMETRIC_LOCK
        else -> Routes.DASHBOARD
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(
                uiState = authState,
                onSignIn = { email, pass -> authViewModel.signIn(email, pass) },
                onSendPasswordReset = { email -> authViewModel.sendPasswordReset(email) },
                onClearMessages = { authViewModel.clearMessages() }
            )
        }

        composable(Routes.BIOMETRIC_LOCK) {
            BiometricLockScreen(
                userEmail = authState.userEmail,
                biometricAuthManager = biometricAuthManager,
                onUnlocked = {
                    authViewModel.onBiometricUnlocked()
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.BIOMETRIC_LOCK) { inclusive = true }
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onSignOut = {
                    authViewModel.signOut()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.DASHBOARD) {
            ProjectsDashboardScreen(
                projectsViewModel = projectsViewModel,
                authViewModel = authViewModel,
                onProjectClick = { projectId ->
                    navController.navigate(Routes.projectDetail(projectId))
                },
                onSignOut = {
                    authViewModel.signOut()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.PROJECT_DETAIL,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val detailViewModel: ProjectDetailViewModel = viewModel(
                key = "project_detail_$projectId",
                factory = ProjectDetailViewModel.Factory(app.siteLedgerRepository, projectId)
            )

            ProjectDetailScreen(
                detailViewModel = detailViewModel,
                projectsViewModel = projectsViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }

    LaunchedEffect(authState.isAuthenticated) {
        if (!authState.isAuthenticated) {
            val currentRoute = navController.currentDestination?.route
            if (currentRoute != Routes.LOGIN) {
                navController.navigate(Routes.LOGIN) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }
}
