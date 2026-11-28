package com.expensetracker.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.expensetracker.app.ai.ClaudeApiClient
import com.expensetracker.app.data.*
import com.expensetracker.app.sms.SmsParser
import java.util.Calendar

/** Runs every Sunday: last 7 days vs the 7 days before vs the same 7 days one month earlier (+ optional AI tips). */
class WeeklyRecommendationWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = try {
        val prefs = applicationContext.getSharedPreferences("expense_prefs", Context.MODE_PRIVATE)
        val sources = (prefs.getStringSet("active_sources", SmsParser.ALL_SOURCES.toSet()) ?: SmsParser.ALL_SOURCES.toSet()).toList()
        val inc = prefs.getBoolean("include_transfers", false)
        val dao = AppDatabase.getInstance(applicationContext).transactionDao()
        val day = 86_400_000L
        val now = System.currentTimeMillis()
        val monthAgo = Calendar.getInstance().apply { timeInMillis = now; add(Calendar.MONTH, -1) }.timeInMillis
        suspend fun window(end: Long) = dao.getInRangeForSources(end - 7 * day, end, sources).filter { inc || !it.isTransfer }
        val thisW = window(now); val prevW = window(now - 7 * day); val monthW = window(monthAgo)
        fun pct(a: Double, b: Double) = if (b <= 0) "n/a" else "%+.0f%%".format((a - b) / b * 100)
        val a = thisW.sumOf { it.amountBhd }; val b = prevW.sumOf { it.amountBhd }; val c = monthW.sumOf { it.amountBhd }
        var text = "Last 7 days: %.3f BHD\nvs previous week (%.3f): %s\nvs same week last month (%.3f): %s".format(a, b, pct(a, b), c, pct(a, c))
        val topUp = Stats.categoryTotals(thisW).firstOrNull()
        if (topUp != null) text += "\nBiggest category: ${Category.display(topUp.first)} (%.3f)".format(topUp.second)
        val key = prefs.getString("claude_api_key", null)
        if (!key.isNullOrBlank() && thisW.isNotEmpty()) {
            val summary = text + "\n" + Stats.categoryTotals(thisW).joinToString("\n") { "- ${Category.display(it.first)}: %.3f".format(it.second) }
            val tips = ClaudeApiClient.sendMessage(key, "You are a practical personal-finance coach. Give 3 short, specific tips to cut spending based on this weekly comparison (BHD). Bulleted, no preamble.", summary)
            if (!tips.startsWith("AI error") && !tips.startsWith("Could not")) text += "\n\n" + tips
        }
        prefs.edit().putString("last_weekly_recommendation", text).apply()
        notify(text); Result.success()
    } catch (e: Exception) { Result.retry() }

    private fun notify(text: String) {
        val m = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (m.getNotificationChannel("weekly") == null)
            m.createNotificationChannel(NotificationChannel("weekly", "Weekly Spending Report", NotificationManager.IMPORTANCE_DEFAULT))
        m.notify(1001, NotificationCompat.Builder(applicationContext, "weekly").setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Your weekly spending report").setContentText(text.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(text)).setAutoCancel(true).build())
    }
}
