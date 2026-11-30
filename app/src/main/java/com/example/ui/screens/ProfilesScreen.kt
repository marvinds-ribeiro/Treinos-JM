package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.BiologicalSex
import com.example.domain.DeliveryType
import com.example.domain.DiastasisProtectionLevel
import com.example.domain.FitnessLevel
import com.example.domain.StudentProfile
import com.example.domain.TrainingGoal
import com.example.ui.theme.AmberSoftContainer
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.EditorialHairline
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OnAmberSoft
import com.example.ui.theme.PaleMintContainer
import com.example.ui.theme.TherapeuticAmber
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    profiles: List<StudentProfile>,
    activeProfile: StudentProfile?,
    userEmail: String?,
    onSelectProfile: (String) -> Unit,
    onSaveProfile: (StudentProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingProfile by remember { mutableStateOf<StudentProfile?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<StudentProfile?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Perfis de Alunos",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Cadastre seu perfil e o da sua esposa para alternar os treinos em 1 toque.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick preset buttons if user has < 2 profiles
        if (profiles.size < 2) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            editingProfile = StudentProfile(
                                name = "Esposa",
                                sex = BiologicalSex.FEMALE.name,
                                age = 31,
                                heightCm = 164,
                                weightKg = 64.0,
                                fitnessLevel = FitnessLevel.BEGINNER.name,
                                goal = TrainingGoal.POSTPARTUM_RECOVERY.name,
                                postpartumFilterEnabled = true,
                                deliveryType = DeliveryType.CESAREAN.name,
                                monthsPostpartum = 5,
                                diastasisProtectionLevel = DiastasisProtectionLevel.STRICT_PROTECTIVE.name,
                                cSectionScarSensitivity = true
                            )
                            showEditorSheet = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_postpartum_profile"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Modelo Pós-Cesárea", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = {
                            editingProfile = StudentProfile(
                                name = "Meu Perfil",
                                sex = BiologicalSex.MALE.name,
                                age = 34,
                                heightCm = 178,
                                weightKg = 80.0,
                                fitnessLevel = FitnessLevel.INTERMEDIATE.name,
                                goal = TrainingGoal.HYPERTROPHY.name,
                                postpartumFilterEnabled = false
                            )
                            showEditorSheet = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_standard_profile"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Modelo Padrão", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        items(profiles, key = { it.id }) { profile ->
            val isActive = profile.id == activeProfile?.id
            ProfileCard(
                profile = profile,
                isActive = isActive,
                onSelect = { onSelectProfile(profile.id) },
                onEdit = {
                    editingProfile = profile
                    showEditorSheet = true
                },
                onDelete = { deleteCandidate = profile }
            )
        }

        item {
            Button(
                onClick = {
                    editingProfile = StudentProfile()
                    showEditorSheet = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("add_new_profile_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Adicionar aluno")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Adicionar Novo Perfil de Aluno")
            }
        }

        // Account & Sign Out card
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, EditorialHairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Conta Google Sincronizada",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = userEmail ?: "Sessão autenticada na nuvem",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sair da conta",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sair")
                    }
                }
            }
        }
    }

    if (showEditorSheet && editingProfile != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEditorSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ProfileEditorSheetContent(
                initial = editingProfile!!,
                onCancel = { showEditorSheet = false },
                onSave = { updated ->
                    onSaveProfile(updated)
                    showEditorSheet = false
                }
            )
        }
    }

    deleteCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Remover perfil de ${candidate.name}?") },
            text = { Text("Os dados biométricos deste perfil serão removidos. O histórico já salvo permanece na sua conta.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProfile(candidate.id)
                        deleteCandidate = null
                    }
                ) {
                    Text("Remover", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ProfileCard(
    profile: StudentProfile,
    isActive: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("profile_card_${profile.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) ClinicalSage else EditorialHairline
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isActive) ClinicalSage else PaleMintContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = profile.name.take(1).uppercase().ifBlank { "A" },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isActive) MaterialTheme.colorScheme.onPrimary else ClinicalSage
                            )
                        }
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (isActive) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Perfil ativo",
                                    tint = ClinicalSage,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "${profile.sexEnum.labelPt} • ${profile.age} anos • ${profile.heightCm} cm • ${"%.1f".format(profile.weightKg)} kg",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_profile_${profile.id}")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar ${profile.name}")
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_profile_${profile.id}")) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Remover ${profile.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = profile.goalEnum.labelPt,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "IMC ${"%.1f".format(profile.bmi)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (profile.postpartumFilterEnabled) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = AmberSoftContainer,
                    border = BorderStroke(1.dp, TherapeuticAmber.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = "Proteção pós-parto ativa",
                            tint = TherapeuticAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Escudo Anti-Diástase Ativo • ${profile.deliveryEnum.labelPt} (${profile.monthsPostpartum} meses)",
                                style = MaterialTheme.typography.labelLarge,
                                color = OnAmberSoft
                            )
                            Text(
                                text = profile.protectionEnum.labelPt,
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
fun ProfileEditorSheetContent(
    initial: StudentProfile,
    onCancel: () -> Unit,
    onSave: (StudentProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var sex by remember { mutableStateOf(initial.sexEnum) }
    var ageText by remember { mutableStateOf(initial.age.toString()) }
    var heightText by remember { mutableStateOf(initial.heightCm.toString()) }
    var weightText by remember { mutableStateOf(initial.weightKg.toString()) }
    var level by remember { mutableStateOf(initial.levelEnum) }
    var goal by remember { mutableStateOf(initial.goalEnum) }
    var postpartumEnabled by remember { mutableStateOf(initial.postpartumFilterEnabled) }
    var deliveryType by remember {
        mutableStateOf(
            if (initial.deliveryEnum == DeliveryType.NONE && initial.postpartumFilterEnabled) {
                DeliveryType.CESAREAN
            } else {
                initial.deliveryEnum
            }
        )
    }
    var monthsPostpartum by remember { mutableFloatStateOf(initial.monthsPostpartum.coerceIn(1, 24).toFloat()) }
    var protectionLevel by remember {
        mutableStateOf(
            if (initial.protectionEnum == DiastasisProtectionLevel.NONE && initial.postpartumFilterEnabled) {
                DiastasisProtectionLevel.STRICT_PROTECTIVE
            } else {
                initial.protectionEnum
            }
        )
    }
    var scarSensitivity by remember { mutableStateOf(initial.cSectionScarSensitivity) }
    var notes by remember { mutableStateOf(initial.notes) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (initial.id.isBlank()) "Novo Perfil de Aluno" else "Editar Perfil",
            style = MaterialTheme.typography.headlineSmall
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(50) },
            label = { Text("Nome do aluno") },
            placeholder = { Text("Ex: Mariana ou Marcos") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_name_input")
        )

        // Sex selection
        Text("Sexo biológico (calibra anatomia e cargas)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BiologicalSex.entries.forEach { option ->
                FilterChip(
                    selected = sex == option,
                    onClick = {
                        sex = option
                        if (option == BiologicalSex.MALE) {
                            postpartumEnabled = false
                        }
                    },
                    label = { Text(option.labelPt) },
                    modifier = Modifier.testTag("sex_chip_${option.name}")
                )
            }
        }

        // Age, Height, Weight row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = ageText,
                onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                label = { Text("Idade") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_age_input")
            )
            OutlinedTextField(
                value = heightText,
                onValueChange = { heightText = it.filter(Char::isDigit).take(3) },
                label = { Text("Altura (cm)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_height_input")
            )
            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(5) },
                label = { Text("Peso (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_weight_input")
            )
        }

        Text("Nível de experiência", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FitnessLevel.entries.forEach { lv ->
                FilterChip(
                    selected = level == lv,
                    onClick = { level = lv },
                    label = { Text(lv.labelPt) }
                )
            }
        }

        Text("Objetivo principal", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TrainingGoal.entries.forEach { g ->
                FilterChip(
                    selected = goal == g,
                    onClick = { goal = g },
                    label = { Text(g.labelPt) }
                )
            }
        }

        // CLINICAL POSTPARTUM & DIASTASIS PROTECTION MODULE (for Female profiles)
        if (sex == BiologicalSex.FEMALE) {
            HorizontalDivider(color = EditorialHairline)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (postpartumEnabled) AmberSoftContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(
                    1.dp,
                    if (postpartumEnabled) TherapeuticAmber.copy(alpha = 0.45f) else EditorialHairline
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Escudo Anti-Diástase & Pós-Parto",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (postpartumEnabled) OnAmberSoft else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Bloqueia exercícios de risco abdominal e adapta para recuperação pós-cesárea.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (postpartumEnabled) OnAmberSoft else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = postpartumEnabled,
                            onCheckedChange = { enabled ->
                                postpartumEnabled = enabled
                                if (enabled) {
                                    if (deliveryType == DeliveryType.NONE) deliveryType = DeliveryType.CESAREAN
                                    if (protectionLevel == DiastasisProtectionLevel.NONE) {
                                        protectionLevel = DiastasisProtectionLevel.STRICT_PROTECTIVE
                                    }
                                }
                            },
                            modifier = Modifier.testTag("postpartum_filter_switch")
                        )
                    }

                    if (postpartumEnabled) {
                        Text("Tipo de parto", style = MaterialTheme.typography.labelMedium, color = OnAmberSoft)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(DeliveryType.CESAREAN, DeliveryType.VAGINAL).forEach { dt ->
                                FilterChip(
                                    selected = deliveryType == dt,
                                    onClick = { deliveryType = dt },
                                    label = { Text(dt.labelPt) }
                                )
                            }
                        }

                        Text(
                            text = "Tempo desde o parto: ${monthsPostpartum.roundToInt()} meses",
                            style = MaterialTheme.typography.labelLarge,
                            color = OnAmberSoft
                        )
                        Slider(
                            value = monthsPostpartum,
                            onValueChange = { monthsPostpartum = it },
                            valueRange = 2f..24f,
                            steps = 21
                        )

                        Text("Nível de proteção contra diástase", style = MaterialTheme.typography.labelMedium, color = OnAmberSoft)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                DiastasisProtectionLevel.STRICT_PROTECTIVE,
                                DiastasisProtectionLevel.ACTIVE_RECOVERY,
                                DiastasisProtectionLevel.PREVENTIVE
                            ).forEach { pl ->
                                FilterChip(
                                    selected = protectionLevel == pl,
                                    onClick = { protectionLevel = pl },
                                    label = { Text(pl.labelPt) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Atenção extra ao conforto da cicatriz da cesárea",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnAmberSoft,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = scarSensitivity,
                                onCheckedChange = { scarSensitivity = it }
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it.take(280) },
            label = { Text("Observações clínicas ou preferências (opcional)") },
            placeholder = { Text("Ex: dor leve no joelho direito, prefere treinos de 40 min") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        if (validationError != null) {
            Text(
                text = validationError!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Cancelar")
            }
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val age = ageText.toIntOrNull()
                    val height = heightText.toIntOrNull()
                    val weight = weightText.replace(",", ".").toDoubleOrNull()
                    when {
                        cleanName.isEmpty() -> validationError = "Informe o nome do aluno."
                        age == null || age !in 14..100 -> validationError = "Informe uma idade válida (14 a 100)."
                        height == null || height !in 120..230 -> validationError = "Informe uma altura válida em cm (120 a 230)."
                        weight == null || weight !in 30.0..250.0 -> validationError = "Informe um peso válido em kg (30 a 250)."
                        else -> {
                            validationError = null
                            onSave(
                                initial.copy(
                                    name = cleanName,
                                    sex = sex.name,
                                    age = age,
                                    heightCm = height,
                                    weightKg = weight,
                                    fitnessLevel = level.name,
                                    goal = goal.name,
                                    postpartumFilterEnabled = postpartumEnabled && sex == BiologicalSex.FEMALE,
                                    deliveryType = if (postpartumEnabled && sex == BiologicalSex.FEMALE) deliveryType.name else DeliveryType.NONE.name,
                                    monthsPostpartum = if (postpartumEnabled && sex == BiologicalSex.FEMALE) monthsPostpartum.roundToInt() else 0,
                                    diastasisProtectionLevel = if (postpartumEnabled && sex == BiologicalSex.FEMALE) protectionLevel.name else DiastasisProtectionLevel.NONE.name,
                                    cSectionScarSensitivity = postpartumEnabled && sex == BiologicalSex.FEMALE && scarSensitivity,
                                    notes = notes.trim()
                                )
                            )
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("save_profile_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Salvar Perfil")
            }
        }
    }
}
