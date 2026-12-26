package com.app.farine.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.app.farine.data.remote.RecipeScanService
import com.app.farine.data.remote.ScannedRecipeDraft
import com.app.farine.data.security.ApiKeyStore
import kotlinx.coroutines.launch

@Composable
fun ScanRecipeScreen(
    apiKeyStore: ApiKeyStore,
    onSaveDraft: (ScannedRecipeDraft) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val service = remember { RecipeScanService() }
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var draft by remember { mutableStateOf<ScannedRecipeDraft?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = ImageDecoderHelper.decodeUriSampled(
                context = context,
                uri = uri,
                reqWidth = 1280,
                reqHeight = 1280
            )
            if (decoded != null) {
                bitmap = decoded
                error = null
            } else {
                error = "No se pudo cargar la imagen seleccionada"
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Foto de receta", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { galleryLauncher.launch("image/*") }) { Text("Elegir imagen") }
            Button(
                enabled = bitmap != null && !loading,
                onClick = {
                    val bmp = bitmap ?: return@Button
                    loading = true; error = null
                    scope.launch {
                        val apiKey = apiKeyStore.readApiKey().orEmpty()
                        service.extractRecipe(apiKey, bmp).fold(
                            onSuccess = { draft = it; loading = false },
                            onFailure = { error = it.message ?: "Error al escanear"; loading = false }
                        )
                    }
                }
            ) { Text(if (loading) "Analizando..." else "Analizar receta") }
        }
        bitmap?.let { bmp ->
            Image(bitmap = bmp.asImageBitmap(), contentDescription = "Vista previa", modifier = Modifier.fillMaxWidth().height(220.dp))
        }
        error?.let { Card { Text(it, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.error) } }
        draft?.let { current ->
            var title by remember(current) { mutableStateOf(current.title) }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Titulo") }, modifier = Modifier.fillMaxWidth())
            Text("Ingredientes detectados: ${current.ingredients.size}", style = MaterialTheme.typography.titleSmall)
            current.ingredients.forEach { ing ->
                Text("- ${ing.quantity} ${ing.unit} ${ing.name}".trim())
            }
            Text("Pasos detectados: ${current.steps.size}", style = MaterialTheme.typography.titleSmall)
            current.steps.forEachIndexed { idx, step -> Text("${idx + 1}. $step") }
            Button(onClick = { onSaveDraft(current.copy(title = title.trim().ifEmpty { "Receta escaneada" })) }) {
                Text("Guardar receta")
            }
        }
    }
}
