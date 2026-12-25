package com.app.farine.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun FarineHomeDashboard(
    onPhotoClick: () -> Unit,
    onRecipeClick: () -> Unit,
    onAddFileClick: () -> Unit,
    onPasteGalleryClick: () -> Unit,
    onSearchClick: () -> Unit,
    statusMessage: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Farine",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Selecciona cómo deseas iniciar o consultar una receta.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!statusMessage.isNullOrBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Text(
                    text = statusMessage,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        val actions = listOf(
            Triple("Foto", "Tomar foto a la receta, validar y editar", Icons.Default.CameraAlt) to onPhotoClick,
            Triple("Receta", "Abrir plantilla, últimas 10 editadas y estados", Icons.Default.EditNote) to onRecipeClick,
            Triple("Agregar", "Buscar imagen en archivos e importar receta", Icons.Default.AddPhotoAlternate) to onAddFileClick,
            Triple("Pegar", "Seleccionar imagen desde galería e importar", Icons.Default.Collections) to onPasteGalleryClick,
            Triple("Buscar", "Ventana de búsqueda y listado de recetas", Icons.Default.Search) to onSearchClick
        )

        actions.forEach { (meta, onClick) ->
            val (title, subtitle, icon) = meta
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(imageVector = icon, contentDescription = title)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun filterRecipesByPattern(recipes: List<RecipeSummaryUi>, pattern: String): List<RecipeSummaryUi> {
    val tokens = pattern
        .trim()
        .lowercase(Locale.getDefault())
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
    if (tokens.isEmpty()) return recipes
    return recipes.filter { r ->
        val ingredientsText = r.ingredients.joinToString(" ") { it.name }
        val haystack = "${r.name} ${r.category} ${r.status} $ingredientsText".lowercase(Locale.getDefault())
        tokens.all { token -> haystack.contains(token) }
    }
}

@Composable
fun SearchRecipesScreen(
    recipes: List<RecipeSummaryUi>,
    onSelectRecipe: (RecipeSummaryUi) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    var appliedPattern by remember { mutableStateOf("") }

    val results = remember(appliedPattern, recipes) {
        filterRecipesByPattern(recipes, appliedPattern)
    }

    fun executeSearch() {
        appliedPattern = query.trim()
        keyboardController?.hide()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Buscar recetas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onBack) { Text("Volver") }
        }

        // Mecanismo de búsqueda: recuadro de palabras patrón + ícono de lupa para activar
        OutlinedTextField(
            value = query,
            onValueChange = { newText ->
                query = newText
                if (newText.isBlank() && appliedPattern.isNotBlank()) {
                    appliedPattern = ""
                }
            },
            label = { Text("Palabras patrón") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { executeSearch() }),
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            appliedPattern = ""
                        }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda")
                        }
                    }
                    IconButton(onClick = { executeSearch() }) {
                        Icon(Icons.Default.Search, contentDescription = "Buscar")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = if (appliedPattern.isBlank()) {
                "Resultados (${results.size})"
            } else {
                "Resultados para \"$appliedPattern\" (${results.size})"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (results.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No hay recetas que coincidan con el criterio.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { "search_${it.id}" }) { recipe ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectRecipe(recipe) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(recipe.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            val meta = listOf(recipe.status, recipe.category, recipe.updatedAtLabel)
                                .filter { it.isNotBlank() }
                                .joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(meta, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}