package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AccountStatus
import com.example.data.SecurityLockStore
import com.example.data.VoucherRepository
import com.example.data.WalletRepository
import com.example.data.signOutUser
import com.example.ui.admin.AdminShell
import com.example.ui.agent.AgentShell
import com.example.ui.auth.AccountStatusGateScreen
import com.example.ui.auth.AppPasswordUnlockScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.SecuritySetupScreen
import com.example.ui.theme.BaqeerSmartXTheme
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.AgentViewModel
import com.example.viewmodel.ProfileState
import com.example.viewmodel.SessionViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            BaqeerSmartXTheme {
                BaqeerSmartXApp()
            }
        }
    }
}

@Composable
private fun BaqeerSmartXApp() {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedRoot(
                currentUserId = uid,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedRoot(
    currentUserId: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val lockStore = remember(context) { SecurityLockStore(context) }
    var isAppUnlocked by remember(currentUserId) { mutableStateOf(false) }
    var setupCompletedTick by remember(currentUserId) { mutableStateOf(0) }

    val sessionViewModel: SessionViewModel = viewModel(
        key = "session_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                SessionViewModel(VoucherRepository(db), currentUserId)
            }
        }
    )

    val profileState by sessionViewModel.profileState.collectAsStateWithLifecycle()
    val bootstrapError by sessionViewModel.bootstrapError.collectAsStateWithLifecycle()

    val performSignOut: () -> Unit = {
        signOutUser(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = onSignedOut
        )
    }

    when (val state = profileState) {
        ProfileState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize().background(VoidNavy).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (bootstrapError != null) {
                        Text(
                            text = bootstrapError ?: "Unable to verify account",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = sessionViewModel::retryBootstrap,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
                        ) {
                            Text("Retry")
                        }
                        TextButton(onClick = performSignOut) {
                            Text("Sign out", color = ChampagneGold)
                        }
                    } else {
                        CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("Verifying Baqeer SmartX role & permissions...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        is ProfileState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().background(VoidNavy).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(state.message, color = TextPrimary, textAlign = TextAlign.Center)
                    Button(
                        onClick = sessionViewModel::retryBootstrap,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
                    ) {
                        Text("Retry")
                    }
                    TextButton(onClick = performSignOut) {
                        Text("Sign out", color = Color(0xFFF3D578))
                    }
                }
            }
        }

        is ProfileState.Ready -> {
            val profile = state.profile
            when {
                profile.parsedStatus == AccountStatus.SUSPENDED -> {
                    AccountStatusGateScreen(profile = profile, isSuspended = true, onSignOut = performSignOut)
                }
                profile.parsedStatus == AccountStatus.PENDING -> {
                    AccountStatusGateScreen(profile = profile, isSuspended = false, onSignOut = performSignOut)
                }
                setupCompletedTick >= 0 && !lockStore.isSetupComplete(profile.userId) -> {
                    SecuritySetupScreen(
                        uid = profile.userId,
                        userName = profile.displayName,
                        lockStore = lockStore,
                        onSetupComplete = {
                            setupCompletedTick++
                            isAppUnlocked = true
                        },
                        onSignOut = performSignOut
                    )
                }
                !isAppUnlocked -> {
                    AppPasswordUnlockScreen(
                        uid = profile.userId,
                        userName = profile.displayName,
                        lockStore = lockStore,
                        onUnlocked = { isAppUnlocked = true },
                        onForgotPasswordReset = performSignOut
                    )
                }
                profile.isAdminTier -> {
                    val adminVm: AdminViewModel = viewModel(
                        key = "admin_${profile.userId}_${profile.role}",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val dbId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                AdminViewModel(VoucherRepository(db), profile, WalletRepository(db))
                            }
                        }
                    )
                    AdminShell(
                        adminProfile = profile,
                        viewModel = adminVm,
                        lockStore = lockStore,
                        onSignOut = performSignOut
                    )
                }
                else -> {
                    val agentVm: AgentViewModel = viewModel(
                        key = "agent_${profile.userId}",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val dbId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                AgentViewModel(VoucherRepository(db), profile, WalletRepository(db))
                            }
                        }
                    )
                    AgentShell(
                        agentProfile = profile,
                        viewModel = agentVm,
                        lockStore = lockStore,
                        onSignOut = performSignOut
                    )
                }
            }
        }
    }
}
