package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SetProgress
import com.example.domain.ExerciseInstruction
import com.example.domain.GymEquipmentCatalog
import com.example.domain.LibraryExercise
import com.example.domain.MuscleGroupId
import com.example.domain.StudentProfile
import com.example.domain.WorkoutGenerator
import com.example.domain.WorkoutPlan
import com.example.ui.components.ControlShape
import com.example.ui.components.EquipmentImage
import com.example.ui.components.ExerciseStage
import com.example.ui.components.MuscleTag
import com.example.ui.components.Panel
import com.example.ui.components.PanelDivider
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QuietButton
import com.example.ui.components.RestTimerPanel
import com.example.ui.components.ScreenGutter
import com.example.ui.components.Stepper
import com.example.ui.components.equipmentTypeForKey
import com.example.ui.theme.AmberSoftContainer
import com.example.ui.theme.AnatomicalCrimson
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.CrimsonSoftContainer
import com.example.ui.theme.MeasureStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OnAmberSoft
import com.example.ui.theme.OnCrimsonSoft
import com.example.ui.theme.OnPaleMint
import com.example.ui.theme.PaleMintContainer
import com.example.ui.theme.SoftLinen
import com.example.ui.theme.SoftSlate
import com.example.ui.theme.TherapeuticAmber
import com.example.ui.viewmodel.CoachStreamUiState
import com.example.ui.viewmodel.RestTimerState

/** Texto da prescrição: "3 × 10–12", "2 × 60 s", "1 × 10 min". */
fun prescriptionLabel(exercise: ExerciseInstruction): String {
    val side = if (exercise.perSide) " cada lado" else ""
    return "${exercise.sets} × ${exercise.reps}$side"
}

fun equipmentLabel(equipmentKey: String): String = when (equipmentKey) {
    "bodyweight" -> "Peso do corpo"
    else -> GymEquipmentCatalog.findById(equipmentKey)?.shortLabel ?: "Aparelho"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseTutorScreen(
    workout: WorkoutPlan,
    exerciseIndex: Int,
    exercise: ExerciseInstruction,
    activeProfile: StudentProfile?,
    sets: List<SetProgress>,
    restTimer: RestTimerState,
    coachState: CoachStreamUiState,
    alternatives: () -> List<LibraryExercise>,
    onBack: () -> Unit,
    onGoToExercise: (Int) -> Unit,
    onToggleSet: (Int) -> Unit,
    onAdjustLoad: (Int, Double) -> Unit,
    onAdjustReps: (Int, Int) -> Unit,
    onTogglePauseTimer: () -> Unit,
    onAddTimerSeconds: (Int) -> Unit,
    onDismissTimer: () -> Unit,
    onReplaceExercise: (LibraryExercise) -> Unit,
    onAskCoach: (String) -> Unit,
    onResetCoach: () -> Unit
) {
    BackHandler(onBack = onBack)

    // O celular fica apoiado durante o treino: a tela não pode apagar.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var showSwapSheet by remember { mutableStateOf(false) }
    var showCoachSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(exercise.exerciseId) {
        onResetCoach()
        listState.scrollToItem(0)
    }

    val firstPending = sets.indexOfFirst { !it.completed }
    val allDone = sets.isNotEmpty() && firstPending == -1
    val isLast = exerciseIndex >= workout.exercises.lastIndex
    val nextExercise = workout.exercises.getOrNull(exerciseIndex + 1)
    val nextUp = when {
        firstPending >= 0 -> "A seguir: série ${firstPending + 1} de ${sets.size}"
        nextExercise != null -> "A seguir: ${nextExercise.name}"
        else -> "Era a última série do treino"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Exercício ${exerciseIndex + 1} de ${workout.exercises.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("exercise_tutor_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar ao treino")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showSwapSheet = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("swap_exercise_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Trocar", style = MaterialTheme.typography.labelLarge)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            if (restTimer.active) {
                RestTimerPanel(
                    state = restTimer,
                    nextUp = nextUp,
                    onTogglePause = onTogglePauseTimer,
                    onAddSeconds = onAddTimerSeconds,
                    onDismiss = onDismissTimer
                )
            } else {
                ExerciseNavigationBar(
                    hasPrevious = exerciseIndex > 0,
                    isLast = isLast,
                    emphasized = allDone,
                    onPrevious = { onGoToExercise(exerciseIndex - 1) },
                    onNext = { if (isLast) onBack() else onGoToExercise(exerciseIndex + 1) }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = ScreenGutter, end = ScreenGutter, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "stage") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExerciseStage(exercise = exercise, sex = workout.sexEnum)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        exercise.primaryMuscles.forEach { MuscleTag(muscleId = it, primary = true) }
                        exercise.secondaryMuscles.forEach { MuscleTag(muscleId = it, primary = false) }
                    }
                }
            }

            item(key = "how") { HowToPanel(exercise) }

            item(key = "sets") {
                SetsPanel(
                    exercise = exercise,
                    sets = sets,
                    onToggleSet = onToggleSet,
                    onAdjustLoad = onAdjustLoad,
                    onAdjustReps = onAdjustReps
                )
            }

            if (exercise.postureCues.isNotEmpty() || exercise.mistakesToAvoid.isNotEmpty() || exercise.breathingCue.isNotBlank()) {
                item(key = "posture") { PosturePanel(exercise) }
            }

            if (workout.postpartumSafeApplied || !exercise.safetyVerified) {
                item(key = "postpartum") { PostpartumNote(exercise) }
            }

            item(key = "coach") {
                QuietButton(
                    text = "Perguntar ao tutor",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = { showCoachSheet = true },
                    enabled = activeProfile != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ask_biomechanics_coach_btn")
                )
            }
        }
    }

    if (showSwapSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSwapSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background
        ) {
            SwapSheet(
                currentName = exercise.name,
                options = remember(exercise.exerciseId) { alternatives() },
                onPick = { picked ->
                    showSwapSheet = false
                    onReplaceExercise(picked)
                }
            )
        }
    }

    if (showCoachSheet && activeProfile != null) {
        ModalBottomSheet(
            onDismissRequest = { showCoachSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background
        ) {
            CoachSheet(
                exerciseName = exercise.name,
                postpartumMode = workout.postpartumSafeApplied,
                coachState = coachState,
                onSendQuestion = onAskCoach
            )
        }
    }
}

