package com.siteledger.app.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.siteledger.app.auth.AuthViewModel
import com.siteledger.app.auth.BiometricAuthManager
import com.siteledger.app.ui.auth.BiometricLockScreen
import com.siteledger.app.ui.auth.LoginScreen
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
            // TODO(Phase 5): Replace with full ProjectDetailScreen
            ProjectDetailPlaceholderScreen(
                projectId = projectId,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectDetailPlaceholderScreen(
    projectId: String,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Project Ledger") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "Project Detail Screen", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Project ID: $projectId", style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Full ledger and insights will be implemented in Phase 5.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
