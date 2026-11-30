package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CustomEquipmentItem
import com.example.domain.EquipmentCategory
import com.example.domain.GymEquipmentCatalog
import com.example.domain.GymEquipmentConfig
import com.example.domain.GymEquipmentItem
import com.example.ui.components.ChoicePill
import com.example.ui.components.ControlShape
import com.example.ui.components.EquipmentImage
import com.example.ui.components.Panel
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QuietButton
import com.example.ui.components.ScreenGutter
import com.example.ui.components.ScreenTitle
import com.example.ui.components.SectionHeading
import com.example.ui.components.Stepper
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.CrimsonSoftContainer
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OnCrimsonSoft
import com.example.ui.viewmodel.CustomEquipAnalyzeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymEquipmentScreen(
    currentConfig: GymEquipmentConfig,
    customEquipAnalyzeState: CustomEquipAnalyzeUiState,
    onSaveConfig: (GymEquipmentConfig, Boolean) -> Unit,
    onAnalyzeCustomEquipment: (String, () -> Unit) -> Unit,
    onRemoveCustomEquipment: (String) -> Unit,
    onResetAnalyzeState: () -> Unit,
    modifier: Modifier = Modifier
) {
    var category by remember { mutableStateOf(EquipmentCategory.ALL) }
    var detailItem by remember { mutableStateOf<GymEquipmentItem?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var notes by remember(currentConfig.gymNotes) { mutableStateOf(currentConfig.gymNotes) }

    val visible = remember(category) {
        GymEquipmentCatalog.items.filter { category == EquipmentCategory.ALL || it.category == category }
    }
    val selectedCount = currentConfig.selectedIds.count { id -> GymEquipmentCatalog.items.any { it.id == id } }

    fun toggle(id: String) {
        val next = if (id in currentConfig.selectedIds) currentConfig.selectedIds - id else currentConfig.selectedIds + id
        onSaveConfig(currentConfig.copy(selectedIds = next), true)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenGutter, end = ScreenGutter, top = 20.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
            ScreenTitle(
                title = "Academia",
                subtitle = "Marque o que existe no seu espaço. O treino só usa o que estiver marcado: $selectedCount de ${GymEquipmentCatalog.items.size}."
            )
        }

        item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EquipmentCategory.entries.forEach { option ->
                    ChoicePill(
                        label = option.labelPt,
                        selected = category == option,
                        onClick = { category = option },
                        modifier = Modifier.testTag("equipment_filter_${option.name.lowercase()}")
                    )
                }
            }
        }

        items(visible, key = { it.id }) { item ->
            EquipmentTile(
                item = item,
                selected = item.id in currentConfig.selectedIds,
                onToggle = { toggle(item.id) },
                onInfo = { detailItem = item }
            )
        }

        item(key = "custom_heading", span = { GridItemSpan(maxLineSpan) }) {
            SectionHeading("Outros aparelhos")
        }

        if (currentConfig.customEquipment.isEmpty()) {
            item(key = "custom_empty", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "Tem algo que não está na lista? Cadastre pelo nome e a inteligência artificial monta a ficha do aparelho.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(currentConfig.customEquipment, key = { "custom_${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { custom ->
                CustomEquipmentRow(item = custom, onRemove = { onRemoveCustomEquipment(custom.id) })
            }
        }

        item(key = "custom_add", span = { GridItemSpan(maxLineSpan) }) {
            QuietButton(
                text = "Cadastrar outro aparelho",
                icon = Icons.Rounded.Add,
                onClick = {
                    onResetAnalyzeState()
                    showAddSheet = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_ai_equipment_button")
            )
        }

        item(key = "settings", span = { GridItemSpan(maxLineSpan) }) {
            Panel(modifier = Modifier.padding(top = 8.dp)) {
                Text("Ajustes da academia", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "O halter mais pesado limita as cargas sugeridas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Stepper(
                    value = "${currentConfig.maxDumbbellKg}",
                    unit = "kg no halter mais pesado",
                    onMinus = {
                        onSaveConfig(currentConfig.copy(maxDumbbellKg = (currentConfig.maxDumbbellKg - 1).coerceAtLeast(1)), true)
                    },
                    onPlus = {
                        onSaveConfig(currentConfig.copy(maxDumbbellKg = (currentConfig.maxDumbbellKg + 1).coerceAtMost(60)), true)
                    },
                    minusLabel = "Diminuir peso máximo do halter",
                    plusLabel = "Aumentar peso máximo do halter",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text("Observações") },
                    placeholder = { Text("Ex.: placas de 5 kg na torre, anilhas até 20 kg") },
                    shape = ControlShape,
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gym_notes_field")
                )
                if (notes.trim() != currentConfig.gymNotes.trim()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    PrimaryButton(
                        text = "Salvar observações",
                        onClick = { onSaveConfig(currentConfig.copy(gymNotes = notes.trim()), false) }
                    )
                }
            }
        }
    }

    detailItem?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { detailItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background
        ) {
            EquipmentDetailSheet(
                item = item,
                selected = item.id in currentConfig.selectedIds,
                onToggle = {
                    toggle(item.id)
                    detailItem = null
                }
            )
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background
        ) {
            AddEquipmentSheet(
                state = customEquipAnalyzeState,
                onSubmit = { name -> onAnalyzeCustomEquipment(name) { showAddSheet = false } }
            )
        }
    }
}

