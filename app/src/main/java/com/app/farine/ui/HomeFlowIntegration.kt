package com.app.farine.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

data class PhotoRecipeValidationResult(
    val isValidRecipe: Boolean,
    val reason: String? = null,
    val extractedDraft: NewRecipeDraftState? = null
)

data class HomeFlowController(
    val source: String,
    val draft: NewRecipeDraftState,
    val recentRecipes: List<RecipeSummaryUi>,
    val allRecipes: List<RecipeSummaryUi>,
    val showSearch: Boolean,
    val openEditorRequested: Boolean,
    val notice: String?,
    val openPhoto: () -> Unit,
    val openRecipe: () -> Unit,
    val openAddFile: () -> Unit,
    val openPasteGallery: () -> Unit,
    val openSearch: () -> Unit,
    val closeSearch: () -> Unit,
    val consumeEditorRequest: () -> Unit,
    val updateDraft: (NewRecipeDraftState) -> Unit,
    val saveRecipe: (NewRecipeDraftState) -> Unit,
    val processRecipe: (NewRecipeDraftState) -> Unit,
    val deleteRecipe: (NewRecipeDraftState) -> Unit,
    val selectFromSearch: (RecipeSummaryUi) -> Unit
)

private fun decodeBitmapFromUri(context: android.content.Context, uri: Uri): Bitmap? =
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
    }.getOrNull()

fun defaultValidateRecipeImage(sourceLabel: String, bitmap: Bitmap): PhotoRecipeValidationResult {
    if (bitmap.width < 128 || bitmap.height < 128) {
        return PhotoRecipeValidationResult(
            isValidRecipe = false,
            reason = "La imagen es demasiado pequeña para identificar una receta válida."
        )
    }
    val draft = NewRecipeDraftState(
        source = sourceLabel,
        status = "Borrador",
        recipeName = "Receta $sourceLabel (${bitmap.width}x${bitmap.height})",
        ingredients = listOf(
            IngredientItemDraft(name = "Harina de fuerza", amount = "500", unit = "g", isFlour = true, isDry = true),
            IngredientItemDraft(name = "Agua", amount = "350", unit = "g", isFlour = false, isDry = false)
        )
    )
    val hasTitle = draft.recipeName.isNotBlank()
    val hasIngredientSeries = draft.ingredients.count { it.name.isNotBlank() } >= 2
    if (!hasTitle || !hasIngredientSeries) {
        return PhotoRecipeValidationResult(
            isValidRecipe = false,
            reason = "No se detectó un nombre y una serie de ingredientes válidos en la receta."
        )
    }
    return PhotoRecipeValidationResult(isValidRecipe = true, extractedDraft = draft)
}

