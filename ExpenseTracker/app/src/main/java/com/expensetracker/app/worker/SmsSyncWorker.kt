package com.expensetracker.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.expensetracker.app.sms.SmsReader

class SmsSyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = try {
        val prefs = applicationContext.getSharedPreferences("expense_prefs", Context.MODE_PRIVATE)
        SmsReader.syncFromInbox(applicationContext, prefs.getLong("last_sync_millis", 0L))
        prefs.edit().putLong("last_sync_millis", System.currentTimeMillis()).apply()
        Result.success()
    } catch (e: Exception) { Result.retry() }
}
