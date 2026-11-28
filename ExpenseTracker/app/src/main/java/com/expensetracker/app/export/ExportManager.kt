package com.expensetracker.app.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.expensetracker.app.data.Category
import com.expensetracker.app.data.Stats
import com.expensetracker.app.data.Transaction
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExportManager {
    private val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH)
    private val header = listOf("Date", "Source", "Merchant", "Category", "Amount", "Currency", "Amount (BHD)", "Balance after")

    private fun dir(c: Context) = File(c.getExternalFilesDir(null), "exports").apply { mkdirs() }
    private fun rows(tx: List<Transaction>): List<List<Any?>> = tx.sortedBy { it.timestampMillis }.map {
        listOf(fmt.format(Date(it.timestampMillis)), it.source, it.merchant, Category.display(it.category),
            it.amount, it.currency, it.amountBhd, it.balanceAfter)
    }

    fun exportCsv(c: Context, tx: List<Transaction>): File {
        val f = File(dir(c), "expenses_${System.currentTimeMillis()}.csv")
        f.bufferedWriter().use { w ->
            fun q(v: Any?) = "\"" + (v?.toString() ?: "").replace("\"", "\"\"") + "\""
            w.write(header.joinToString(",") { q(it) } + "\n")
            rows(tx).forEach { r -> w.write(r.joinToString(",") { q(it) } + "\n") }
            w.write("\n" + listOf("Category", "Total (BHD)").joinToString(",") { q(it) } + "\n")
            Stats.categoryTotals(tx).forEach { w.write("${q(Category.display(it.first))},${q("%.3f".format(Locale.US, it.second))}\n") }
        }
        return f
    }

    /** Minimal .xlsx writer (no external library): sheet 1 = transactions, sheet 2 = category summary. */
    fun exportExcel(c: Context, tx: List<Transaction>): File {
        val f = File(dir(c), "expenses_${System.currentTimeMillis()}.xlsx")
        val s1 = listOf(header) + rows(tx)
        val s2 = listOf(listOf<Any?>("Category", "Total (BHD)")) + Stats.categoryTotals(tx).map { listOf<Any?>(Category.display(it.first), it.second) }
        ZipOutputStream(f.outputStream()).use { z ->
            fun put(name: String, text: String) { z.putNextEntry(ZipEntry(name)); z.write(text.toByteArray()); z.closeEntry() }
            val xml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            put("[Content_Types].xml", "$xml<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
                "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
                "<Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/></Types>")
            put("_rels/.rels", "$xml<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>")
            put("xl/workbook.xml", "$xml<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" " +
                "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>" +
                "<sheet name=\"Transactions\" sheetId=\"1\" r:id=\"rId1\"/><sheet name=\"Category Summary\" sheetId=\"2\" r:id=\"rId2\"/></sheets></workbook>")
            put("xl/_rels/workbook.xml.rels", "$xml<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
                "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet2.xml\"/></Relationships>")
            put("xl/worksheets/sheet1.xml", sheet(xml, s1))
            put("xl/worksheets/sheet2.xml", sheet(xml, s2))
        }
        return f
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    private fun sheet(xml: String, data: List<List<Any?>>): String {
        val sb = StringBuilder("$xml<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>")
        data.forEachIndexed { r, row ->
            sb.append("<row r=\"${r + 1}\">")
            row.forEachIndexed { cIdx, v ->
                val ref = ('A' + cIdx).toString() + (r + 1)
                when (v) {
                    null -> {}
                    is Number -> sb.append("<c r=\"$ref\"><v>$v</v></c>")
                    else -> sb.append("<c r=\"$ref\" t=\"inlineStr\"><is><t>${esc(v.toString())}</t></is></c>")
                }
            }
            sb.append("</row>")
        }
        return sb.append("</sheetData></worksheet>").toString()
    }

    fun share(c: Context, file: File) {
        val uri = FileProvider.getUriForFile(c, "com.expensetracker.app.fileprovider", file)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = if (file.extension == "csv") "text/csv" else "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        c.startActivity(Intent.createChooser(i, "Export expenses").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
