package com.expensetracker.app.sms

import android.content.Context
import android.provider.Telephony
import com.expensetracker.app.data.AppDatabase

object SmsReader {
    /** Reads SMS newer than [sinceMillis], parses recognised messages, inserts new ones. Returns count added. */
    suspend fun syncFromInbox(context: Context, sinceMillis: Long = 0L): Int {
        val dao = AppDatabase.getInstance(context).transactionDao()
        val rules = dao.getRulesOnce()
        var inserted = 0
        val cursor = context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
            "${Telephony.Sms.DATE} > ?", arrayOf(sinceMillis.toString()), "${Telephony.Sms.DATE} ASC"
        ) ?: return 0
        cursor.use {
            val a = it.getColumnIndex(Telephony.Sms.ADDRESS); val b = it.getColumnIndex(Telephony.Sms.BODY); val d = it.getColumnIndex(Telephony.Sms.DATE)
            while (it.moveToNext()) {
                val body = it.getString(b) ?: continue
                if (dao.findByRaw(body) != null) continue
                val parsed = SmsParser.parse(it.getString(a), body, it.getLong(d)) ?: continue
                dao.insert(SmsParser.toTransaction(parsed, body, rules)); inserted++
            }
        }
        return inserted
    }
}