@Composable
fun rememberHomeFlowController(
    initialRecipes: List<RecipeSummaryUi> = emptyList(),
    validateRecipeBitmap: (String, Bitmap) -> PhotoRecipeValidationResult = { src, bmp ->
        defaultValidateRecipeImage(src, bmp)
    },
    onPersistRecipe: (NewRecipeDraftState, Boolean) -> Unit = { _, _ -> },
    onDeletePersistedRecipe: (NewRecipeDraftState) -> Unit = {}
): HomeFlowController {
    val context = LocalContext.current

    var source by remember { mutableStateOf("Receta") }
    var draft by remember { mutableStateOf(NewRecipeDraftState(source = "Receta", status = "Borrador")) }
    var recipes by remember { mutableStateOf(initialRecipes) }
    LaunchedEffect(initialRecipes) {
        if (initialRecipes.isNotEmpty()) {
            recipes = initialRecipes
        }
    }
    var showSearch by remember { mutableStateOf(false) }
    var openEditorRequested by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap == null) {
            notice = "Captura cancelada."
            return@rememberLauncherForActivityResult
        }
        val validation = validateRecipeBitmap("Foto", bitmap)
        val extracted = validation.extractedDraft
        if (!validation.isValidRecipe || extracted == null) {
            notice = validation.reason ?: "La foto no parece una receta válida (requiere nombre e ingredientes)."
            return@rememberLauncherForActivityResult
        }
        source = "Foto"
        showSearch = false
        notice = null
        draft = extracted.copy(source = "Foto", status = "Borrador")
        openEditorRequested = true
    }

    val addFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) {
            notice = "Selección de archivo cancelada."
            return@rememberLauncherForActivityResult
        }
        val bmp = decodeBitmapFromUri(context, uri)
        if (bmp == null) {
            notice = "No se pudo leer la imagen desde archivos."
            return@rememberLauncherForActivityResult
        }
        val validation = validateRecipeBitmap("Agregar", bmp)
        val extracted = validation.extractedDraft
        if (!validation.isValidRecipe || extracted == null) {
            notice = validation.reason ?: "El archivo no corresponde a una receta válida."
            return@rememberLauncherForActivityResult
        }
        source = "Agregar"
        showSearch = false
        notice = null
        draft = extracted.copy(source = "Agregar", status = "Borrador")
        openEditorRequested = true
    }

    val pasteGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) {
            notice = "Selección de galería cancelada."
            return@rememberLauncherForActivityResult
        }
        val bmp = decodeBitmapFromUri(context, uri)
        if (bmp == null) {
            notice = "No se pudo leer la imagen desde la galería."
            return@rememberLauncherForActivityResult
        }
        val validation = validateRecipeBitmap("Pegar", bmp)
        val extracted = validation.extractedDraft
        if (!validation.isValidRecipe || extracted == null) {
            notice = validation.reason ?: "La imagen de galería no corresponde a una receta válida."
            return@rememberLauncherForActivityResult
        }
        source = "Pegar"
        showSearch = false
        notice = null
        draft = extracted.copy(source = "Pegar", status = "Borrador")
        openEditorRequested = true
    }

    fun upsertRecent(itemDraft: NewRecipeDraftState, label: String): NewRecipeDraftState {
        val id = itemDraft.loadedRecipeId ?: ((recipes.maxOfOrNull { it.id } ?: 0L) + 1L)
        val summary = RecipeSummaryUi(
            id = id,
            name = itemDraft.recipeName.ifBlank { "Receta sin título" },
            category = itemDraft.category,
            notes = itemDraft.notes,
            status = if (itemDraft.status.equals("Procesada", ignoreCase = true)) "Procesada" else "Borrador",
            updatedAtLabel = label,
            ingredients = itemDraft.ingredients,
            preparations = itemDraft.preparations,
            steps = itemDraft.steps,
            pieceCount = itemDraft.pieceCount,
            unitWeightGrams = itemDraft.unitWeightGrams
        )
        recipes = (listOf(summary) + recipes.filterNot { it.id == id }).take(50)
        return itemDraft.copy(loadedRecipeId = id)
    }

    return HomeFlowController(
        source = source,
        draft = draft,
        recentRecipes = recipes.take(10),
        allRecipes = recipes,
        showSearch = showSearch,
        openEditorRequested = openEditorRequested,
        notice = notice,
        openPhoto = { photoLauncher.launch(null) },
        openRecipe = {
            source = "Receta"
            showSearch = false
            notice = null
            openEditorRequested = true
        },
        openAddFile = { addFileLauncher.launch(arrayOf("image/*")) },
        openPasteGallery = {
            pasteGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        openSearch = {
            openEditorRequested = false
            showSearch = true
        },
        closeSearch = { showSearch = false },
        consumeEditorRequest = { openEditorRequested = false },
        updateDraft = { draft = it },
        saveRecipe = { d ->
            if (!isRecipeDraftBlank(d)) {
                val saved = upsertRecent(d.copy(status = if (d.status == "Procesada") "Procesada" else "Borrador"), "Guardada")
                draft = saved
                notice = "Receta guardada."
                onPersistRecipe(saved, false)
            }
        },
        processRecipe = { d ->
            if (d.status.equals("Borrador", ignoreCase = true)) {
                val processed = upsertRecent(d.copy(status = "Procesada"), "Procesada")
                draft = processed
                notice = "Estatus actualizado a Procesada."
                onPersistRecipe(processed, true)
            }
        },
        deleteRecipe = { d ->
            val id = d.loadedRecipeId
            if (id != null) recipes = recipes.filterNot { it.id == id }
            onDeletePersistedRecipe(d)
            draft = NewRecipeDraftState(source = "Receta", status = "Borrador")
            notice = "Receta eliminada."
        },
        selectFromSearch = { summary ->
            source = "Receta"
            showSearch = false
            notice = null
            draft = NewRecipeDraftState(
                source = "Receta",
                loadedRecipeId = summary.id,
                recipeName = summary.name,
                category = summary.category,
                notes = summary.notes,
                pieceCount = summary.pieceCount,
                unitWeightGrams = summary.unitWeightGrams,
                status = summary.status,
                ingredients = summary.ingredients.ifEmpty { listOf(IngredientItemDraft(isFlour = true, isDry = true)) },
                preparations = summary.preparations.ifEmpty { listOf(PrepItemDraft()) },
                steps = summary.steps.ifEmpty { listOf(MethodStepDraft()) }
            )
            openEditorRequested = true
        }
    )
}
private fun capitalizeHeaderField(text: String): String {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return ""
    return trimmed.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase() else ch.toString()
    }
}

internal fun prepareNewRecipeFromDashboard(
    currentDraft: NewRecipeDraftState,
    source: String,
    saveCurrent: (NewRecipeDraftState) -> Unit,
    applyDraft: (NewRecipeDraftState) -> Unit
) {
    val normalized = currentDraft.copy(
        status = currentDraft.status.ifBlank { "Borrador" },
        recipeName = capitalizeHeaderField(currentDraft.recipeName),
        category = capitalizeHeaderField(currentDraft.category),
        notes = capitalizeHeaderField(currentDraft.notes)
    )
    val hasHeader = (currentDraft.loadedRecipeId ?: 0L) > 0L
    if (hasHeader && !isRecipeDraftBlank(normalized)) {
        saveCurrent(normalized)
    }
    applyDraft(createFreshRecipeDraft(source))
}
