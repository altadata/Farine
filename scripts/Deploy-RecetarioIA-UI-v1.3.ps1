param([string]$ProjectRoot = "C:\DESARROLLOS\ANDROID\Recetario")
$ErrorActionPreference = "Stop"
Write-Host "=== Actualizando Recetario IA a v1.3 (CRUD de Parametros con doble clic) ===" -ForegroundColor Cyan

function Save-Utf8([string]$rel, [string]$text) {
    $p = Join-Path $ProjectRoot $rel
    [System.IO.File]::WriteAllText($p, $text, [System.Text.UTF8Encoding]::new($false))
    Write-Host "  [OK] $rel" -ForegroundColor DarkGray
}

Save-Utf8 "docs\prompt-maestro-recetario-ia.md" "# Prompt Maestro - Recetario IA (v1.3)`n`n- UI: Jetpack Compose + Material 3 (Dashboard, Drawer, Parametros, Configuracion).`n- BD: Room + KSP (pesos en gramos).`n- Parametros: liquidPct, sweetPct, saltPct, fatPct (0-100), isDry, useDecimals.`n- CRUD de Parametros: doble clic en un ingrediente abre menu contextual (Modificar / Eliminar). Eliminar pide confirmacion. Modificar carga campos superiores, muestra boton 'Actualizar registro' solo en edicion, actualiza Room y limpia los campos.`n- IA: gemini-2.5-flash (API key cifrada con Android Keystore + AES-256 GCM).`n- QA: 3 toques en Configuracion para confirmar borrado/reinicio de BD.`n"

Save-Utf8 "app\src\main\java\com\app\recetario\ui\RecetarioApp.kt" @"
package com.app.recetario.ui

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.app.recetario.data.local.AppDatabase
import com.app.recetario.data.local.entity.IngredientParameterEntity
import com.app.recetario.data.security.ApiKeyStore
import com.app.recetario.domain.calculator.FormulationCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Screen { HOME, PARAMETERS, SETTINGS, MODULE_PLACEHOLDER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecetarioApp() {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val apiKeyStore = remember { ApiKeyStore(context) }
    val parameters by db.ingredientParameterDao().observeAll().collectAsState(initial = emptyList())

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    var moduleTitle by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }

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
            text = { Text("Detectamos 3 toques en Configuracion. Esto eliminara recetas, lotes y parametros locales y recargara el catalogo base.") },
            confirmButton = {
                TextButton(onClick = {
                    showWipeDialog = false
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            db.clearAllTables()
                            db.ingredientParameterDao().insertAll(AppDatabase.defaultParameters())
                        }
                        statusMessage = "Base de datos reiniciada con catalogo base."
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
                Text("Recetario IA", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
                NavigationDrawerItem(
                    label = { Text("Home") },
                    selected = currentScreen == Screen.HOME,
                    onClick = { currentScreen = Screen.HOME; scope.launch { drawerState.close() } }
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
                                Screen.HOME -> "Recetario IA"
                                Screen.PARAMETERS -> "Parametros de Ingredientes"
                                Screen.SETTINGS -> "Configuracion"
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
                        IconButton(onClick = onSettingsIconTap) {
                            Icon(Icons.Default.Settings, contentDescription = "Configuracion (3 toques QA)")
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
                statusMessage?.let { msg ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(12.dp))
                    }
                }

                when (currentScreen) {
                    Screen.HOME -> DashboardContent(
                        parameterCount = parameters.size,
                        onOpenModule = { title ->
                            moduleTitle = title
                            currentScreen = Screen.MODULE_PLACEHOLDER
                        },
                        onOpenParameters = { currentScreen = Screen.PARAMETERS }
                    )
                    Screen.PARAMETERS -> ParametersScreen(
                        items = parameters,
                        onSave = { item ->
                            scope.launch(Dispatchers.IO) {
                                db.ingredientParameterDao().upsert(item)
                            }
                            statusMessage = "Parametro guardado: ${item.name}"
                        },
                        onUpdate = { item ->
                            scope.launch(Dispatchers.IO) {
                                db.ingredientParameterDao().upsert(item)
                            }
                            statusMessage = "Parametro actualizado: ${item.name}"
                        },
                        onDelete = { item ->
                            scope.launch(Dispatchers.IO) {
                                db.ingredientParameterDao().delete(item)
                            }
                            statusMessage = "Parametro eliminado: ${item.name}"
                        }
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        apiKeyStore = apiKeyStore,
                        onSaved = { statusMessage = it }
                    )
                    Screen.MODULE_PLACEHOLDER -> {
                        Text("Modulo '$moduleTitle' listo para conectar con Room y Gemini (gemini-2.5-flash).")
                        Button(onClick = { currentScreen = Screen.HOME }) { Text("Volver al Dashboard") }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardContent(
    parameterCount: Int,
    onOpenModule: (String) -> Unit,
    onOpenParameters: () -> Unit
) {
    Text("Dashboard", style = MaterialTheme.typography.headlineSmall)
    Text("Ingredientes con parametros registrados: $parameterCount", style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { onOpenModule("Escanear") }, modifier = Modifier.weight(1f)) { Text("Escanear") }
        Button(onClick = { onOpenModule("Nueva") }, modifier = Modifier.weight(1f)) { Text("Nueva") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { onOpenModule("Agregar") }, modifier = Modifier.weight(1f)) { Text("Agregar") }
        Button(onClick = { onOpenModule("Buscar") }, modifier = Modifier.weight(1f)) { Text("Buscar") }
    }
    TextButton(onClick = onOpenParameters) { Text("Administrar parametros de ingredientes") }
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
        name = ""
        liquid = "0"
        sweet = "0"
        salt = "0"
        fat = "0"
        isDry = false
        useDecimals = false
        editingItem = null
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar ingrediente") },
            text = { Text("¿Seguro que deseas eliminar los parametros de '${item.name}'?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(item)
                    if (editingItem?.id == item.id) clearFields()
                    pendingDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            }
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
            Button(
                onClick = {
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
                }
            ) { Text("Guardar parametro") }
        } else {
            Button(
                onClick = {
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
                }
            ) { Text("Actualizar registro") }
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
                        .combinedClickable(
                            onClick = {},
                            onDoubleClick = { menuExpandedId = p.id }
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(p.name, style = MaterialTheme.typography.titleSmall)
                            Text("L:${p.liquidPct}% D:${p.sweetPct}% S:${p.saltPct}% G:${p.fatPct}%", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(if (p.isDry) "SECO" else "NO SECO")
                    }
                }

                DropdownMenu(
                    expanded = menuExpandedId == p.id,
                    onDismissRequest = { menuExpandedId = null }
                ) {
                    DropdownMenuItem(
                        text = { Text("Modificar") },
                        onClick = {
                            menuExpandedId = null
                            editingItem = p
                            name = p.name
                            liquid = p.liquidPct.toString()
                            sweet = p.sweetPct.toString()
                            salt = p.saltPct.toString()
                            fat = p.fatPct.toString()
                            isDry = p.isDry
                            useDecimals = p.useDecimals
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Eliminar") },
                        onClick = {
                            menuExpandedId = null
                            pendingDelete = p
                        }
                    )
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
                onSaved("API Key cifrada en Android Keystore.")
            }
        }) { Text("Guardar clave") }
    }
    Text("Tip QA: pulsa 3 veces el icono de engrane arriba para borrar/reiniciar la BD.", style = MaterialTheme.typography.bodySmall)
}
"@

Write-Host "=== Recetario IA v1.3 desplegado ===" -ForegroundColor Green