package com.tarnished.compendium.ui

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.tarnished.compendium.UiState
import com.tarnished.compendium.data.CompendiumData
import com.tarnished.compendium.domain.HuntHistory
import com.tarnished.compendium.domain.HuntRules
import com.tarnished.compendium.domain.formatNumber
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Builds shareable progress text and a locally rendered 1080x1350 image. */
object ProgressShare {
    const val IMAGE_WIDTH = 1080
    const val IMAGE_HEIGHT = 1350

    private fun progressValues(data: CompendiumData, state: UiState): List<Pair<String, String>> {
        val total = data.bosses.size
        val killed = state.killed.size
        val percent = if (total > 0) killed * 100 / total else 0
        val mainsTotal = data.meta.mains
        val mainsKilled = data.bosses.count { it.isMain && it.id in state.killed }
        val runes = state.killed.mapNotNull { data.bossById[it]?.runes }.sumOf { it.toLong() }
        val deaths = state.deaths.values.sum()
        val title = HuntRules.titleProgress(killed, total).current.name
        val summary = HuntHistory.summarize(state.huntEvents)
        return listOf(
            "Foes slain" to "$killed / $total ($percent%)",
            "Main bosses" to "$mainsKilled / $mainsTotal",
            "Runes earned" to formatNumber(runes),
            "Deaths recorded" to formatNumber(deaths),
            "Current title" to title,
            "Hunt sessions" to summary.sessions.size.toString(),
            "Best kill streak" to summary.bestStreak.toString(),
            "Tracked bosses" to summary.bossStats.size.toString()
        )
    }

    fun buildText(data: CompendiumData, state: UiState): String = buildString {
        val total = data.bosses.size
        val killed = state.killed.size
        val percent = if (total > 0) killed * 100 / total else 0
        val summary = HuntHistory.summarize(state.huntEvents)
        appendLine("Tarnished Compendium — Hunt Ledger")
        appendLine("Foes slain: $killed / $total ($percent%)")
        progressValues(data, state).drop(1).forEach { (label, value) ->
            appendLine("$label: $value")
        }
        if (summary.sessions.isNotEmpty()) {
            appendLine("Recent sessions:")
            summary.sessions.takeLast(3).reversed().forEach { session ->
                val clears = session.fastestClearSeconds?.let {
                    "fastest clear ${HuntHistory.formatClearTime(it)}"
                } ?: "no timed clear"
                appendLine("• ${session.kills} kills · ${session.deaths} deaths · $clears")
            }
        }
        val topClears = summary.bossStats
            .filter { it.kills > 0 && it.clearSeconds != null }
            .take(3)
        if (topClears.isNotEmpty()) {
            appendLine("Timed clears:")
            topClears.forEach { stat ->
                val name = data.bossById[stat.bossId]?.name ?: stat.bossId
                appendLine(
                    "• $name — ${HuntHistory.formatClearTime(stat.clearSeconds)} " +
                        "(avg ${String.format(Locale.US, "%.1f", stat.averageDeaths)} deaths/kill)"
                )
            }
        }
        appendLine("#EldenRing #TarnishedCompendium")
    }

