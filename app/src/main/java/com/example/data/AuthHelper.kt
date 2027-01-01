package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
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

private fun friendlyAuthError(e: Throwable, isPasswordReset: Boolean = false): String = when (e) {
    is FirebaseAuthInvalidUserException ->
        if (isPasswordReset) {
            "No password account found for this email. If you used Google Sign-In before, enable Email/Password in Firebase Console → Authentication → Sign-in method, then reset or create your password."
        } else {
            "No account found with this email. Tap Create Account to register."
        }
    is FirebaseAuthInvalidCredentialsException ->
        if (isPasswordReset) {
            "Please enter a valid email address to receive the reset link."
        } else {
            "Incorrect email or password. If you signed in with Google before, tap Forgot Password to set a password."
        }
    is FirebaseAuthUserCollisionException ->
        "An account with this email already exists. Please Sign In or use Forgot Password."
    is FirebaseAuthWeakPasswordException ->
        "Password is too weak. Please use at least 6 characters (8+ recommended)."
    is FirebaseNetworkException ->
        "Network error. Please check your internet connection and try again."
    is FirebaseAuthException -> when (e.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Email/Password sign-in is disabled in Firebase Console → Authentication → Sign-in method. Enable it first to sign in or reset passwords."
        "ERROR_TOO_MANY_REQUESTS" ->
            "Too many attempts. Please wait a few minutes and try again."
        "ERROR_USER_DISABLED" ->
            "This account has been disabled. Please contact the administrator."
        "ERROR_USER_NOT_FOUND" ->
            "No account found for this email. Enable Email/Password in Firebase Console and try Create Account or set a password in Users."
        "ERROR_INVALID_CREDENTIAL" ->
            "Incorrect email or password. If you used Google Sign-In before, tap Forgot Password to set a password."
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
            onError(friendlyAuthError(e, isPasswordReset = true))
        }
    }
}

fun extractOobCode(rawInput: String): String? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null
    val fromUri = try {
        val uri = Uri.parse(trimmed)
        uri.getQueryParameter("oobCode")
            ?: uri.getQueryParameter("link")?.let { nested ->
                Uri.parse(nested).getQueryParameter("oobCode")
            }
    } catch (_: Exception) {
        null
    }
    if (!fromUri.isNullOrBlank()) return fromUri.trim()

    val regexMatch = Regex("""(?:^|[?&])oobCode=([^&#\s]+)""").find(trimmed)?.groupValues?.getOrNull(1)
    if (!regexMatch.isNullOrBlank()) {
        return try {
            Uri.decode(regexMatch).trim()
        } catch (_: Exception) {
            regexMatch.trim()
        }
    }

    // If user pasted the bare action code directly (no spaces/URL scheme)
    if (!trimmed.contains(" ") && !trimmed.contains("://") && trimmed.length >= 16) {
        return trimmed
    }
    return null
}

fun confirmPasswordResetWithLink(
    rawLinkOrCode: String,
    newPassword: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val oobCode = extractOobCode(rawLinkOrCode)
    if (oobCode.isNullOrBlank()) {
        onError("Could not find a valid reset code in that link. Long-press the button/link in your newest Gmail email → Copy URL, then paste it here.")
        return
    }
    scope.launch {
        try {
            Firebase.auth.confirmPasswordReset(oobCode, newPassword).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Log.e("Auth", "confirmPasswordReset failed: ${e.errorCode}", e)
            val msg = when (e.errorCode) {
                "ERROR_EXPIRED_ACTION_CODE" ->
                    "This reset link has expired (links last 1 hour, and requesting a new email cancels older ones). Delete old emails, request ONLY 1 new link, and paste it immediately."
                "ERROR_INVALID_ACTION_CODE" ->
                    "This link was already used or cancelled by a newer reset request. Delete old reset emails, request ONLY 1 new link, and paste the newest URL here without opening it in a browser first."
                "ERROR_USER_DISABLED" ->
                    "This account has been disabled in Firebase Console."
                "ERROR_WEAK_PASSWORD" ->
                    "Password is too weak. Use at least 6 characters (8+ recommended)."
                else -> friendlyAuthError(e, isPasswordReset = true)
            }
            onError(msg)
        } catch (e: Exception) {
            Log.e("Auth", "confirmPasswordReset failed", e)
            onError(friendlyAuthError(e, isPasswordReset = true))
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
