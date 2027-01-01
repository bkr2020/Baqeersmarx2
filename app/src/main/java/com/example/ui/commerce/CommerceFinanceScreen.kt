package com.example.ui.commerce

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.commerce.DebtPartyType
import com.example.data.commerce.DebtStatus
import com.example.data.commerce.JournalEntry
import com.example.data.commerce.ShopDebt
import com.example.data.commerce.ShopDebtPayment
import com.example.data.commerce.ShopExpense
import com.example.data.commerce.ShopOrder
import com.example.data.commerce.ShopOrderStatus
import com.example.data.commerce.formatNgn
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InfoSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun CommerceFinanceScreen(
    orders: List<ShopOrder>,
    expenses: List<ShopExpense>,
    journal: List<JournalEntry>,
    onRecordExpense: (title: String, category: String, amountNgn: Long, paidFrom: String, note: String) -> Unit
) {
    var showExpenseDialog by remember { mutableStateOf(false) }

    val validOrders = remember(orders) {
        orders.filter { it.parsedStatus != ShopOrderStatus.CANCELLED && it.parsedStatus != ShopOrderStatus.REFUNDED }
    }
    val totalRevenue = validOrders.sumOf { it.subtotalNgn - it.discountNgn }
    val totalCogs = validOrders.sumOf { it.totalCostNgn }
    val grossProfit = totalRevenue - totalCogs
    val totalExpenses = expenses.sumOf { it.amountNgn }
    val netProfit = grossProfit - totalExpenses

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Revenue", formatNgn(totalRevenue), Icons.Outlined.TrendingUp, ChampagneGold, Modifier.weight(1f))
                KpiTile("COGS", formatNgn(totalCogs), Icons.Outlined.AccountBalance, InfoSky, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Gross Profit", formatNgn(grossProfit), Icons.Outlined.Payments, if (grossProfit >= 0) SuccessEmerald else ErrorCrimson, Modifier.weight(1f))
                KpiTile("Expenses", formatNgn(totalExpenses), Icons.Outlined.MoneyOff, WarningAmber, Modifier.weight(1f))
            }
        }
        item {
            VaultCard(highlightGold = true) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("NET PROFIT (P&L)", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Text(
                            formatNgn(netProfit),
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (netProfit >= 0) SuccessEmerald else ErrorCrimson
                        )
                    }
                    Button(
                        onClick = { showExpenseDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Expense", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Text("Double-Entry Journal (${journal.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary) }
        if (journal.isEmpty()) {
            item { EmptyStateCard("Ledger Is Empty", "Every sale, COGS, expense, and debt payment creates a balanced double-entry record.") }
        } else {
            items(journal.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(30), key = { it.id }) { j ->
                VaultCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatusPill(j.category, ChampagneGold, GoldContainer)
                        Text(formatNgn(j.amountNgn), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(j.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("DR: ${j.debitAccount}  •  CR: ${j.creditAccount}", style = MaterialTheme.typography.labelSmall, color = InfoSky)
                    Text("${j.reference} • ${formatTimestamp(j.createdAt)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showExpenseDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("OPERATIONS") }
        var amountText by remember { mutableStateOf("") }
        var paidFrom by remember { mutableStateOf("Cash Drawer") }
        var note by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            containerColor = SurfaceNavy,
            title = { Text("Record Expense", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(80); error = null }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter(Char::isDigit); error = null }, label = { Text("Amount (₦) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("OPERATIONS", "RENT", "SALARY", "LOGISTICS", "MARKETING", "UTILITIES")) { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) }, modifier = Modifier.height(48.dp))
                        }
                    }
                    OutlinedTextField(value = paidFrom, onValueChange = { paidFrom = it.take(40) }, label = { Text("Paid From") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it.take(180) }, label = { Text("Note (optional)") }, modifier = Modifier.fillMaxWidth())
                    error?.let { Text(it, color = ErrorCrimson, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (title.trim().length < 2 || amt <= 0L) error = "Enter valid title and amount."
                        else {
                            onRecordExpense(title, category, amt, paidFrom, note)
                            showExpenseDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
                ) { Text("Post Expense", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showExpenseDialog = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }
}

@Composable
fun CommerceDebtsScreen(
    debts: List<ShopDebt>,
    debtPayments: List<ShopDebtPayment>,
    onCreateDebt: (DebtPartyType, String, String, String, Long, String) -> Unit,
    onRecordPayment: (ShopDebt, Long, String, String) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var payingDebt by remember { mutableStateOf<ShopDebt?>(null) }

    val receivable = debts.filter { it.parsedPartyType == DebtPartyType.CUSTOMER }.sumOf { it.remainingNgn }
    val payable = debts.filter { it.parsedPartyType == DebtPartyType.SUPPLIER }.sumOf { it.remainingNgn }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Owed to Us", formatNgn(receivable), Icons.Outlined.Payments, SuccessEmerald, Modifier.weight(1f))
                KpiTile("We Owe", formatNgn(payable), Icons.Outlined.MoneyOff, ErrorCrimson, Modifier.weight(1f))
            }
        }
        item {
            Button(
                onClick = { showCreate = true },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add Customer / Supplier Debt", fontWeight = FontWeight.Bold)
            }
        }

        if (debts.isEmpty()) {
            item { EmptyStateCard("No Debts Recorded", "Track customer credit and supplier payables with immutable payment history.") }
        } else {
            items(debts.sortedByDescending { it.remainingNgn }, key = { it.id }) { debt ->
                val (fg, bg) = when (debt.parsedStatus) {
                    DebtStatus.PAID -> SuccessEmerald to SuccessContainer
                    DebtStatus.PARTIAL -> WarningAmber to WarningContainer
                    DebtStatus.OPEN -> ErrorCrimson to ErrorContainer
                }
                VaultCard(highlightGold = debt.remainingNgn > 0L) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(debt.partyName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(debt.parsedPartyType.label, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        }
                        StatusPill(debt.parsedStatus.label, fg, bg)
                    }
                    if (debt.description.isNotBlank()) Text(debt.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    SummaryLine("Total", formatNgn(debt.totalAmountNgn))
                    SummaryLine("Paid", formatNgn(debt.paidAmountNgn), SuccessEmerald)
                    SummaryLine("Remaining", formatNgn(debt.remainingNgn), if (debt.remainingNgn > 0) WarningAmber else SuccessEmerald, bold = true)
                    if (debt.dueDateKey.isNotBlank()) Text("Due: ${debt.dueDateKey}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    if (debt.remainingNgn > 0L) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { payingDebt = debt }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("Record Partial / Full Payment", color = ChampagneGold)
                        }
                    }
                }
            }
        }

        if (debtPayments.isNotEmpty()) {
            item { Text("Immutable Payment History (${debtPayments.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary) }
            items(debtPayments.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(20), key = { it.id }) { p ->
                VaultCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(p.partyName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Text(formatNgn(p.amountNgn), fontFamily = JetBrainsMonoFontFamily, color = SuccessEmerald, fontWeight = FontWeight.Bold)
                    }
                    Text("${p.method} • ${formatTimestamp(p.createdAt)} • By ${p.actorName}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCreate) {
        var partyType by remember { mutableStateOf(DebtPartyType.CUSTOMER) }
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var dueDate by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = SurfaceNavy,
            title = { Text("New Debt Record", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DebtPartyType.entries.forEach { t ->
                            FilterChip(selected = partyType == t, onClick = { partyType = t }, label = { Text(if (t == DebtPartyType.CUSTOMER) "Customer" else "Supplier") }, modifier = Modifier.height(48.dp))
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it.take(80); error = null }, label = { Text("Party Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it.take(24) }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter(Char::isDigit); error = null }, label = { Text("Amount (₦) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it.take(200) }, label = { Text("Description / Invoice Ref") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it.take(20) }, label = { Text("Due Date (e.g. 2027-02-15)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    error?.let { Text(it, color = ErrorCrimson, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (name.trim().length < 2 || amt <= 0L) error = "Enter valid party name and amount."
                        else {
                            onCreateDebt(partyType, name, phone, desc, amt, dueDate)
                            showCreate = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
                ) { Text("Save Debt", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }

    payingDebt?.let { debt ->
        var amtText by remember { mutableStateOf(debt.remainingNgn.toString()) }
        var method by remember { mutableStateOf("Cash Drawer") }
        var note by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { payingDebt = null },
            containerColor = SurfaceNavy,
            title = { Text("Record Payment • ${debt.partyName}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Remaining: ${formatNgn(debt.remainingNgn)}", color = ChampagneGold, fontFamily = JetBrainsMonoFontFamily)
                    OutlinedTextField(value = amtText, onValueChange = { amtText = it.filter(Char::isDigit); error = null }, label = { Text("Payment Amount (₦) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = method, onValueChange = { method = it.take(40) }, label = { Text("Method (Cash / Bank Transfer)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it.take(200) }, label = { Text("Note") }, modifier = Modifier.fillMaxWidth())
                    error?.let { Text(it, color = ErrorCrimson, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amtText.toLongOrNull() ?: 0L
                        if (amt <= 0L || amt > debt.remainingNgn) error = "Enter between ₦1 and ${formatNgn(debt.remainingNgn)}."
                        else {
                            onRecordPayment(debt, amt, method, note)
                            payingDebt = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
                ) { Text("Post Payment", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { payingDebt = null }) { Text("Cancel", color = TextSecondary) } }
        )
    }
}
