package com.expensetracker.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.expensetracker.app.data.*
import com.expensetracker.app.sms.SmsParser
import com.expensetracker.app.sms.SmsReader
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import com.expensetracker.app.ai.ClaudeApiClient

class ExpenseViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.getInstance(app).transactionDao()
    private val prefs = app.getSharedPreferences("expense_prefs", Context.MODE_PRIVATE)

    val activeSources = MutableStateFlow((prefs.getStringSet("active_sources", SmsParser.ALL_SOURCES.toSet()) ?: SmsParser.ALL_SOURCES.toSet()).toSet())
    val periodType = MutableStateFlow(PeriodType.THIS_MONTH)
    val customStart = MutableStateFlow<Long?>(null)
    val customEnd = MutableStateFlow<Long?>(null)
    val includeTransfers = MutableStateFlow(prefs.getBoolean("include_transfers", false))
    val monthlyBudget = MutableStateFlow(prefs.getString("monthly_budget", "0")?.toDoubleOrNull() ?: 0.0)
    val isSyncing = MutableStateFlow(false)
    val syncMessage = MutableStateFlow<String?>(null)

    /** Everything from the selected sources (before any date filter). */
    val sourceTx = combine(dao.getAll(), activeSources) { all, s -> all.filter { it.source in s } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Selected sources + selected period (+ transfers rule). Drives charts, list, export, chat. */
    val periodTx = combine(sourceTx, periodType, customStart, customEnd, includeTransfers) { tx, t, cs, ce, inc ->
        Stats.inPeriod(tx, Stats.periodBounds(t, cs, ce), inc)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Budget = current calendar month only, never affected by the period filter. */
    val budget = combine(sourceTx, monthlyBudget, includeTransfers) { tx, b, inc -> Stats.budgetStatus(tx, b, inc) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Stats.budgetStatus(emptyList(), 0.0, false))

    val rules = dao.getRules().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun categoryChoices(): List<String> =
        (Category.values().filter { it != Category.TRANSFER }.map { it.name } + rules.value.map { it.name }).distinct()

    fun setSources(s: Set<String>) { if (s.isEmpty()) return; activeSources.value = s; prefs.edit().putStringSet("active_sources", s).apply() }
    fun setPeriod(t: PeriodType) { periodType.value = t }
    fun setCustomRange(s: Long, e: Long) { customStart.value = s; customEnd.value = e; periodType.value = PeriodType.CUSTOM }
    fun setBudget(v: Double) { if (!v.isFinite() || v < 0) return; monthlyBudget.value = v; prefs.edit().putString("monthly_budget", v.toString()).apply() }
    fun setIncludeTransfers(v: Boolean) { includeTransfers.value = v; prefs.edit().putBoolean("include_transfers", v).apply() }
    fun saveApiKey(k: String) { prefs.edit().putString("claude_api_key", k.trim()).apply() }
    fun apiKey(): String = prefs.getString("claude_api_key", "") ?: ""
    fun lastTips(): String? = prefs.getString("last_weekly_recommendation", null)
    fun log(): List<String> = (prefs.getString("category_log", "") ?: "").split("\n").filter { it.isNotBlank() }.reversed()
    private fun addLog(m: String) { prefs.edit().putString("category_log", ((prefs.getString("category_log", "") ?: "") + "\n" +
        java.text.SimpleDateFormat("dd MMM HH:mm", java.util.Locale.ENGLISH).format(java.util.Date()) + " – " + m).takeLast(3000)).apply() }
    fun lastSync(): Long = prefs.getLong("last_sync_millis", 0L)

    fun sync(full: Boolean = false) = viewModelScope.launch {
        isSyncing.value = true
        try {
            val n = SmsReader.syncFromInbox(getApplication(), if (full) 0L else lastSync())
            prefs.edit().putLong("last_sync_millis", System.currentTimeMillis()).apply()
            syncMessage.value = if (n == 0) "Up to date" else "$n new transaction(s) added"
        } catch (e: SecurityException) { syncMessage.value = "SMS permission not granted"
        } catch (e: Exception) { syncMessage.value = "Sync failed: ${e.message}" }
        isSyncing.value = false
    }

    /** New category: saves a rule AND immediately moves matching 'Other' transactions into it. */
    fun addCategory(name: String, keyword: String, logo: String) = viewModelScope.launch {
        val n = name.trim(); val k = keyword.trim()
        if (n.isEmpty() || k.isEmpty()) return@launch
        dao.insertRule(CategoryRule(name = n, keyword = k, logo = logo))
        val currentRules = dao.getRulesOnce()
        val moved = dao.getOther().filter { !it.isTransfer && com.expensetracker.app.sms.Categorizer.categorize(it.merchant, false, currentRules) == n }
        moved.forEach { dao.updateCategory(it.id, n) }
        addLog("Created '$n' (keyword '$k'): ${moved.size} moved out of Other")
    }

    /** Sends ONLY merchant names (no amounts/balances) to Claude; moves confident matches out of 'Other' and saves each as a rule so future SMS auto-assign. */
    fun aiCategorize() = viewModelScope.launch {
        val key = apiKey()
        if (key.isBlank()) { syncMessage.value = "Add your Claude API key in Settings first"; return@launch }
        isSyncing.value = true
        try {
            val other = dao.getOther().filter { !it.isTransfer && it.merchant.isNotBlank() }; val merchants = other.map { it.merchant }.distinct()
            if (merchants.isEmpty()) { syncMessage.value = "Nothing left in Other"; return@launch }
            val byDisplay = categoryChoices().filter { it != "OTHER" }.associateBy { Category.display(it).lowercase() }
            var moved = 0
            for (batch in merchants.chunked(25)) {
            val reply = ClaudeApiClient.sendMessage(key,
                "Classify each merchant into exactly one category from the list, or OTHER if unsure. Reply ONLY with a JSON object {\"merchant\":\"Category\"}.",
                "Categories: " + byDisplay.keys.joinToString() + "\nMerchants:\n" + batch.joinToString("\n"))
            val json = JSONObject(reply.substring(reply.indexOf('{'), reply.lastIndexOf('}') + 1))
            for (m in batch) {
                val c = byDisplay[json.optString(m, "OTHER").lowercase()] ?: continue
                other.filter { it.merchant == m }.forEach { dao.updateCategory(it.id, c); moved++ }
                dao.insertRule(CategoryRule(name = c, keyword = m, exact = true))
            }
            }
            addLog("AI moved $moved transaction(s) out of Other"); syncMessage.value = "AI moved $moved out of Other"
        } catch (e: Exception) { syncMessage.value = "AI categorization failed: ${e.message}" }
        finally { isSyncing.value = false }
    }

    fun deleteRule(r: CategoryRule) = viewModelScope.launch { dao.deleteRule(r.id) }

    fun reassign(t: Transaction, category: String, alwaysForMerchant: Boolean) = viewModelScope.launch {
        dao.updateCategory(t.id, category)
        addLog("'${t.merchant}' → ${Category.display(category)}")
        if (alwaysForMerchant) {
            dao.insertRule(CategoryRule(name = category, keyword = t.merchant, exact = true))
            dao.updateMerchantCategory(t.merchant, category)
        }
    }

    fun chatContext(): String {
        val tx = periodTx.value; val b = budget.value
        return buildString {
            append("Period: ${periodType.value.label}. Sources: ${activeSources.value.joinToString { SmsParser.displayName(it) }}.\n")
            append("All amounts in BHD. Total %.3f over %d transactions.\n".format(tx.sumOf { it.amountBhd }, tx.size))
            Stats.categoryTotals(tx).forEach { append("- ${Category.display(it.first)}: %.3f\n".format(it.second)) }
            append("Top merchants: " + tx.groupBy { it.merchant }.map { it.key to it.value.sumOf { t -> t.amountBhd } }
                .sortedByDescending { it.second }.take(8).joinToString { "${it.first} %.3f".format(it.second) } + "\n")
            if (b.budget > 0) append("Monthly budget %.3f, spent this month %.3f, remaining %.3f, projected month-end %.3f.\n".format(b.budget, b.spent, b.remaining, b.projected))
        }
    }
}
