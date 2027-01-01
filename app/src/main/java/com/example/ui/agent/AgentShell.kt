package com.example.ui.agent

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.SecurityLockStore
import com.example.data.UserProfile
import com.example.data.commerce.CommerceRepository
import com.example.ui.auth.NotificationsSheet
import com.example.ui.commerce.CommerceShell
import com.example.ui.commerce.FloatingHikimaAiOverlay
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.SmartXHeaderBar
import com.example.ui.data.DataStoreScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.viewmodel.AgentViewModel
import com.example.viewmodel.CommerceViewModel
import com.google.firebase.firestore.FirebaseFirestore

private enum class AgentTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    DASHBOARD("Plans", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_agent_dashboard"),
    VOUCHERS("Vouchers", Icons.Filled.ConfirmationNumber, Icons.Outlined.ConfirmationNumber, "nav_agent_vouchers"),
    REQUESTS("Requests", Icons.Filled.PendingActions, Icons.Outlined.PendingActions, "nav_agent_requests"),
    DATA("Data", Icons.Filled.SignalCellularAlt, Icons.Outlined.SignalCellularAlt, "nav_agent_data"),
    ACCOUNT("History", Icons.Filled.Person, Icons.Outlined.Person, "nav_agent_account")
}

@Composable
fun AgentShell(
    agentProfile: UserProfile,
    viewModel: AgentViewModel,
    lockStore: SecurityLockStore,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(AgentTab.DASHBOARD) }
    var showNotifications by remember { mutableStateOf(false) }
    var showCommerce by remember { mutableStateOf(false) }

    val plans by viewModel.plans.collectAsStateWithLifecycle()
    val myVouchers by viewModel.myVouchers.collectAsStateWithLifecycle()
    val myRequests by viewModel.myRequests.collectAsStateWithLifecycle()
    val myEvents by viewModel.myEvents.collectAsStateWithLifecycle()
    val myDataOrders by viewModel.myDataOrders.collectAsStateWithLifecycle()
    val myWallet by viewModel.myWallet.collectAsStateWithLifecycle()
    val myWalletTransactions by viewModel.myWalletTransactions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val deliveredVouchers by viewModel.deliveredVouchers.collectAsStateWithLifecycle()
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()

    val unreadNotif = notifications.count { !it.read }

    if (showCommerce) {
        val commerceVm: CommerceViewModel = viewModel(
            key = "commerce_agent_${agentProfile.userId}",
            factory = viewModelFactory {
                initializer {
                    val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(dbId)
                    CommerceViewModel(CommerceRepository(db), agentProfile)
                }
            }
        )
        CommerceShell(
            viewModel = commerceVm,
            walletBalanceNgn = myWallet?.balanceNgn ?: 0L,
            onExitMarket = { showCommerce = false },
            onOpenVoucherData = {
                showCommerce = false
                currentTab = AgentTab.DATA
            }
        )
        return
    }

    if (currentTab != AgentTab.DASHBOARD) {
        BackHandler { currentTab = AgentTab.DASHBOARD }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(VoidNavy)
        ) {
        val useRail = maxWidth >= 600.dp

        val navColors = NavigationBarItemDefaults.colors(
            selectedIconColor = ChampagneGold,
            selectedTextColor = ChampagneGold,
            indicatorColor = GoldContainer,
            unselectedIconColor = TextSecondary,
            unselectedTextColor = TextSecondary
        )
        val railColors = NavigationRailItemDefaults.colors(
            selectedIconColor = ChampagneGold,
            selectedTextColor = ChampagneGold,
            indicatorColor = GoldContainer,
            unselectedIconColor = TextSecondary,
            unselectedTextColor = TextSecondary
        )

        Scaffold(
            containerColor = VoidNavy,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = SurfaceNavy) {
                        AgentTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = navColors,
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = SurfaceNavy,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AgentTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = railColors,
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    SmartXHeaderBar(
                        title = "Agent Portal",
                        role = agentProfile.parsedRole,
                        unreadNotifications = unreadNotif,
                        onNotificationsClick = { showNotifications = true },
                        trailingAction = {
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("agent_top_sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Sign out", tint = TextSecondary)
                            }
                        }
                    )

                    actionState.message?.let { msg ->
                        FeedbackBanner(
                            text = msg.text,
                            isError = msg.isError,
                            onDismiss = viewModel::clearMessage
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (currentTab) {
                            AgentTab.DASHBOARD -> AgentDashboardScreen(
                                agentProfile = agentProfile,
                                plans = plans,
                                myVouchers = myVouchers,
                                myRequests = myRequests,
                                walletBalanceNgn = myWallet?.balanceNgn ?: 0L,
                                lockStore = lockStore,
                                deliveredVouchers = deliveredVouchers,
                                onDismissDeliveredVouchers = viewModel::clearDeliveredVouchers,
                                onOpenWallet = { currentTab = AgentTab.DATA },
                                onOpenCommerce = { showCommerce = true },
                                onInstantPurchaseVoucher = viewModel::purchaseVoucherInstant,
                                onSubmitRequest = viewModel::submitRequest
                            )
                            AgentTab.VOUCHERS -> AgentVouchersScreen(
                                vouchers = myVouchers,
                                onMarkStatus = viewModel::markVoucherStatus
                            )
                            AgentTab.REQUESTS -> AgentRequestsScreen(
                                requests = myRequests
                            )
                            AgentTab.DATA -> DataStoreScreen(
                                orders = myDataOrders,
                                ownWallet = myWallet,
                                walletTransactions = myWalletTransactions,
                                isAdmin = false,
                                currentUserId = agentProfile.userId,
                                lockStore = lockStore,
                                onSubmitDataOrder = viewModel::submitDataOrder,
                                onSubmitAirtimeOrder = viewModel::submitAirtimeOrder,
                                onRequestVirtualAccount = viewModel::requestVirtualAccount
                            )
                            AgentTab.ACCOUNT -> AgentHistoryAccountScreen(
                                profile = agentProfile,
                                events = myEvents,
                                lockStore = lockStore,
                                onSecurityMessage = viewModel::showSecurityNotice,
                                onSaveProfile = viewModel::updateProfile,
                                onSignOut = onSignOut
                            )
                        }

                        if (actionState.isBusy) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(VoidNavy.copy(alpha = 0.68f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(38.dp))
                            }
                        }
                    }
                }
            }
        }
        }

        // Global Draggable Circular "Hikima AI" Button across all Agent screens
        FloatingHikimaAiOverlay(isAdmin = false)
    }

    if (showNotifications) {
        NotificationsSheet(
            notifications = notifications,
            onMarkRead = viewModel::markNotificationRead,
            onDismiss = { showNotifications = false }
        )
    }
}
