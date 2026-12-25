package com.app.farine.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun RecipeReportDrawer(
    draft: NewRecipeDraftState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(min = 300.dp, max = 380.dp),
        tonalElevation = 6.dp,
        shadowElevation = 12.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Informe de receta",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = draft.recipeName.ifBlank { "Sin titulo" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar informe")
                }
            }
            HorizontalDivider()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Categoria: ${draft.category.ifBlank { "-" }}  |  Estatus: ${draft.status}",
                    style = MaterialTheme.typography.bodySmall
                )

                Text("Ingredientes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                draft.ingredients.filter { it.name.isNotBlank() }.forEach { ing ->
                    val tag = if (ing.isFlour) "[Harina] " else ""
                    val qty = if (ing.amount.isNotBlank()) ": ${ing.amount} ${ing.unit}" else ""
                    Text("• $tag${ing.name}$qty", style = MaterialTheme.typography.bodyMedium)
                }

                Text("Preparaciones", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                draft.preparations.filter { it.title.isNotBlank() || it.details.isNotBlank() }.forEach { prep ->
                    val title = prep.title.ifBlank { "Preparacion" }
                    val extra = listOf(prep.details, prep.estimatedTime)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    Text(
                        text = if (extra.isBlank()) "• $title" else "• $title ($extra)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Text("Pasos de elaboracion", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                draft.steps.filter { it.description.isNotBlank() }.forEachIndexed { i, step ->
                    val meta = if (step.time.isNotBlank()) " [${step.time}]" else ""
                    Text("${i + 1}. ${step.description}$meta", style = MaterialTheme.typography.bodyMedium)
                }

                if (draft.notes.isNotBlank()) {
                    Text("Notas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(draft.notes, style = MaterialTheme.typography.bodyMedium)
                }
            }

            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { RecipeReportPdfExporter.exportAndShare(context, draft) }) {
                    Icon(Icons.Default.Share, contentDescription = "Compartir PDF")
                }
                Text("Compartir PDF", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}