package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SetProgress
import com.example.domain.DiastasisSafetyEngine
import com.example.domain.GymEquipmentConfig
import com.example.domain.StudentProfile
import com.example.domain.WorkoutFocus
import com.example.domain.WorkoutIntensity
import com.example.domain.WorkoutPlan
import com.example.ui.components.ChoicePill
import com.example.ui.components.EmptyState
import com.example.ui.components.Panel
import com.example.ui.components.PanelDivider
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProfileBadge
import com.example.ui.components.ScreenGutter
import com.example.ui.components.ScreenTitle
import com.example.ui.components.SectionHeading
import com.example.ui.theme.AmberSoftContainer
import com.example.ui.theme.AnatomicalCrimson
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.CrimsonSoftContainer
import com.example.ui.theme.EditorialHairline
import com.example.ui.theme.MeasureStyle
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OnAmberSoft
import com.example.ui.theme.OnCrimsonSoft
import com.example.ui.viewmodel.GenerationUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainScreen(
    profiles: List<StudentProfile>,
    activeProfile: StudentProfile?,
    gymEquipment: GymEquipmentConfig,
    workouts: List<WorkoutPlan>,
    setProgressMap: Map<String, List<SetProgress>>,
    generationState: GenerationUiState,
    onSelectProfile: (String) -> Unit,
    onGoToProfiles: () -> Unit,
    onGoToEquipment: () -> Unit,
    onGenerateWorkout: (StudentProfile, WorkoutFocus, Int, WorkoutIntensity) -> Unit,
    onOpenWorkout: (WorkoutPlan) -> Unit,
    onDeleteWorkout: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var focus by remember { mutableStateOf(WorkoutFocus.FULL_BODY) }
    var duration by remember { mutableIntStateOf(40) }
    var intensity by remember { mutableStateOf(WorkoutIntensity.MODERATE) }
    var showGuide by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<WorkoutPlan?>(null) }

    val profileWorkouts = remember(workouts, activeProfile?.id) {
        if (activeProfile == null) emptyList() else workouts.filter { it.profileId == activeProfile.id }
    }

    fun doneSets(plan: WorkoutPlan): Int = plan.exercises.sumOf { exercise ->
        setProgressMap["${plan.id}:${exercise.exerciseId}"].orEmpty().count { it.completed }.coerceAtMost(exercise.sets)
    }

    val inProgress = profileWorkouts.firstOrNull { doneSets(it) in 1 until it.totalSets }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenGutter, end = ScreenGutter, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "title") {
            ScreenTitle(
                title = if (activeProfile != null) "Bora, ${activeProfile.firstName}" else "Treinos JM",
                subtitle = if (activeProfile != null) "O treino sai na hora, com o que tem na sua academia." else null
            )
        }

        if (profiles.isNotEmpty()) {
            item(key = "profiles") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    profiles.forEach { profile ->
                        ProfilePill(
                            profile = profile,
                            selected = profile.id == activeProfile?.id,
                            onClick = { onSelectProfile(profile.id) }
                        )
                    }
                    Surface(
                        onClick = onGoToProfiles,
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, EditorialHairline),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = "Adicionar perfil", tint = MutedAsh)
                        }
                    }
                }
            }
        }

        if (activeProfile == null) {
            item(key = "empty_profile") {
                Panel {
                    EmptyState(
                        title = "Crie o primeiro perfil",
                        body = "Com sexo, idade, nível e objetivo o app calibra exercícios, séries e cargas. Dá para ter um perfil para cada pessoa da casa.",
                        action = {
                            PrimaryButton(
                                text = "Criar perfil",
                                icon = Icons.Rounded.Add,
                                onClick = onGoToProfiles,
                                modifier = Modifier.testTag("train_create_profile_cta")
                            )
                        }
                    )
                }
            }
        } else {
            if (inProgress != null) {
                item(key = "resume") {
                    Panel(
                        color = ClinicalSage,
                        onClick = { onOpenWorkout(inProgress) },
                        modifier = Modifier.testTag("resume_workout_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Treino em andamento", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD3E6E2))
                                Text(
                                    text = inProgress.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${doneSets(inProgress)} de ${inProgress.totalSets} séries",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD3E6E2)
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                    }
                }
            }

            item(key = "builder") {
                Panel(modifier = Modifier.testTag("workout_builder")) {
                    Text("Novo treino", style = MaterialTheme.typography.titleLarge)

                    BuilderLabel("Foco")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorkoutFocus.entries.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { option ->
                                    ChoicePill(
                                        label = option.labelPt,
                                        detail = option.detailPt,
                                        detailMaxLines = 2,
                                        selected = focus == option,
                                        onClick = { focus = option },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 84.dp)
                                            .testTag("focus_${option.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    BuilderLabel("Tempo")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(20, 30, 40, 50, 60).forEach { minutes ->
                            ChoicePill(
                                label = "$minutes",
                                detail = "min",
                                selected = duration == minutes,
                                onClick = { duration = minutes },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("duration_$minutes")
                            )
                        }
                    }

                    BuilderLabel("Intensidade")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorkoutIntensity.entries.forEach { level ->
                            ChoicePill(
                                label = when (level) {
                                    WorkoutIntensity.LIGHT -> "Leve"
                                    WorkoutIntensity.MODERATE -> "Médio"
                                    WorkoutIntensity.CHALLENGING -> "Intenso"
                                },
                                selected = intensity == level,
                                onClick = { intensity = level },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("intensity_${level.name.lowercase()}")
                            )
                        }
                    }

                    if (generationState is GenerationUiState.Error) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(color = CrimsonSoftContainer, shape = RoundedCornerShape(14.dp)) {
                            Text(
                                text = generationState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnCrimsonSoft,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    PrimaryButton(
                        text = "Montar treino",
                        icon = Icons.Rounded.Bolt,
                        loading = generationState is GenerationUiState.Loading,
                        onClick = { onGenerateWorkout(activeProfile, focus, duration, intensity) },
                        modifier = Modifier.testTag("generate_workout_button")
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${gymEquipment.totalActiveCount} aparelhos marcados",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onGoToEquipment, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Ver academia", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (activeProfile.postpartumFilterEnabled) {
                item(key = "postpartum") {
                    Panel(
                        color = AmberSoftContainer,
                        onClick = { showGuide = true },
                        modifier = Modifier.testTag("diastasis_shield_card")
                    ) {
                        Text("Proteção pós-parto ligada", style = MaterialTheme.typography.titleMedium, color = OnAmberSoft)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${activeProfile.deliveryEnum.labelPt}, ${activeProfile.monthsPostpartum} meses. " +
                                "Nível ${activeProfile.protectionEnum.labelPt.lowercase()}. Toque para ver o que fica de fora.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnAmberSoft
                        )
                    }
                }
            }

            item(key = "saved_heading") { SectionHeading("Treinos de ${activeProfile.firstName}") }

            if (profileWorkouts.isEmpty()) {
                item(key = "saved_empty") {
                    Text(
                        text = "Nenhum treino ainda. Escolha foco e tempo acima e toque em Montar treino.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(profileWorkouts, key = { it.id }) { plan ->
                    SavedWorkoutRow(
                        plan = plan,
                        done = doneSets(plan),
                        onOpen = { onOpenWorkout(plan) },
                        onDelete = { deleteCandidate = plan }
                    )
                }
            }
        }
    }

    deleteCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Excluir este treino?") },
            text = { Text("${candidate.title} sai da lista. O histórico de treinos feitos continua guardado.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteWorkout(candidate.id)
                    deleteCandidate = null
                }) { Text("Excluir", color = AnatomicalCrimson) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Manter") } }
        )
    }

    if (showGuide) {
        ModalBottomSheet(
            onDismissRequest = { showGuide = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background
        ) {
            PostpartumGuideSheet(onClose = { showGuide = false })
        }
    }
}

@Composable
private fun BuilderLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
    )
}

