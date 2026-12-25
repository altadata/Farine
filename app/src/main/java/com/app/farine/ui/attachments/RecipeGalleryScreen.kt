package com.app.farine.ui.attachments

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeGalleryScreen(
    recipeId: String,
    onExitGallery: () -> Unit,
    onAttachmentSelected: (File) -> Unit = {}
) {
    val context = LocalContext.current
    var files by remember(recipeId) {
        mutableStateOf(RecipeAttachmentsHelper.listAttachments(context, recipeId))
    }
    var selected by remember { mutableStateOf(setOf<String>()) }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { RecipeAttachmentsHelper.importAttachment(context, recipeId, it) }
            files = RecipeAttachmentsHelper.listAttachments(context, recipeId)
        }
    }

    val selectedFiles = files.filter { it.absolutePath in selected }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Galería (${files.size})") },
                navigationIcon = {
                    IconButton(onClick = onExitGallery) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Salir de la galería"
                        )
                    }
                },
                actions = {
                    if (selectedFiles.isNotEmpty()) {
                        IconButton(onClick = {
                            RecipeAttachmentsHelper.shareIntent(context, selectedFiles)?.let {
                                context.startActivity(it)
                            }
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = "Compartir")
                        }
                        IconButton(onClick = {
                            RecipeAttachmentsHelper.deleteFiles(selectedFiles)
                            selected = emptySet()
                            files = RecipeAttachmentsHelper.listAttachments(context, recipeId)
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar")
                        }
                    }
                    IconButton(onClick = {
                        pickMediaLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = "Agregar a galería")
                    }
                }
            )
        }
    ) { padding ->
        if (files.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Sin archivos adjuntos en esta receta.")
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 110.dp),
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(files, key = { it.absolutePath }) { file ->
                    val isSelected = file.absolutePath in selected
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clickable {
                                if (selected.isNotEmpty()) {
                                    selected = if (isSelected) selected - file.absolutePath else selected + file.absolutePath
                                } else {
                                    onAttachmentSelected(file)
                                    val intent = RecipeAttachmentsHelper.viewIntent(context, file)
                                    context.startActivity(Intent.createChooser(intent, "Abrir con"))
                                }
                            }
                    ) {
                        AsyncImage(
                            model = file,
                            contentDescription = file.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { checked ->
                                selected = if (checked) selected + file.absolutePath else selected - file.absolutePath
                            },
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}