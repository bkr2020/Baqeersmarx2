package com.example.ui.auth

import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppNotification
import com.example.data.UserProfile
import com.example.data.registerWithEmail
import com.example.data.sendPasswordReset
import com.example.data.signInWithEmail
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isRegisterMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var resetError by remember { mutableStateOf<String?>(null) }
    var isSendingReset by remember { mutableStateOf(false) }

    val submitAuth: () -> Unit = {
        errorMessage = null
        infoMessage = null
        val trimmedEmail = email.trim().lowercase()
        val trimmedName = fullName.trim()
        when {
            isRegisterMode && trimmedName.length < 2 ->
                errorMessage = "Please enter your full name (at least 2 characters)."
            !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() ->
                errorMessage = "Please enter a valid email address (e.g. yourname@gmail.com)."
            password.length < 6 ->
                errorMessage = "Password must be at least 6 characters."
            isRegisterMode && password != confirmPassword ->
                errorMessage = "Passwords do not match."
            else -> {
                isLoading = true
                if (isRegisterMode) {
                    registerWithEmail(
                        fullName = trimmedName,
                        email = trimmedEmail,
                        password = password,
                        scope = scope,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        }
                    )
                } else {
                    signInWithEmail(
                        email = trimmedEmail,
                        password = password,
                        scope = scope,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        }
                    )
                }
            }
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_vault_1798317046240)
    } else null

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RoyalGold,
        unfocusedBorderColor = BorderNavy,
        focusedLabelColor = ChampagneGold,
        unfocusedLabelColor = TextSecondary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = RoyalGold,
        focusedLeadingIconColor = RoyalGold,
        unfocusedLeadingIconColor = TextSecondary,
        focusedTrailingIconColor = ChampagneGold,
        unfocusedTrailingIconColor = TextSecondary
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(VoidNavy, Color(0xFF0A1428), VoidNavy)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Luxury Hero Banner Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = SurfaceNavy,
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_hero_vault_1798317046240,
                        contentDescription = "Baqeer SmartX WiFi Vault",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7.5f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(VoidNavy.copy(alpha = 0.92f), VoidNavy.copy(alpha = 0.25f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(RoyalGold, ChampagneGold))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = OnGold,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.brand_full_title),
                            style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 1.sp),
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.brand_subtitle),
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                            color = ChampagneGold
                        )
                    }
                }
            }

            // Email & Password Auth Card
            VaultCard(highlightGold = true) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Sign In / Create Account Toggle
                    Surface(
                        color = ElevatedNavy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderNavy),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(false to R.string.sign_in_tab, true to R.string.create_account_tab).forEach { (register, labelRes) ->
                                val selected = isRegisterMode == register
                                Surface(
                                    color = if (selected) RoyalGold else Color.Transparent,
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable(enabled = !isLoading) {
                                            isRegisterMode = register
                                            errorMessage = null
                                            infoMessage = null
                                        }
                                        .testTag(if (register) "auth_mode_register" else "auth_mode_sign_in")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = stringResource(labelRes),
                                            color = if (selected) OnGold else TextSecondary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = if (isRegisterMode) "Create your account with Email & Password."
                        else "Sign in with your Email & Password.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    if (isRegisterMode) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it.take(80); errorMessage = null },
                            label = { Text("Full Name") },
                            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                            singleLine = true,
                            enabled = !isLoading,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("auth_name_input")
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.take(160); errorMessage = null; infoMessage = null },
                        label = { Text("Email (Gmail)") },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        singleLine = true,
                        enabled = !isLoading,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(128); errorMessage = null },
                        label = { Text("Password") },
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
                        enabled = !isLoading,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = if (isRegisterMode) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (!isRegisterMode && !isLoading) submitAuth() }
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                    )

                    if (isRegisterMode) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it.take(128); errorMessage = null },
                            label = { Text("Confirm Password") },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                    Icon(
                                        imageVector = if (showConfirmPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (showConfirmPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            enabled = !isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { if (!isLoading) submitAuth() }
                            ),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("auth_confirm_password_input")
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            TextButton(
                                onClick = {
                                    errorMessage = null
                                    infoMessage = null
                                    resetEmail = email.trim()
                                    resetError = null
                                    showForgotDialog = true
                                },
                                enabled = !isLoading,
                                modifier = Modifier.testTag("auth_forgot_password_button")
                            ) {
                                Text(stringResource(R.string.forgot_password), color = ChampagneGold)
                            }
                        }
                    }

                    errorMessage?.let { msg ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = ErrorContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = msg,
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    infoMessage?.let { msg ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = SuccessContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(18.dp))
                                Text(text = msg, color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    Button(
                        onClick = submitAuth,
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = OnGold
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("auth_submit_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = OnGold,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = stringResource(if (isRegisterMode) R.string.create_account_tab else R.string.sign_in_tab),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Plan Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("14 HOURS" to "Express", "24 HOURS" to "Standard", "168 HOURS" to "Weekly").forEach { (dur, lbl) ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = SurfaceNavy,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, BorderNavy)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(dur, style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                            Spacer(Modifier.height(2.dp))
                            Text(lbl, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.security_notice),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSendingReset) showForgotDialog = false },
            containerColor = SurfaceNavy,
            title = {
                Text(
                    text = stringResource(R.string.forgot_password),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your Gmail address to receive a password reset link. Note: if you originally signed in with Google, Email/Password must be enabled in Firebase Console → Authentication → Sign-in method first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it.take(160); resetError = null },
                        label = { Text("Email (Gmail)") },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        singleLine = true,
                        enabled = !isSendingReset,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("forgot_password_email_input")
                    )
                    resetError?.let { msg ->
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
                        val clean = resetEmail.trim().lowercase()
                        if (!Patterns.EMAIL_ADDRESS.matcher(clean).matches()) {
                            resetError = "Please enter a valid email address (e.g. yourname@gmail.com)."
                        } else {
                            isSendingReset = true
                            resetError = null
                            sendPasswordReset(
                                email = clean,
                                scope = scope,
                                onSent = {
                                    isSendingReset = false
                                    email = clean
                                    showForgotDialog = false
                                    infoMessage = "Password reset link sent to $clean. Check your inbox and spam folder. If no email arrives and you used Google Sign-In before, verify Email/Password is enabled in Firebase Console."
                                },
                                onError = { msg ->
                                    isSendingReset = false
                                    resetError = msg
                                }
                            )
                        }
                    },
                    enabled = !isSendingReset,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = OnGold
                    ),
                    modifier = Modifier.testTag("forgot_password_send_button")
                ) {
                    if (isSendingReset) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = OnGold,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Send Reset Link", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgotDialog = false },
                    enabled = !isSendingReset
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun AccountStatusGateScreen(
    profile: UserProfile,
    isSuspended: Boolean,
    onSignOut: () -> Unit
) {
    val accent = if (isSuspended) ErrorCrimson else WarningAmber
    val bg = if (isSuspended) ErrorContainer else WarningContainer
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        VaultCard(
            highlightGold = !isSuspended,
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(bg)
                        .border(1.dp, accent.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSuspended) Icons.Outlined.Block else Icons.Outlined.HourglassTop,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = stringResource(
                        if (isSuspended) R.string.suspended_title else R.string.pending_activation_title
                    ),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(
                        if (isSuspended) R.string.suspended_body else R.string.pending_activation_body
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = ElevatedNavy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(profile.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(profile.email, style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                        Text("Role: ${profile.parsedRole.label} • Status: ${profile.parsedStatus.label}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, BorderNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gate_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.sign_out), color = TextPrimary)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceNavy,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = RoyalGold)
                Text("Notifications", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
            if (notifications.isEmpty()) {
                EmptyStateCard(
                    title = "You're all caught up",
                    subtitle = "No operational alerts or request updates right now."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(340.dp)
                ) {
                    items(notifications, key = { it.id }) { notif ->
                        Surface(
                            color = if (notif.read) ElevatedNavy.copy(alpha = 0.5f) else GoldContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (notif.read) BorderNavy else RoyalGold.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (!notif.read) onMarkRead(notif.id) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = notif.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (notif.read) TextPrimary else ChampagneGold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatTimestamp(notif.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Text(notif.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                if (!notif.read) {
                                    Text("Tap to mark as read", style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp), color = RoyalGold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
