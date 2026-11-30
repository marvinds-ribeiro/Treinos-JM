package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.AbdominalComfortStatus
import com.example.domain.ExerciseInstruction
import com.example.domain.GymEquipmentCatalog
import com.example.domain.MuscleGroupId
import com.example.domain.WorkoutPlan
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
import com.example.ui.viewmodel.RestTimerState
import com.example.ui.viewmodel.SetProgress
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkoutDetailScreen(
    workout: WorkoutPlan,
    setProgressMap: Map<String, List<SetProgress>>,
    restTimer: RestTimerState,
    onBack: () -> Unit,
    onOpenExercise: (Int) -> Unit,
    onDismissTimer: () -> Unit,
    onFinishWorkout: (Int, AbdominalComfortStatus, String) -> Unit
) {
    BackHandler(onBack = onBack)

    var showFinishSheet by remember { mutableStateOf(false) }

    val totalPlannedSets = workout.exercises.sumOf { it.sets.coerceAtLeast(1) }
    val totalDoneSets = workout.exercises.sumOf { ex ->
        setProgressMap["${workout.id}:${ex.exerciseId}"]?.count { it.completed } ?: 0
    }
    val progressFraction = if (totalPlannedSets > 0) totalDoneSets.toFloat() / totalPlannedSets else 0f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = workout.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                        Text(
                            text = "${workout.profileName} • ${workout.durationMinutes} min",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workout_detail_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active Rest Timer Bar
            if (restTimer.active) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ClinicalSage
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                                Text(
                                    text = "Descanso: ${restTimer.remainingSeconds}s",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            TextButton(onClick = onDismissTimer) {
                                Text("Pular", color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }

            // Progress & Safety Summary Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, EditorialHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Progresso do Treino", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "$totalDoneSets / $totalPlannedSets séries",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = ClinicalSage
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = ClinicalSage,
                            trackColor = PaleMintContainer
                        )
                        if (workout.safetySummary.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (workout.postpartumSafeApplied) AmberSoftContainer else PaleMintContainer.copy(alpha = 0.6f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Shield,
                                        contentDescription = "Protocolo de segurança",
                                        tint = if (workout.postpartumSafeApplied) TherapeuticAmber else ClinicalSage,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = workout.safetySummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (workout.postpartumSafeApplied) OnAmberSoft else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Toque em cada exercício para abrir o Guia Anatômico & Execução",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            itemsIndexed(workout.exercises, key = { idx, ex -> "${ex.exerciseId}_$idx" }) { index, exercise ->
                val done = setProgressMap["${workout.id}:${exercise.exerciseId}"]?.count { it.completed } ?: 0
                ExerciseOverviewCard(
                    index = index,
                    exercise = exercise,
                    completedSets = done,
                    onClick = { onOpenExercise(index) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { showFinishSheet = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("finish_workout_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicalSage)
                ) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Finalizar e Registrar no Histórico")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showFinishSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFinishSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            FinishSessionSheetContent(
                postpartumMode = workout.postpartumSafeApplied,
                onCancel = { showFinishSheet = false },
                onConfirm = { rpe, comfort, notes ->
                    showFinishSheet = false
                    onFinishWorkout(rpe, comfort, notes)
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseOverviewCard(
    index: Int,
    exercise: ExerciseInstruction,
    completedSets: Int,
    onClick: () -> Unit
) {
    val allDone = completedSets >= exercise.sets && exercise.sets > 0
    val equipmentVectorType = remember(exercise.equipmentKey, exercise.equipmentName) {
        GymEquipmentCatalog.vectorTypeForKey(exercise.equipmentKey, exercise.equipmentName)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("exercise_row_$index"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (allDone) 1.5.dp else 1.dp,
            color = if (allDone) ClinicalSage else EditorialHairline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EditorialHairline),
                modifier = Modifier.size(72.dp)
            ) {
                EquipmentVectorIllustration(
                    type = equipmentVectorType,
                    compact = true,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val phaseLabel = when (exercise.phase.uppercase()) {
                        "WARMUP" -> "Aquecimento"
                        "COOLDOWN" -> "Volta à calma"
                        else -> "Principal"
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (exercise.phase == "WARMUP") PaleMintContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${index + 1}. $phaseLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (exercise.phase == "WARMUP") ClinicalSage else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (!exercise.safetyVerified) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = "Atenção diástase",
                            tint = AnatomicalCrimson,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2
                )

                Text(
                    text = "${exercise.sets}x ${exercise.reps} • ${exercise.equipmentName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    exercise.primaryMuscles.take(2).forEach { m ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CrimsonSoftContainer
                        ) {
                            Text(
                                text = MuscleGroupId.labelFor(m),
                                style = MaterialTheme.typography.labelSmall,
                                color = AnatomicalCrimson,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (allDone) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Concluído",
                        tint = ClinicalSage,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = "$completedSets/${exercise.sets}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Abrir tutor",
                    tint = ClinicalSage,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinishSessionSheetContent(
    postpartumMode: Boolean,
    onCancel: () -> Unit,
    onConfirm: (Int, AbdominalComfortStatus, String) -> Unit
) {
    var rpe by remember { mutableFloatStateOf(7f) }
    var comfort by remember {
        mutableStateOf(
            if (postpartumMode) AbdominalComfortStatus.COMFORTABLE
            else AbdominalComfortStatus.NOT_APPLICABLE
        )
    }
    var notes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Check-in Final do Treino", style = MaterialTheme.typography.headlineSmall)

        Text(
            text = "Esforço percebido (RPE): ${rpe.roundToInt()} / 10",
            style = MaterialTheme.typography.titleSmall
        )
        Slider(
            value = rpe,
            onValueChange = { rpe = it },
            valueRange = 1f..10f,
            steps = 8
        )

        if (postpartumMode) {
            Text(
                text = "Check-in Pós-Parto (Linha Alba & Cicatriz)",
                style = MaterialTheme.typography.titleSmall,
                color = TherapeuticAmber
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    AbdominalComfortStatus.COMFORTABLE,
                    AbdominalComfortStatus.MILD_TENSION,
                    AbdominalComfortStatus.CONING_NOTICED
                ).forEach { status ->
                    FilterChip(
                        selected = comfort == status,
                        onClick = { comfort = status },
                        label = { Text(status.labelPt) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it.take(350) },
            label = { Text("Anotações do treino (opcional)") },
            placeholder = { Text("Ex: Consegui manter boa respiração na remada baixa") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("Cancelar")
            }
            Button(
                onClick = { onConfirm(rpe.roundToInt(), comfort, notes) },
                modifier = Modifier
                    .weight(1.5f)
                    .height(50.dp)
                    .testTag("confirm_finish_session_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Salvar no Histórico")
            }
        }
    }
}
