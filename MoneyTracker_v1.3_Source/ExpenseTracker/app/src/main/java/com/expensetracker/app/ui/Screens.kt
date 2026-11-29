@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.expensetracker.app.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expensetracker.app.ai.ClaudeApiClient
import com.expensetracker.app.data.*
import com.expensetracker.app.export.ExportManager
import com.expensetracker.app.sms.SmsParser
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Pad = Modifier.padding(16.dp)

// ---------------- shared: period selector ----------------
@Composable
fun PeriodBar(vm: ExpenseViewModel) {
    val type by vm.periodType.collectAsState()
    val cs by vm.customStart.collectAsState(); val ce by vm.customEnd.collectAsState()
    var showPicker by remember { mutableStateOf(false) }
    val d = SimpleDateFormat("dd MMM yy", Locale.ENGLISH)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PeriodType.values().forEach { t ->
            FilterChip(selected = type == t, onClick = { if (t == PeriodType.CUSTOM) showPicker = true else vm.setPeriod(t) },
                label = { Text(if (t == PeriodType.CUSTOM && type == t && cs != null) "${d.format(Date(cs!!))} – ${d.format(Date(ce ?: cs!!))}" else t.label) })
        }
    }
    if (showPicker) {
        val st = rememberDateRangePickerState()
        DatePickerDialog(onDismissRequest = { showPicker = false }, confirmButton = {
            TextButton(onClick = {
                val s = st.selectedStartDateMillis
                if (s != null) vm.setCustomRange(s, (st.selectedEndDateMillis ?: s) + 86_399_999L)
                showPicker = false
            }) { Text("Apply") }
        }, dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } }) {
            DateRangePicker(state = st, modifier = Modifier.height(480.dp))
        }
    }
}

@Composable
fun SourceChips(vm: ExpenseViewModel) {
    val active by vm.activeSources.collectAsState()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SmsParser.ALL_SOURCES.forEach { s ->
            FilterChip(selected = s in active, onClick = { vm.setSources(if (s in active) active - s else active + s) },
                label = { Text(SmsParser.displayName(s)) })
        }
    }
}

// ---------------- HOME ----------------
@Composable
fun HomeScreen(vm: ExpenseViewModel) {
    val b by vm.budget.collectAsState(); val src by vm.sourceTx.collectAsState()
    val inc by vm.includeTransfers.collectAsState(); val syncing by vm.isSyncing.collectAsState()
    val msg by vm.syncMessage.collectAsState()
    var dialog by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    LaunchedEffect(msg) { msg?.let { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show(); vm.syncMessage.value = null } }
    val monthTotals = remember(src, inc) { Stats.categoryTotals(Stats.inPeriod(src, Stats.periodBounds(PeriodType.THIS_MONTH, null, null), inc)) }

    Column(Modifier.verticalScroll(rememberScrollState()).then(Pad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Home", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            Button(onClick = { vm.sync() }, enabled = !syncing) { Text(if (syncing) "Syncing…" else "Update now") }
        }
        val ls = vm.lastSync()
        Text(if (ls == 0L) "Not synced yet" else "Last update: " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ls)) + "  (auto-updates daily)",
            style = MaterialTheme.typography.labelMedium)
        SourceChips(vm)

        Card(Modifier.fillMaxWidth()) {
            Column(Pad, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Monthly budget", style = MaterialTheme.typography.titleMedium)
                if (b.budget <= 0) {
                    Text("Set a budget to see remaining amount, daily allowance and month-end projection.")
                    Button(onClick = { dialog = true }) { Text("Set monthly budget") }
                } else {
                    val over = b.overBudget
                    Text("${f3(b.spent)} of ${f3(b.budget)} BHD spent (${String.format(Locale.US, "%.0f", b.percentUsed)}%)",
                        color = if (over) Color(0xFFC62828) else Color.Unspecified)
                    LinearProgressIndicator(progress = { (b.percentUsed / 100).coerceIn(0.0, 1.0).toFloat() }, modifier = Modifier.fillMaxWidth(),
                        color = if (over) Color(0xFFC62828) else if (b.percentUsed > 80) Color(0xFFFF9800) else MaterialTheme.colorScheme.primary)
                    Text(if (over) "Over budget by ${f3(-b.remaining)} BHD" else "Remaining: ${f3(b.remaining)} BHD")
                    Text("Daily allowance: ${f3(b.dailyAllowance)} BHD/day for ${b.daysLeft} day(s) left (today included)")
                    Text("Projected month-end: ${f3(b.projected)} BHD" + if (b.projected > b.budget) "  ⚠ above budget" else "  ✓ within budget",
                        color = if (b.projected > b.budget) Color(0xFFC62828) else Color(0xFF2E7D32))
                    TextButton(onClick = { dialog = true }) { Text("Change budget") }
                }
                val counted = remember(src, inc) { Stats.dailyCumulative(src, inc) }
                val withEx = remember(src) { Stats.dailyCumulative(src, true) }
                BudgetChart(counted, withEx, b.budget, b.projected, java.util.Calendar.getInstance().getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
                if (b.excluded > 0) Text("Excluded this month (transfers / bank debits): ${f3(b.excluded)} BHD — not in the figures above. Turn on in Settings to include.", style = MaterialTheme.typography.labelSmall)
                Text("Calendar month only; transfers ${if (inc) "included" else "excluded"}; all amounts in BHD (SAR converted at its USD peg).",
                    style = MaterialTheme.typography.labelSmall)
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Pad, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("This month by category", style = MaterialTheme.typography.titleMedium)
                if (monthTotals.isEmpty()) Text("No spending recorded yet this month.")
                monthTotals.take(5).forEach { Text("${Category.display(it.first)}: ${f3(it.second)} BHD") }
            }
        }
        vm.lastTips()?.let { Card(Modifier.fillMaxWidth()) { Column(Pad) { Text("Latest weekly AI tips", style = MaterialTheme.typography.titleMedium); Text(it) } } }
    }

    if (dialog) {
        var txt by remember { mutableStateOf(if (b.budget > 0) b.budget.toString() else "") }
        AlertDialog(onDismissRequest = { dialog = false }, title = { Text("Monthly budget (BHD)") },
            text = { OutlinedTextField(txt, { txt = it }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal)) },
            confirmButton = { TextButton(onClick = { txt.toDoubleOrNull()?.let { vm.setBudget(it) }; dialog = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { dialog = false }) { Text("Cancel") } })
    }
}

