package com.app.farine.ui
import androidx.compose.material.icons.automirrored.filled.Undo
import com.app.farine.ui.attachments.importAttachmentUri
import com.app.farine.ui.attachments.RecipeAttachmentsScreen
import com.app.farine.ui.attachments.RecipeGalleryScreen






import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.compose.rememberLauncherForActivityResult
import android.net.Uri
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import com.app.farine.data.local.entity.RecipeEntity
import com.app.farine.data.local.entity.EquivalenciaEntity

import android.app.Activity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.app.farine.data.local.AppDatabase
import com.app.farine.data.local.entity.AdditiveEntity
import com.app.farine.data.local.entity.CategoryEntity
import com.app.farine.data.local.entity.IngredientParameterEntity
import com.app.farine.data.security.ApiKeyStore
import com.app.farine.domain.calculator.FormulationCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import kotlinx.coroutines.SupervisorJob
import androidx.compose.material.icons.filled.Close

private enum class Screen { HOME, CATEGORIES, ADDITIVES, PARAMETERS, EQUIVALENCIAS, PREFERMENTOS, UTILITARIOS, HELP, SETTINGS, MODULE_PLACEHOLDER, SEARCH }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardContent(
    parameterCount: Int,
    categoryCount: Int,
    additiveCount: Int,
    onOpenModule: (String) -> Unit,
    onOpenParameters: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Dashboard", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Parametros: $parameterCount | Categorias: $categoryCount | Aditivos: $additiveCount",
            style = MaterialTheme.typography.bodyMedium
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { onOpenModule("Foto") }, modifier = Modifier.weight(1f)) { Text("Foto") }
            Button(onClick = { onOpenModule("Receta") }, modifier = Modifier.weight(1f)) { Text("Receta") }
            Button(onClick = { onOpenModule("Agregar") }, modifier = Modifier.weight(1f)) { Text("Agregar") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { onOpenModule("Pegar") }, modifier = Modifier.weight(1f)) { Text("Pegar") }
            Button(onClick = { onOpenModule("Buscar") }, modifier = Modifier.weight(1f)) { Text("Buscar") }
            OutlinedButton(onClick = onOpenParameters, modifier = Modifier.weight(1f)) { Text("Parametros") }
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoriesScreen(
    items: List<CategoryEntity>,
    onSave: (CategoryEntity) -> Unit,
    onUpdate: (CategoryEntity) -> Unit,
    onDelete: (CategoryEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var minFat by remember { mutableStateOf("0") }
    var maxFat by remember { mutableStateOf("40") }
    var minSweet by remember { mutableStateOf("0") }
    var maxSweet by remember { mutableStateOf("35") }
    var minSalt by remember { mutableStateOf("0") }
    var maxSalt by remember { mutableStateOf("2") }
    var minHyd by remember { mutableStateOf("40") }
    var maxHyd by remember { mutableStateOf("80") }

    var editingItem by remember { mutableStateOf<CategoryEntity?>(null) }
    var menuExpandedId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<CategoryEntity?>(null) }

    val clearFields: () -> Unit = {
        name = ""
        minFat = "0"; maxFat = "40"
        minSweet = "0"; maxSweet = "35"
        minSalt = "0"; maxSalt = "2"
        minHyd = "40"; maxHyd = "80"
        editingItem = null
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar categoria") },
            text = { Text("Ã‚Â¿Seguro que deseas eliminar ''?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(item)
                    if (editingItem?.id == item.id) clearFields()
                    pendingDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } }
        )
    }

    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre de la categoria") }, modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = minFat, onValueChange = { minFat = it }, label = { Text("Grasa min%") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = maxFat, onValueChange = { maxFat = it }, label = { Text("Grasa max%") }, modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = minSweet, onValueChange = { minSweet = it }, label = { Text("Dulce min%") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = maxSweet, onValueChange = { maxSweet = it }, label = { Text("Dulce max%") }, modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = minSalt, onValueChange = { minSalt = it }, label = { Text("Sal min%") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = maxSalt, onValueChange = { maxSalt = it }, label = { Text("Sal max%") }, modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = minHyd, onValueChange = { minHyd = it }, label = { Text("Hidrat. min%") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = maxHyd, onValueChange = { maxHyd = it }, label = { Text("Hidrat. max%") }, modifier = Modifier.weight(1f))
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (editingItem == null) {
            Button(onClick = {
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    onSave(
                        CategoryEntity(
                            name = clean,
                            minFatPct = minFat.toDoubleOrNull() ?: 0.0,
                            maxFatPct = maxFat.toDoubleOrNull() ?: 100.0,
                            minSweetPct = minSweet.toDoubleOrNull() ?: 0.0,
                            maxSweetPct = maxSweet.toDoubleOrNull() ?: 100.0,
                            minSaltPct = minSalt.toDoubleOrNull() ?: 0.0,
                            maxSaltPct = maxSalt.toDoubleOrNull() ?: 10.0,
                            minHydrationPct = minHyd.toDoubleOrNull() ?: 0.0,
                            maxHydrationPct = maxHyd.toDoubleOrNull() ?: 120.0
                        )
                    )
                    clearFields()
                }
            }) { Text("Guardar categoria") }
        } else {
            Button(onClick = {
                val current = editingItem ?: return@Button
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    onUpdate(
                        current.copy(
                            name = clean,
                            minFatPct = minFat.toDoubleOrNull() ?: 0.0,
                            maxFatPct = maxFat.toDoubleOrNull() ?: 100.0,
                            minSweetPct = minSweet.toDoubleOrNull() ?: 0.0,
                            maxSweetPct = maxSweet.toDoubleOrNull() ?: 100.0,
                            minSaltPct = minSalt.toDoubleOrNull() ?: 0.0,
                            maxSaltPct = maxSalt.toDoubleOrNull() ?: 10.0,
                            minHydrationPct = minHyd.toDoubleOrNull() ?: 0.0,
                            maxHydrationPct = maxHyd.toDoubleOrNull() ?: 120.0
                        )
                    )
                    clearFields()
                }
            }) { Text("Actualizar registro") }
            OutlinedButton(onClick = clearFields) { Text("Cancelar") }
        }
    }

    Text("Doble toque sobre una categoria para modificar o eliminar.", style = MaterialTheme.typography.bodySmall)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(items, key = { it.id }) { c ->
            Box(modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = { editingItem = null; name = c.name; minFat = c.minFatPct.toString(); maxFat = c.maxFatPct.toString(); minSweet = c.minSweetPct.toString(); maxSweet = c.maxSweetPct.toString(); minSalt = c.minSaltPct.toString(); maxSalt = c.maxSaltPct.toString(); minHyd = c.minHydrationPct.toString(); maxHyd = c.maxHydrationPct.toString() }, onDoubleClick = { menuExpandedId = c.id })
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(c.name, style = MaterialTheme.typography.titleSmall)
                    }
                }
                DropdownMenu(expanded = menuExpandedId == c.id, onDismissRequest = { menuExpandedId = null }) {
                    DropdownMenuItem(text = { Text("Modificar") }, onClick = {
                        menuExpandedId = null
                        editingItem = c
                        name = c.name
                        minFat = c.minFatPct.toString(); maxFat = c.maxFatPct.toString()
                        minSweet = c.minSweetPct.toString(); maxSweet = c.maxSweetPct.toString()
                        minSalt = c.minSaltPct.toString(); maxSalt = c.maxSaltPct.toString()
                        minHyd = c.minHydrationPct.toString(); maxHyd = c.maxHydrationPct.toString()
                    })
                    DropdownMenuItem(text = { Text("Eliminar") }, onClick = {
                        menuExpandedId = null
                        pendingDelete = c
                    })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AdditivesScreen(
    items: List<AdditiveEntity>,
    onSave: (AdditiveEntity) -> Unit,
    onUpdate: (AdditiveEntity) -> Unit,
    onDelete: (AdditiveEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var function by remember { mutableStateOf("") }
    var recommendations by remember { mutableStateOf("") }
    var whoCode by remember { mutableStateOf("") }
    var minPct by remember { mutableStateOf("0") }
    var maxPct by remember { mutableStateOf("0.5") }
    var editingItem by remember { mutableStateOf<AdditiveEntity?>(null) }
    var menuExpandedId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<AdditiveEntity?>(null) }
    val clearFields: () -> Unit = { name = ""; function = ""; recommendations = ""; whoCode = ""; minPct = "0"; maxPct = "0.5"; editingItem = null }
    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar aditivo") },
            text = { Text("Seguro que deseas eliminar ${item.name}?") },
            confirmButton = { TextButton(onClick = { onDelete(item); if (editingItem?.id == item.id) clearFields(); pendingDelete = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } }
        )
    }
    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del aditivo") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = function, onValueChange = { function = it }, label = { Text("Descripcion / Funcion") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = recommendations, onValueChange = { recommendations = it }, label = { Text("Recomendaciones y buenas practicas") }, modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = whoCode, onValueChange = { whoCode = it }, label = { Text("Cod. OMS") }, modifier = Modifier.weight(1.2f))
        OutlinedTextField(value = minPct, onValueChange = { minPct = it }, label = { Text("Min %/kg") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = maxPct, onValueChange = { maxPct = it }, label = { Text("Max %/kg") }, modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (editingItem == null) {
            Button(onClick = { val clean = name.trim(); if (clean.isNotEmpty()) { onSave(AdditiveEntity(name = clean, function = function.trim(), recommendations = recommendations.trim(), whoCode = whoCode.trim(), minPctPerKg = minPct.toDoubleOrNull() ?: 0.0, maxPctPerKg = maxPct.toDoubleOrNull() ?: 0.0)); clearFields() } }) { Text("Guardar aditivo") }
        } else {
            Button(onClick = { val cur = editingItem ?: return@Button; val clean = name.trim(); if (clean.isNotEmpty()) { onUpdate(cur.copy(name = clean, function = function.trim(), recommendations = recommendations.trim(), whoCode = whoCode.trim(), minPctPerKg = minPct.toDoubleOrNull() ?: 0.0, maxPctPerKg = maxPct.toDoubleOrNull() ?: 0.0)); clearFields() } }) { Text("Actualizar registro") }
            OutlinedButton(onClick = clearFields) { Text("Cancelar") }
        }
    }
    Text("Doble toque sobre un aditivo para modificar o eliminar.", style = MaterialTheme.typography.bodySmall)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(items, key = { it.id }) { a ->
            Box(modifier = Modifier.fillMaxWidth()) {
                Card(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = { editingItem = null; name = a.name; function = a.function; recommendations = a.recommendations; whoCode = a.whoCode; minPct = a.minPctPerKg.toString(); maxPct = a.maxPctPerKg.toString() }, onDoubleClick = { menuExpandedId = a.id })) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(a.name, style = MaterialTheme.typography.titleSmall)
                        Text(if (a.whoCode.isNotBlank()) "Codigo OMS: ${a.whoCode}" else "Codigo OMS: N/A", style = MaterialTheme.typography.labelSmall)
                        Text("Descripcion: ${a.function.ifBlank { "Sin descripcion" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Rango: ${a.minPctPerKg}% - ${a.maxPctPerKg}% / kg", style = MaterialTheme.typography.bodySmall)
                        if (a.recommendations.isNotBlank()) { Text("Recomendaciones: ${a.recommendations}", style = MaterialTheme.typography.bodySmall) }
                    }
                }
                DropdownMenu(expanded = menuExpandedId == a.id, onDismissRequest = { menuExpandedId = null }) {
                    DropdownMenuItem(text = { Text("Modificar") }, onClick = { menuExpandedId = null; editingItem = a; name = a.name; function = a.function; recommendations = a.recommendations; whoCode = a.whoCode; minPct = a.minPctPerKg.toString(); maxPct = a.maxPctPerKg.toString() })
                    DropdownMenuItem(text = { Text("Eliminar") }, onClick = { menuExpandedId = null; pendingDelete = a })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ParametersScreen(
    items: List<IngredientParameterEntity>,
    onSave: (IngredientParameterEntity) -> Unit,
    onUpdate: (IngredientParameterEntity) -> Unit,
    onDelete: (IngredientParameterEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var liquid by remember { mutableStateOf("0") }
    var sweet by remember { mutableStateOf("0") }
    var salt by remember { mutableStateOf("0") }
    var fat by remember { mutableStateOf("0") }
    var isDry by remember { mutableStateOf(false) }
    var useDecimals by remember { mutableStateOf(false) }

    var editingItem by remember { mutableStateOf<IngredientParameterEntity?>(null) }
    var menuExpandedId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<IngredientParameterEntity?>(null) }

    val clearFields: () -> Unit = {
        name = ""; liquid = "0"; sweet = "0"; salt = "0"; fat = "0"
        isDry = false; useDecimals = false; editingItem = null
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar ingrediente") },
            text = { Text("Ã‚Â¿Seguro que deseas eliminar los parametros de ''?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(item)
                    if (editingItem?.id == item.id) clearFields()
                    pendingDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } }
        )
    }

    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ingrediente") }, modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = liquid, onValueChange = { liquid = it }, label = { Text("Liq %") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = sweet, onValueChange = { sweet = it }, label = { Text("Dulce %") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = salt, onValueChange = { salt = it }, label = { Text("Sal %") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = fat, onValueChange = { fat = it }, label = { Text("Grasa %") }, modifier = Modifier.weight(1f))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = isDry, onCheckedChange = { isDry = it })
        Text("Seco (hidratacion)", modifier = Modifier.clickable { isDry = !isDry })
        Spacer(Modifier.padding(horizontal = 8.dp))
        Checkbox(checked = useDecimals, onCheckedChange = { useDecimals = it })
        Text("Decimales", modifier = Modifier.clickable { useDecimals = !useDecimals })
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (editingItem == null) {
            Button(onClick = {
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    onSave(
                        IngredientParameterEntity(
                            name = clean,
                            normalizedName = FormulationCalculator.normalizeName(clean),
                            liquidPct = (liquid.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            sweetPct = (sweet.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            saltPct = (salt.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            fatPct = (fat.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            isDry = isDry,
                            useDecimals = useDecimals
                        )
                    )
                    clearFields()
                }
            }) { Text("Guardar parametro") }
        } else {
            Button(onClick = {
                val current = editingItem ?: return@Button
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    onUpdate(
                        current.copy(
                            name = clean,
                            normalizedName = FormulationCalculator.normalizeName(clean),
                            liquidPct = (liquid.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            sweetPct = (sweet.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            saltPct = (salt.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            fatPct = (fat.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            isDry = isDry,
                            useDecimals = useDecimals
                        )
                    )
                    clearFields()
                }
            }) { Text("Actualizar registro") }
            OutlinedButton(onClick = clearFields) { Text("Cancelar") }
        }
    }

    Text("Doble toque sobre un ingrediente para modificar o eliminar.", style = MaterialTheme.typography.bodySmall)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(items, key = { it.id }) { p ->
            Box(modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = { editingItem = null; name = p.name; liquid = p.liquidPct.toString(); sweet = p.sweetPct.toString(); salt = p.saltPct.toString(); fat = p.fatPct.toString(); isDry = p.isDry; useDecimals = p.useDecimals }, onDoubleClick = { menuExpandedId = p.id })
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                    }
                }
                DropdownMenu(expanded = menuExpandedId == p.id, onDismissRequest = { menuExpandedId = null }) {
                    DropdownMenuItem(text = { Text("Modificar") }, onClick = {
                        menuExpandedId = null
                        editingItem = p
                        name = p.name
                        liquid = p.liquidPct.toString()
                        sweet = p.sweetPct.toString()
                        salt = p.saltPct.toString()
                        fat = p.fatPct.toString()
                        isDry = p.isDry
                        useDecimals = p.useDecimals
                    })
                    DropdownMenuItem(text = { Text("Eliminar") }, onClick = {
                        menuExpandedId = null
                        pendingDelete = p
                    })
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    apiKeyStore: ApiKeyStore,
    onSaved: (String) -> Unit
) {
    var keySavedMessage by remember { mutableStateOf<String?>(null) }
    var apiKey by remember { mutableStateOf(apiKeyStore.readApiKey().orEmpty()) }
    var useMetricKg by remember { mutableStateOf(false) }
    var useFahrenheit by remember { mutableStateOf(false) }

    Text("Unidades y escalas", style = MaterialTheme.typography.titleMedium)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Peso en kg (si no: gramos)")
        Switch(checked = useMetricKg, onCheckedChange = { useMetricKg = it })
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Temperatura en °F (si no: °C)")
        Switch(checked = useFahrenheit, onCheckedChange = { useFahrenheit = it })
    }

    OutlinedTextField(
        value = apiKey,
        onValueChange = { apiKey = it },
        label = { Text("Gemini API Key (opcional, gemini-2.5-flash)") },
        modifier = Modifier.fillMaxWidth()
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = {
            if (apiKey.isBlank()) {
                apiKeyStore.clearApiKey()
                onSaved("API Key eliminada.")
            } else {
                apiKeyStore.saveApiKey(apiKey.trim())
                keySavedMessage = "La clave ha sido guardada."
                onSaved("API Key cifrada en Android Keystore.")
            }
        }) { Text("Guardar clave") }
        keySavedMessage?.let { keySavedMsg ->
            Text(keySavedMsg, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Text("Tip QA: pulsa 3 veces el icono de engrane arriba para borrar/reiniciar la BD.", style = MaterialTheme.typography.bodySmall)
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecetarioApp() {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val apiKeyStore = remember { ApiKeyStore(context) }
    val parameters by db.ingredientParameterDao().observeAll().collectAsState(initial = emptyList())
    val categories by db.categoryDao().observeAll().collectAsState(initial = emptyList())
    val additives by db.additiveDao().observeAll().collectAsState(initial = emptyList())
    val persistedRecipes by db.recipeDao().observeAllRecipes().collectAsState(initial = emptyList())
        val ingredientsByRecipeId by produceState(
            initialValue = emptyMap<Long, List<com.app.farine.data.local.entity.RecipeIngredientEntity>>(),
            persistedRecipes
        ) {
            value = withContext(Dispatchers.IO) {
                db.recipeDao().getAllRecipeIngredients().groupBy { it.recipeId }
            }
        }
    val initialRecipeSummaries = remember(persistedRecipes, ingredientsByRecipeId) {
        persistedRecipes.map { entity ->
            val mappedIngredients = ingredientsByRecipeId[entity.id].orEmpty().map { row ->
                IngredientItemDraft(
                    name = row.name,
                    amount = if (row.weightGrams == 0.0) "" else row.weightGrams.toString(),
                    unit = "g",
                    isFlour = row.isFlour,
                    isDry = row.isFlour
                )
            }
            RecipeSummaryUi(
                ingredients = mappedIngredients,
                id = entity.id,
                name = entity.title,
                notes = entity.aiNotes,
                status = if (entity.sourceType == "PROCESSED_RECIPE") "Procesada" else "Borrador",
                category = entity.category,
                pieceCount = if (entity.pieceCount > 0) entity.pieceCount.toString() else "",
                unitWeightGrams = if (entity.unitWeightGrams > 0.0) entity.unitWeightGrams.toString() else ""
            )
        }
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val persistScope = remember { kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO) }
    fun flushRecipeDraftOnExit(draftToFlush: NewRecipeDraftState) {
        val hasContent = draftToFlush.recipeName.isNotBlank() ||
            draftToFlush.ingredients.any { it.name.isNotBlank() } ||
            draftToFlush.steps.any { it.description.isNotBlank() } ||
            (draftToFlush.loadedRecipeId ?: 0L) > 0L
        if (!hasContent) return
        val abandonStatus = RecipeSavePolicy.statusOnAbandonedEdit(draftToFlush.status)
        persistScope.launch {
            val res = RecipePersistenceBridge.persist(
                db = db,
                draft = draftToFlush,
                existingSummaries = initialRecipeSummaries,
                forceStatus = abandonStatus
            )
            android.util.Log.d("FarinePersist", "flushOnExit status=$abandonStatus result=${res.isSuccess} err=${res.exceptionOrNull()?.message}")
        }
    }
    val homeFlow = rememberHomeFlowController(
        initialRecipes = initialRecipeSummaries,
        onPersistRecipe = { draft, isProcessed ->
            scope.launch(Dispatchers.IO) {
                val dao = db.recipeDao()
                val cleanTitle = draft.recipeName.trim().ifEmpty { "Receta sin titulo" }
                val currentId = draft.loadedRecipeId?.takeIf { it > 0L }
                val duplicateId = RecipeSavePolicy.findDuplicateId(cleanTitle, currentId, initialRecipeSummaries)
                if (duplicateId != null) {
                    withContext(Dispatchers.Main) {
                        statusMessage = "Ya existe una receta con el nombre \"$cleanTitle\"."
                    }
                    return@launch
                }
                val nextStatus = if (isProcessed) {
                    "Procesada"
                } else {
                    RecipeSavePolicy.statusOnExplicitSave(draft.status)
                }
                val sourceType = if (nextStatus == "Procesada") "PROCESSED_RECIPE" else "NEW_RECIPE"
                val recipeId = if (currentId == null) {
                    val entity = RecipeEntity(
                        id = 0L,
                        title = cleanTitle,
                        procedureSteps = draft.steps.joinToString("\n") { it.description },
                        aiNotes = draft.notes,
                        sourceType = sourceType
                    )
                    dao.insertRecipe(entity)
                } else {
                    val entity = RecipeEntity(
                        id = currentId,
                        title = cleanTitle,
                        procedureSteps = draft.steps.joinToString("\n") { it.description },
                        aiNotes = draft.notes,
                        sourceType = sourceType
                    )
                    dao.updateRecipe(entity)
                    currentId
                }
                dao.deleteIngredientsForRecipe(recipeId)
                val rows = draft.ingredients
                    .filter { it.name.isNotBlank() }
                    .mapIndexed { idx, ing ->
                        com.app.farine.data.local.entity.RecipeIngredientEntity(
                            recipeId = recipeId,
                            name = ing.name.trim(),
                            weightGrams = ing.amount.toDoubleOrNull() ?: 0.0,
                            isFlour = ing.isFlour,
                            sortOrder = idx
                        )
                    }
                if (rows.isNotEmpty()) {
                    dao.insertIngredients(rows)
                }
            }
        }
    )

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    LaunchedEffect(db) { withContext(Dispatchers.IO) { AppDatabase.seedIfEmpty(db) } }

    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    var galleryRecipeKey by remember { mutableStateOf<String?>(null) }
    var attachmentsRecipeKey by remember { mutableStateOf<String?>(null) }
    var attachmentsProcessed by remember { mutableStateOf(false) }
    var editorResetNonce by remember { mutableIntStateOf(0) }
        var showReportDrawer by remember { mutableStateOf(false) }
        var showHelpInReportDrawer by remember { mutableStateOf(false) }
        val isInRecipeDerivedScreen = galleryRecipeKey != null || attachmentsRecipeKey != null || homeFlow.showSearch
        LaunchedEffect(currentScreen, isInRecipeDerivedScreen) {
            if (currentScreen != Screen.MODULE_PLACEHOLDER || isInRecipeDerivedScreen) {
                showReportDrawer = false
            }
        }

val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val key = attachmentsRecipeKey
        if (uri != null && key != null) {
            importAttachmentUri(context, key, uri)
                .onSuccess { statusMessage = "Adjunto agregado: ${it.name}" }
                .onFailure { statusMessage = it.message ?: "Archivo no permitido." }
        }
    }
    var moduleTitle by remember { mutableStateOf("") }
    val navBackStack = remember { mutableStateListOf<Pair<Screen, String>>() }
    val navigateTo: (Screen, String) -> Unit = { targetScreen, targetTitle ->
        if (currentScreen != targetScreen || moduleTitle != targetTitle) {
            navBackStack.add(currentScreen to moduleTitle)
        }
        moduleTitle = targetTitle
        currentScreen = targetScreen
    }
    val navigateBackFromRecipe: () -> Unit = {
        when {
            attachmentsRecipeKey != null -> attachmentsRecipeKey = null
            galleryRecipeKey != null -> galleryRecipeKey = null
            navBackStack.isNotEmpty() -> {
                val prev = navBackStack.removeAt(navBackStack.lastIndex)
                currentScreen = prev.first
                moduleTitle = prev.second
            }
            else -> {
                homeFlow.closeSearch()
                flushRecipeDraftOnExit(homeFlow.draft); currentScreen = Screen.HOME
            }
        }
    }
        LaunchedEffect(homeFlow.openEditorRequested) { if (homeFlow.openEditorRequested && !homeFlow.showSearch) { moduleTitle = homeFlow.source; currentScreen = Screen.MODULE_PLACEHOLDER; homeFlow.consumeEditorRequest() } }
    // Estado de triple toque (QA) sobre el icono de Configuracion
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMillis by remember { mutableLongStateOf(0L) }
    var showWipeDialog by remember { mutableStateOf(false) }

    val onSettingsIconTap: () -> Unit = {
        val now = System.currentTimeMillis()
        tapCount = if (now - lastTapMillis <= 1200L) tapCount + 1 else 1
        lastTapMillis = now
        currentScreen = Screen.SETTINGS
        if (tapCount >= 3) {
            tapCount = 0
            showWipeDialog = true
        }
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Borrar base de datos (QA)") },
            text = { Text("Detectamos 3 toques en Configuracion. Esto eliminara recetas, lotes, categorias, aditivos y parametros, y recargara los catalogos base.") },
            confirmButton = {
                TextButton(onClick = {
                    showWipeDialog = false
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            db.clearAllTables()
                            db.ingredientParameterDao().insertAll(AppDatabase.defaultParameters())
                            db.categoryDao().insertAll(AppDatabase.defaultCategories())
                            db.additiveDao().insertAll(AppDatabase.defaultAdditives())
                        }
                        statusMessage = "Base de datos reiniciada con catalogos base."
                    }
                }) { Text("Borrar y reiniciar") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("Cancelar") }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text("Farine", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
                NavigationDrawerItem(
                    label = { Text("Home") },
                    selected = currentScreen == Screen.HOME,
                    onClick = { currentScreen = Screen.HOME; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Categorias") },
                    selected = currentScreen == Screen.CATEGORIES,
                    onClick = { currentScreen = Screen.CATEGORIES; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Aditivos") },
                    selected = currentScreen == Screen.ADDITIVES,
                    onClick = { currentScreen = Screen.ADDITIVES; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Parametros") },
                    selected = currentScreen == Screen.PARAMETERS,
                    onClick = { currentScreen = Screen.PARAMETERS; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Configuracion") },
                    selected = currentScreen == Screen.SETTINGS,
                    onClick = { currentScreen = Screen.SETTINGS; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Equivalencias") },
                    selected = currentScreen == Screen.EQUIVALENCIAS,
                    onClick = { currentScreen = Screen.EQUIVALENCIAS; scope.launch { drawerState.close() } }
                )
                    NavigationDrawerItem(
                        label = { Text("Prefermentos") },
                        selected = currentScreen == Screen.PREFERMENTOS,
                        onClick = { showHelpInReportDrawer = false; currentScreen = Screen.PREFERMENTOS; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("Utilitarios") },
                        selected = currentScreen == Screen.UTILITARIOS,
                        onClick = { showHelpInReportDrawer = false; currentScreen = Screen.UTILITARIOS; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("Ayuda") },
                        selected = showHelpInReportDrawer || currentScreen == Screen.HELP,
                        onClick = { showHelpInReportDrawer = true; showReportDrawer = true; scope.launch { drawerState.close() } }
                    )
                NavigationDrawerItem(
                    label = { Text("Salir") },
                    selected = false,
                    onClick = { (context as? Activity)?.finish() }
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            when (currentScreen) {
                                Screen.HOME -> "Farine"
                                Screen.CATEGORIES -> "Categorias"
                                Screen.ADDITIVES -> "Aditivos (OMS)"
                                Screen.PARAMETERS -> "Parametros de Ingredientes"
                                Screen.SETTINGS -> "Configuracion"
                                Screen.EQUIVALENCIAS -> "Equivalencias"
                                Screen.PREFERMENTOS -> "Prefermentos"
                                Screen.UTILITARIOS -> "Utilitarios"
                                Screen.HELP -> "Ayuda"
                                Screen.SEARCH -> "Buscar recetas"
                                Screen.MODULE_PLACEHOLDER -> moduleTitle
                            }
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    actions = {
                        if (currentScreen == Screen.MODULE_PLACEHOLDER && moduleTitle == "Receta") {
                            IconButton(onClick = navigateBackFromRecipe) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Volver a la ventana anterior"
                                )
                            }
                        } else {
                            IconButton(onClick = onSettingsIconTap) {
                                Icon(Icons.Default.Settings, contentDescription = "Configuracion (3 toques QA)")
                            }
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                statusMessage?.let { msg ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
                    val activeGalleryKey = galleryRecipeKey
                    if (attachmentsRecipeKey != null) { RecipeAttachmentsScreen(recipeId = attachmentsRecipeKey!!, isRecipeProcessed = attachmentsProcessed, onPickFile = { attachmentPicker.launch(arrayOf("*/*")) }, onExit = { attachmentsRecipeKey = null }) } else if (activeGalleryKey != null) {
                        RecipeGalleryScreen(
                            recipeId = activeGalleryKey,
                            onExitGallery = { galleryRecipeKey = null }
                        )
                    } else when (currentScreen) {
                    Screen.HOME -> DashboardContent(
                        parameterCount = parameters.size,
                        categoryCount = categories.size,
                        additiveCount = additives.size,
                        onOpenModule = { title ->
                            when (title) {
                                "Foto" -> homeFlow.openPhoto()
                                "Agregar" -> homeFlow.openAddFile()
                                "Pegar" -> homeFlow.openPasteGallery()
                                "Buscar" -> {
                                    homeFlow.openSearch()
                                    currentScreen = Screen.SEARCH
                                }
                                else -> {
                                    moduleTitle = "Receta"
                                    currentScreen = Screen.MODULE_PLACEHOLDER
                                }
                            }
                        },
                        onOpenParameters = { currentScreen = Screen.PARAMETERS }
                    )
                    Screen.CATEGORIES -> CategoriesScreen(
                        items = categories,
                        onSave = { item ->
                            scope.launch(Dispatchers.IO) { db.categoryDao().upsert(item) }
                            statusMessage = "Categoria guardada: "
                        },
                        onUpdate = { item ->
                            scope.launch(Dispatchers.IO) { db.categoryDao().upsert(item) }
                            statusMessage = "Categoria actualizada: "
                        },
                        onDelete = { item ->
                            scope.launch(Dispatchers.IO) { db.categoryDao().delete(item) }
                            statusMessage = "Categoria eliminada: "
                        }
                    )
                    Screen.ADDITIVES -> AdditivesScreen(
                        items = additives,
                        onSave = { item ->
                            scope.launch(Dispatchers.IO) { db.additiveDao().upsert(item) }
                            statusMessage = "Aditivo guardado: "
                        },
                        onUpdate = { item ->
                            scope.launch(Dispatchers.IO) { db.additiveDao().upsert(item) }
                            statusMessage = "Aditivo actualizado: "
                        },
                        onDelete = { item ->
                            scope.launch(Dispatchers.IO) { db.additiveDao().delete(item) }
                            statusMessage = "Aditivo eliminado: "
                        }
                    )
                    Screen.PARAMETERS -> ParametersScreen(
                        items = parameters,
                        onSave = { item ->
                            scope.launch(Dispatchers.IO) { db.ingredientParameterDao().upsert(item) }
                            statusMessage = "Parametro guardado: "
                        },
                        onUpdate = { item ->
                            scope.launch(Dispatchers.IO) { db.ingredientParameterDao().upsert(item) }
                            statusMessage = "Parametro actualizado: "
                        },
                        onDelete = { item ->
                            scope.launch(Dispatchers.IO) { db.ingredientParameterDao().delete(item) }
                            statusMessage = "Parametro eliminado: "
                        }
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        apiKeyStore = apiKeyStore,
                        onSaved = { statusMessage = it }
                    )
                    Screen.PREFERMENTOS -> {
                        Text("Prefermentos (Poolish, Biga, Biga s\u00F3lida) \u2014 conectar PrefermentosScreen", modifier = Modifier.padding(16.dp))
                    }
                    Screen.UTILITARIOS -> {
                        Text("Utilitarios (Respaldar / Restaurar) \u2014 conectar UtilitariosScreen", modifier = Modifier.padding(16.dp))
                    }
                    Screen.HELP -> {
                        LaunchedEffect(Unit) {
                            showHelpInReportDrawer = true
                            showReportDrawer = true
                            currentScreen = Screen.HOME
                        }
                    }
                    Screen.EQUIVALENCIAS -> {
                        val equivalencias by db.equivalenciaDao().observeAll().collectAsState(initial = emptyList())
                        EquivalenciasScreen(
                            items = equivalencias,
                            onSave = { item ->
                                scope.launch(Dispatchers.IO) {
                                    if (item.id == 0L) db.equivalenciaDao().insert(item)
                                    else db.equivalenciaDao().update(item)
                                }
                            },
                            onDelete = { item ->
                                scope.launch(Dispatchers.IO) { db.equivalenciaDao().delete(item) }
                            }
                        )
                    }
                    Screen.SEARCH -> { SearchRecipesScreen(recipes = homeFlow.allRecipes, onSelectRecipe = { selected -> homeFlow.selectFromSearch(selected); moduleTitle = "Receta"; currentScreen = Screen.MODULE_PLACEHOLDER }, onBack = { homeFlow.closeSearch(); currentScreen = Screen.HOME }) }
                    Screen.MODULE_PLACEHOLDER -> {
                            if (homeFlow.showSearch) { SearchRecipesScreen(recipes = homeFlow.allRecipes, onSelectRecipe = { selected -> homeFlow.selectFromSearch(selected); moduleTitle = "Receta"; currentScreen = Screen.MODULE_PLACEHOLDER }, onBack = { homeFlow.closeSearch(); currentScreen = Screen.HOME }) } else {
                        if (moduleTitle.equals("Foto", ignoreCase = true) || moduleTitle.equals("Escanear", ignoreCase = true)) {
                            PhotoRecipeScreen(
                                onSaveDraft = { draft ->
                                    scope.launch(Dispatchers.IO) {
                                        val entity = RecipeEntity(id = draft.id, title = draft.title, procedureSteps = "", aiNotes = "[DRAFT_PHOTO] path=${draft.photoPath} | ${draft.notes}", sourceType = "DRAFT_PHOTO")
                                        if (entity.id == 0L) db.recipeDao().insertRecipe(entity) else db.recipeDao().updateRecipe(entity)
                                    }
                                    statusMessage = "Borrador guardado: "
                                }
                            )
                        } else {
val recipeDraft = remember(moduleTitle, editorResetNonce, homeFlow.draft.loadedRecipeId, homeFlow.draft.recipeName) { mutableStateOf(homeFlow.draft) }
val recentRecipeState = remember { mutableStateOf<List<RecipeSummaryUi>>(emptyList()) }
key(editorResetNonce, homeFlow.draft.loadedRecipeId) {
    NewRecipeScreen(
    source = if (moduleTitle.isBlank()) "Nueva receta" else moduleTitle,
    draft = homeFlow.draft,
    recentRecipes = homeFlow.recentRecipes,
    onDraftChange = homeFlow.updateDraft,
                            isInRecipeDerivedScreen = isInRecipeDerivedScreen,
                            reportDrawerOpen = showReportDrawer,
                            onReportDrawerChange = { showReportDrawer = it },
    onSaveRecipe = { draft ->
                                scope.launch(Dispatchers.IO) {
                                    val result = RecipePersistenceBridge.persist(
                                        db = db,
                                        draft = draft,
                                        existingSummaries = initialRecipeSummaries,
                                        isProcessed = false
                                    )
                                    withContext(Dispatchers.Main) {
                                        result.onSuccess { recipeId ->
                                            val syncedDraft = draft.copy(loadedRecipeId = recipeId)
                                            homeFlow.saveRecipe(syncedDraft)
                                            statusMessage = "Receta guardada."
                                        }.onFailure { err ->
                                            statusMessage = err.message ?: "No se pudo guardar la receta."
                                        }
                                    }
                                }
                            },
                            onNewRecipe = {
                                prepareNewRecipeFromDashboard(
                                    currentDraft = homeFlow.draft,
                                    source = "Receta",
                                    saveCurrent = { draftToSave -> homeFlow.saveRecipe(draftToSave) },
                                    applyDraft = { freshDraft ->
                                        homeFlow.updateDraft(freshDraft); editorResetNonce += 1
                                        moduleTitle = "Nueva receta"
                                        homeFlow.closeSearch()
                                        currentScreen = Screen.MODULE_PLACEHOLDER
                                    }
                                )
                            },
                            onOpenGallery = { key -> galleryRecipeKey = key },
                            onOpenAttachments = { key, processed -> attachmentsRecipeKey = key; attachmentsProcessed = processed },
                            onProcessRecipe = { draft ->
                                scope.launch(Dispatchers.IO) {
                                    val result = RecipePersistenceBridge.persist(
                                        db = db,
                                        draft = draft,
                                        existingSummaries = initialRecipeSummaries,
                                        isProcessed = true
                                    )
                                    withContext(Dispatchers.Main) {
                                        result.onSuccess { recipeId ->
                                            val syncedDraft = draft.copy(loadedRecipeId = recipeId)
                                            homeFlow.processRecipe(syncedDraft)
                                            statusMessage = "Receta procesada."
                                        }.onFailure { err ->
                                            statusMessage = err.message ?: "No se pudo procesar la receta."
                                        }
                                    }
                                }
                            },
                            onDeleteRecipe = { targetDraft ->
                                homeFlow.deleteRecipe(targetDraft)
                                scope.launch(Dispatchers.IO) {
                                    val dao = db.recipeDao()
                                    val byId = targetDraft.loadedRecipeId?.let { id ->
                                        if (id > 0L) dao.deleteRecipeById(id) else 0
                                    } ?: 0
                                    val deletedRows = if (byId > 0) {
                                        byId
                                    } else if (targetDraft.recipeName.isNotBlank()) {
                                        dao.deleteRecipesByTitle(targetDraft.recipeName.trim())
                                    } else {
                                        0
                                    }
                                    withContext(Dispatchers.Main) {
                                        showReportDrawer = false
                                        statusMessage = if (deletedRows > 0) {
                                            "Receta eliminada ()."
                                        } else {
                                            "No se encontró registro en Room para eliminar."
                                        }
                                    }
                                }
                            })
}
                    }
                }
            }
        }
    }
}





}
}
