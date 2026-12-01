package com.siteledger.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.siteledger.app.auth.AuthViewModel
import com.siteledger.app.auth.BiometricAuthManager
import com.siteledger.app.ui.auth.BiometricLockScreen
import com.siteledger.app.ui.auth.LoginScreen
import com.siteledger.app.ui.theme.SiteLedgerTheme

class MainActivity : FragmentActivity() {

    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SiteLedgerTheme {
                val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
                val biometricAuthManager = remember { BiometricAuthManager() }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when {
                        !uiState.isAuthenticated -> {
                            LoginScreen(
                                uiState = uiState,
                                onSignIn = { email, pass -> authViewModel.signIn(email, pass) },
                                onSendPasswordReset = { email -> authViewModel.sendPasswordReset(email) },
                                onClearMessages = { authViewModel.clearMessages() }
                            )
                        }
                        !uiState.isUnlocked -> {
                            BiometricLockScreen(
                                userEmail = uiState.userEmail,
                                biometricAuthManager = biometricAuthManager,
                                onUnlocked = { authViewModel.onBiometricUnlocked() },
                                onSignOut = { authViewModel.signOut() }
                            )
                        }
                        else -> {
                            Scaffold { innerPadding ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Welcome to SiteLedger",
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Signed in as ${uiState.userEmail ?: "User"}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Spacer(modifier = Modifier.height(24.dp))
                                    Button(onClick = { authViewModel.signOut() }) {
                                        Text("Sign Out")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
