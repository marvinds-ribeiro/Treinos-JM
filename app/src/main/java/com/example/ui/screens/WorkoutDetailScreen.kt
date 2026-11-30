package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SetProgress
import com.example.domain.AbdominalComfortStatus
import com.example.domain.ExerciseInstruction
import com.example.domain.MuscleGroupId
import com.example.domain.WorkoutPlan
import com.example.ui.components.ChoicePill
import com.example.ui.components.ControlShape
import com.example.ui.components.EquipmentImage
import com.example.ui.components.Panel
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QuietButton
import com.example.ui.components.RestTimerPanel
import com.example.ui.components.ScreenGutter
import com.example.ui.components.equipmentTypeForKey
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.MeasureStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.SoftLinen
import com.example.ui.viewmodel.RestTimerState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailScreen(
    workout: WorkoutPlan,
    setProgressMap: Map<String, List<SetProgress>>,
    restTimer: RestTimerState,
    onBack: () -> Unit,
    onOpenExercise: (Int) -> Unit,
    onTogglePauseTimer: () -> Unit,
    onAddTimerSeconds: (Int) -> Unit,
    onDismissTimer: () -> Unit,
    onFinishWorkout: (Int, AbdominalComfortStatus, String) -> Unit
) {
    BackHandler(onBack = onBack)

    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var showFinishSheet by remember { mutableStateOf(false) }

    fun doneSets(exercise: ExerciseInstruction): Int =
        setProgressMap["${workout.id}:${exercise.exerciseId}"].orEmpty().count { it.completed }

    val totalPlanned = workout.totalSets
    val totalDone = workout.exercises.sumOf { doneSets(it).coerceAtMost(it.sets) }
    val nextIndex = workout.exercises.indexOfFirst { doneSets(it) < it.sets }.let { if (it < 0) 0 else it }
    val warmups = workout.exercises.withIndex().filter { it.value.isWarmup }
    val mains = workout.exercises.withIndex().filterNot { it.value.isWarmup }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = workout.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${workout.profileName} · ${workout.durationMinutes} min · ${workout.intensityEnum.labelPt.lowercase()}",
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            if (restTimer.active) {
                RestTimerPanel(
                    state = restTimer,
                    nextUp = restTimer.exerciseName,
                    onTogglePause = onTogglePauseTimer,
                    onAddSeconds = onAddTimerSeconds,
                    onDismiss = onDismissTimer
                )
            } else {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = ScreenGutter, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (totalDone == 0) {
                            PrimaryButton(
                                text = "Começar o treino",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { onOpenExercise(0) },
                                modifier = Modifier.testTag("start_workout_button")
                            )
                        } else if (totalDone >= totalPlanned) {
                            PrimaryButton(
                                text = "Finalizar treino",
                                icon = Icons.Rounded.Check,
                                onClick = { showFinishSheet = true },
                                modifier = Modifier.testTag("finish_workout_button")
                            )
                        } else {
                            QuietButton(
                                text = "Finalizar",
                                onClick = { showFinishSheet = true },
                                modifier = Modifier
                                    .weight(0.8f)
                                    .height(58.dp)
                                    .testTag("finish_workout_button")
                            )
                            PrimaryButton(
                                text = "Continuar",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { onOpenExercise(nextIndex) },
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = ScreenGutter, end = ScreenGutter, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "progress") {
                Panel {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$totalDone",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.displayMedium
                        )
                        Text(
                            text = " de $totalPlanned séries",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 9.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { if (totalPlanned > 0) totalDone.toFloat() / totalPlanned else 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = ClinicalSage,
                        trackColor = SoftLinen,
                        drawStopIndicator = {}
                    )
                    if (workout.safetySummary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = workout.safetySummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (warmups.isNotEmpty()) {
                item(key = "warmup_heading") { GroupHeading("Aquecimento") }
                itemsIndexed(warmups, key = { _, entry -> entry.value.exerciseId.ifBlank { "w${entry.index}" } }) { _, entry ->
                    ExerciseRow(
                        position = entry.index + 1,
                        exercise = entry.value,
                        done = doneSets(entry.value),
                        onClick = { onOpenExercise(entry.index) }
                    )
                }
            }

            item(key = "main_heading") { GroupHeading(if (warmups.isNotEmpty()) "Treino" else "Exercícios") }
            itemsIndexed(mains, key = { _, entry -> entry.value.exerciseId.ifBlank { "m${entry.index}" } }) { _, entry ->
                ExerciseRow(
                    position = entry.index + 1,
                    exercise = entry.value,
                    done = doneSets(entry.value),
                    onClick = { onOpenExercise(entry.index) }
                )
            }
        }
    }

    if (showFinishSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFinishSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background
        ) {
            FinishSheet(
                postpartumMode = workout.postpartumSafeApplied,
                doneSets = totalDone,
                plannedSets = totalPlanned,
                onCancel = { showFinishSheet = false },
                onConfirm = { rpe, comfort, notes ->
                    showFinishSheet = false
                    onFinishWorkout(rpe, comfort, notes)
                }
            )
        }
    }
}

@Composable
private fun GroupHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, start = 2.dp)
    )
}

