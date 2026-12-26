package com.app.farine.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream

data class RecipePhotoDraft(
    val id: Long = 0L,
    val title: String = "Borrador foto",
    val photoPath: String = "",
    val notes: String = "",
    val ingredientsText: String = "",
    val stepsText: String = "",
    val status: String = "DRAFT_PHOTO"
)

@Composable
fun PhotoRecipeScreen(
    initialDraft: RecipePhotoDraft? = null,
    onSaveDraft: (RecipePhotoDraft) -> Unit,
    onProcessWithGemini: ((RecipePhotoDraft) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draftId by remember(initialDraft) { mutableStateOf(initialDraft?.id ?: 0L) }
    var title by remember(initialDraft) { mutableStateOf(initialDraft?.title ?: "Borrador foto") }
    var photoPath by remember(initialDraft) { mutableStateOf(initialDraft?.photoPath ?: "") }
    var notes by remember(initialDraft) { mutableStateOf(initialDraft?.notes ?: "") }
    var ingredientsText by remember(initialDraft) { mutableStateOf(initialDraft?.ingredientsText ?: "") }
    var stepsText by remember(initialDraft) { mutableStateOf(initialDraft?.stepsText ?: "") }
    val sampledPhotoBitmap by rememberSampledFileBitmap(
        photoPath = photoPath,
        reqWidth = 1280,
        reqHeight = 1280
    )
    var bitmap by remember(photoPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(sampledPhotoBitmap) {
        if (sampledPhotoBitmap != null) {
            bitmap = sampledPhotoBitmap
        }
    }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    fun persistBitmap(bmp: Bitmap): String {
        val dir = File(context.filesDir, "recipe_photos").apply { mkdirs() }
        val file = File(dir, "receta_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 88, out) }
        return file.absolutePath
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = ImageDecoderHelper.decodeUriSampled(
                context = context,
                uri = uri,
                reqWidth = 1280,
                reqHeight = 1280
            ) ?: return@launch
            bitmap = decoded
            photoPath = persistBitmap(decoded)
            statusMsg = "Foto asociada al borrador."
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Foto de receta (Borrador)", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { galleryLauncher.launch("image/*") }) { Text("Elegir foto") }
            if (onProcessWithGemini != null && photoPath.isNotBlank()) {
                OutlinedButton(onClick = {
                    onProcessWithGemini(
                        RecipePhotoDraft(draftId, title.trim().ifEmpty { "Borrador foto" }, photoPath, notes, ingredientsText, stepsText, "PENDING_OCR")
                    )
                }) { Text("Procesar luego / IA") }
            }
        }
        bitmap?.let { bmp ->
            Image(bitmap = bmp.asImageBitmap(), contentDescription = "Foto asociada", modifier = Modifier.fillMaxWidth().height(200.dp))
        }
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Titulo del borrador") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notas / Fuente") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = ingredientsText,
            onValueChange = { ingredientsText = it },
            label = { Text("Ingredientes (editable)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = stepsText,
            onValueChange = { stepsText = it },
            label = { Text("Preparacion (editable)") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            enabled = photoPath.isNotBlank() || title.isNotBlank(),
            onClick = {
                val saved = RecipePhotoDraft(
                    id = draftId,
                    title = title.trim().ifEmpty { "Borrador foto" },
                    photoPath = photoPath,
                    notes = notes.trim(),
                    ingredientsText = ingredientsText.trim(),
                    stepsText = stepsText.trim(),
                    status = "DRAFT_PHOTO"
                )
                onSaveDraft(saved)
                statusMsg = "Borrador guardado."
            }
        ) { Text(if (draftId == 0L) "Crear borrador con foto" else "Guardar cambios del borrador") }
        statusMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