    fun shareText(context: Context, data: CompendiumData, state: UiState) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Tarnished Compendium progress")
            putExtra(Intent.EXTRA_TEXT, buildText(data, state))
        }
        launchChooser(context, send, "Share progress text")
    }

    suspend fun shareImage(context: Context, data: CompendiumData, state: UiState) {
        val appContext = context.applicationContext
        val uri = withContext(Dispatchers.IO) {
            val bitmap = renderImage(data, state)
            val dir = File(appContext.filesDir, "share").apply { mkdirs() }
            val file = File(dir, "tarnished-progress.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
            FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        }
        withContext(Dispatchers.Main) {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Tarnished Compendium progress")
                putExtra(Intent.EXTRA_TEXT, buildText(data, state))
                clipData = ClipData.newRawUri("Tarnished Compendium progress", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            launchChooser(context, send, "Share progress image")
        }
    }

    private fun launchChooser(context: Context, target: Intent, title: String) {
        val chooser = Intent.createChooser(target, title)
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun renderImage(data: CompendiumData, state: UiState): Bitmap {
        val width = IMAGE_WIDTH
        val height = IMAGE_HEIGHT
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val full = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(Color.rgb(30, 22, 14), Color.rgb(13, 10, 7), Color.rgb(8, 6, 5)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(full, background)

        // Concentric chart arcs and faint rays.
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(42, 201, 164, 92)
        }
        val brightArc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = Color.argb(170, 243, 220, 155)
            strokeCap = Paint.Cap.ROUND
        }
        val cx = width * 0.84f
        val cy = height * 0.2f
        for (radius in floatArrayOf(180f, 300f, 430f, 570f, 720f)) {
            canvas.drawCircle(cx, cy, radius, arcPaint.apply { strokeWidth = 2f })
        }
        canvas.drawArc(RectF(cx - 430f, cy - 430f, cx + 430f, cy + 430f), -120f, 92f, false, brightArc)
        canvas.drawArc(RectF(cx - 570f, cy - 570f, cx + 570f, cy + 570f), 30f, 58f, false, brightArc)
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(22, 201, 164, 92)
            strokeWidth = 1.5f
        }
        for (i in 0 until 36) {
            val angle = Math.toRadians((i * 10).toDouble())
            val r1 = 120f
            val r2 = 820f
            canvas.drawLine(
                cx + kotlin.math.cos(angle).toFloat() * r1,
                cy + kotlin.math.sin(angle).toFloat() * r1,
                cx + kotlin.math.cos(angle).toFloat() * r2,
                cy + kotlin.math.sin(angle).toFloat() * r2,
                rayPaint
            )
        }
        val hatchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(16, 201, 164, 92)
            strokeWidth = 2f
        }
        var hatchX = -height.toFloat()
        while (hatchX < width) {
            canvas.drawLine(hatchX, height.toFloat(), hatchX + height, 0f, hatchPaint)
            hatchX += 42f
        }

        val margin = 84f
        val gold = Color.rgb(243, 220, 155)
        val goldMid = Color.rgb(201, 164, 92)
        val bone = Color.rgb(239, 227, 203)
        val dim = Color.rgb(205, 188, 158)
        val ash = Color.rgb(154, 137, 112)

        fun paint(size: Float, color: Int, bold: Boolean = false, serif: Boolean = true) =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                typeface = Typeface.create(if (serif) "serif" else "sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            }

        fun fit(p: Paint, text: String, maxWidth: Float): String {
            if (p.measureText(text) <= maxWidth) return text
            var end = text.length
            while (end > 1 && p.measureText(text.substring(0, end) + "…") > maxWidth) end--
            return text.substring(0, end).trimEnd() + "…"
        }

        val kicker = paint(30f, goldMid, bold = true, serif = false).apply {
            letterSpacing = 0.22f
        }
        canvas.drawText("TARNISHED COMPENDIUM", margin, 130f, kicker)
        val heading = paint(86f, bone, bold = true)
        canvas.drawText("Hunt Ledger", margin, 238f, heading)
        val sub = paint(30f, dim, serif = false)
        canvas.drawText("Progress Report", margin, 292f, sub)
        val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                margin, 0f, width - margin, 0f,
                intArrayOf(gold, Color.argb(40, 201, 164, 92), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
            strokeWidth = 3f
        }
        canvas.drawLine(margin, 332f, width - margin, 332f, rule)

        // Hero percent and progress arc.
        val total = data.bosses.size
        val killed = state.killed.size
        val percent = if (total > 0) killed * 100 / total else 0
        val ringRect = RectF(margin, 392f, margin + 250f, 642f)
        val ringTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 18f
            color = Color.argb(70, 58, 47, 29)
        }
        canvas.drawArc(ringRect, -90f, 360f, false, ringTrack)
        val ringFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 18f
            strokeCap = Paint.Cap.ROUND
            color = gold
        }
        canvas.drawArc(ringRect, -90f, 360f * (percent / 100f), false, ringFill)
        val ringGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            color = Color.argb(120, 243, 220, 155)
        }
        canvas.drawArc(ringRect, -90f, 360f * (percent / 100f), false, ringGlow)
        val pctPaint = paint(74f, gold, bold = true).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("$percent%", margin + 125f, 542f, pctPaint)
        val slainLabel = paint(24f, ash, bold = true, serif = false).apply {
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
        }
        canvas.drawText("SLAIN", margin + 125f, 584f, slainLabel)

        val titleProgress = HuntRules.titleProgress(killed, total)
        val titleX = margin + 300f
        val eyebrow = paint(24f, goldMid, bold = true, serif = false).apply { letterSpacing = 0.14f }
        canvas.drawText("CURRENT TITLE", titleX, 448f, eyebrow)
        val titlePaint = paint(52f, bone, bold = true)
        canvas.drawText(fit(titlePaint, titleProgress.current.name, width - titleX - margin), titleX, 516f, titlePaint)
        val countPaint = paint(30f, dim, serif = false)
        canvas.drawText("$killed of $total foes slain", titleX, 570f, countPaint)
        val nextText = titleProgress.next?.let { "Next: ${it.name}" } ?: "Every title milestone earned"
        canvas.drawText(fit(countPaint, nextText, width - titleX - margin), titleX, 616f, countPaint)

        // Stats grid.
        val values = progressValues(data, state).drop(1).take(6)
        val gridTop = 730f
        val cellW = (width - margin * 2f) / 2f
        val cellH = 148f
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 26, 20, 14)
            style = Paint.Style.FILL
        }
        val cardLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(80, 201, 164, 92)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val labelPaint = paint(23f, ash, bold = true, serif = false).apply { letterSpacing = 0.14f }
        val valuePaint = paint(42f, bone, bold = true)
        values.forEachIndexed { index, (label, value) ->
            val col = index % 2
            val row = index / 2
            val left = margin + col * (cellW + 20f)
            val top = gridTop + row * (cellH + 20f)
            val rect = RectF(left, top, left + cellW - 20f, top + cellH)
            canvas.drawRoundRect(rect, 22f, 22f, cardPaint)
            canvas.drawRoundRect(rect, 22f, 22f, cardLine)
            canvas.drawText(label.uppercase(), left + 28f, top + 50f, labelPaint)
            canvas.drawText(fit(valuePaint, value, cellW - 76f), left + 28f, top + 110f, valuePaint)
        }

        // Footer seal and note.
        val sealY = 1260f
        val sealPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldMid
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawCircle(margin + 24f, sealY - 10f, 22f, sealPaint)
        val markPath = Path().apply {
            moveTo(margin + 24f, sealY - 24f)
            lineTo(margin + 34f, sealY - 8f)
            lineTo(margin + 24f, sealY + 2f)
            lineTo(margin + 14f, sealY - 8f)
            close()
        }
        canvas.drawPath(markPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold })
        val footer = paint(24f, dim, serif = false)
        canvas.drawText("Offline ledger · no account · generated on this device", margin + 64f, sealY, footer)
        val stamp = paint(22f, goldMid, bold = true, serif = false).apply {
            textAlign = Paint.Align.RIGHT
            letterSpacing = 0.1f
        }
        canvas.drawText("ELDEN RING", width - margin, sealY, stamp)
        return bitmap
    }
}
