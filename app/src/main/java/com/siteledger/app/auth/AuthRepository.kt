package com.siteledger.app.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

open class AuthRepository(
    private val firebaseAuthSupplier: () -> FirebaseAuth = { FirebaseAuth.getInstance() }
) {
    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val auth: FirebaseAuth? by lazy {
        try {
            firebaseAuthSupplier()
        } catch (e: Exception) {
            null
        }
    }

    open val currentUser: StateFlow<FirebaseUser?> by lazy {
        val currentAuth = auth
        if (currentAuth != null) {
            callbackFlow {
                val listener = FirebaseAuth.AuthStateListener { a ->
                    trySend(a.currentUser)
                }
                currentAuth.addAuthStateListener(listener)
                trySend(currentAuth.currentUser)
                awaitClose { currentAuth.removeAuthStateListener(listener) }
            }.stateIn(
                scope = repositoryScope,
                started = SharingStarted.Eagerly,
                initialValue = currentAuth.currentUser
            )
        } else {
            MutableStateFlow(null)
        }
    }

    open suspend fun signIn(email: String, password: String): Result<FirebaseUser> = withContext(Dispatchers.IO) {
        val currentAuth = auth ?: return@withContext Result.failure(Exception("Firebase Auth not initialized."))
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty() || password.isEmpty()) {
            return@withContext Result.failure(Exception("Please enter both email and password."))
        }
        try {
            val authResult = currentAuth.signInWithEmailAndPassword(trimmedEmail, password).await()
            val user = authResult.user
            if (user != null) {
                Result.success(user)
            } else {
                Result.failure(Exception("Sign-in failed. Please try again."))
            }
        } catch (e: Exception) {
            val message = when (e) {
                is FirebaseAuthInvalidUserException,
                is FirebaseAuthInvalidCredentialsException -> "Invalid email or password. Please try again."
                is FirebaseNetworkException -> "Network error. Please check your internet connection."
                else -> e.localizedMessage ?: "Sign-in failed. Please try again."
            }
            Result.failure(Exception(message))
        }
    }

    open suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> = withContext(Dispatchers.IO) {
        val currentAuth = auth ?: return@withContext Result.failure(Exception("Firebase Auth not initialized."))
        val user = currentAuth.currentUser
            ?: return@withContext Result.failure(Exception("No active session found. Please sign in again."))
        val email = user.email
            ?: return@withContext Result.failure(Exception("User email not found."))

        if (currentPassword.isEmpty() || newPassword.isEmpty()) {
            return@withContext Result.failure(Exception("Password fields cannot be empty."))
        }
        if (newPassword.length < 6) {
            return@withContext Result.failure(Exception("New password must be at least 6 characters long."))
        }

        try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()
            Result.success(Unit)
        } catch (e: Exception) {
            val message = when (e) {
                is FirebaseAuthInvalidCredentialsException -> "Current password is incorrect."
                is FirebaseAuthWeakPasswordException -> "New password is too weak. Minimum 6 characters required."
                is FirebaseNetworkException -> "Network error. Please check your connection."
                else -> e.localizedMessage ?: "Failed to change password."
            }
            Result.failure(Exception(message))
        }
    }

    open suspend fun sendPasswordReset(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        val currentAuth = auth ?: return@withContext Result.failure(Exception("Firebase Auth not initialized."))
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) {
            return@withContext Result.failure(Exception("Please enter a valid email address."))
        }
        try {
            currentAuth.sendPasswordResetEmail(trimmedEmail).await()
            Result.success(Unit)
        } catch (e: Exception) {
            val message = when (e) {
                is FirebaseAuthInvalidUserException -> "No account found with this email address."
                is FirebaseAuthInvalidCredentialsException -> "Invalid email address format."
                is FirebaseNetworkException -> "Network error. Please check your connection."
                else -> e.localizedMessage ?: "Failed to send reset email."
            }
            Result.failure(Exception(message))
        }
    }

    open fun signOut() {
        auth?.signOut()
    }
}
