package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SecurityLockStore
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@Composable
private fun securityFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RoyalGold,
    unfocusedBorderColor = BorderNavy,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = RoyalGold
)

/**
 * Mandatory 2-step onboarding after Google Sign-In:
 * Step 1: Create App Password (6+ characters)
 * Step 2: Create 4-digit Transaction PIN (for Data, Airtime & instant Voucher purchases)
 */
@Composable
fun SecuritySetupScreen(
    uid: String,
    userName: String,
    lockStore: SecurityLockStore,
    onSetupComplete: () -> Unit,
    onSignOut: () -> Unit
) {
    var step by remember(uid) {
        mutableIntStateOf(if (lockStore.hasAppPassword(uid)) 2 else 1)
    }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1830), VoidNavy)))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceNavy,
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(GoldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (step == 1) Icons.Outlined.Lock else Icons.Outlined.Pin,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Text(
                    text = if (step == 1) "STEP 1 OF 2 • APP PASSWORD" else "STEP 2 OF 2 • TRANSACTION PIN",
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = if (step == 1) "Create Your App Password" else "Create Transaction PIN",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (step == 1)
                        "Welcome $userName! Set a strong password (6+ characters) to protect your Baqeer SmartX account whenever you open the app."
                    else
                        "Create a 4-digit PIN to authorize instant Data, Airtime, and WiFi Voucher purchases from your wallet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                // Step progress bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier.weight(1f).height(4.dp).clip(CircleShape).background(RoyalGold)
                    )
                    Box(
                        Modifier.weight(1f).height(4.dp).clip(CircleShape)
                            .background(if (step == 2) RoyalGold else BorderNavy)
                    )
                }

                if (step == 1) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(64); error = null },
                        label = { Text("New Password (min 6 chars)") },
                        leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null, tint = RoyalGold) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Toggle password visibility",
                                    tint = TextSecondary
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        colors = securityFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("setup_app_password_input")
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it.take(64); error = null },
                        label = { Text("Confirm Password") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = RoyalGold) },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        colors = securityFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("setup_confirm_password_input")
                    )
                } else {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it.filter(Char::isDigit).take(4); error = null },
                        label = { Text("4-Digit Transaction PIN") },
                        leadingIcon = { Icon(Icons.Outlined.Pin, contentDescription = null, tint = RoyalGold) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        colors = securityFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("setup_tx_pin_input")
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it.filter(Char::isDigit).take(4); error = null },
                        label = { Text("Confirm 4-Digit PIN") },
                        leadingIcon = { Icon(Icons.Outlined.Security, contentDescription = null, tint = RoyalGold) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        colors = securityFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("setup_confirm_tx_pin_input")
                    )
                }

                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorCrimson, textAlign = TextAlign.Center)
                }

                Button(
                    onClick = {
                        if (step == 1) {
                            when {
                                password.length < 6 -> error = "Password must be at least 6 characters."
                                password != confirmPassword -> error = "Passwords do not match."
                                else -> {
                                    lockStore.saveAppPassword(uid, password)
                                    error = null
                                    step = 2
                                }
                            }
                        } else {
                            when {
                                pin.length != 4 -> error = "Transaction PIN must be exactly 4 digits."
                                pin != confirmPin -> error = "PINs do not match."
                                else -> {
                                    lockStore.saveTransactionPin(uid, pin)
                                    error = null
                                    onSetupComplete()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("security_setup_continue_button")
                ) {
                    Text(
                        text = if (step == 1) "Continue to Transaction PIN" else "Save Security & Open App",
                        fontWeight = FontWeight.Bold
                    )
                }

                TextButton(onClick = onSignOut) {
                    Text("Use another Google account", color = TextSecondary)
                }
            }
        }
    }
}

/**
 * Unlock screen shown when returning users open the app.
 */
