package com.example.ui.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QuivongBackendClient
import com.example.data.VirtualAccountStatus
import com.example.data.WalletAccount
import com.example.data.WalletTransaction
import com.example.data.WalletTxDirection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.InfoSky
import com.example.ui.theme.JetBrainsMonoFontFamily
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
import java.text.NumberFormat
import java.util.Locale

internal fun formatNgnAmount(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.US)
    return "₦${nf.format(amount)}"
}

@Composable
fun WalletSectionContent(
    ownWallet: WalletAccount?,
    transactions: List<WalletTransaction>,
    allWallets: List<WalletAccount>,
    isAdmin: Boolean,
    onRequestVirtualAccount: () -> Unit,
    onAssignVirtualAccount: ((WalletAccount, String, String, String, String) -> Unit)? = null,
    onCreditWallet: ((WalletAccount, Long, String, String) -> Unit)? = null
) {
    val context = LocalContext.current
    val backendReady = remember { QuivongBackendClient.isConfigured() }
    var copiedNotice by remember { mutableStateOf(false) }
    var assignTarget by remember { mutableStateOf<WalletAccount?>(null) }
    var creditTarget by remember { mutableStateOf<WalletAccount?>(null) }

    val balance = ownWallet?.balanceNgn ?: 0L
    val totalFunded = ownWallet?.totalFundedNgn ?: 0L
    val totalSpent = ownWallet?.totalSpentNgn ?: 0L
    val vaStatus = ownWallet?.parsedVaStatus ?: VirtualAccountStatus.NONE

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Primary Balance Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF18243E), Color(0xFF0E172A))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "WALLET BALANCE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneGold
                                )
                            }
                            StatusPill(
                                label = if (backendReady) "QuivoNg Live" else "Desk Mode",
                                textColor = if (backendReady) SuccessEmerald else InfoSky,
                                containerColor = if (backendReady) SuccessContainer else InfoContainer
                            )
                        }

                        Text(
                            text = formatNgnAmount(balance),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            color = TextPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column {
                                Text("Total Funded", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = formatNgnAmount(totalFunded),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SuccessEmerald,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column {
                                Text("Total Spent", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = formatNgnAmount(totalSpent),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dedicated Virtual Account Card
        item {
            VaultCard(highlightGold = vaStatus == VirtualAccountStatus.ACTIVE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.AccountBalance,
                            contentDescription = null,
                            tint = RoyalGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Virtual Account",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    val (fg, bg) = when (vaStatus) {
                        VirtualAccountStatus.ACTIVE -> SuccessEmerald to SuccessContainer
                        VirtualAccountStatus.REQUESTED -> WarningAmber to WarningContainer
                        VirtualAccountStatus.NONE -> InfoSky to InfoContainer
                    }
                    StatusPill(label = vaStatus.label, textColor = fg, containerColor = bg)
                }

                Spacer(Modifier.height(10.dp))

                when (vaStatus) {
                    VirtualAccountStatus.ACTIVE -> {
                        val bank = ownWallet?.vaBankName.orEmpty()
                        val accNo = ownWallet?.vaAccountNumber.orEmpty()
                        val accName = ownWallet?.vaAccountName.orEmpty()
                        Surface(
                            color = VoidNavy,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(bank, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = accNo,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        letterSpacing = 1.4.sp,
                                        color = ChampagneGold
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("Account Number", accNo))
                                                copiedNotice = true
                                            },
                                            modifier = Modifier.testTag("copy_virtual_account")
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy account number", tint = RoyalGold)
                                        }
                                        IconButton(
                                            onClick = {
                                                val shareText = "Bank: $bank\nAccount Number: $accNo\nAccount Name: $accName"
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "Share Virtual Account"))
                                            },
                                            modifier = Modifier.testTag("share_virtual_account")
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share account details", tint = InfoSky)
                                        }
                                    }
                                }
                                Text(accName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }
                        if (copiedNotice) {
                            Spacer(Modifier.height(6.dp))
                            Text("Account number copied to clipboard.", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Transfer any amount to this bank account to fund your wallet for instant Data & Airtime orders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    VirtualAccountStatus.REQUESTED -> {
                        Text(
                            text = if (backendReady)
                                "Ready to auto-generate your dedicated QuivoNg bank account. Tap below to issue your account number now."
                            else
                                "Automatic account generation is waiting for PAYMENTS_BACKEND_URL to be connected in AI Studio Secrets (with your deployed backend/ server holding QUIVONG_SECRET_KEY).",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarningAmber
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onRequestVirtualAccount,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("retry_virtual_account_button")
                        ) {
                            Icon(Icons.Outlined.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (backendReady) "Generate Account Number Now" else "Check Account Status",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    VirtualAccountStatus.NONE -> {
                        Text(
                            text = if (backendReady)
                                "Generate your personal QuivoNg virtual bank account number so bank transfers fund your wallet automatically."
                            else
                                "Request your dedicated virtual account number. Admin will assign your real QuivoNg account number so you can transfer funds to buy Data & Airtime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onRequestVirtualAccount,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("request_virtual_account_button")
                        ) {
                            Icon(Icons.Outlined.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (backendReady) "Generate QuivoNg Account" else "Request Virtual Account",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Security & Backend Configuration Info Banner
        if (!backendReady) {
            item {
                Surface(
                    color = InfoContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, InfoSky.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = InfoSky, modifier = Modifier.size(18.dp))
                        Text(
                            text = "For security, keep your QuivoNg Secret Key strictly on your server (never inside the Android APK). Set PAYMENTS_BACKEND_URL in Secrets to enable automatic virtual accounts, X-quivong-Signature webhook deposits & live VTU delivery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Admin Wallet Management Desk
        if (isAdmin && allWallets.isNotEmpty() && onAssignVirtualAccount != null && onCreditWallet != null) {
            item {
                Text(
                    text = "Admin Wallet & Account Desk",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(allWallets, key = { "w_${it.userId}" }) { w ->
                val vaSt = w.parsedVaStatus
                VaultCard(highlightGold = vaSt == VirtualAccountStatus.REQUESTED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.userName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(w.userEmail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (w.vaAccountNumber.isNotBlank()) {
                                Text(
                                    text = "${w.vaBankName} • ${w.vaAccountNumber}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = ChampagneGold
                                )
                            }
                        }
                        Text(
                            text = formatNgnAmount(w.balanceNgn),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = SuccessEmerald
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { assignTarget = w },
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("assign_va_${w.userId}")
                        ) {
                            Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (w.vaAccountNumber.isNotBlank()) "Edit VA" else "Assign VA",
                                color = ChampagneGold,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = { creditTarget = w },
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = VoidNavy),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("credit_wallet_${w.userId}")
                        ) {
                            Icon(Icons.Outlined.AddCard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Credit", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Wallet Transaction Ledger
        item {
            Text(
                text = "Transaction Ledger",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        if (transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Wallet Transactions Yet",
                    subtitle = "Deposits, data purchases, airtime purchases, and refunds appear here.",
                    icon = Icons.Outlined.ReceiptLong
                )
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                val isCredit = tx.parsedDirection == WalletTxDirection.CREDIT
                val accent = if (isCredit) SuccessEmerald else ChampagneGold
                val bg = if (isCredit) SuccessContainer else GoldContainer
                VaultCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCredit) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                                    contentDescription = tx.parsedType.label,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(tx.parsedType.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(tx.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(
                                    text = "${if (isAdmin) "${tx.userName} • " else ""}${formatTimestamp(tx.createdAt)} • Bal: ${formatNgnAmount(tx.balanceAfterNgn)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${if (isCredit) "+" else "-"}${formatNgnAmount(tx.amountNgn)}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    // Admin Assign Virtual Account Dialog
    assignTarget?.let { target ->
        var bankName by remember { mutableStateOf(target.vaBankName) }
        var accNo by remember { mutableStateOf(target.vaAccountNumber) }
        var accName by remember { mutableStateOf(target.vaAccountName.ifBlank { target.userName }) }
        var ref by remember { mutableStateOf(target.vaReference) }
        AlertDialog(
            onDismissRequest = { assignTarget = null },
            containerColor = SurfaceNavy,
            title = { Text("Assign Virtual Account", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.userName, style = MaterialTheme.typography.bodyMedium, color = ChampagneGold)
                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it.take(80) },
                        label = { Text("Bank Name (e.g. Wema / Moniepoint)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("va_bank_input")
                    )
                    OutlinedTextField(
                        value = accNo,
                        onValueChange = { accNo = it.filter { ch -> ch.isDigit() }.take(20) },
                        label = { Text("Account Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("va_number_input")
                    )
                    OutlinedTextField(
                        value = accName,
                        onValueChange = { accName = it.take(120) },
                        label = { Text("Account Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("va_name_input")
                    )
                    OutlinedTextField(
                        value = ref,
                        onValueChange = { ref = it.take(128) },
                        label = { Text("QuivoNg Reference (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAssignVirtualAccount?.invoke(target, bankName, accNo, accName, ref)
                        assignTarget = null
                    },
                    enabled = bankName.trim().length >= 2 && accNo.length in 8..20,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    modifier = Modifier.testTag("confirm_assign_va")
                ) {
                    Text("Save Account", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { assignTarget = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Admin Credit Confirmed Deposit Dialog
    creditTarget?.let { target ->
        var amountText by remember { mutableStateOf("") }
        var reference by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        val amount = amountText.toLongOrNull() ?: 0L
        AlertDialog(
            onDismissRequest = { creditTarget = null },
            containerColor = SurfaceNavy,
            title = { Text("Credit Confirmed Deposit", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${target.userName} • Current: ${formatNgnAmount(target.balanceNgn)}", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(9) },
                        label = { Text("Amount (NGN ₦)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("credit_amount_input")
                    )
                    OutlinedTextField(
                        value = reference,
                        onValueChange = { reference = it.take(128) },
                        label = { Text("QuivoNg / Bank Transfer Ref") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("credit_ref_input")
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(240) },
                        label = { Text("Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreditWallet?.invoke(target, amount, reference, note)
                        creditTarget = null
                    },
                    enabled = amount in 50L..10_000_000L,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = VoidNavy),
                    modifier = Modifier.testTag("confirm_credit_wallet")
                ) {
                    Text("Credit ${if (amount > 0) formatNgnAmount(amount) else ""}", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { creditTarget = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
