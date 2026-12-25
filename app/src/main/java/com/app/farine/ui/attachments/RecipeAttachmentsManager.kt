package com.app.farine.ui.attachments

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private val BLOCKED_EXTENSIONS = setOf(
    "apk", "exe", "bat", "cmd", "sh", "msi", "jar", "com", "scr", "ps1", "vbs", "wsf", "bin", "deb", "rpm"
)

private val ALLOWED_EXTENSIONS = setOf(
    "pdf", "md", "doc", "docx", "txt", "rtf", "odt", "csv", "xls", "xlsx",
    "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic",
    "mp3", "m4a", "wav", "ogg", "aac", "flac", "mp4", "mkv", "webm", "3gp"
)

object AttachmentClipboard {
    var sourceRecipeId: String? = null
    var sourceFileName: String? = null
}

fun isAttachmentAllowed(fileName: String, mimeType: String?): Boolean {
    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    if (ext in BLOCKED_EXTENSIONS) return false
    if (ext in ALLOWED_EXTENSIONS) return true
    val mime = mimeType?.lowercase(Locale.ROOT).orEmpty()
    return mime.startsWith("image/") || mime.startsWith("audio/") || mime.startsWith("video/") || mime == "application/pdf"
}

fun recipeAttachmentsDir(context: Context, recipeId: String): File {
    val safeId = recipeId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    return File(context.filesDir, "recipes/$safeId/attachments").apply { mkdirs() }
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) {
                val name = cursor.getString(idx)
                if (!name.isNullOrBlank()) return name
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "adjunto"
}

private fun uniqueTargetFile(dir: File, desiredName: String): File {
    val clean = desiredName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "adjunto" }
    var candidate = File(dir, clean)
    if (!candidate.exists()) return candidate
    val base = clean.substringBeforeLast('.', clean)
    val ext = if ('.' in clean) ".${clean.substringAfterLast('.')}" else ""
    var n = 1
    while (candidate.exists()) {
        candidate = File(dir, "$base ($n)$ext")
        n++
    }
    return candidate
}

fun importAttachmentUri(context: Context, recipeId: String, uri: Uri): Result<File> {
    val name = queryDisplayName(context, uri)
    val mime = context.contentResolver.getType(uri)
    if (!isAttachmentAllowed(name, mime)) {
        return Result.failure(IllegalArgumentException("Tipo de archivo bloqueado por seguridad: $name"))
    }
    return runCatching {
        val dir = recipeAttachmentsDir(context, recipeId)
        val outFile = uniqueTargetFile(dir, name)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output) }
        } ?: error("No se pudo leer el archivo seleccionado.")
        outFile
    }
}

fun migrateClipboardAttachmentTo(context: Context, targetRecipeId: String): Result<File> {
    val srcRecipe = AttachmentClipboard.sourceRecipeId ?: return Result.failure(IllegalStateException("Portapapeles vacío."))
    val srcName = AttachmentClipboard.sourceFileName ?: return Result.failure(IllegalStateException("Portapapeles vacío."))
    if (srcRecipe == targetRecipeId) {
        return Result.failure(IllegalStateException("El archivo ya pertenece a esta receta."))
    }
    val srcFile = File(recipeAttachmentsDir(context, srcRecipe), srcName)
    if (!srcFile.exists()) {
        AttachmentClipboard.sourceRecipeId = null
        AttachmentClipboard.sourceFileName = null
        return Result.failure(IllegalStateException("El archivo origen ya no existe."))
    }
    val dstDir = recipeAttachmentsDir(context, targetRecipeId)
    val dstFile = uniqueTargetFile(dstDir, srcFile.name)
    srcFile.copyTo(dstFile, overwrite = false)
    if (!srcFile.delete()) {
        dstFile.delete()
        return Result.failure(IllegalStateException("No se pudo completar la migración (falló borrado en origen)."))
    }
    AttachmentClipboard.sourceRecipeId = null
    AttachmentClipboard.sourceFileName = null
    return Result.success(dstFile)
}

fun shareAttachmentFile(context: Context, file: File) {
    val authority = "${context.packageName}.fileprovider"
    val uri = FileProvider.getUriForFile(context, authority, file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "*/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Enviar archivo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeAttachmentsScreen(
    recipeId: String,
    isRecipeProcessed: Boolean,
    onPickFile: () -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    var files by remember(recipeId) {
        mutableStateOf(recipeAttachmentsDir(context, recipeId).listFiles()?.filter { it.isFile }?.sortedBy { it.name.lowercase() } ?: emptyList())
    }
    var selectedName by remember(recipeId) { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        files = recipeAttachmentsDir(context, recipeId)
            .listFiles()
            ?.filter { it.isFile }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
    }

    val selectedFile = files.firstOrNull { it.name == selectedName }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Adjuntos") },
                actions = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Salir de adjuntos")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isRecipeProcessed) {
                Surface(color = MaterialTheme.colorScheme.errorContainer) {
                    Text(
                        "Adjuntos disponible solo para recetas procesadas.",
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onPickFile,
                    enabled = isRecipeProcessed,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Adjuntar")
                }
                OutlinedButton(
                    onClick = {
                        migrateClipboardAttachmentTo(context, recipeId)
                            .onSuccess {
                                status = "Migrado a esta receta: ${it.name}"
                                refresh()
                            }
                            .onFailure { status = it.message }
                    },
                    enabled = isRecipeProcessed && AttachmentClipboard.sourceFileName != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Pegar")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        selectedFile?.let {
                            AttachmentClipboard.sourceRecipeId = recipeId
                            AttachmentClipboard.sourceFileName = it.name
                            status = "Listo para migrar: ${it.name}"
                        }
                    },
                    enabled = isRecipeProcessed && selectedFile != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Copiar")
                }
                OutlinedButton(
                    onClick = {
                        selectedFile?.let { shareAttachmentFile(context, it) }
                    },
                    enabled = isRecipeProcessed && selectedFile != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Enviar")
                }
                OutlinedButton(
                    onClick = {
                        selectedFile?.let {
                            val deleted = it.delete()
                            status = if (deleted) "Eliminado: ${it.name}" else "No se pudo eliminar."
                            selectedName = null
                            refresh()
                        }
                    },
                    enabled = isRecipeProcessed && selectedFile != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar")
                }
            }

            status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(files, key = { it.name }) { file ->
                    val isSelected = file.name == selectedName
                    Surface(
                        tonalElevation = if (isSelected) 4.dp else 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedName = file.name }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(file.name, modifier = Modifier.weight(1f))
                            Text("${file.length() / 1024} KB", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}