package com.app.farine.ui
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale

data class IngredientItemDraft(
    val name: String = "",
    val amount: String = "",
    val unit: String = "g",
    val isFlour: Boolean = false,
    val isDry: Boolean = false
)

data class PrepItemDraft(
    val title: String = "",
    val details: String = "",
    val estimatedTime: String = "",
    val comment: String = ""
)

data class MethodStepDraft(
    val description: String = "",
    val time: String = "",
    val comment: String = ""
)

data class RecipeSummaryUi(
    val id: Long,
    val name: String,
    val category: String = "",
    val notes: String = "",
    val status: String = "Borrador",
    val updatedAtLabel: String = "",
    val ingredients: List<IngredientItemDraft> = emptyList(),
    val preparations: List<PrepItemDraft> = emptyList(),
    val steps: List<MethodStepDraft> = emptyList()
)

data class NewRecipeDraftState(
    val source: String = "Receta",
    val loadedRecipeId: Long? = null,
    val recipeName: String = "",
    val category: String = "",
    val notes: String = "",
    val status: String = "Borrador",
    val ingredients: List<IngredientItemDraft> = listOf(IngredientItemDraft(isFlour = true, isDry = true)),
    val preparations: List<PrepItemDraft> = listOf(PrepItemDraft()),
    val steps: List<MethodStepDraft> = listOf(MethodStepDraft())
)

fun isRecipeDraftBlank(draft: NewRecipeDraftState): Boolean {
    val hasName = draft.recipeName.isNotBlank()
    val hasCategory = draft.category.isNotBlank()
    val hasNotes = draft.notes.isNotBlank()
    val hasIngredients = draft.ingredients.any { it.name.isNotBlank() || it.amount.isNotBlank() }
    val hasPreps = draft.preparations.any { it.title.isNotBlank() || it.details.isNotBlank() || it.comment.isNotBlank() }
    val hasSteps = draft.steps.any { it.description.isNotBlank() || it.time.isNotBlank() || it.comment.isNotBlank() }
    return !(hasName || hasCategory || hasNotes || hasIngredients || hasPreps || hasSteps)
}

private fun capitalizeFirstWord(text: String): String {
    if (text.isEmpty()) return text
    val firstNonSpace = text.indexOfFirst { !it.isWhitespace() }
    if (firstNonSpace < 0) return text
    val locale = Locale.getDefault()
    val upper = text[firstNonSpace].toString().uppercase(locale)
    return text.substring(0, firstNonSpace) + upper + text.substring(firstNonSpace + 1)
}

@Composable
private fun CompactFieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun VoiceTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    readOnly: Boolean = false,
    enableVoice: Boolean = false,
    autoCapitalize: Boolean = true
) {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                val combined = if (value.isBlank()) spoken else "$value $spoken"
                onValueChange(if (autoCapitalize) capitalizeFirstWord(combined) else combined)
            }
        }
    }

    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            onValueChange(if (autoCapitalize && !readOnly) capitalizeFirstWord(raw) else raw)
        },
        label = { CompactFieldLabel(label) },
        textStyle = MaterialTheme.typography.bodyLarge,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        readOnly = readOnly,
        trailingIcon = if (enableVoice && !readOnly) {
            {
                IconButton(onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Dictar $label")
                    }
                    runCatching { launcher.launch(intent) }
                }) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Dictar $label"
                    )
                }
            }
        } else null,
        modifier = modifier.fillMaxWidth()
    )
}

