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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.interaction.MutableInteractionSource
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
    val steps: List<MethodStepDraft> = emptyList(),
    val pieceCount: String = "",
    val unitWeightGrams: String = ""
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
    val steps: List<MethodStepDraft> = listOf(MethodStepDraft()),
    val pieceCount: String = "",
    val unitWeightGrams: String = ""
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

// Regla 18: encabezado siempre activo; sin encabezado registrado se bloquean y atenuan Ingredientes, Preparaciones y Elaboracion
internal fun createFreshRecipeDraft(source: String): NewRecipeDraftState =
    NewRecipeDraftState(
        source = source,
        status = "Borrador",
        recipeName = "",
        category = "",
        notes = "",
        loadedRecipeId = null,
        pieceCount = "",
        unitWeightGrams = "",
        ingredients = emptyList()
    )
internal fun hasRegisteredRecipeHeader(draft: NewRecipeDraftState): Boolean {
    val id = draft.loadedRecipeId ?: return false
    return id > 0L
}

@Composable
internal fun HeaderBlockedNotice(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled) {
        Text(
            text = "Registra primero el encabezado (Guardar receta) para habilitar ingredientes, preparaciones y elaboracion.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 4.dp)
        )
    }
}

@Composable
internal fun SectionInteractionGate(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val focusManager = LocalFocusManager.current
    LaunchedEffect(enabled) {
        if (!enabled) {
            focusManager.clearFocus(force = true)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer(alpha = if (enabled) 1f else 0.4f)
    ) {
        content()
        if (!enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
            )
        }
    }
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
    onNewRecipe: () -> Unit = {},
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
    val headerRegistered = hasRegisteredRecipeHeader(draft)
    val recentListState = rememberLazyListState()
    val recentListScope = rememberCoroutineScope()
    val recentFocusManager = LocalFocusManager.current
    val headerNameFocusRequester = remember { FocusRequester() }
    val canEditItemsAndComplementary = headerRegistered && draft.recipeName.isNotBlank()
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
    LaunchedEffect(draft.loadedRecipeId, draft.recipeName, draft.ingredients.size) {
        if (draft.loadedRecipeId == null && draft.recipeName.isBlank() && draft.ingredients.isEmpty()) {
            ingredientDraft = IngredientItemDraft()
            prepDraft = PrepItemDraft()
            stepDraft = MethodStepDraft()
            editingIngredientIndex = null
            editingPrepIndex = null
            editingStepIndex = null
        }
    }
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
        state = recentListState,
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
                                        OutlinedTextField(
                        value = draft.pieceCount,
                        onValueChange = { value ->
                            onDraftChange(draft.copy(pieceCount = value.filter { it.isDigit() }))
                        },
                        label = { Text("Cantidad de piezas (unidades a producir)") },
                        singleLine = true,
                        modifier = Modifier.focusRequester(headerNameFocusRequester).fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.unitWeightGrams,
                        onValueChange = { value ->
                            onDraftChange(draft.copy(unitWeightGrams = value))
                        },
                        label = { Text("Peso unitario (g)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val normalizedDraft = draft.copy(
                                status = draft.status.ifBlank { "Borrador" },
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
                    OutlinedButton(
                        onClick = {
                            recentFocusManager.clearFocus(force = true)
                            recentListScope.launch {
                                val info = recentListState.layoutInfo
                                val total = info.totalItemsCount
                                if (total > 0) {
                                    val visibleMatch = info.visibleItemsInfo.firstOrNull { item ->
                                        item.key.toString().startsWith("recent_")
                                    }
                                    val recentCount = recentRecipes.take(10).size
                                    val fallbackHeaderIdx = (total - 1 - recentCount).coerceAtLeast(0)
                                    val targetIdx = visibleMatch?.index ?: fallbackHeaderIdx
                                    recentListState.animateScrollToItem(targetIdx.coerceIn(0, total - 1))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Text("Ir a la lista")
                    }
                    statusNotice?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // 2. Ingredientes
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Ingredientes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                HeaderBlockedNotice(enabled = canEditItemsAndComplementary)
            }
        }
        item {
            SectionInteractionGate(enabled = canEditItemsAndComplementary) {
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
                        enabled = canEditItemsAndComplementary && ingredientDraft.name.isNotBlank(),
                        onClick = {
                            val normalizedItem = ingredientDraft.copy(
                                name = capitalizeFirstWord(ingredientDraft.name.trim())
                            )
                            val next = draft.ingredients.toMutableList()
                            val editIdx = editingIngredientIndex
                            if (editIdx != null && editIdx in next.indices) {
                                next[editIdx] = normalizedItem
                            } else {
                                next.add(normalizedItem)
                            }
                            val updatedDraft = draft.copy(ingredients = next)
                            onDraftChange(updatedDraft)
                            onSaveRecipe(updatedDraft)
                            editingIngredientIndex = null
                            ingredientDraft = IngredientItemDraft()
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
        }

        // 3. Preparaciones
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Preparaciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                HeaderBlockedNotice(enabled = canEditItemsAndComplementary)
            }
        }
        item {
            SectionInteractionGate(enabled = canEditItemsAndComplementary) {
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
        }

        // 4. Elaboración
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Elaboración", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                HeaderBlockedNotice(enabled = canEditItemsAndComplementary)
            }
        }
        item {
            SectionInteractionGate(enabled = canEditItemsAndComplementary) {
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
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }

        // 5. Pie de pagina: Grupo 1 (sin color solido) + separacion + Grupo 2 (color solido)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = canEditItemsAndComplementary,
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
                OutlinedButton(
                    enabled = canEditItemsAndComplementary,
                    onClick = {
                        val isProcessedRecipe = draft.status.equals("Procesada", ignoreCase = true) || draft.status.equals("Procesado", ignoreCase = true)
                        onOpenAttachments("draft_" + draft.recipeName.hashCode(), isProcessedRecipe)
                    },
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
                OutlinedButton(
                    enabled = canEditItemsAndComplementary && normalizedStatus == "Borrador",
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

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        val normalizedCurrent = draft.copy(
                            status = normalizedStatus,
                            recipeName = capitalizeFirstWord(draft.recipeName),
                            category = capitalizeFirstWord(draft.category),
                            notes = capitalizeFirstWord(draft.notes)
                        )
                        statusNotice = null
                        editingIngredientIndex = null
                        ingredientDraft = IngredientItemDraft()
                        editingPrepIndex = null
                        prepDraft = PrepItemDraft()
                        editingStepIndex = null
                        stepDraft = MethodStepDraft()
                        onNewRecipe()
                        onDraftChange(createFreshRecipeDraft(source))
                        recentListScope.launch {
                            recentListState.animateScrollToItem(0)
                            runCatching { headerNameFocusRequester.requestFocus() }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Nueva receta")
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
                    enabled = headerRegistered,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Eliminar receta")
                }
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
