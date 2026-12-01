package com.siteledger.app

import com.google.firebase.auth.FirebaseUser
import com.siteledger.app.auth.AuthRepository
import com.siteledger.app.auth.AuthUiState
import com.siteledger.app.auth.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FakeAuthRepository : AuthRepository(firebaseAuthSupplier = { throw IllegalStateException("Fake") }) {
    private val _userFlow = MutableStateFlow<FirebaseUser?>(null)
    override val currentUser: StateFlow<FirebaseUser?> = _userFlow

    override fun signOut() {
        _userFlow.value = null
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialUiState() {
        val state = AuthUiState()
        assertFalse(state.isLoading)
        assertFalse(state.isAuthenticated)
        assertFalse(state.isUnlocked)
        assertEquals(null, state.userEmail)
        assertEquals(null, state.errorMessage)
        assertEquals(null, state.statusMessage)
    }

    @Test
    fun testBiometricUnlockStateTransition() {
        val viewModel = AuthViewModel(FakeAuthRepository())
        assertFalse(viewModel.uiState.value.isUnlocked)

        viewModel.onBiometricUnlocked()
        assertTrue(viewModel.uiState.value.isUnlocked)
    }

    @Test
    fun testClearMessages() {
        val viewModel = AuthViewModel(FakeAuthRepository())
        viewModel.onBiometricUnlocked()
        viewModel.clearMessages()

        assertEquals(null, viewModel.uiState.value.errorMessage)
        assertEquals(null, viewModel.uiState.value.statusMessage)
    }

    @Test
    fun testSignOutResetsState() {
        val viewModel = AuthViewModel(FakeAuthRepository())
        viewModel.onBiometricUnlocked()
        assertTrue(viewModel.uiState.value.isUnlocked)

        viewModel.signOut()
        assertFalse(viewModel.uiState.value.isUnlocked)
        assertFalse(viewModel.uiState.value.isAuthenticated)
    }
}
