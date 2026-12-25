package com.app.farine.ui.attachments

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

object RecipeAttachmentsHelper {

    fun galleryDir(context: Context, recipeId: String): File =
        File(context.filesDir, "recetas/$recipeId/galeria").apply { mkdirs() }

    fun listAttachments(context: Context, recipeId: String): List<File> =
        galleryDir(context, recipeId)
            .listFiles()
            ?.filter { it.isFile }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    fun importAttachment(context: Context, recipeId: String, sourceUri: Uri): File? {
        val resolver = context.contentResolver
        val mime = resolver.getType(sourceUri)
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "jpg"
        val target = File(
            galleryDir(context, recipeId),
            "adj_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext"
        )

        resolver.openInputStream(sourceUri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null

        return target
    }

    fun uriForFile(context: Context, file: File): Uri =
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

    fun mimeTypeForFile(file: File): String {
        val ext = file.extension.lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "image/*"
    }

    fun viewIntent(context: Context, file: File): Intent {
        val uri = uriForFile(context, file)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeTypeForFile(file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun shareIntent(context: Context, files: List<File>): Intent? {
        if (files.isEmpty()) return null
        val uris = ArrayList(files.map { uriForFile(context, it) })

        return if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeTypeForFile(files.first())
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.let { Intent.createChooser(it, "Compartir adjuntos") }
    }

    fun deleteFiles(files: Collection<File>): Int =
        files.count { it.exists() && it.delete() }
}