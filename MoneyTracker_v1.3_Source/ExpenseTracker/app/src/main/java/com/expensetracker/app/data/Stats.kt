package com.expensetracker.app.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class PeriodType(val label: String) {
    THIS_MONTH("This month"), LAST_MONTH("Last month"), LAST_30("Last 30 days"), ALL("Whole period"), CUSTOM("Custom range")
}

data class BudgetStatus(
    val budget: Double, val spent: Double, val remaining: Double, val percentUsed: Double,
    val daysLeft: Int, val dailyAllowance: Double, val projected: Double, val overBudget: Boolean,
    val excluded: Double = 0.0
)

data class TrendPoint(val label: String, val amount: Double)

object Stats {
    // Both currencies are pegged to USD: BHD 0.376, SAR 3.75, AED 3.6725
    fun toBhd(amount: Double, currency: String): Double = when (currency.uppercase()) {
        "BHD", "BD" -> amount
        "SAR" -> amount * 0.376 / 3.75
        "AED" -> amount * 0.376 / 3.6725
        "USD" -> amount * 0.376
        else -> amount
    }

    private fun monthStart(now: Long, offsetMonths: Int = 0): Long {
        val c = Calendar.getInstance().apply { timeInMillis = now }
        c.set(Calendar.DAY_OF_MONTH, 1); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        c.add(Calendar.MONTH, offsetMonths)
        return c.timeInMillis
    }

    /** [start, end) in millis. */
    fun periodBounds(type: PeriodType, customStart: Long?, customEnd: Long?, now: Long = System.currentTimeMillis()): Pair<Long, Long> =
        when (type) {
            PeriodType.THIS_MONTH -> monthStart(now) to (now + 1)
            PeriodType.LAST_MONTH -> monthStart(now, -1) to monthStart(now)
            PeriodType.LAST_30 -> (now - 30L * 86_400_000) to (now + 1)
            PeriodType.ALL -> 0L to Long.MAX_VALUE
            PeriodType.CUSTOM -> (customStart ?: 0L) to ((customEnd ?: now) + 1)
        }

    fun inPeriod(all: List<Transaction>, bounds: Pair<Long, Long>, includeTransfers: Boolean) =
        all.filter { it.timestampMillis >= bounds.first && it.timestampMillis < bounds.second && (includeTransfers || !it.isTransfer) }

    /** The budget ALWAYS uses the current calendar month, independent of the period filter. */
    fun budgetStatus(all: List<Transaction>, budget: Double, includeTransfers: Boolean, now: Long = System.currentTimeMillis()): BudgetStatus {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val spent = dailyCumulative(all, includeTransfers, now).lastOrNull() ?: 0.0
        val remaining = budget - spent
        val daysLeft = daysInMonth - today + 1                       // today counts as a day you can still spend
        return BudgetStatus(
            budget = budget, spent = spent, remaining = remaining,
            percentUsed = if (budget > 0) spent / budget * 100 else 0.0,
            daysLeft = daysLeft,
            dailyAllowance = if (budget > 0) maxOf(remaining, 0.0) / daysLeft else 0.0,
            projected = spent / today * daysInMonth,                  // straight-line month-end estimate
            overBudget = budget > 0 && spent > budget,
            excluded = if (includeTransfers) 0.0 else (dailyCumulative(all, true, now).last() - spent)
        )
    }

    fun weeklyWindows(now: Long): List<Pair<Long, Long>> {
        val end = Calendar.getInstance().apply { timeInMillis = now; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0); add(Calendar.DAY_OF_MONTH, -(get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY)) }
        fun shift(c: Calendar, days: Int) = (c.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, days) }
        val start = shift(end, -7)
        val prior = shift(start, -7)
        val monthStart = (start.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
        return listOf(start.timeInMillis to end.timeInMillis, prior.timeInMillis to start.timeInMillis, monthStart.timeInMillis to shift(monthStart, 7).timeInMillis)
    }

    fun categoryTotals(tx: List<Transaction>): List<Pair<String, Double>> =
        tx.groupBy { it.category }.map { it.key to it.value.sumOf { t -> t.amountBhd } }.sortedByDescending { it.second }

    fun trend(tx: List<Transaction>): List<TrendPoint> {
        if (tx.isEmpty()) return emptyList()
        val sorted = tx.sortedBy { it.timestampMillis }
        val spanDays = (sorted.last().timestampMillis - sorted.first().timestampMillis) / 86_400_000
        val fmt = SimpleDateFormat(if (spanDays > 92) "MMM yy" else "dd MMM", Locale.ENGLISH)
        val map = LinkedHashMap<String, Double>()
        sorted.forEach { map.merge(fmt.format(it.timestampMillis), it.amountBhd, Double::plus) }
        return map.map { TrendPoint(it.key, it.value) }
    }

    /** Cumulative spend per day (day 1..today) for the current month. includeExcluded=false drops transfers. */
    fun dailyCumulative(all: List<Transaction>, includeExcluded: Boolean, now: Long = System.currentTimeMillis()): List<Double> {
        val today = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.DAY_OF_MONTH)
        val perDay = DoubleArray(today)
        all.filter { it.timestampMillis >= monthStart(now) && it.timestampMillis <= now && (includeExcluded || !it.isTransfer) }
            .forEach { val d = Calendar.getInstance().apply { timeInMillis = it.timestampMillis }.get(Calendar.DAY_OF_MONTH); if (d <= today) perDay[d - 1] += it.amountBhd }
        var run = 0.0
        return perDay.map { run += it; run }
    }
}