@Composable
private fun EquipmentTile(item: GymEquipmentItem, selected: Boolean, onToggle: () -> Unit, onInfo: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .semantics { this.selected = selected }
            .testTag("equipment_card_${item.id}")
    ) {
        Box {
            EquipmentImage(
                type = item.vectorType,
                contentDescription = item.displayName,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            )
            if (!selected) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.White.copy(alpha = 0.45f))
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (selected) ClinicalSage else Color.White.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = "Marcado", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.shortLabel,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MutedAsh,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp)
            )
            IconButton(onClick = onInfo, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Info, contentDescription = "Detalhes de ${item.shortLabel}", tint = MutedAsh)
            }
        }
    }
}

@Composable
private fun CustomEquipmentRow(item: CustomEquipmentItem, onRemove: () -> Unit) {
    Panel(contentPadding = PaddingValues(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            EquipmentImage(
                type = GymEquipmentCatalog.vectorTypeForCustom(item),
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = item.capabilities.joinToString(" · ").ifBlank { item.category },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Remover ${item.name}", tint = MutedAsh)
            }
        }
    }
}

@Composable
private fun EquipmentDetailSheet(item: GymEquipmentItem, selected: Boolean, onToggle: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenGutter)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EquipmentImage(
            type = item.vectorType,
            contentDescription = item.displayName,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(22.dp))
        )
        Text(item.displayName, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = item.recognitionTip,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Panel {
            Text("O que dá para fazer", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item.capabilities.forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ClinicalSage)
                        )
                        Text(line, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        if (selected) {
            QuietButton(text = "Tirar da minha academia", onClick = onToggle, modifier = Modifier.fillMaxWidth())
        } else {
            PrimaryButton(text = "Tenho este aparelho", icon = Icons.Rounded.Check, onClick = onToggle)
        }
    }
}

@Composable
private fun AddEquipmentSheet(state: CustomEquipAnalyzeUiState, onSubmit: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    val loading = state is CustomEquipAnalyzeUiState.Loading
    val suggestions = listOf("Hack squat", "Puxador convergente", "Step", "Barra fixa")

    LaunchedEffect(Unit) { name = "" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenGutter)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Cadastrar aparelho", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Digite o nome como está escrito no aparelho. A ficha é criada pela inteligência artificial e precisa de internet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(60) },
            label = { Text("Nome do aparelho") },
            singleLine = true,
            enabled = !loading,
            shape = ControlShape,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_equipment_name_field")
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { suggestion ->
                Surface(
                    onClick = { name = suggestion },
                    enabled = !loading,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(suggestion, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (state is CustomEquipAnalyzeUiState.Error) {
            Surface(color = CrimsonSoftContainer, shape = RoundedCornerShape(14.dp)) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnCrimsonSoft,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
        PrimaryButton(
            text = if (loading) "Montando a ficha" else "Cadastrar",
            icon = Icons.Rounded.Search,
            loading = loading,
            enabled = name.isNotBlank(),
            onClick = { onSubmit(name.trim()) },
            modifier = Modifier.testTag("submit_ai_equipment_button")
        )
    }
}
