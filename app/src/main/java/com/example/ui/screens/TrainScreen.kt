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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DiastasisSafetyEngine
import com.example.domain.GymEquipmentConfig
import com.example.domain.StudentProfile
import com.example.domain.WorkoutIntensity
import com.example.domain.WorkoutPlan
import com.example.ui.theme.AmberSoftContainer
import com.example.ui.theme.AnatomicalCrimson
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.CrimsonSoftContainer
import com.example.ui.theme.EditorialHairline
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OnAmberSoft
import com.example.ui.theme.PaleMintContainer
import com.example.ui.theme.TherapeuticAmber
import com.example.ui.viewmodel.GenerationUiState

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TrainScreen(
    profiles: List<StudentProfile>,
    activeProfile: StudentProfile?,
    gymEquipment: GymEquipmentConfig,
    workouts: List<WorkoutPlan>,
    generationState: GenerationUiState,
    onSelectProfile: (String) -> Unit,
    onGoToProfiles: () -> Unit,
    onGoToEquipment: () -> Unit,
    onGenerateWorkout: (StudentProfile, String, Int, WorkoutIntensity) -> Unit,
    onOpenWorkout: (WorkoutPlan) -> Unit,
    onDeleteWorkout: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusOptions = remember(activeProfile?.postpartumFilterEnabled) {
        if (activeProfile?.postpartumFilterEnabled == true) {
            listOf(
                "Corpo Todo Anti-Diástase",
                "Superiores, Costas e Postura",
                "Glúteos e Pernas na Polia",
                "Core Profundo e Respiração",
                "Cardio Inclinado + Força Leve"
            )
        } else {
            listOf(
                "Corpo Todo (Full Body)",
                "Superiores (Peito, Costas e Braços)",
                "Inferiores e Glúteos",
                "Costas, Ombros e Postura",
                "Condicionamento + Esteira"
            )
        }
    }

    var selectedFocus by remember(focusOptions) { mutableStateOf(focusOptions.first()) }
    var selectedDuration by remember { mutableIntStateOf(40) }
    var selectedIntensity by remember(activeProfile?.postpartumFilterEnabled) {
        mutableStateOf(
            if (activeProfile?.postpartumFilterEnabled == true) WorkoutIntensity.MODERATE
            else WorkoutIntensity.MODERATE
        )
    }
    var showDiastasisGuideSheet by remember { mutableStateOf(false) }

    val profileWorkouts = remember(workouts, activeProfile) {
        if (activeProfile == null) emptyList()
        else workouts.filter { it.profileId == activeProfile.id }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header & Quick Profile Switcher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Treinos JM",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Tutor pessoal de academia e biomecânica",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PaleMintContainer,
                        modifier = Modifier.clickable(onClick = onGoToEquipment)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.FitnessCenter,
                                contentDescription = "Equipamentos",
                                tint = ClinicalSage,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${gymEquipment.totalActiveCount} aparelhos",
                                style = MaterialTheme.typography.labelMedium,
                                color = ClinicalSage
                            )
                        }
                    }
                }

                if (profiles.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(profiles, key = { it.id }) { p ->
                            val isSelected = p.id == activeProfile?.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectProfile(p.id) },
                                modifier = Modifier.testTag("switch_profile_${p.id}"),
                                label = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(p.name)
                                        if (p.postpartumFilterEnabled) {
                                            Icon(
                                                Icons.Rounded.Shield,
                                                contentDescription = "Pós-parto ativo",
                                                modifier = Modifier.size(14.dp),
                                                tint = if (isSelected) ClinicalSage else TherapeuticAmber
                                            )
                                        }
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PaleMintContainer,
                                    selectedLabelColor = ClinicalSage
                                )
                            )
                        }
                        item {
                            TextButton(onClick = onGoToProfiles) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Perfis")
                            }
                        }
                    }
                }
            }
        }

        // Empty-state onboarding when no profile exists yet
        if (activeProfile == null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, EditorialHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = PaleMintContainer,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.PersonAdd,
                                    contentDescription = "Criar perfil",
                                    tint = ClinicalSage,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Text(
                            text = "Comece criando o primeiro perfil",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Informe sexo, idade, altura, peso e ative o Escudo Anti-Diástase Pós-Cesárea se for o perfil da sua esposa. Você pode cadastrar quantos alunos quiser.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onGoToProfiles,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("onboarding_create_profile_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Cadastrar Perfil de Aluno")
                        }
                    }
                }
            }
        } else {
            // Postpartum Anti-Diastasis Clinical Shield Banner
            if (activeProfile.postpartumFilterEnabled) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDiastasisGuideSheet = true }
                            .testTag("diastasis_shield_banner"),
                        shape = RoundedCornerShape(18.dp),
                        color = AmberSoftContainer,
                        border = BorderStroke(1.5.dp, TherapeuticAmber.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TherapeuticAmber.copy(alpha = 0.16f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Shield,
                                        contentDescription = "Escudo Anti-Diástase",
                                        tint = TherapeuticAmber,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Escudo Anti-Diástase Ativo",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OnAmberSoft
                                )
                                Text(
                                    text = "${activeProfile.deliveryEnum.labelPt} • ${activeProfile.monthsPostpartum} meses • ${activeProfile.protectionEnum.labelPt}. Toque para ver exercícios bloqueados.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnAmberSoft
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Ver protocolo",
                                tint = TherapeuticAmber
                            )
                        }
                    }
                }
            }

            // AI Workout Builder Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, EditorialHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Montar Novo Treino com IA",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Para ${activeProfile.name} (${activeProfile.heightCm} cm • ${"%.1f".format(activeProfile.weightKg)} kg • ${activeProfile.age} anos)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Focus Chips
                        Text("Foco da sessão de hoje", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            focusOptions.forEach { focus ->
                                FilterChip(
                                    selected = selectedFocus == focus,
                                    onClick = { selectedFocus = focus },
                                    label = { Text(focus) }
                                )
                            }
                        }

                        // Duration chips
                        Text("Duração estimada", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(25, 40, 55).forEach { mins ->
                                FilterChip(
                                    selected = selectedDuration == mins,
                                    onClick = { selectedDuration = mins },
                                    label = {
                                        Text(
                                            "$mins min",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily)
                                        )
                                    }
                                )
                            }
                        }

                        // Intensity chips
                        Text("Intensidade", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WorkoutIntensity.entries.forEach { level ->
                                FilterChip(
                                    selected = selectedIntensity == level,
                                    onClick = { selectedIntensity = level },
                                    label = { Text(level.labelPt) }
                                )
                            }
                        }

                        // Error banner if AI generation failed
                        if (generationState is GenerationUiState.Error) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = CrimsonSoftContainer,
                                border = BorderStroke(1.dp, AnatomicalCrimson.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Não foi possível gerar o treino",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = AnatomicalCrimson
                                    )
                                    Text(
                                        text = generationState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AnatomicalCrimson
                                    )
                                }
                            }
                        }

                        val isGenerating = generationState is GenerationUiState.Loading
                        Button(
                            onClick = {
                                onGenerateWorkout(
                                    activeProfile,
                                    selectedFocus,
                                    selectedDuration,
                                    selectedIntensity
                                )
                            },
                            enabled = !isGenerating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("generate_workout_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ClinicalSage)
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Gerando treino seguro...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Gerar Treino Guiado com IA")
                            }
                        }

                        if (generationState is GenerationUiState.Loading) {
                            Text(
                                text = generationState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = ClinicalSage
                            )
                        }
                    }
                }
            }

            // Saved Workouts Section
            item {
                Text(
                    text = "Treinos Salvos de ${activeProfile.name}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (profileWorkouts.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, EditorialHairline)
                    ) {
                        Text(
                            text = "Nenhum treino gerado ainda para ${activeProfile.name}. Escolha o foco acima e toque em 'Gerar Treino Guiado com IA'.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(profileWorkouts, key = { it.id }) { plan ->
                    SavedWorkoutCard(
                        plan = plan,
                        onOpen = { onOpenWorkout(plan) },
                        onDelete = { onDeleteWorkout(plan.id) }
                    )
                }
            }
        }
    }

    if (showDiastasisGuideSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDiastasisGuideSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DiastasisGuideSheetContent(onClose = { showDiastasisGuideSheet = false })
        }
    }
}