@Composable
private fun ExerciseNavigationBar(
    hasPrevious: Boolean,
    isLast: Boolean,
    emphasized: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = ScreenGutter, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasPrevious) {
                FilledTonalIconButton(
                    onClick = onPrevious,
                    modifier = Modifier.size(58.dp),
                    shape = ControlShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = SoftLinen,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exercício anterior")
                }
            }
            val label = if (isLast) "Voltar ao treino" else "Próximo exercício"
            if (emphasized) {
                PrimaryButton(
                    text = label,
                    icon = if (isLast) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = onNext,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("next_exercise_button")
                )
            } else {
                QuietButton(
                    text = label,
                    onClick = onNext,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 58.dp)
                        .testTag("next_exercise_button")
                )
            }
        }
    }
}

@Composable
private fun HowToPanel(exercise: ExerciseInstruction) {
    val equipmentType = remember(exercise.equipmentKey, exercise.equipmentName) {
        equipmentTypeForKey(exercise.equipmentKey, exercise.equipmentName)
    }
    Panel {
        Text("Como fazer", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EquipmentImage(
                type = equipmentType,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = equipmentLabel(exercise.equipmentKey),
                    style = MaterialTheme.typography.labelMedium,
                    color = ClinicalSage
                )
                Text(
                    text = exercise.equipmentName.ifBlank { "Use o aparelho indicado." },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        if (exercise.executionSteps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            PanelDivider()
            Spacer(modifier = Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                exercise.executionSteps.forEachIndexed { index, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(PaleMintContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = OnPaleMint,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 2.dp)
                        )
                    }
                }
            }
        }
        if (exercise.muscleActivationCue.isNotBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CrimsonSoftContainer)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(AnatomicalCrimson)
                )
                Text(
                    text = exercise.muscleActivationCue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnCrimsonSoft,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SetsPanel(
    exercise: ExerciseInstruction,
    sets: List<SetProgress>,
    onToggleSet: (Int) -> Unit,
    onAdjustLoad: (Int, Double) -> Unit,
    onAdjustReps: (Int, Int) -> Unit
) {
    val firstPending = sets.indexOfFirst { !it.completed }
    var editing by remember(exercise.exerciseId) { mutableIntStateOf(-1) }
    val focused = if (editing in sets.indices) editing else firstPending
    val doneCount = sets.count { it.completed }

    Panel(modifier = Modifier.testTag("sets_panel")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Séries", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text(
                text = prescriptionLabel(exercise),
                style = MeasureStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = buildString {
                append("Descanso de ${exercise.restSeconds} s")
                if (exercise.suggestedLoad.isNotBlank()) append(" · ${exercise.suggestedLoad}")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { if (sets.isEmpty()) 0f else doneCount.toFloat() / sets.size },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = ClinicalSage,
            trackColor = SoftLinen,
            drawStopIndicator = {}
        )
        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sets.forEachIndexed { index, set ->
                if (index == focused) {
                    FocusedSet(
                        exercise = exercise,
                        set = set,
                        total = sets.size,
                        onLoad = { delta -> onAdjustLoad(index, delta) },
                        onReps = { delta -> onAdjustReps(index, delta) },
                        onToggle = {
                            editing = -1
                            onToggleSet(index)
                        }
                    )
                } else {
                    CompactSet(
                        exercise = exercise,
                        set = set,
                        onClick = { editing = index }
                    )
                }
            }
        }
    }
}

private fun loadText(exercise: ExerciseInstruction, set: SetProgress): String =
    if (exercise.usesLoad) "${WorkoutGenerator.formatKg(set.loadKg)} kg" else "peso do corpo"

private fun effortText(exercise: ExerciseInstruction, set: SetProgress): String = when {
    exercise.isTimed && set.repsDone >= 120 -> "${set.repsDone / 60} min"
    exercise.isTimed -> "${set.repsDone} s"
    else -> "${set.repsDone} rep"
}

@Composable
private fun FocusedSet(
    exercise: ExerciseInstruction,
    set: SetProgress,
    total: Int,
    onLoad: (Double) -> Unit,
    onReps: (Int) -> Unit,
    onToggle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (set.completed) PaleMintContainer else SoftLinen.copy(alpha = 0.6f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Série ${set.setNumber} de $total",
            style = MaterialTheme.typography.titleMedium
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (exercise.usesLoad) {
                val step = exercise.loadStepKg.takeIf { it > 0.0 } ?: 1.0
                Stepper(
                    value = WorkoutGenerator.formatKg(set.loadKg),
                    unit = "kg",
                    onMinus = { onLoad(-step) },
                    onPlus = { onLoad(step) },
                    minusLabel = "Diminuir carga",
                    plusLabel = "Aumentar carga",
                    modifier = Modifier.weight(1f)
                )
            }
            val timedStep = if (set.repsDone >= 120) 60 else 5
            Stepper(
                value = when {
                    exercise.isTimed && set.repsDone >= 120 -> "${set.repsDone / 60}"
                    else -> "${set.repsDone}"
                },
                unit = when {
                    exercise.isTimed && set.repsDone >= 120 -> "min"
                    exercise.isTimed -> "segundos"
                    else -> "repetições"
                },
                onMinus = { onReps(if (exercise.isTimed) -timedStep else -1) },
                onPlus = { onReps(if (exercise.isTimed) timedStep else 1) },
                minusLabel = "Diminuir",
                plusLabel = "Aumentar",
                modifier = Modifier.weight(1f)
            )
        }
        if (set.completed) {
            QuietButton(
                text = "Desmarcar série",
                onClick = onToggle,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("set_checkbox_${set.setNumber}")
            )
        } else {
            PrimaryButton(
                text = "Concluir série",
                icon = Icons.Rounded.Check,
                onClick = onToggle,
                modifier = Modifier.testTag("set_checkbox_${set.setNumber}")
            )
        }
    }
}