@Composable
private fun ProfilePill(profile: StudentProfile, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        border = if (selected) null else BorderStroke(1.dp, EditorialHairline),
        modifier = Modifier
            .heightIn(min = 52.dp)
            .testTag("profile_chip_${profile.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 5.dp, end = 16.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileBadge(name = profile.name, sex = profile.sexEnum, size = 42.dp, selected = selected)
            Text(
                text = profile.firstName,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MutedAsh
            )
        }
    }
}

@Composable
private fun SavedWorkoutRow(plan: WorkoutPlan, done: Int, onOpen: () -> Unit, onDelete: () -> Unit) {
    Panel(
        contentPadding = PaddingValues(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        onClick = onOpen,
        modifier = Modifier.testTag("saved_workout_card_${plan.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${plan.exercises.size} exercícios · ${plan.durationMinutes} min · ${plan.intensityEnum.labelPt.lowercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (done > 0) {
                Text(text = "$done/${plan.totalSets}", style = MeasureStyle, color = ClinicalSage)
                Spacer(modifier = Modifier.width(4.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir treino", tint = MutedAsh)
            }
        }
    }
}

@Composable
private fun PostpartumGuideSheet(onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenGutter)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Proteção pós-parto", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Com a proteção ligada, o app só monta treinos com exercícios que não aumentam a pressão na barriga. " +
                "É uma orientação de treino: siga sempre a liberação do seu médico ou da sua fisioterapeuta.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Panel {
            Text("Durante o treino", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DiastasisSafetyEngine.clinicalCheckpoints.forEachIndexed { index, (title, body) ->
                    if (index > 0) PanelDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Panel {
            Text("O que fica de fora", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DiastasisSafetyEngine.blockedRules.forEachIndexed { index, rule ->
                    if (index > 0) PanelDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(rule.title, style = MaterialTheme.typography.titleSmall)
                        Text(rule.whyBlocked, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("No lugar: ${rule.safeAlternative}", style = MaterialTheme.typography.bodyMedium, color = ClinicalSage)
                    }
                }
            }
        }

        PrimaryButton(text = "Entendi", onClick = onClose)
    }
}