@Composable
fun AppPasswordUnlockScreen(
    uid: String,
    userName: String,
    lockStore: SecurityLockStore,
    onUnlocked: () -> Unit,
    onForgotPasswordReset: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1830), VoidNavy)))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceNavy,
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(GoldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(30.dp))
                }
                Text("BAQEER SMARTX", style = MaterialTheme.typography.labelMedium, color = ChampagneGold, letterSpacing = 1.4.sp)
                Text("Welcome back, $userName", style = MaterialTheme.typography.titleLarge, color = TextPrimary, textAlign = TextAlign.Center)
                Text("Enter your App Password to unlock your wallet & vouchers.", style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(64); error = null },
                    label = { Text("App Password") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = RoyalGold) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Toggle password visibility",
                                tint = TextSecondary
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    colors = securityFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("unlock_app_password_input")
                )

                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorCrimson, textAlign = TextAlign.Center)
                }

                Button(
                    onClick = {
                        val waitSec = lockStore.remainingLockoutSeconds(uid, isPin = false)
                        when {
                            waitSec > 0L -> error = "Too many attempts. Try again in ${waitSec}s."
                            password.isEmpty() -> error = "Enter your app password."
                            lockStore.verifyAppPassword(uid, password) -> {
                                error = null
                                onUnlocked()
                            }
                            else -> {
                                val nextWait = lockStore.remainingLockoutSeconds(uid, isPin = false)
                                error = if (nextWait > 0L) "Locked for ${nextWait}s after failed attempts." else "Incorrect password. Please try again."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("unlock_app_button")
                ) {
                    Text("Unlock App", fontWeight = FontWeight.Bold)
                }

                TextButton(onClick = {
                    lockStore.clearForUser(uid)
                    onForgotPasswordReset()
                }) {
                    Text("Forgot password? Re-verify with Google", color = ChampagneGold)
                }
            }
        }
    }
}

/**
 * Modal dialog requiring the user's 4-digit Transaction PIN before spending wallet funds.
 */
@Composable
fun TransactionPinDialog(
    uid: String,
    lockStore: SecurityLockStore,
    title: String,
    summary: String,
    onConfirmed: () -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceNavy,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Pin, contentDescription = null, tint = RoyalGold)
                Text(title, color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(summary, style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(4); error = null },
                    label = { Text("Enter 4-Digit Transaction PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    colors = securityFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("tx_pin_verify_input")
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorCrimson)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val waitSec = lockStore.remainingLockoutSeconds(uid, isPin = true)
                    when {
                        waitSec > 0L -> error = "PIN locked. Wait ${waitSec}s."
                        pin.length != 4 -> error = "Enter your 4-digit Transaction PIN."
                        lockStore.verifyTransactionPin(uid, pin) -> {
                            onConfirmed()
                        }
                        else -> {
                            val nextWait = lockStore.remainingLockoutSeconds(uid, isPin = true)
                            error = if (nextWait > 0L) "Too many wrong PINs. Wait ${nextWait}s." else "Incorrect Transaction PIN."
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                modifier = Modifier.testTag("tx_pin_verify_confirm_button")
            ) {
                Text("Authorize", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

/**
 * Dialog allowing users to rotate their App Password or Transaction PIN after verifying the current one.
 */
@Composable
fun ChangeSecurityDialog(
    uid: String,
    lockStore: SecurityLockStore,
    isPinMode: Boolean,
    onDone: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var current by remember { mutableStateOf("") }
    var nextVal by remember { mutableStateOf("") }
    var confirmVal by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceNavy,
        title = { Text(if (isPinMode) "Change Transaction PIN" else "Change App Password", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = current,
                    onValueChange = {
                        current = if (isPinMode) it.filter(Char::isDigit).take(4) else it.take(64)
                        error = null
                    },
                    label = { Text(if (isPinMode) "Current 4-Digit PIN" else "Current Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = if (isPinMode) KeyboardType.NumberPassword else KeyboardType.Password),
                    singleLine = true,
                    colors = securityFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextVal,
                    onValueChange = {
                        nextVal = if (isPinMode) it.filter(Char::isDigit).take(4) else it.take(64)
                        error = null
                    },
                    label = { Text(if (isPinMode) "New 4-Digit PIN" else "New Password (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = if (isPinMode) KeyboardType.NumberPassword else KeyboardType.Password),
                    singleLine = true,
                    colors = securityFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmVal,
                    onValueChange = {
                        confirmVal = if (isPinMode) it.filter(Char::isDigit).take(4) else it.take(64)
                        error = null
                    },
                    label = { Text(if (isPinMode) "Confirm New PIN" else "Confirm New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = if (isPinMode) KeyboardType.NumberPassword else KeyboardType.Password),
                    singleLine = true,
                    colors = securityFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorCrimson) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val currentOk = if (isPinMode) lockStore.verifyTransactionPin(uid, current) else lockStore.verifyAppPassword(uid, current)
                    when {
                        !currentOk -> error = if (isPinMode) "Current PIN is incorrect." else "Current password is incorrect."
                        isPinMode && nextVal.length != 4 -> error = "New PIN must be 4 digits."
                        !isPinMode && nextVal.length < 6 -> error = "New password must be at least 6 characters."
                        nextVal != confirmVal -> error = "New values do not match."
                        else -> {
                            if (isPinMode) {
                                lockStore.saveTransactionPin(uid, nextVal)
                                onDone("Transaction PIN updated.")
                            } else {
                                lockStore.saveAppPassword(uid, nextVal)
                                onDone("App Password updated.")
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
