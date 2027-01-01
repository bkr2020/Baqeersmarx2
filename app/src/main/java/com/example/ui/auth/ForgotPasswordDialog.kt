package com.example.ui.auth

import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.confirmPasswordResetWithLink
import com.example.data.sendPasswordReset
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.InfoSky
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay

@Composable
fun ForgotPasswordDialog(
    initialEmail: String,
    scope: CoroutineScope,
    fieldColors: TextFieldColors,
    onDismiss: () -> Unit,
    onResetSuccess: (emailUsed: String, message: String) -> Unit
) {
    var pasteMode by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf(initialEmail.trim()) }
    var resetLink by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var cooldownSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000L)
            cooldownSeconds -= 1
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = SurfaceNavy,
        title = {
            Text(
                text = stringResource(R.string.forgot_password),
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mode Toggle: Send Link vs Paste Reset Link (avoids browser pre-fetch / expired link errors)
                Surface(
                    color = ElevatedNavy,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderNavy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(false to "Send Link", true to "Paste Link").forEach { (isPaste, label) ->
                            val selected = pasteMode == isPaste
                            Surface(
                                color = if (selected) RoyalGold else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable(enabled = !isBusy) {
                                        pasteMode = isPaste
                                        errorMsg = null
                                    }
                                    .testTag(if (isPaste) "forgot_tab_paste" else "forgot_tab_send")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        color = if (selected) OnGold else TextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                if (!pasteMode) {
                    Text(
                        text = "Tip: Delete all old reset emails in Gmail first, then tap Send ONCE. Requesting another link immediately cancels previous links.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfoSky
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it.take(160); errorMsg = null },
                        label = { Text("Email (Gmail)") },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        singleLine = true,
                        enabled = !isBusy,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("forgot_password_email_input")
                    )
                } else {
                    Text(
                        text = "Long-press the reset link in your NEWEST Gmail email → Copy URL, and paste it below to set your password directly inside the app (no browser issues).",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfoSky
                    )
                    OutlinedTextField(
                        value = resetLink,
                        onValueChange = { resetLink = it.take(1200); errorMsg = null },
                        label = { Text("Paste Reset Link (or oobCode)") },
                        leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                        maxLines = 3,
                        enabled = !isBusy,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("forgot_password_link_input")
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it.take(128); errorMsg = null },
                        label = { Text("New Password (6+ chars)") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        enabled = !isBusy,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("forgot_password_new_input")
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it.take(128); errorMsg = null },
                        label = { Text("Confirm New Password") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        enabled = !isBusy,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("forgot_password_confirm_input")
                    )
                }

                errorMsg?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorCrimson
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!pasteMode) {
                        val clean = resetEmail.trim().lowercase()
                        when {
                            cooldownSeconds > 0 ->
                                errorMsg = "Please wait ${cooldownSeconds}s before requesting another link so your current link stays valid."
                            !Patterns.EMAIL_ADDRESS.matcher(clean).matches() ->
                                errorMsg = "Please enter a valid email address (e.g. yourname@gmail.com)."
                            else -> {
                                isBusy = true
                                errorMsg = null
                                sendPasswordReset(
                                    email = clean,
                                    scope = scope,
                                    onSent = {
                                        isBusy = false
                                        cooldownSeconds = 60
                                        pasteMode = true
                                        errorMsg = null
                                    },
                                    onError = { msg ->
                                        isBusy = false
                                        errorMsg = msg
                                    }
                                )
                            }
                        }
                    } else {
                        when {
                            resetLink.isBlank() ->
                                errorMsg = "Paste the reset link copied from your newest Gmail email."
                            newPassword.length < 6 ->
                                errorMsg = "New password must be at least 6 characters."
                            newPassword != confirmPassword ->
                                errorMsg = "Passwords do not match."
                            else -> {
                                isBusy = true
                                errorMsg = null
                                confirmPasswordResetWithLink(
                                    rawLinkOrCode = resetLink,
                                    newPassword = newPassword,
                                    scope = scope,
                                    onSuccess = {
                                        isBusy = false
                                        onResetSuccess(
                                            resetEmail.trim().lowercase(),
                                            "Password updated successfully! Sign in now with your new password."
                                        )
                                    },
                                    onError = { msg ->
                                        isBusy = false
                                        errorMsg = msg
                                    }
                                )
                            }
                        }
                    }
                },
                enabled = !isBusy && (pasteMode || cooldownSeconds == 0),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalGold,
                    contentColor = OnGold
                ),
                modifier = Modifier.testTag("forgot_password_send_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = OnGold,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = when {
                            pasteMode -> "Update Password"
                            cooldownSeconds > 0 -> "Wait ${cooldownSeconds}s"
                            else -> "Send Reset Link"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
