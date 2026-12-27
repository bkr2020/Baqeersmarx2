package com.example.ui.agent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SecurityLockStore
import com.example.data.UserProfile
import com.example.data.VoucherEvent
import com.example.ui.auth.ChangeSecurityDialog
import com.example.ui.components.AccountStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AgentHistoryAccountScreen(
    profile: UserProfile,
    events: List<VoucherEvent>,
    lockStore: SecurityLockStore,
    onSecurityMessage: (String) -> Unit,
    onSaveProfile: (name: String, phone: String, branch: String) -> Unit,
    onSignOut: () -> Unit
) {
    var activeTab by remember { mutableStateOf("HISTORY") }
    var changeDialogMode by remember { mutableStateOf<Boolean?>(null) } // false=password, true=pin

    val groupedByDay = remember(events) {
        events.groupBy { it.dateKey.ifBlank { "Recent" } }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeTab == "HISTORY",
                    onClick = { activeTab = "HISTORY" },
                    label = { Text("Daily History (${events.size})") },
                    modifier = Modifier.height(48.dp)
                )
                FilterChip(
                    selected = activeTab == "ACCOUNT",
                    onClick = { activeTab = "ACCOUNT" },
                    label = { Text("My Account") },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        if (activeTab == "HISTORY") {
            if (events.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Assignment History",
                        subtitle = "Your daily approved voucher batches and status reports will appear here.",
                        icon = Icons.Outlined.History
                    )
                }
            } else {
                groupedByDay.forEach { (dateKey, dayEvents) ->
                    item {
                        Text(dateKey, style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    }
                    items(dayEvents, key = { it.id }) { ev ->
                        VaultCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(ev.eventType.replace("_", " "), style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                                    Text(ev.details, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    Text(formatTimestamp(ev.createdAt), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                if (ev.quantity > 0) {
                                    StatusPill("×${ev.quantity}", SuccessEmerald, SuccessContainer)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
                var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
                var branch by remember(profile.branch) { mutableStateOf(profile.branch) }

                VaultCard(highlightGold = true) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoleBadge(profile.parsedRole)
                        AccountStatusPill(profile.parsedStatus)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(profile.email, style = MaterialTheme.typography.bodyMedium, color = ChampagneGold)
                    Text("Total Vouchers Assigned: ${profile.totalAssigned}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(80) },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.take(30) },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = branch,
                        onValueChange = { branch = it.take(60) },
                        label = { Text("Hotspot Zone / Branch") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onSaveProfile(displayName, phone, branch) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_agent_profile_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Account Info", fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                VaultCard {
                    Text("Security & Transaction PIN", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("Protected locally with salted PBKDF2-SHA256 hashing.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { changeDialogMode = false },
                            border = BorderStroke(1.dp, BorderNavy),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Password", color = TextPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { changeDialogMode = true },
                            border = BorderStroke(1.dp, BorderNavy),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Pin, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tx PIN", color = TextPrimary, maxLines = 1)
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, BorderNavy),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("agent_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = TextPrimary)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    changeDialogMode?.let { isPinMode ->
        ChangeSecurityDialog(
            uid = profile.userId,
            lockStore = lockStore,
            isPinMode = isPinMode,
            onDone = { msg ->
                changeDialogMode = null
                onSecurityMessage(msg)
            },
            onDismiss = { changeDialogMode = null }
        )
    }
}