@Composable
private fun SavedWorkoutCard(
    plan: WorkoutPlan,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("saved_workout_card_${plan.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, EditorialHairline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${plan.focus} • ${plan.durationMinutes} min • ${plan.exercises.size} exercícios",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Excluir treino",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (plan.postpartumSafeApplied) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PaleMintContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.VerifiedUser,
                            contentDescription = "Verificado anti-diástase",
                            tint = ClinicalSage,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Verificado pelo Escudo Anti-Diástase Pós-Cesárea",
                            style = MaterialTheme.typography.labelMedium,
                            color = ClinicalSage
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Abrir Tutor e Iniciar",
                    style = MaterialTheme.typography.labelLarge,
                    color = ClinicalSage
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Abrir treino",
                    tint = ClinicalSage,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun DiastasisGuideSheetContent(onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = TherapeuticAmber, modifier = Modifier.size(26.dp))
            Text(
                text = "Protocolo Clínico Anti-Diástase",
                style = MaterialTheme.typography.headlineSmall
            )
        }

        Text(
            text = "Quando o Escudo Pós-Parto está ativo (4–5+ meses pós-cesárea), o Treinos JM bloqueia automaticamente movimentos que elevam a pressão intra-abdominal e protegem a linha alba.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = "3 Checkpoints Essenciais Durante o Treino",
            style = MaterialTheme.typography.titleMedium,
            color = ClinicalSage
        )

        DiastasisSafetyEngine.clinicalCheckpoints.forEach { (title, desc) ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = PaleMintContainer.copy(alpha = 0.55f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ClinicalSage, modifier = Modifier.size(16.dp))
                        Text(title, style = MaterialTheme.typography.titleSmall, color = ClinicalSage)
                    }
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        HorizontalDivider(color = EditorialHairline)

        Text(
            text = "Padrões Bloqueados Automaticamente",
            style = MaterialTheme.typography.titleMedium,
            color = AnatomicalCrimson
        )

        DiastasisSafetyEngine.blockedRules.forEach { rule ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CrimsonSoftContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, AnatomicalCrimson.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = AnatomicalCrimson, modifier = Modifier.size(16.dp))
                        Text(rule.title, style = MaterialTheme.typography.titleSmall, color = AnatomicalCrimson)
                    }
                    Text(rule.whyBlocked, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "Substituição segura: ${rule.safeAlternative}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ClinicalSage
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Entendi")
        }
    }
}
