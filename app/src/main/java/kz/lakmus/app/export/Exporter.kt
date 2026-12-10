package kz.lakmus.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kz.lakmus.app.data.CheckEntity
import kz.lakmus.app.data.Verdict
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Экспорт: отчёт о проверке в PDF, история в CSV, текстовый результат для «Поделиться». */
object Exporter {

    private val dateFmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("ru"))

    fun verdictColor(v: Verdict) = when (v) {
        Verdict.SAFE -> Color.parseColor("#2BB673")
        Verdict.SUSPICIOUS -> Color.parseColor("#E0A800")
        Verdict.FRAUD -> Color.parseColor("#E5484D")
    }

    /** Короткий текст для «Предупредить близких». */
    fun shareText(c: CheckEntity): String = buildString {
        val emoji = when (c.verdictEnum) { Verdict.SAFE -> "🟢"; Verdict.SUSPICIOUS -> "🟡"; Verdict.FRAUD -> "🔴" }
        appendLine("$emoji Лакмус: ${c.verdictEnum.title} (риск ${c.risk}%)")
        if (c.schemeEnum.name != "NONE") appendLine("Схема: ${c.schemeEnum.title}")
        appendLine()
        appendLine("Сообщение:")
        appendLine("«${c.text.take(500)}»")
        appendLine()
        if (c.summary.isNotBlank()) appendLine(c.summary)
        c.advice.take(3).forEach { appendLine("• $it") }
        appendLine()
        append("Будьте внимательны! Проверено в приложении «Лакмус».")
    }

    suspend fun pdf(context: Context, c: CheckEntity): Uri = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val w = 595
        val h = 842
        val margin = 48f
        val contentW = (w - margin * 2).toInt()
        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
        var canvas = page.canvas
        var y = margin

        fun newPageIfNeeded(need: Float) {
            if (y + need > h - margin) {
                doc.finishPage(page)
                pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
                canvas = page.canvas
                y = margin
            }
        }

        fun text(t: String, size: Float, bold: Boolean = false, color: Int = Color.parseColor("#1D2330"), gapAfter: Float = 6f) {
            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size; this.color = color
                typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            val layout = StaticLayout.Builder.obtain(t, 0, t.length, p, contentW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(2f, 1f).build()
            newPageIfNeeded(layout.height.toFloat())
            canvas.save(); canvas.translate(margin, y); layout.draw(canvas); canvas.restore()
            y += layout.height + gapAfter
        }

        // Шапка с лакмусовой полоской
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        listOf("#2BB673", "#F2C230", "#E5484D").forEachIndexed { i, col ->
            paint.color = Color.parseColor(col)
            canvas.drawRect(margin, y + i * 12f, margin + 10f, y + (i + 1) * 12f, paint)
        }
        canvas.save(); canvas.translate(22f, 0f)
        text("Лакмус — отчёт о проверке", 20f, bold = true, gapAfter = 2f)
        canvas.restore()
        text(dateFmt.format(Date(c.createdAt)) + " · анализ: " + c.sourceEnum.title, 10f, color = Color.GRAY, gapAfter = 18f)

        // Плашка вердикта
        val vc = verdictColor(c.verdictEnum)
        paint.color = vc; paint.alpha = 30
        canvas.drawRoundRect(RectF(margin, y, w - margin, y + 54f), 10f, 10f, paint)
        paint.alpha = 255
        canvas.drawRoundRect(RectF(margin, y, margin + 6f, y + 54f), 3f, 3f, paint)
        val big = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = vc; textSize = 22f; typeface = Typeface.DEFAULT_BOLD }
        canvas.drawText("${c.verdictEnum.title} · ${c.risk}%", margin + 18f, y + 25f, big)
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 11f }
        canvas.drawText("Схема: ${c.schemeEnum.title} · Класс: ${c.categoryEnum.title}", margin + 18f, y + 44f, small)
        y += 70f

        if (c.summary.isNotBlank()) text(c.summary, 12f, gapAfter = 14f)

        text("Сообщение", 13f, bold = true)
        text(c.text, 11f, color = Color.parseColor("#3A4150"), gapAfter = 14f)

        if (c.signs.isNotEmpty()) {
            text("Найденные признаки", 13f, bold = true)
            c.signs.forEach { s ->
                text("• ${s.title}" + if (s.quote.isNotBlank()) " — «${s.quote}»" else "", 11f, bold = true, gapAfter = 1f)
                text("   ${s.explanation}", 10.5f, color = Color.DKGRAY, gapAfter = 6f)
            }
            y += 8f
        }
        if (c.links.isNotEmpty()) {
            text("Ссылки", 13f, bold = true)
            c.links.forEach { l -> text("• ${l.domain}: ${l.reason}", 11f, gapAfter = 3f) }
            y += 8f
        }
        if (c.advice.isNotEmpty()) {
            text("Что делать", 13f, bold = true)
            c.advice.forEach { text("• $it", 11f, gapAfter = 3f) }
            y += 8f
        }
        if (c.note.isNotBlank()) {
            text("Заметка", 13f, bold = true)
            text(c.note, 11f, gapAfter = 10f)
        }
        text("Отчёт сформирован приложением «Лакмус». Оценка носит рекомендательный характер.", 9f, color = Color.GRAY)

        doc.finishPage(page)
        val dir = File(context.cacheDir, "export").apply { mkdirs() }
        val file = File(dir, "lakmus_report_${c.id}.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        uriFor(context, file)
    }

    suspend fun csv(context: Context, items: List<CheckEntity>): Uri = withContext(Dispatchers.IO) {
        fun esc(s: String) = "\"" + s.replace("\"", "\"\"").replace("\n", " ") + "\""
        val sb = StringBuilder("﻿") // BOM, чтобы Excel правильно открыл кириллицу
        sb.appendLine("id;дата;вердикт;риск;офлайн_риск;схема;класс;источник;анализ;избранное;отметка;заметка;текст")
        items.forEach { c ->
            sb.appendLine(
                listOf(
                    c.id.toString(), dateFmt.format(Date(c.createdAt)), c.verdictEnum.title, c.risk.toString(),
                    c.offlineRisk.toString(), esc(c.schemeEnum.title), c.categoryEnum.title, c.senderEnum.title,
                    c.sourceEnum.title, if (c.favorite) "да" else "нет",
                    when (c.feedback) { 1 -> "верно"; -1 -> "ошибка"; else -> "" }, esc(c.note), esc(c.text),
                ).joinToString(";")
            )
        }
        val dir = File(context.cacheDir, "export").apply { mkdirs() }
        val file = File(dir, "lakmus_history.csv")
        file.writeText(sb.toString())
        uriFor(context, file)
    }

    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, context.packageName + ".files", file)

    fun shareFile(context: Context, uri: Uri, mime: String, title: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, title))
    }

    fun shareText(context: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, "Предупредить близких"))
    }
}
