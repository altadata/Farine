package com.app.farine.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.app.farine.data.local.entity.EquivalenciaEntity

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EquivalenciasScreen(
    items: List<EquivalenciaEntity>,
    onSave: (EquivalenciaEntity) -> Unit,
    onDelete: (EquivalenciaEntity) -> Unit
) {
    var editingId by remember { mutableStateOf<Long?>(null) }
    var unidad by remember { mutableStateOf("Taza") }
    var ingrediente by remember { mutableStateOf("General") }
    var gramosText by remember { mutableStateOf("") }
    var notas by remember { mutableStateOf("") }
    var selectedForEdit by remember { mutableStateOf<EquivalenciaEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Equivalencias en gramos", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = unidad,
            onValueChange = { unidad = it },
            label = { Text("Medida (Taza, Cucharilla...)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = ingrediente,
            onValueChange = { ingrediente = it },
            label = { Text("Ingrediente / Uso") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = gramosText,
                onValueChange = { gramosText = it },
                label = { Text("Gramos por unidad") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = notas,
                onValueChange = { notas = it },
                label = { Text("Notas") },
                modifier = Modifier.weight(1.3f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val g = gramosText.replace(",", ".").toDoubleOrNull() ?: return@Button
                val baseRegion = editingId?.let { id -> items.firstOrNull { it.id == id }?.region } ?: "Estandar"
                onSave(
                    EquivalenciaEntity(
                        id = editingId ?: 0L,
                        unidad = unidad.trim().ifEmpty { "Taza" },
                        ingrediente = ingrediente.trim().ifEmpty { "General" },
                        region = baseRegion,
                        gramos = g,
                        notas = notas.trim()
                    )
                )
                editingId = null; selectedForEdit = null; gramosText = ""; notas = ""
            }) { Text(if (editingId == null) "Guardar equivalencia" else "Actualizar registro") }
            if (editingId != null) {
                OutlinedButton(onClick = { editingId = null; selectedForEdit = null; gramosText = ""; notas = "" }) { Text("Cancelar") }
            }
        }
        selectedForEdit?.let { target ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    editingId = target.id
                    unidad = target.unidad
                    ingrediente = target.ingrediente
                    gramosText = target.gramos.toString()
                    notas = target.notas
                }) { Text("Modificar") }
                OutlinedButton(onClick = { onDelete(target); selectedForEdit = null }) { Text("Eliminar") }
            }
        }
        HorizontalDivider()
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(items, key = { it.id }) { eq ->
                Card(
                    modifier = Modifier.fillMaxWidth().combinedClickable(
                        onClick = { unidad = eq.unidad; ingrediente = eq.ingrediente; gramosText = eq.gramos.toString(); notas = eq.notas },
                        onDoubleClick = { selectedForEdit = eq }
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${eq.unidad} - ${eq.ingrediente}", style = MaterialTheme.typography.titleSmall)
                        Text("${eq.gramos} g" + if (eq.notas.isNotBlank()) " - ${eq.notas}" else "", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
