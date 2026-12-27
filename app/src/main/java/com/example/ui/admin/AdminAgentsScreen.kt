package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.AccountStatus
import com.example.data.AgentInvite
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.AccountStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.InfoSky
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminAgentsScreen(
    currentAdmin: UserProfile,
    users: List<UserProfile>,
    invites: List<AgentInvite>,
    onInviteAgent: (email: String, name: String, phone: String, branch: String, role: UserRole) -> Unit,
    onUpdateStatus: (UserProfile, AccountStatus) -> Unit,
    onUpdateRole: (UserProfile, UserRole) -> Unit
) {
    var showInviteDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            VaultCard(highlightGold = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Agents & Access Control", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Create invites, activate pending sign-ins, suspend or reactivate Agents.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { showInviteDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.height(48.dp).testTag("invite_agent_button")
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add")
                    }
                }
            }
        }

        item {
            Text(
                text = "Registered Accounts (${users.size})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        if (users.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Users Found",
                    subtitle = "Agents will appear here after registering with Google.",
                    icon = Icons.Outlined.Group
                )
            }
        } else {
            items(users, key = { it.userId }) { user ->
                val isSelf = user.userId == currentAdmin.userId
                VaultCard(highlightGold = user.parsedStatus == AccountStatus.PENDING) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = user.displayName + if (isSelf) " (You)" else "",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RoleBadge(user.parsedRole)
                                AccountStatusPill(user.parsedStatus)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = buildList {
                            add("Assigned: ${user.totalAssigned}")
                            if (user.phone.isNotBlank()) add("Phone: ${user.phone}")
                            if (user.branch.isNotBlank()) add("Branch: ${user.branch}")
                        }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    if (!isSelf && (currentAdmin.isSuperAdmin || user.parsedRole == UserRole.AGENT)) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (user.parsedStatus) {
                                AccountStatus.PENDING, AccountStatus.SUSPENDED -> {
                                    Button(
                                        onClick = { onUpdateStatus(user, AccountStatus.ACTIVE) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SuccessEmerald,
                                            contentColor = OnGold
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("activate_user_${user.userId}")
                                    ) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (user.parsedStatus == AccountStatus.PENDING) "Activate" else "Reactivate")
                                    }
                                }
                                AccountStatus.ACTIVE -> {
                                    OutlinedButton(
                                        onClick = { onUpdateStatus(user, AccountStatus.SUSPENDED) },
                                        border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.6f)),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("suspend_user_${user.userId}")
                                    ) {
                                        Icon(Icons.Outlined.Block, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Suspend", color = ErrorCrimson)
                                    }
                                }
                            }

                            if (currentAdmin.isSuperAdmin && user.parsedRole != UserRole.SUPER_ADMIN) {
                                val nextRole = if (user.parsedRole == UserRole.AGENT) UserRole.ADMIN else UserRole.AGENT
                                OutlinedButton(
                                    onClick = { onUpdateRole(user, nextRole) },
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("role_user_${user.userId}")
                                ) {
                                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (nextRole == UserRole.ADMIN) "Make Admin" else "Make Agent", color = ChampagneGold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (invites.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Pre-Authorized Invites (${invites.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
            items(invites, key = { it.id }) { inv ->
                VaultCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inv.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(inv.email, style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                            Text(
                                "${inv.role} • ${inv.branch.ifBlank { "Main Zone" }} • ${formatTimestamp(inv.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        StatusPill(
                            label = inv.status,
                            textColor = if (inv.status == "CLAIMED") SuccessEmerald else InfoSky,
                            containerColor = if (inv.status == "CLAIMED") SuccessContainer else InfoContainer
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showInviteDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var branch by remember { mutableStateOf("") }
        var selectedRole by remember { mutableStateOf(UserRole.AGENT) }

        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            containerColor = SurfaceNavy,
            title = { Text("Pre-Authorize Agent / Admin", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("invite_name_input")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Google Email Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("invite_email_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = branch,
                        onValueChange = { branch = it },
                        label = { Text("Hotspot Zone / Branch (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (currentAdmin.isSuperAdmin) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(UserRole.AGENT, UserRole.ADMIN).forEach { r ->
                                FilterChip(
                                    selected = selectedRole == r,
                                    onClick = { selectedRole = r },
                                    label = { Text(r.label) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                    Text(
                        "When this user signs in with Google, activate their account directly in this list.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showInviteDialog = false
                        onInviteAgent(email, name, phone, branch, selectedRole)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    modifier = Modifier.testTag("confirm_invite_button")
                ) {
                    Text("Create Invite", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showInviteDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
