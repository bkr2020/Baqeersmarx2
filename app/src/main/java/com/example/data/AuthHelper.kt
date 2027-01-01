package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun friendlyAuthError(e: Throwable): String = when (e) {
    is FirebaseAuthInvalidUserException ->
        "No account found with this email. Tap Create Account to register."
    is FirebaseAuthInvalidCredentialsException ->
        "Incorrect email or password. Please check and try again."
    is FirebaseAuthUserCollisionException ->
        "An account with this email already exists. Please Sign In or use Forgot Password."
    is FirebaseAuthWeakPasswordException ->
        "Password is too weak. Please use at least 6 characters (8+ recommended)."
    is FirebaseNetworkException ->
        "Network error. Please check your internet connection and try again."
    is FirebaseAuthException -> when (e.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Email/Password sign-in is not enabled yet in Firebase Console → Authentication → Sign-in method."
        "ERROR_TOO_MANY_REQUESTS" ->
            "Too many attempts. Please wait a few minutes and try again."
        "ERROR_USER_DISABLED" ->
            "This account has been disabled. Please contact the administrator."
        "ERROR_INVALID_CREDENTIAL" ->
            "Incorrect email or password. Please check and try again."
        else -> e.localizedMessage ?: "Authentication failed. Please try again."
    }
    else -> e.localizedMessage ?: "Authentication failed. Please try again."
}

fun signInWithEmail(
    email: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val cleanEmail = email.trim().lowercase()
    scope.launch {
        try {
            Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Email sign-in failed", e)
            onAuthError(friendlyAuthError(e))
        }
    }
}

fun registerWithEmail(
    fullName: String,
    email: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: (verificationSent: Boolean) -> Unit,
    onAuthError: (String) -> Unit
) {
    val cleanName = fullName.trim().take(80)
    val cleanEmail = email.trim().lowercase()
    scope.launch {
        try {
            val result = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
            if (user != null) {
                try {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    user.updateProfile(profileUpdates).await()
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to set displayName: ${e.message}")
                }
                val sent = try {
                    user.sendEmailVerification().await()
                    true
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to send verification email: ${e.message}")
                    false
                }
                onAuthSuccess(sent)
            } else {
                onAuthError("Account creation failed. Please try again.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Email registration failed", e)
            onAuthError(friendlyAuthError(e))
        }
    }
}

fun sendPasswordReset(
    email: String,
    scope: CoroutineScope,
    onSent: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanEmail = email.trim().lowercase()
    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
            onSent()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Password reset failed", e)
            onError(friendlyAuthError(e))
        }
    }
}

fun signOutUser(
    onSignOutComplete: () -> Unit = {}
) {
    try {
        Firebase.auth.signOut()
    } finally {
        onSignOutComplete()
    }
}