// ---------------- CHARTS ----------------
@Composable
fun AnalyticsScreen(vm: ExpenseViewModel) {
    val tx by vm.periodTx.collectAsState(); val ctx = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()).then(Pad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Spending analysis", style = MaterialTheme.typography.headlineMedium)
        SourceChips(vm); PeriodBar(vm)
        Text("Total: ${f3(tx.sumOf { it.amountBhd })} BHD  •  ${tx.size} transactions", style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) { Column(Pad) { Text("Trend", style = MaterialTheme.typography.titleMedium); LineChart(Stats.trend(tx)) } }
        Card(Modifier.fillMaxWidth()) { Column(Pad) { Text("By category", style = MaterialTheme.typography.titleMedium); PieChart(Stats.categoryTotals(tx)) } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { ExportManager.share(ctx, ExportManager.exportCsv(ctx, tx)) }) { Text("Export CSV") }
            Button(onClick = { ExportManager.share(ctx, ExportManager.exportExcel(ctx, tx)) }) { Text("Export Excel") }
        }
        Text("Exports contain the selected sources and period, plus a category summary.", style = MaterialTheme.typography.labelSmall)
    }
}

// ---------------- TRANSACTIONS + CATEGORIES ----------------
@Composable
fun TransactionsScreen(vm: ExpenseViewModel) {
    val tx by vm.periodTx.collectAsState(); val rules by vm.rules.collectAsState()
    var newCat by remember { mutableStateOf(false) }
    var onlyOther by remember { mutableStateOf(false) }
    val syncing by vm.isSyncing.collectAsState()
    var editing by remember { mutableStateOf<Transaction?>(null) }
    val df = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.ENGLISH) }
    val ctx2 = LocalContext.current; val msg2 by vm.syncMessage.collectAsState()
    LaunchedEffect(msg2) { msg2?.let { Toast.makeText(ctx2, it, Toast.LENGTH_LONG).show(); vm.syncMessage.value = null } }

    LazyColumn(Modifier.then(Pad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Transactions", style = MaterialTheme.typography.headlineMedium) }
        item { SourceChips(vm) }
        item { PeriodBar(vm) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Pad, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("My categories", style = MaterialTheme.typography.titleMedium)
                    Text("Add a category + keyword to split up 'Other'. Matching merchants are moved automatically, now and for future SMS.", style = MaterialTheme.typography.labelSmall)
                    rules.forEach { r ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${r.logo} ${Category.display(r.name)}  ←  \"${r.keyword}\"", Modifier.weight(1f))
                            TextButton(onClick = { vm.deleteRule(r) }) { Text("Remove") }
                        }
                    }
                    Button(onClick = { newCat = true }) { Text("+ New category") }
                    vm.log().take(5).forEach { Text(it, style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
        item {
            val others = tx.count { it.category == "OTHER" }
            Text("Uncategorized: $others of ${tx.size} • ${f3(tx.filter { it.category == "OTHER" }.sumOf { it.amountBhd })} BHD")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = onlyOther, onClick = { onlyOther = !onlyOther }, label = { Text("Only 'Other' ($others)") })
                Button(enabled = !syncing && others > 0, onClick = { vm.aiCategorize() }) { Text(if (syncing) "Working…" else "Auto-categorize with AI") }
            }
        }
        item { Text("${tx.size} transactions • ${f3(tx.sumOf { it.amountBhd })} BHD  (tap one to change its category)", style = MaterialTheme.typography.labelMedium) }
        items((if (onlyOther) tx.filter { it.category == "OTHER" } else tx).sortedByDescending { it.timestampMillis }, key = { it.id }) { t ->
            Card(Modifier.fillMaxWidth().clickable { editing = t }) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t.merchant, style = MaterialTheme.typography.bodyLarge)
                        Text("${df.format(Date(t.timestampMillis))} • ${SmsParser.displayName(t.source)} • ${rules.firstOrNull { it.name == t.category }?.logo ?: ""} ${Category.display(t.category)}", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${f3(t.amountBhd)} BHD")
                        if (t.currency != "BHD") Text("${f3(t.amount)} ${t.currency}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    if (newCat) {
        var name by remember { mutableStateOf("") }; var kw by remember { mutableStateOf("") }; var logo by remember { mutableStateOf("🏷️") }
        AlertDialog(onDismissRequest = { newCat = false }, title = { Text("New category") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Category name (e.g. Pets)") }, singleLine = true)
                OutlinedTextField(kw, { kw = it }, label = { Text("Merchant keyword (e.g. petzone)") }, singleLine = true)
                OutlinedTextField(logo, { logo = it }, label = { Text("Logo / emoji") }, singleLine = true)
            } },
            confirmButton = { TextButton(onClick = { vm.addCategory(name, kw, logo); newCat = false }) { Text("Create") } },
            dismissButton = { TextButton(onClick = { newCat = false }) { Text("Cancel") } })
    }
    editing?.let { t ->
        var always by remember { mutableStateOf(true) }
        AlertDialog(onDismissRequest = { editing = null }, title = { Text("Category for ${t.merchant}") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(always, { always = it }); Text("Always use for this merchant") }
                vm.categoryChoices().forEach { c ->
                    TextButton(onClick = { vm.reassign(t, c, always); editing = null }) { Text(Category.display(c) + if (c == t.category) "  ✓" else "") }
                }
            } },
            confirmButton = {}, dismissButton = { TextButton(onClick = { editing = null }) { Text("Close") } })
    }
}

