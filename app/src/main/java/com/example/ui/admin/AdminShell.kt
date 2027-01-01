package com.example.ui.admin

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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.DataOrderStatus
import com.example.data.RequestStatus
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.CommerceViewModel
import com.google.firebase.firestore.FirebaseFirestore

private enum class AdminTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    DASHBOARD("Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_admin_dashboard"),
    STOCK("Stock", Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_admin_stock"),
    REQUESTS("Requests", Icons.Filled.PendingActions, Icons.Outlined.PendingActions, "nav_admin_requests"),
    AGENTS("Agents", Icons.Filled.Group, Icons.Outlined.Group, "nav_admin_agents"),
    REPORTS("Reports", Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_admin_reports")
}

@Composable
fun AdminShell(
    adminProfile: UserProfile,
    viewModel: AdminViewModel,
    lockStore: SecurityLockStore,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(AdminTab.DASHBOARD) }
    var showNotifications by remember { mutableStateOf(false) }
    var showDataStore by remember { mutableStateOf(false) }
    var showCommerce by remember { mutableStateOf(false) }

    val plans by viewModel.plans.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val invites by viewModel.invites.collectAsStateWithLifecycle()
    val vouchers by viewModel.vouchers.collectAsStateWithLifecycle()
    val requests by viewModel.requests.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val uploads by viewModel.uploads.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val dataOrders by viewModel.dataOrders.collectAsStateWithLifecycle()
    val ownWallet by viewModel.ownWallet.collectAsStateWithLifecycle()
    val allWallets by viewModel.allWallets.collectAsStateWithLifecycle()
    val walletTransactions by viewModel.walletTransactions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()

    val pendingReqCount = requests.count { it.parsedStatus == RequestStatus.PENDING }
    val pendingDataCount = dataOrders.count { it.parsedStatus == DataOrderStatus.PENDING }
    val unreadNotifCount = notifications.count { !it.read }

    if (showCommerce) {
        val commerceVm: CommerceViewModel = viewModel(
            key = "commerce_admin_${adminProfile.userId}",
            factory = viewModelFactory {
                initializer {
                    val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(dbId)
                    CommerceViewModel(CommerceRepository(db), adminProfile)
                }
            }
        )
        CommerceShell(
            viewModel = commerceVm,
            walletBalanceNgn = ownWallet?.balanceNgn ?: 0L,
            onExitMarket = { showCommerce = false },
            onOpenVoucherData = {
                showCommerce = false
                showDataStore = true
            }
        )
        return
    }

    if (showDataStore) {
        BackHandler { showDataStore = false }
    } else if (currentTab != AdminTab.DASHBOARD) {
        BackHandler { currentTab = AdminTab.DASHBOARD }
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
                        AdminTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = !showDataStore && currentTab == tab,
                                onClick = {
                                    showDataStore = false
                                    currentTab = tab
                                },
                                icon = {
                                    val icon = if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon
                                    if (tab == AdminTab.REQUESTS && pendingReqCount > 0) {
                                        BadgedBox(badge = {
                                            Badge(containerColor = RoyalGold, contentColor = VoidNavy) {
                                                Text(pendingReqCount.coerceAtMost(99).toString())
                                            }
                                        }) {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = tab.label)
                                    }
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
                        AdminTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = !showDataStore && currentTab == tab,
                                onClick = {
                                    showDataStore = false
                                    currentTab = tab
                                },
                                icon = {
                                    val icon = if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon
                                    Icon(icon, contentDescription = tab.label)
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
                        title = "Baqeer SmartX",
                        role = adminProfile.parsedRole,
                        unreadNotifications = unreadNotifCount,
                        onNotificationsClick = { showNotifications = true },
                        trailingAction = {
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("admin_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                                    contentDescription = "Sign out",
                                    tint = TextSecondary
                                )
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
                        if (showDataStore) {
                            DataStoreScreen(
                                orders = dataOrders,
                                ownWallet = ownWallet,
                                walletTransactions = walletTransactions,
                                allWallets = allWallets,
                                isAdmin = true,
                                currentUserId = adminProfile.userId,
                                lockStore = lockStore,
                                onSubmitDataOrder = viewModel::submitDataOrder,
                                onSubmitAirtimeOrder = viewModel::submitAirtimeOrder,
                                onRequestVirtualAccount = viewModel::requestVirtualAccount,
                                onAssignVirtualAccount = viewModel::assignVirtualAccount,
                                onCreditWallet = viewModel::creditWalletDeposit,
                                onCompleteOrder = viewModel::completeDataOrder,
                                onRejectOrder = viewModel::rejectDataOrder,
                                onBack = { showDataStore = false }
                            )
                        } else when (currentTab) {
                            AdminTab.DASHBOARD -> AdminDashboardScreen(
                                plans = plans,
                                vouchers = vouchers,
                                requests = requests,
                                users = users,
                                events = events,
                                pendingDataOrders = pendingDataCount,
                                onNavigateToStock = { currentTab = AdminTab.STOCK },
                                onNavigateToRequests = { currentTab = AdminTab.REQUESTS },
                                onNavigateToReports = { currentTab = AdminTab.REPORTS },
                                onOpenDataStore = { showDataStore = true },
                                onOpenCommerce = { showCommerce = true },
                                onSavePlan = viewModel::updatePlanPricing
                            )
                            AdminTab.STOCK -> AdminStockScreen(
                                plans = plans,
                                vouchers = vouchers,
                                uploads = uploads,
                                pendingPreview = actionState.pendingUploadPreview,
                                pendingPlanId = actionState.pendingUploadPlanId,
                                onPickFile = { uri, planId -> viewModel.extractCodesFromUri(context, uri, planId) },
                                onPreviewManual = viewModel::previewManualCodes,
                                onConfirmUpload = viewModel::confirmUpload,
                                onDismissPreview = viewModel::clearUploadPreview,
                                onShowMessage = { /* handled via snackbar/clipboard */ }
                            )
                            AdminTab.REQUESTS -> AdminRequestsScreen(
                                requests = requests,
                                vouchers = vouchers,
                                onApprove = viewModel::approveRequest,
                                onReject = viewModel::rejectRequest
                            )
                            AdminTab.AGENTS -> AdminAgentsScreen(
                                currentAdmin = adminProfile,
                                users = users,
                                invites = invites,
                                onInviteAgent = viewModel::inviteAgent,
                                onUpdateStatus = viewModel::updateUserStatus,
                                onUpdateRole = viewModel::updateUserRole
                            )
                            AdminTab.REPORTS -> AdminReportsScreen(
                                events = events,
                                auditLogs = auditLogs,
                                buildSnapshot = viewModel::buildReportSnapshot,
                                onExportPdf = { period -> viewModel.exportReportPdf(context, period) },
                                onExportExcel = { period -> viewModel.exportReportExcel(context, period) }
                            )
                        }

                        if (actionState.isBusy) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(VoidNavy.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(
                                        color = RoyalGold,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    if (actionState.busyLabel.isNotBlank()) {
                                        Text(
                                            text = actionState.busyLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(top = 12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // Global Draggable Circular "Hikima AI" Button across all Admin screens
        FloatingHikimaAiOverlay(isAdmin = true)
    }

    if (showNotifications) {
        NotificationsSheet(
            notifications = notifications,
            onMarkRead = viewModel::markNotificationRead,
            onDismiss = { showNotifications = false }
        )
    }
}