private fun calculateBakerPercentage(amountText: String, totalFlourGrams: Double): String {
    if (totalFlourGrams <= 0.0) return "0.0%"
    val amt = amountText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val pct = (amt / totalFlourGrams) * 100.0
    return String.format(Locale.US, "%.1f%%", pct)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NewRecipeScreen(
    onOpenGallery: (String) -> Unit = {},
    onOpenAttachments: (String, Boolean) -> Unit = { _, _ -> },
    source: String,
    draft: NewRecipeDraftState,
    recentRecipes: List<RecipeSummaryUi>,
    onDraftChange: (NewRecipeDraftState) -> Unit,
    onSaveRecipe: (NewRecipeDraftState) -> Unit,
    onProcessRecipe: (NewRecipeDraftState) -> Unit,
    onDeleteRecipe: (NewRecipeDraftState) -> Unit,
    isInRecipeDerivedScreen: Boolean = false,
    reportDrawerOpen: Boolean = false,
    onReportDrawerChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    var editingIngredientIndex by remember { mutableStateOf<Int?>(null) }
    var ingredientDraft by remember { mutableStateOf(IngredientItemDraft()) }
    var ingredientMenuIndex by remember { mutableStateOf<Int?>(null) }
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    val hasActiveRecipe = draft.loadedRecipeId != null || draft.recipeName.isNotBlank()
    val canShowReport = !isInRecipeDerivedScreen && hasActiveRecipe

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(canShowReport, reportDrawerOpen) {
                if (!canShowReport) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumX = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        dragAccumX += dragAmount
                        if (!reportDrawerOpen && dragAccumX < -72f) {
                            change.consume()
                            onReportDrawerChange(true)
                            dragAccumX = 0f
                        }
                    }
                )
            }
    ) {

    var editingPrepIndex by remember { mutableStateOf<Int?>(null) }
    var prepDraft by remember { mutableStateOf(PrepItemDraft()) }
    var prepMenuIndex by remember { mutableStateOf<Int?>(null) }

    var editingStepIndex by remember { mutableStateOf<Int?>(null) }
    var stepDraft by remember { mutableStateOf(MethodStepDraft()) }
    var stepMenuIndex by remember { mutableStateOf<Int?>(null) }

    val normalizedStatus = if (
        draft.status.equals("Procesada", ignoreCase = true) ||
        draft.status.equals("Curada", ignoreCase = true)
    ) {
        "Procesada"
    } else {
        "Borrador"
    }

    val totalFlourGrams = remember(draft.ingredients) {
        draft.ingredients
            .filter { it.isFlour || it.name.contains("harina", ignoreCase = true) }
            .sumOf { it.amount.replace(",", ".").toDoubleOrNull() ?: 0.0 }
    }

    fun loadRecipeIntoHeader(recipe: RecipeSummaryUi) {
        onDraftChange(
            draft.copy(
                loadedRecipeId = recipe.id,
                recipeName = capitalizeFirstWord(recipe.name),
                category = capitalizeFirstWord(recipe.category),
                notes = capitalizeFirstWord(recipe.notes),
                status = if (recipe.status.equals("Procesada", ignoreCase = true) || recipe.status.equals("Curada", ignoreCase = true)) "Procesada" else "Borrador",
                ingredients = recipe.ingredients.ifEmpty { listOf(IngredientItemDraft(isFlour = true, isDry = true)) },
                preparations = recipe.preparations.ifEmpty { listOf(PrepItemDraft()) },
                steps = recipe.steps.ifEmpty { listOf(MethodStepDraft()) }
            )
        )
        statusNotice = null
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Eliminar receta") },
            text = {
                Text("Esta acción eliminará la receta actual${if (draft.recipeName.isNotBlank()) " (\"${draft.recipeName}\")" else ""}. ¿Deseas continuar?")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteRecipe(draft)
                    }
                ) {
                    Text("Confirmar eliminación")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Encabezado de plantilla (sin botón Pegar)
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Plantilla de receta",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    VoiceTextField(
                        value = draft.source.ifBlank { source.ifBlank { "Receta" } },
                        onValueChange = {},
                        label = "Origen",
                        singleLine = true,
                        readOnly = true,
                        autoCapitalize = false
                    )
                    VoiceTextField(
                        value = normalizedStatus,
                        onValueChange = {},
                        label = "Estatus",
                        singleLine = true,
                        readOnly = true,
                        autoCapitalize = false
                    )
                    VoiceTextField(
                        value = draft.recipeName,
                        onValueChange = { onDraftChange(draft.copy(recipeName = capitalizeFirstWord(it))) },
                        label = "Nombre receta",
                        singleLine = true
                    )
                    VoiceTextField(
                        value = draft.category,
                        onValueChange = { onDraftChange(draft.copy(category = capitalizeFirstWord(it))) },
                        label = "Categoría",
                        singleLine = true
                    )
                    VoiceTextField(
                        value = draft.notes,
                        onValueChange = { onDraftChange(draft.copy(notes = capitalizeFirstWord(it))) },
                        label = "Observaciones",
                        minLines = 3,
                        maxLines = 6,
                        enableVoice = true
                    )
                    Text(
                        text = "Total harina base: ${String.format(Locale.US, "%.1f", totalFlourGrams)} g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    statusNotice?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // 2. Ingredientes
        item {
            Text("Ingredientes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoiceTextField(
                        value = ingredientDraft.name,
                        onValueChange = { ingredientDraft = ingredientDraft.copy(name = capitalizeFirstWord(it)) },
                        label = "Ingrediente",
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VoiceTextField(
                            value = ingredientDraft.amount,
                            onValueChange = { ingredientDraft = ingredientDraft.copy(amount = it) },
                            label = "Cantidad",
                            singleLine = true,
                            autoCapitalize = false,
                            modifier = Modifier.weight(1f)
                        )
                        VoiceTextField(
                            value = ingredientDraft.unit,
                            onValueChange = { ingredientDraft = ingredientDraft.copy(unit = it) },
                            label = "Unidad",
                            singleLine = true,
                            autoCapitalize = false,
                            modifier = Modifier.weight(0.75f)
                        )
                        VoiceTextField(
                            value = calculateBakerPercentage(ingredientDraft.amount, totalFlourGrams),
                            onValueChange = {},
                            label = "% Harina",
                            singleLine = true,
                            readOnly = true,
                            autoCapitalize = false,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = ingredientDraft.isDry,
                            onCheckedChange = { checked ->
                                ingredientDraft = ingredientDraft.copy(isDry = checked, isFlour = checked || ingredientDraft.isFlour)
                            }
                        )
                        Text("Computa como seco", style = MaterialTheme.typography.bodyMedium)
                    }
                    Button(
                        onClick = {
                            if (ingredientDraft.name.isNotBlank() || ingredientDraft.amount.isNotBlank()) {
                                val normalizedItem = ingredientDraft.copy(name = capitalizeFirstWord(ingredientDraft.name))
                                val next = draft.ingredients.toMutableList()
                                val editIdx = editingIngredientIndex
                                if (editIdx != null && editIdx in next.indices) {
                                    next[editIdx] = normalizedItem
                                } else {
                                    next.add(normalizedItem)
                                }
                                onDraftChange(draft.copy(ingredients = next))
                                editingIngredientIndex = null
                                ingredientDraft = IngredientItemDraft()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (editingIngredientIndex != null) "Guardar ingrediente" else "+ Agregar ingrediente")
                    }

                    HorizontalDivider()
                    Text(
                        text = "Lista de ingredientes (doble toque para opciones)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    draft.ingredients.forEachIndexed { idx, item ->
                        val pctText = calculateBakerPercentage(item.amount, totalFlourGrams)
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                tonalElevation = 1.dp,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {},
                                        onDoubleClick = { ingredientMenuIndex = idx }
                                    )
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = capitalizeFirstWord(item.name).ifBlank { "(Sin nombre)" },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${item.amount.ifBlank { "0" }} ${item.unit} • $pctText • ${if (item.isDry) "Seco" else "No seco"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = ingredientMenuIndex == idx,
                                onDismissRequest = { ingredientMenuIndex = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Modificar") },
                                    onClick = {
                                        editingIngredientIndex = idx
                                        ingredientDraft = item
                                        ingredientMenuIndex = null
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Quitar") },
                                    onClick = {
                                        val next = draft.ingredients.toMutableList().also { it.removeAt(idx) }
                                        onDraftChange(draft.copy(ingredients = next))
                                        if (editingIngredientIndex == idx) {
                                            editingIngredientIndex = null
                                            ingredientDraft = IngredientItemDraft()
                                        }
                                        ingredientMenuIndex = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Preparaciones
        item {
            Text("Preparaciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoiceTextField(
                        value = prepDraft.title,
                        onValueChange = { prepDraft = prepDraft.copy(title = capitalizeFirstWord(it)) },
                        label = "Tít. preparación",
                        singleLine = true
                    )
                    VoiceTextField(
                        value = prepDraft.details,
                        onValueChange = { prepDraft = prepDraft.copy(details = capitalizeFirstWord(it)) },
                        label = "Detalles prep.",
                        minLines = 2,
                        maxLines = 4,
                        enableVoice = true
                    )
                    VoiceTextField(
                        value = prepDraft.estimatedTime,
                        onValueChange = { prepDraft = prepDraft.copy(estimatedTime = capitalizeFirstWord(it)) },
                        label = "Tiempo est.",
                        singleLine = true
                    )
                    VoiceTextField(
                        value = prepDraft.comment,
                        onValueChange = { prepDraft = prepDraft.copy(comment = capitalizeFirstWord(it)) },
                        label = "Comentario",
                        minLines = 3,
                        maxLines = 6,
                        enableVoice = true
                    )
                    Button(
                        onClick = {
                            if (prepDraft.title.isNotBlank() || prepDraft.details.isNotBlank()) {
                                val normalizedPrep = prepDraft.copy(
                                    title = capitalizeFirstWord(prepDraft.title),
                                    details = capitalizeFirstWord(prepDraft.details),
                                    comment = capitalizeFirstWord(prepDraft.comment)
                                )
                                val next = draft.preparations.toMutableList()
                                val editIdx = editingPrepIndex
                                if (editIdx != null && editIdx in next.indices) {
                                    next[editIdx] = normalizedPrep
                                } else {
                                    next.add(normalizedPrep)
                                }
                                onDraftChange(draft.copy(preparations = next))
                                editingPrepIndex = null
                                prepDraft = PrepItemDraft()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (editingPrepIndex != null) "Guardar preparación" else "+ Agregar preparación")
                    }

                    HorizontalDivider()
                    Text(
                        text = "Lista de preparaciones (doble toque para opciones)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    draft.preparations.forEachIndexed { idx, prep ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                tonalElevation = 1.dp,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {},
                                        onDoubleClick = { prepMenuIndex = idx }
                                    )
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = capitalizeFirstWord(prep.title).ifBlank { "(Sin título)" },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (prep.details.isNotBlank()) {
                                        Text(capitalizeFirstWord(prep.details), style = MaterialTheme.typography.bodySmall)
                                    }
                                    val meta = listOf(prep.estimatedTime, prep.comment).filter { it.isNotBlank() }.joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = prepMenuIndex == idx,
                                onDismissRequest = { prepMenuIndex = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Modificar") },
                                    onClick = {
                                        editingPrepIndex = idx
                                        prepDraft = prep
                                        prepMenuIndex = null
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Quitar") },
                                    onClick = {
                                        val next = draft.preparations.toMutableList().also { it.removeAt(idx) }
                                        onDraftChange(draft.copy(preparations = next))
                                        if (editingPrepIndex == idx) {
                                            editingPrepIndex = null
                                            prepDraft = PrepItemDraft()
                                        }
                                        prepMenuIndex = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Elaboración
        item {
            Text("Elaboración", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoiceTextField(
                        value = stepDraft.description,
                        onValueChange = { stepDraft = stepDraft.copy(description = capitalizeFirstWord(it)) },
                        label = "Desc. paso",
                        minLines = 2,
                        maxLines = 4,
                        enableVoice = true
                    )
                    VoiceTextField(
                        value = stepDraft.time,
                        onValueChange = { stepDraft = stepDraft.copy(time = capitalizeFirstWord(it)) },
                        label = "Tiempo",
                        singleLine = true
                    )
                    VoiceTextField(
                        value = stepDraft.comment,
                        onValueChange = { stepDraft = stepDraft.copy(comment = capitalizeFirstWord(it)) },
                        label = "Comentario",
                        minLines = 3,
                        maxLines = 6,
                        enableVoice = true
                    )
                    Button(
                        onClick = {
                            if (stepDraft.description.isNotBlank() || stepDraft.time.isNotBlank() || stepDraft.comment.isNotBlank()) {
                                val normalizedStep = stepDraft.copy(
                                    description = capitalizeFirstWord(stepDraft.description),
                                    comment = capitalizeFirstWord(stepDraft.comment)
                                )
                                val next = draft.steps.toMutableList()
                                val editIdx = editingStepIndex
                                if (editIdx != null && editIdx in next.indices) {
                                    next[editIdx] = normalizedStep
                                } else {
                                    next.add(normalizedStep)
                                }
                                onDraftChange(draft.copy(steps = next))
                                editingStepIndex = null
                                stepDraft = MethodStepDraft()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (editingStepIndex != null) "Guardar paso" else "Agregar paso")
                    }

                    HorizontalDivider()
                    Text(
                        text = "Lista de pasos (doble toque para opciones)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    draft.steps.forEachIndexed { idx, step ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                tonalElevation = 1.dp,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {},
                                        onDoubleClick = { stepMenuIndex = idx }
                                    )
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Paso ${idx + 1}: ${capitalizeFirstWord(step.description).ifBlank { "(Sin descripción)" }}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val meta = listOf(step.time, step.comment).filter { it.isNotBlank() }.joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = stepMenuIndex == idx,
                                onDismissRequest = { stepMenuIndex = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Modificar") },
                                    onClick = {
                                        editingStepIndex = idx
                                        stepDraft = step
                                        stepMenuIndex = null
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Quitar") },
                                    onClick = {
                                        val next = draft.steps.toMutableList().also { it.removeAt(idx) }
                                        onDraftChange(draft.copy(steps = next))
                                        if (editingStepIndex == idx) {
                                            editingStepIndex = null
                                            stepDraft = MethodStepDraft()
                                        }
                                        stepMenuIndex = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }

        // 5. Botones inferiores en color sólido
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Eliminar receta")
                }
                Button(
                    onClick = {
                        val normalizedDraft = draft.copy(
                            status = normalizedStatus,
                            recipeName = capitalizeFirstWord(draft.recipeName),
                            category = capitalizeFirstWord(draft.category),
                            notes = capitalizeFirstWord(draft.notes)
                        )
                        if (isRecipeDraftBlank(normalizedDraft)) {
                            statusNotice = "No se guarda una receta en blanco."
                        } else {
                            statusNotice = null
                            onSaveRecipe(normalizedDraft)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Guardar receta")
                }
                Button(
                    enabled = normalizedStatus == "Borrador",
                    onClick = {
                        val processed = draft.copy(status = "Procesada")
                        onDraftChange(processed)
                        onProcessRecipe(processed)
                        statusNotice = null
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Procesar receta")
                }
            }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { onOpenGallery("draft_" + draft.recipeName.hashCode()) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Galería")
                }
                Spacer(modifier = Modifier.height(12.dp))
                val isProcessedRecipe = draft.status.equals("Procesada", ignoreCase = true) || draft.status.equals("Procesado", ignoreCase = true)
                OutlinedButton(
                    onClick = { onOpenAttachments("draft_" + draft.recipeName.hashCode(), isProcessedRecipe) },
                    enabled = isProcessedRecipe,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AttachFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Adjuntos")
                }
        }

        // 6. Últimas 10 recetas editadas (siempre visibles)
        item {
            HorizontalDivider()
            Text(
                text = "Últimas 10 recetas editadas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        items(recentRecipes.take(10), key = { "recent_${it.id}" }) { recipe ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { loadRecipeIntoHeader(recipe) }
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

        androidx.compose.animation.AnimatedVisibility(
            visible = canShowReport && reportDrawerOpen,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            RecipeReportDrawer(
                draft = draft,
                onDismiss = { onReportDrawerChange(false) }
            )
        }
    }
}