// ---------------- AI CHAT ----------------
@Composable
fun ChatScreen(vm: ExpenseViewModel) {
    var input by remember { mutableStateOf("") }
    val msgs = remember { mutableStateListOf<Pair<Boolean, String>>() }   // true = user
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().then(Pad)) {
        Text("AI assistant", style = MaterialTheme.typography.headlineMedium)
        Text("Answers use the sources and period selected on the Charts tab.", style = MaterialTheme.typography.labelSmall)
        if (vm.apiKey().isBlank()) Text("Add your Claude API key in Settings first.", color = Color(0xFFC62828))
        LazyColumn(Modifier.weight(1f).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(msgs) { (user, text) ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (user) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)) {
                    Text(text, Modifier.padding(10.dp))
                }
            }
            if (busy) item { Text("Thinking…") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), placeholder = { Text("e.g. Where can I cut spending?") })
            Spacer(Modifier.width(8.dp))
            Button(enabled = !busy && input.isNotBlank() && vm.apiKey().isNotBlank(), onClick = {
                val q = input; input = ""; msgs.add(true to q); busy = true
                scope.launch {
                    val sys = "You are a concise, friendly personal-finance assistant. Use ONLY this user's data below; if something is not in it, say so.\n" + vm.chatContext()
                    msgs.add(false to ClaudeApiClient.sendMessage(vm.apiKey(), sys, q)); busy = false
                }
            }) { Text("Send") }
        }
    }
}

// ---------------- SETTINGS ----------------
@Composable
fun SettingsScreen(vm: ExpenseViewModel) {
    val inc by vm.includeTransfers.collectAsState()
    var key by remember { mutableStateOf(vm.apiKey()) }
    Column(Modifier.verticalScroll(rememberScrollState()).then(Pad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Text("Track which sources? (any 1–4)", style = MaterialTheme.typography.titleMedium); SourceChips(vm)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(inc, { vm.setIncludeTransfers(it) }); Spacer(Modifier.width(8.dp))
            Column { Text("Count transfers / bank debits as spending"); Text("Off by default so moving money between your own accounts isn't counted twice.", style = MaterialTheme.typography.labelSmall) }
        }
        OutlinedTextField(key, { key = it }, label = { Text("Claude API key (for chat & weekly tips)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.saveApiKey(key) }) { Text("Save key") }
        Button(onClick = { vm.sync(full = true) }) { Text("Re-scan entire SMS inbox") }
        Text("Version 1.2", style = MaterialTheme.typography.labelSmall)
    }
}
