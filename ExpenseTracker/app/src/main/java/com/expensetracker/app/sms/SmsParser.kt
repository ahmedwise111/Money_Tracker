package com.expensetracker.app.sms

import com.expensetracker.app.data.CategoryRule
import com.expensetracker.app.data.Stats
import com.expensetracker.app.data.Transaction
import java.text.SimpleDateFormat
import java.util.Locale

data class ParsedSms(
    val source: String, val amount: Double, val currency: String, val merchant: String,
    val balanceAfter: Double?, val timestampMillis: Long, val isTransfer: Boolean
)

object SmsParser {
    const val SOURCE_BENEFITPAY = "BENEFITPAY"
    const val SOURCE_ALSALAM = "ALSALAM"
    const val SOURCE_BEYON = "BEYON"
    const val SOURCE_STCPAY = "STCPAY"
    val ALL_SOURCES = listOf(SOURCE_BENEFITPAY, SOURCE_ALSALAM, SOURCE_BEYON, SOURCE_STCPAY)

    fun displayName(s: String) = when (s) {
        SOURCE_BENEFITPAY -> "BenefitPay"; SOURCE_ALSALAM -> "Al Salam Bank"
        SOURCE_BEYON -> "Beyon Money"; SOURCE_STCPAY -> "STC Pay"; else -> s
    }

    fun parse(sender: String?, body: String, receivedAt: Long): ParsedSms? {
        val s = (sender ?: "").uppercase(); val l = body.lowercase()
        return when {
            s.contains("BEYON") || l.contains("beyon") -> parseBeyon(body, receivedAt)
            s.contains("SALAM") || l.contains("al salam") || l.contains("alsalam") -> parseAlSalam(body, receivedAt)
            s.contains("STC") || l.contains("stcpay") || l.contains("purchase was made") -> parseStcPay(body, receivedAt)
            s.contains("BENEFIT") || l.contains("benefit") -> parseBenefitPay(body, receivedAt)
            else -> null
        }
    }

    private fun num(s: String) = s.replace(",", "").toDoubleOrNull()
    private fun date(v: String, p: String): Long? = try {
        SimpleDateFormat(p, Locale.ENGLISH).parse(v.trim())?.time
    } catch (e: Exception) { null }

    // Thank you for using card 6848 for BHD -5.630 at TALABAT*Zero Guilt Man, BHR on 2026-08-02 23:13:00. Balance: BHD 21.070.
    private fun parseBeyon(b: String, fb: Long): ParsedSms? {
        val m = Regex("""for\s+([A-Z]{3})\s+-?([\d.,]+)\s+at\s+(.+?)\s+on\s+(\d{4}-\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2})""", RegexOption.IGNORE_CASE).find(b) ?: return null
        val bal = Regex("""Balance:\s*[A-Z]{3}\s*(-?[\d.,]+)""", RegexOption.IGNORE_CASE).find(b)?.groupValues?.get(1)?.let(::num)
        val merchant = m.groupValues[3].trim().removeSuffix(",").replace(Regex(""",\s*[A-Z]{3}$"""), "") // drop ", BHR"
        return ParsedSms(SOURCE_BEYON, num(m.groupValues[2]) ?: return null, m.groupValues[1].uppercase(), merchant,
            bal, date(m.groupValues[4], "yyyy-MM-dd HH:mm:ss") ?: fb, false)
    }

    // Dear Client, BHD 100.000 has been debited from your account XXXX... Your balance is BHD 1193.984 on 29/07/26 at 14:06.
    private fun parseAlSalam(b: String, fb: Long): ParsedSms? {
        val m = Regex("""([A-Z]{3})\s*([\d.,]+)\s+has been debited""", RegexOption.IGNORE_CASE).find(b) ?: return null
        val bal = Regex("""balance is\s*[A-Z]{3}\s*(-?[\d.,]+)""", RegexOption.IGNORE_CASE).find(b)?.groupValues?.get(1)?.let(::num)
        val d = Regex("""on\s+(\d{2}/\d{2}/\d{2})\s+at\s+(\d{2}:\d{2})""").find(b)
        val ts = d?.let { date("${it.groupValues[1]} ${it.groupValues[2]}", "dd/MM/yy HH:mm") } ?: fb
        // bank debit has no merchant -> treated as transfer (excluded from budget unless enabled in Settings)
        return ParsedSms(SOURCE_ALSALAM, num(m.groupValues[2]) ?: return null, m.groupValues[1].uppercase(), "Bank Account Debit", bal, ts, true)
    }

    // SAR 13.000 purchase was made on card (**6474) at KUDU KR 105 on 01/08/26 17:21:07 ... Bal: BHD 21.077
    private fun parseStcPay(b: String, fb: Long): ParsedSms? {
        val m = Regex("""([A-Z]{3})\s*([\d.,]+)\s+purchase was made.*?\sat\s+(.+?)\s+on\s+(\d{2}/\d{2}/\d{2})\s+(\d{2}:\d{2}:\d{2})""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(b) ?: return null
        val bal = Regex("""Bal:\s*[A-Z]{3}\s*(-?[\d.,]+)""", RegexOption.IGNORE_CASE).find(b)?.groupValues?.get(1)?.let(::num)
        return ParsedSms(SOURCE_STCPAY, num(m.groupValues[2]) ?: return null, m.groupValues[1].uppercase(), m.groupValues[3].trim(),
            bal, date("${m.groupValues[4]} ${m.groupValues[5]}", "dd/MM/yy HH:mm:ss") ?: fb, false)
    }

    // OTP messages do not confirm a completed payment -> skipped to avoid false/duplicate spending.
    private const val COUNT_BENEFITPAY_OTP_AS_TRANSFER = false
    private fun parseBenefitPay(b: String, fb: Long): ParsedSms? {
        if (b.lowercase().contains("otp") || b.lowercase().contains("one time password")) {
            if (!COUNT_BENEFITPAY_OTP_AS_TRANSFER) return null
            val m = Regex("""transferred amount of\s*B?D\s*([\d.,]+)""", RegexOption.IGNORE_CASE).find(b) ?: return null
            return ParsedSms(SOURCE_BENEFITPAY, num(m.groupValues[1]) ?: return null, "BHD", "BenefitPay Transfer", null, fb, true)
        }
        val m = Regex("""(?:paid|payment of|purchase of)\s*(?:BHD|BD)?\s*([\d.,]+).*?\sat\s+(.+?)(?:\s+on\b|\.|$)""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(b) ?: return null
        return ParsedSms(SOURCE_BENEFITPAY, num(m.groupValues[1]) ?: return null, "BHD", m.groupValues[2].trim(), null, fb, false)
    }

    fun toTransaction(p: ParsedSms, raw: String, custom: List<CategoryRule> = emptyList()) = Transaction(
        source = p.source, amount = p.amount, currency = p.currency,
        amountBhd = Stats.toBhd(p.amount, p.currency), merchant = p.merchant,
        category = Categorizer.categorize(p.merchant, p.isTransfer, custom),
        balanceAfter = p.balanceAfter, rawMessage = raw, timestampMillis = p.timestampMillis, isTransfer = p.isTransfer
    )
}
