package com.example.onehourleft.viewmodel

import android.util.Log
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val uid: String, val email: String?) : AuthState
}

data class AuthUiState(
    val busy: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
)

class AuthViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _authState.value = if (user == null) {
            AuthState.SignedOut
        } else {
            AuthState.SignedIn(uid = user.uid, email = user.email)
        }
    }

    init {
        auth.addAuthStateListener(listener)
    }

    override fun onCleared() {
        auth.removeAuthStateListener(listener)
        super.onCleared()
    }

    fun signIn(email: String, password: String) {
        val e = email.trim()
        if (e.isEmpty() || password.isEmpty()) {
            showError("Enter your email and password.")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
            showError("Enter a valid email address.")
            return
        }
        runAuthAction { auth.signInWithEmailAndPassword(e, password).await() }
    }

    fun signUp(email: String, password: String, confirmPassword: String) {
        val e = email.trim()
        if (e.isEmpty() || password.isEmpty()) {
            showError("Enter your email and password.")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
            showError("Enter a valid email address.")
            return
        }
        if (password.length < 6) {
            showError("Password must be at least 6 characters.")
            return
        }
        if (password != confirmPassword) {
            showError("Passwords do not match.")
            return
        }
        runAuthAction { auth.createUserWithEmailAndPassword(e, password).await() }
    }

    fun sendPasswordReset(email: String) {
        val e = email.trim()
        if (e.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
            showError("Enter your email address first.")
            return
        }
        runAuthAction(
            invalidUserMessage = "No account found with this email.",
            onSuccess = { _uiState.value = AuthUiState(notice = "Password reset email sent. Check your inbox.") },
        ) {
            auth.sendPasswordResetEmail(e).await()
        }
    }

    fun signOut() {
        auth.signOut()
        _uiState.value = AuthUiState()
    }

    fun clearMessage() {
        if (_uiState.value.error != null || _uiState.value.notice != null) {
            _uiState.value = _uiState.value.copy(error = null, notice = null)
        }
    }

    private fun showError(message: String) {
        _uiState.value = AuthUiState(error = message)
    }

    private fun runAuthAction(
        invalidUserMessage: String = "Wrong email or password.",
        onSuccess: () -> Unit = {},
        block: suspend () -> Unit,
    ) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            _uiState.value = AuthUiState(busy = true)
            try {
                block()
                onSuccess()
                _uiState.value = _uiState.value.copy(busy = false)
            } catch (e: Exception) {
                Log.w(TAG, "Firebase Auth action failed", e)
                _uiState.value = AuthUiState(error = authErrorMessage(e, invalidUserMessage))
            }
        }
    }

    private fun authErrorMessage(e: Exception, invalidUserMessage: String): String = when (e) {
        is FirebaseNetworkException -> "No internet connection. Try again."
        is FirebaseAuthWeakPasswordException -> "Password must be at least 6 characters."
        is FirebaseAuthUserCollisionException -> "This email already has an account."
        is FirebaseAuthInvalidCredentialsException -> "Wrong email or password."
        is FirebaseAuthInvalidUserException -> invalidUserMessage
        is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED" -> "Email login is disabled in Firebase Console."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Try again later."
            "ERROR_NETWORK_REQUEST_FAILED" -> "No internet connection. Try again."
            "ERROR_WEAK_PASSWORD" -> "Password must be at least 6 characters."
            "ERROR_INVALID_EMAIL" -> "Enter a valid email address."
            else -> "Something went wrong. Try again."
        }
        else -> "Something went wrong. Try again."
    }

    private companion object {
        const val TAG = "AuthViewModel"
    }
}