@Composable
private fun CompactSet(exercise: ExerciseInstruction, set: SetProgress, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (set.completed) ClinicalSage else SoftLinen),
            contentAlignment = Alignment.Center
        ) {
            if (set.completed) {
                Icon(Icons.Rounded.Check, contentDescription = "Concluída", tint = Color.White, modifier = Modifier.size(18.dp))
            } else {
                Text(
                    text = "${set.setNumber}",
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = SoftSlate
                )
            }
        }
        Text(
            text = "Série ${set.setNumber}",
            style = MaterialTheme.typography.titleSmall,
            color = if (set.completed) MaterialTheme.colorScheme.onSurface else SoftSlate,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${loadText(exercise, set)} × ${effortText(exercise, set)}",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Medium,
            color = if (set.completed) MaterialTheme.colorScheme.onSurface else MutedAsh
        )
    }
}

@Composable
private fun PosturePanel(exercise: ExerciseInstruction) {
    Panel {
        Text("Postura e erros comuns", style = MaterialTheme.typography.titleLarge)
        if (exercise.postureCues.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            CueGroup(
                heading = "Faça",
                icon = Icons.Rounded.Check,
                tint = ClinicalSage,
                container = PaleMintContainer,
                items = exercise.postureCues
            )
        }
        if (exercise.mistakesToAvoid.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            CueGroup(
                heading = "Evite",
                icon = Icons.Rounded.Close,
                tint = TherapeuticAmber,
                container = AmberSoftContainer,
                items = exercise.mistakesToAvoid
            )
        }
        if (exercise.breathingCue.isNotBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            PanelDivider()
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Air, contentDescription = null, tint = SoftSlate, modifier = Modifier.size(22.dp))
                Text(
                    text = exercise.breathingCue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CueGroup(heading: String, icon: ImageVector, tint: Color, container: Color, items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = heading, style = MaterialTheme.typography.titleSmall, color = tint)
        items.forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun PostpartumNote(exercise: ExerciseInstruction) {
    val flagged = !exercise.safetyVerified
    Panel(color = if (flagged) CrimsonSoftContainer else AmberSoftContainer) {
        Text(
            text = if (flagged) "Atenção: peça outro exercício" else "Proteção pós-parto",
            style = MaterialTheme.typography.titleMedium,
            color = if (flagged) OnCrimsonSoft else OnAmberSoft
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = exercise.postpartumSafetyNote.ifBlank {
                "Mantenha o tronco neutro e solte o ar no esforço. Se a barriga estufar em cone, pare e troque o exercício."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (flagged) OnCrimsonSoft else OnAmberSoft
        )
    }
}

@Composable
private fun SwapSheet(currentName: String, options: List<LibraryExercise>, onPick: (LibraryExercise) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenGutter)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Trocar exercício", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = if (options.isEmpty()) {
                "Não há outro exercício parecido com os aparelhos marcados na aba Academia."
            } else {
                "Opções que trabalham o mesmo que $currentName, com o que existe na sua academia."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        options.forEach { option ->
            val key = option.equipment.firstOrNull()?.substringBefore('|') ?: "bodyweight"
            Panel(
                contentPadding = PaddingValues(12.dp),
                onClick = { onPick(option) },
                modifier = Modifier.testTag("swap_option_${option.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    EquipmentImage(
                        type = equipmentTypeForKey(key),
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(option.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${equipmentLabel(key)} · ${option.primary.joinToString { MuscleGroupId.labelFor(it) }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoachSheet(
    exerciseName: String,
    postpartumMode: Boolean,
    coachState: CoachStreamUiState,
    onSendQuestion: (String) -> Unit
) {
    val quickPrompts = if (postpartumMode) {
        listOf(
            "Como sei se a barriga está estufando?",
            "Como respirar neste exercício?",
            "Como ajustar o aparelho para mim?"
        )
    } else {
        listOf(
            "Não sinto o músculo. O que corrigir?",
            "Qual o ritmo de subida e descida?",
            "Como ajustar o aparelho para mim?"
        )
    }
    var question by remember { mutableStateOf("") }
    val busy = coachState is CoachStreamUiState.Loading || coachState is CoachStreamUiState.Streaming

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenGutter)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Tutor", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Dúvidas sobre $exerciseName.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        when (coachState) {
            is CoachStreamUiState.Idle -> Unit
            is CoachStreamUiState.Loading -> CoachAnswer(coachState.question, "Pensando…", muted = true)
            is CoachStreamUiState.Streaming -> CoachAnswer(coachState.question, coachState.text)
            is CoachStreamUiState.Success -> CoachAnswer(coachState.question, coachState.text)
            is CoachStreamUiState.Error -> CoachAnswer(coachState.question, coachState.message, error = true)
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                Surface(
                    onClick = { onSendQuestion(prompt) },
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    color = PaleMintContainer,
                    contentColor = OnPaleMint,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(prompt, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = question,
                onValueChange = { question = it.take(200) },
                label = { Text("Sua dúvida") },
                singleLine = true,
                shape = ControlShape,
                modifier = Modifier
                    .weight(1f)
                    .testTag("coach_question_field")
            )
            FilledTonalIconButton(
                onClick = {
                    if (question.isNotBlank()) {
                        onSendQuestion(question.trim())
                        question = ""
                    }
                },
                enabled = !busy && question.isNotBlank(),
                modifier = Modifier.size(56.dp),
                shape = ControlShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = ClinicalSage,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar pergunta")
            }
        }
    }
}

@Composable
private fun CoachAnswer(question: String, answer: String, muted: Boolean = false, error: Boolean = false) {
    Panel(color = if (error) CrimsonSoftContainer else MaterialTheme.colorScheme.surface) {
        Text(
            text = question,
            style = MaterialTheme.typography.labelMedium,
            color = if (error) OnCrimsonSoft else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = answer,
            style = MaterialTheme.typography.bodyLarge,
            color = when {
                error -> OnCrimsonSoft
                muted -> MutedAsh
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
