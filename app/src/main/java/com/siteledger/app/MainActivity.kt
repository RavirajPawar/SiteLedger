package com.siteledger.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.siteledger.app.auth.AuthViewModel
import com.siteledger.app.ui.navigation.SiteLedgerNavHost
import com.siteledger.app.ui.projects.ProjectsViewModel
import com.siteledger.app.ui.theme.SiteLedgerTheme

class MainActivity : FragmentActivity() {

    private val authViewModel: AuthViewModel by viewModels {
        val app = application as SiteLedgerApplication
        AuthViewModel.Factory(app.authRepository)
    }

    private val projectsViewModel: ProjectsViewModel by viewModels {
        val app = application as SiteLedgerApplication
        ProjectsViewModel.Factory(app.siteLedgerRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SiteLedgerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SiteLedgerNavHost(
                        authViewModel = authViewModel,
                        projectsViewModel = projectsViewModel
                    )
                }
            }
        }
    }
}
