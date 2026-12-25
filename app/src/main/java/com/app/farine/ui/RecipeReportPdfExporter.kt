package com.app.farine.ui

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object RecipeReportPdfExporter {
    fun exportAndShare(context: Context, draft: NewRecipeDraftState) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true }
        val headerPaint = Paint().apply { textSize = 12f; isFakeBoldText = true }
        val bodyPaint = Paint().apply { textSize = 11f }

        var y = 48f
        val left = 40f
        val title = draft.recipeName.ifBlank { "Receta sin titulo" }
        canvas.drawText("INFORME DE RECETA — $title", left, y, titlePaint)
        y += 24f
        canvas.drawText("Categoria: ${draft.category.ifBlank { "-" }}   |   Estatus: ${draft.status}", left, y, bodyPaint)
        y += 28f

        canvas.drawText("Ingredientes", left, y, headerPaint)
        y += 18f
        draft.ingredients.filter { it.name.isNotBlank() }.forEach { ing ->
            if (y > 790f) return@forEach
            val tag = if (ing.isFlour) "[Harina] " else ""
            val qty = if (ing.amount.isNotBlank()) ": ${ing.amount} ${ing.unit}" else ""
            canvas.drawText("• $tag${ing.name}$qty", left + 8f, y, bodyPaint)
            y += 16f
        }
        y += 12f

        canvas.drawText("Preparaciones", left, y, headerPaint)
        y += 18f
        draft.preparations.filter { it.title.isNotBlank() || it.details.isNotBlank() }.forEach { prep ->
            if (y > 790f) return@forEach
            val pTitle = prep.title.ifBlank { "Preparacion" }
            val extra = listOf(prep.details, prep.estimatedTime).filter { it.isNotBlank() }.joinToString(" · ")
            val line = if (extra.isBlank()) "• $pTitle" else "• $pTitle ($extra)"
            canvas.drawText(line, left + 8f, y, bodyPaint)
            y += 16f
        }
        y += 12f

        canvas.drawText("Elaboracion", left, y, headerPaint)
        y += 18f
        draft.steps.filter { it.description.isNotBlank() }.forEachIndexed { idx, step ->
            if (y > 790f) return@forEachIndexed
            val meta = if (step.time.isNotBlank()) " [${step.time}]" else ""
            canvas.drawText("${idx + 1}. ${step.description}$meta", left + 8f, y, bodyPaint)
            y += 16f
        }

        if (draft.notes.isNotBlank() && y < 780f) {
            y += 12f
            canvas.drawText("Notas: ${draft.notes}", left, y, bodyPaint)
        }

        doc.finishPage(page)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "receta" }
        val outFile = File(dir, "${safeName}_informe.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("Informe PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Compartir informe PDF").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}