@Composable
private fun ExerciseRow(position: Int, exercise: ExerciseInstruction, done: Int, onClick: () -> Unit) {
    val complete = done >= exercise.sets
    Panel(
        contentPadding = PaddingValues(12.dp),
        onClick = onClick,
        modifier = Modifier.testTag("exercise_card_${position - 1}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EquipmentImage(
                type = equipmentTypeForKey(exercise.equipmentKey, exercise.equipmentName),
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${prescriptionLabel(exercise)} · ${equipmentLabel(exercise.equipmentKey)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val muscles = exercise.primaryMuscles.joinToString(" · ") { MuscleGroupId.labelFor(it) }
                if (muscles.isNotBlank()) {
                    Text(
                        text = muscles,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedAsh,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (complete) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ClinicalSage),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = "Concluído", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            } else {
                Text(
                    text = "$done/${exercise.sets}",
                    style = MeasureStyle,
                    color = if (done > 0) ClinicalSage else MutedAsh
                )
            }
        }
    }
}

@Composable
private fun FinishSheet(
    postpartumMode: Boolean,
    doneSets: Int,
    plannedSets: Int,
    onCancel: () -> Unit,
    onConfirm: (Int, AbdominalComfortStatus, String) -> Unit
) {
    var rpe by remember { mutableFloatStateOf(7f) }
    var comfort by remember { mutableStateOf(AbdominalComfortStatus.COMFORTABLE) }
    var notes by remember { mutableStateOf("") }
    val effortWord = when (rpe.roundToInt()) {
        in 1..3 -> "leve"
        in 4..6 -> "moderado"
        in 7..8 -> "puxado"
        else -> "no limite"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenGutter)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Finalizar treino", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "$doneSets de $plannedSets séries concluídas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Panel {
            Text("Como foi o esforço?", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${rpe.roundToInt()} de 10, $effortWord",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = rpe,
                onValueChange = { rpe = it },
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(thumbColor = ClinicalSage, activeTrackColor = ClinicalSage),
                modifier = Modifier.testTag("rpe_slider")
            )
        }

        if (postpartumMode) {
            Panel {
                Text("E a barriga durante o treino?", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AbdominalComfortStatus.COMFORTABLE,
                        AbdominalComfortStatus.MILD_TENSION,
                        AbdominalComfortStatus.CONING_NOTICED
                    ).forEach { option ->
                        ChoicePill(
                            label = option.labelPt,
                            selected = comfort == option,
                            onClick = { comfort = option },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it.take(400) },
            label = { Text("Anotação (opcional)") },
            shape = ControlShape,
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton(
                text = "Voltar",
                onClick = onCancel,
                modifier = Modifier
                    .weight(0.8f)
                    .height(58.dp)
            )
            PrimaryButton(
                text = "Salvar",
                icon = Icons.Rounded.Check,
                onClick = {
                    onConfirm(
                        rpe.roundToInt(),
                        if (postpartumMode) comfort else AbdominalComfortStatus.NOT_APPLICABLE,
                        notes.trim()
                    )
                },
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("confirm_finish_button")
            )
        }
    }
}
