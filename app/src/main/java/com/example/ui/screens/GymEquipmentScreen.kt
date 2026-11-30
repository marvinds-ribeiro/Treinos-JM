package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CustomEquipmentItem
import com.example.domain.EquipmentCategory
import com.example.domain.GymEquipmentCatalog
import com.example.domain.GymEquipmentConfig
import com.example.domain.GymEquipmentItem
import com.example.ui.components.EquipmentVectorIllustration
import com.example.ui.theme.AmberSoftContainer
import com.example.ui.theme.AnatomicalCrimson
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.CrimsonSoftContainer
import com.example.ui.theme.EditorialHairline
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OnAmberSoft
import com.example.ui.theme.PaleMintContainer
import com.example.ui.theme.TherapeuticAmber
import com.example.ui.viewmodel.CustomEquipAnalyzeUiState

private enum class GymTab { MY_GYM, FULL_CATALOG }

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    var activeTab by remember { mutableStateOf(GymTab.MY_GYM) }
    var selectedCategory by remember { mutableStateOf(EquipmentCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddAiSheet by remember { mutableStateOf(false) }

    var maxDumbbellKg by remember(currentConfig.maxDumbbellKg) { mutableIntStateOf(currentConfig.maxDumbbellKg) }
    var gymNotes by remember(currentConfig.gymNotes) { mutableStateOf(currentConfig.gymNotes) }
    var notesDirty by remember { mutableStateOf(false) }

    LaunchedEffect(currentConfig.gymNotes) {
        if (!notesDirty) {
            gymNotes = currentConfig.gymNotes
        }
    }

    val selectedIdSet = remember(currentConfig.selectedIds) { currentConfig.selectedIds.toSet() }
    val myCatalogItems = remember(selectedIdSet) {
        GymEquipmentCatalog.items.filter { it.id in selectedIdSet }
    }
    val filteredCatalogItems = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        GymEquipmentCatalog.items.filter { item ->
            val catMatch = selectedCategory == EquipmentCategory.ALL || item.category == selectedCategory
            val queryMatch = q.isEmpty() ||
                item.displayName.lowercase().contains(q) ||
                item.shortLabel.lowercase().contains(q) ||
                item.recognitionTip.lowercase().contains(q) ||
                item.capabilities.any { it.lowercase().contains(q) }
            catMatch && queryMatch
        }
    }

    fun toggleCatalogItem(itemId: String) {
        val nextIds = if (itemId in selectedIdSet) {
            currentConfig.selectedIds.filterNot { it == itemId }
        } else {
            currentConfig.selectedIds + itemId
        }
        onSaveConfig(currentConfig.copy(selectedIds = nextIds), true)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Minha Academia",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Selecione os aparelhos no catálogo visual ou cadastre qualquer máquina com pesquisa automática por IA. Tudo salva na hora.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Prominent Action Card: Add Any Equipment with AI
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        onResetAnalyzeState()
                        showAddAiSheet = true
                    }
                    .testTag("open_ai_add_equipment_btn"),
                shape = RoundedCornerShape(18.dp),
                color = PaleMintContainer,
                border = BorderStroke(1.5.dp, ClinicalSage.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ClinicalSage,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = "Cadastrar com IA",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cadastrar Novo Aparelho com IA",
                            style = MaterialTheme.typography.titleSmall,
                            color = ClinicalSage
                        )
                        Text(
                            text = "Digite o nome de qualquer máquina e a IA pesquisa ficha técnica, exercícios e cuidados pós-parto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Adicionar",
                        tint = ClinicalSage
                    )
                }
            }
        }

        // Segmented Tabs: Minha Academia vs Catálogo Completo
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = activeTab == GymTab.MY_GYM,
                    onClick = { activeTab = GymTab.MY_GYM },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("tab_my_gym"),
                    label = { Text("Minha Academia (${currentConfig.totalActiveCount})") }
                )
                SegmentedButton(
                    selected = activeTab == GymTab.FULL_CATALOG,
                    onClick = { activeTab = GymTab.FULL_CATALOG },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("tab_full_catalog"),
                    label = { Text("Catálogo (${GymEquipmentCatalog.items.size})") }
                )
            }
        }

        if (activeTab == GymTab.FULL_CATALOG) {
            // Search & Category Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(40) },
                        placeholder = { Text("Buscar aparelho (ex: Leg Press, Extensora, Barra...)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Buscar") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpar busca")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EquipmentCategory.entries, key = { it.name }) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.labelPt) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PaleMintContainer,
                                    selectedLabelColor = ClinicalSage
                                )
                            )
                        }
                    }
                }
            }

            if (filteredCatalogItems.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, EditorialHairline)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Não encontrou \"$searchQuery\" no catálogo padrão?",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Você pode cadastrar agora com a IA para gerar a ficha técnica completa, exercícios e cuidados pós-parto.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    onResetAnalyzeState()
                                    showAddAiSheet = true
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pesquisar \"$searchQuery\" com IA")
                            }
                        }
                    }
                }
            } else {
                items(filteredCatalogItems, key = { "cat_${it.id}" }) { item ->
                    EquipmentVisualCard(
                        item = item,
                        selected = item.id in selectedIdSet,
                        onToggle = { toggleCatalogItem(item.id) }
                    )
                }
            }
        } else {
            // --- MY GYM TAB ---
            if (currentConfig.customEquipment.isNotEmpty()) {
                item {
                    Text(
                        text = "Aparelhos Pesquisados pela IA (${currentConfig.customEquipment.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = ClinicalSage
                    )
                }

                items(currentConfig.customEquipment, key = { "custom_${it.id}" }) { custom ->
                    CustomAiEquipmentCard(
                        item = custom,
                        onDelete = { onRemoveCustomEquipment(custom.id) }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Aparelhos Selecionados (${myCatalogItems.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FilledTonalButton(
                        onClick = { activeTab = GymTab.FULL_CATALOG },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("browse_catalog_cta")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Adicionar do Catálogo")
                    }
                }
            }

            if (myCatalogItems.isEmpty() && currentConfig.customEquipment.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, EditorialHairline)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = ClinicalSage,
                                modifier = Modifier.size(32.dp)
                            )
                            Text("Sua academia ainda está vazia", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Abra a aba Catálogo para marcar Leg Press, Extensora, Barra, Torre de Polias e mais 13 equipamentos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(myCatalogItems, key = { "my_${it.id}" }) { item ->
                    EquipmentVisualCard(
                        item = item,
                        selected = true,
                        onToggle = { toggleCatalogItem(item.id) }
                    )
                }
            }

            // Legacy text-only custom items (if user added any before this upgrade)
            if (currentConfig.customItems.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, EditorialHairline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Itens extras rápidos", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                currentConfig.customItems.forEach { extra ->
                                    InputChip(
                                        selected = true,
                                        onClick = {
                                            onSaveConfig(
                                                currentConfig.copy(customItems = currentConfig.customItems - extra),
                                                true
                                            )
                                        },
                                        label = { Text(extra) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Remover $extra",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dumbbell Max Weight & Notes Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, EditorialHairline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Ajustes de Carga & Observações",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Halter mais pesado disponível",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Salvo automaticamente para calibrar cargas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val next = (maxDumbbellKg - 2).coerceAtLeast(2)
                                        maxDumbbellKg = next
                                        onSaveConfig(currentConfig.copy(maxDumbbellKg = next), true)
                                    },
                                    modifier = Modifier.testTag("dumbbell_minus")
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Diminuir carga máxima")
                                }
                                Text(
                                    text = "${maxDumbbellKg} kg",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FilledTonalIconButton(
                                    onClick = {
                                        val next = (maxDumbbellKg + 2).coerceAtMost(60)
                                        maxDumbbellKg = next
                                        onSaveConfig(currentConfig.copy(maxDumbbellKg = next), true)
                                    },
                                    modifier = Modifier.testTag("dumbbell_plus")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Aumentar carga máxima")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = gymNotes,
                            onValueChange = {
                                gymNotes = it.take(280)
                                notesDirty = true
                            },
                            label = { Text("Observações sobre a academia") },
                            placeholder = { Text("Ex: Torre Athletic Dinamic 4 estações, placas de 5 kg, anilhas até 20 kg...") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gym_notes_input")
                        )

                        if (notesDirty) {
                            Button(
                                onClick = {
                                    onSaveConfig(currentConfig.copy(gymNotes = gymNotes), false)
                                    notesDirty = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_notes_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Salvar Observações")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddAiSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddAiSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AddAiEquipmentSheetContent(
                initialQuery = searchQuery,
                analyzeState = customEquipAnalyzeState,
                onAnalyze = { name ->
                    onAnalyzeCustomEquipment(name) {
                        showAddAiSheet = false
                        activeTab = GymTab.MY_GYM
                    }
                },
                onClose = { showAddAiSheet = false }
            )
        }
    }
}

@Composable
private fun EquipmentVisualCard(
    item: GymEquipmentItem,
    selected: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onToggle)
            .testTag("equipment_card_${item.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) ClinicalSage else EditorialHairline
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .background(Color(0xFFF6F4EE))
            ) {
                EquipmentVectorIllustration(
                    type = item.vectorType,
                    modifier = Modifier.fillMaxSize()
                )

                // Category chip top-left
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.93f),
                    border = BorderStroke(1.dp, EditorialHairline)
                ) {
                    Text(
                        text = item.category.labelPt,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Selection badge top-right
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    shape = CircleShape,
                    color = if (selected) ClinicalSage else Color.White.copy(alpha = 0.93f)
                ) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (selected) "Na academia" else "Adicionar à academia",
                        tint = if (selected) Color.White else MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .padding(4.dp)
                            .size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) PaleMintContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (selected) "Na Academia" else "+ Adicionar",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ClinicalSage else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Como identificar",
                        tint = ClinicalSage,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = item.recognitionTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Permite: ${item.capabilities.joinToString(" • ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun CustomAiEquipmentCard(
    item: CustomEquipmentItem,
    onDelete: () -> Unit
) {
    val vectorType = remember(item.id, item.name, item.category) {
        GymEquipmentCatalog.vectorTypeForCustom(item)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_equipment_card_${item.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, ClinicalSage)
    ) {
        Column {
            // Unified technical vector illustration matching the entire Academia catalog
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .background(Color(0xFFF6F4EE))
            ) {
                EquipmentVectorIllustration(
                    type = vectorType,
                    modifier = Modifier.fillMaxSize()
                )

                // Category badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.93f),
                    border = BorderStroke(1.dp, EditorialHairline)
                ) {
                    Text(
                        text = "${item.category} • IA",
                        style = MaterialTheme.typography.labelMedium,
                        color = ClinicalSage,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Delete button
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.93f)
                ) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("delete_custom_${item.id}")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Remover ${item.name}",
                            tint = AnatomicalCrimson,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (item.recognitionTip.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = ClinicalSage,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = item.recognitionTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (item.capabilities.isNotEmpty()) {
                    Text(
                        text = "Permite: ${item.capabilities.joinToString(" • ")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (item.postpartumNote.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AmberSoftContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Shield,
                                contentDescription = "Segurança pós-parto",
                                tint = TherapeuticAmber,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = "Pós-parto: ${item.postpartumNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnAmberSoft
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAiEquipmentSheetContent(
    initialQuery: String,
    analyzeState: CustomEquipAnalyzeUiState,
    onAnalyze: (String) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf(initialQuery) }
    val suggestions = listOf(
        "Hack Squat 45°",
        "Puxador Articulado",
        "Fita de Suspensão TRX",
        "Cadeira Panturrilha",
        "Step Aeróbico",
        "Remo Seco (Concept2)"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ClinicalSage)
            Text(
                text = "Cadastrar Aparelho com IA",
                style = MaterialTheme.typography.headlineSmall
            )
        }

        Text(
            text = "Digite o nome do equipamento que existe na sua academia. A IA pesquisa automaticamente como identificá-lo, quais exercícios ele permite e os cuidados pós-parto.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(60) },
            label = { Text("Nome do aparelho ou acessório") },
            placeholder = { Text("Ex: Hack Squat, Puxador Convergente, Step...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_equipment_name_input")
        )

        Text(
            text = "Sugestões rápidas",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            suggestions.forEach { sug ->
                FilterChip(
                    selected = query.equals(sug, ignoreCase = true),
                    onClick = { query = sug },
                    label = { Text(sug) }
                )
            }
        }

        if (analyzeState is CustomEquipAnalyzeUiState.Error) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CrimsonSoftContainer
            ) {
                Text(
                    text = analyzeState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = AnatomicalCrimson,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        val isLoading = analyzeState is CustomEquipAnalyzeUiState.Loading
        Button(
            onClick = { onAnalyze(query.trim()) },
            enabled = !isLoading && query.trim().length >= 2,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("submit_ai_equipment_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ClinicalSage)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Pesquisando ficha técnica com IA...")
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pesquisar & Cadastrar com IA")
            }
        }

        OutlinedButton(
            onClick = onClose,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Cancelar")
        }
    }
}
