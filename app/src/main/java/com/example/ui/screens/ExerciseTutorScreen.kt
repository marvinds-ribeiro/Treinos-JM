package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.ExerciseInstruction
import com.example.domain.GymEquipmentCatalog
import com.example.domain.StudentProfile
import com.example.domain.WorkoutPlan
import com.example.ui.components.AnatomicalDiagramCard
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
import com.example.ui.viewmodel.CoachStreamUiState
import com.example.ui.viewmodel.GenerationUiState
import com.example.ui.viewmodel.ImageGenUiState
import com.example.ui.viewmodel.RestTimerState
import com.example.ui.viewmodel.SetProgress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseTutorScreen(
    workout: WorkoutPlan,
    exerciseIndex: Int,
    exercise: ExerciseInstruction,
    activeProfile: StudentProfile?,
    sets: List<SetProgress>,
    restTimer: RestTimerState,
    imageGenState: ImageGenUiState,
    swapState: GenerationUiState,
    coachState: CoachStreamUiState,
    onBack: () -> Unit,
    onToggleSet: (Int) -> Unit,
    onAdjustLoad: (Int, Double) -> Unit,
    onAdjustReps: (Int, Int) -> Unit,
    onStartTimer: (Int) -> Unit,
    onTogglePauseTimer: () -> Unit,
    onAddTimerSeconds: (Int) -> Unit,
    onDismissTimer: () -> Unit,
    onGenerateAiPlate: () -> Unit,
    onSwapExercise: (String) -> Unit,
    onAskCoach: (String) -> Unit,
    onResetCoach: () -> Unit
) {
    BackHandler(onBack = onBack)

    var visualTab by remember { mutableIntStateOf(0) } // 0 = Interactive Canvas, 1 = AI Plate
    var showSwapSheet by remember { mutableStateOf(false) }
    var showCoachSheet by remember { mutableStateOf(false) }

    val equipmentVectorType = remember(exercise.equipmentKey, exercise.equipmentName) {
        GymEquipmentCatalog.vectorTypeForKey(exercise.equipmentKey, exercise.equipmentName)
    }

    LaunchedEffect(exercise.exerciseId) {
        onResetCoach()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                        Text(
                            text = "Exercício ${exerciseIndex + 1} de ${workout.exercises.size} • ${exercise.sets}x ${exercise.reps}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("exercise_tutor_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar ao treino")
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { showSwapSheet = true },
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("swap_exercise_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "Trocar exercício", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Trocar", style = MaterialTheme.typography.labelMedium)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Equipment Identification Strip (so user instantly knows which machine to use)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, EditorialHairline)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EditorialHairline),
                            modifier = Modifier.size(58.dp)
                        ) {
                            EquipmentVectorIllustration(
                                type = equipmentVectorType,
                                compact = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Equipamento",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClinicalSage
                            )
                            Text(
                                text = exercise.equipmentName,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Carga sugerida: ${exercise.suggestedLoad} • Descanso: ${exercise.restSeconds}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Dual Visual Stage Selector: Interactive Animated Canvas vs On-Demand AI Plate
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = visualTab == 0,
                        onClick = { visualTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("visual_tab_canvas")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Anatomia Animada")
                        }
                    }
                    SegmentedButton(
                        selected = visualTab == 1,
                        onClick = { visualTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("visual_tab_ai")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Prancha IA")
                        }
                    }
                }
            }

            item {
                if (visualTab == 0) {
                    AnatomicalDiagramCard(
                        sex = workout.sexEnum,
                        primaryMuscles = exercise.primaryMuscles,
                        secondaryMuscles = exercise.secondaryMuscles,
                        postpartumSafeMode = workout.postpartumSafeApplied,
                        breathingCue = exercise.breathingCue
                    )
                } else {
                    AiAnatomicalPlateCard(
                        imageGenState = imageGenState,
                        exerciseName = exercise.name,
                        onGenerate = onGenerateAiPlate
                    )
                }
            }

            // Active Rest Timer Widget
            if (restTimer.active) {
                item {
                    RestTimerCard(
                        state = restTimer,
                        onTogglePause = onTogglePauseTimer,
                        onAdd15s = { onAddTimerSeconds(15) },
                        onDismiss = onDismissTimer
                    )
                }
            }

            // Postpartum Anti-Diastasis Clinical Safety Card
            if (workout.postpartumSafeApplied || !exercise.safetyVerified || exercise.postpartumSafetyNote.isNotBlank()) {
                item {
                    val isFlagged = !exercise.safetyVerified
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isFlagged) CrimsonSoftContainer else AmberSoftContainer,
                        border = BorderStroke(
                            1.5.dp,
                            if (isFlagged) AnatomicalCrimson.copy(alpha = 0.5f) else TherapeuticAmber.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFlagged) Icons.Rounded.WarningAmber else Icons.Rounded.Shield,
                                    contentDescription = "Segurança Pós-Parto",
                                    tint = if (isFlagged) AnatomicalCrimson else TherapeuticAmber
                                )
                                Text(
                                    text = if (isFlagged) {
                                        "Alerta Anti-Diástase — Recomendado Trocar"
                                    } else {
                                        "Segurança Anti-Diástase & Pós-Cesárea"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isFlagged) AnatomicalCrimson else OnAmberSoft
                                )
                            }
                            Text(
                                text = exercise.postpartumSafetyNote.ifBlank {
                                    "Mantenha a coluna neutra e expire suavemente no esforço para proteger a linha alba."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isFlagged) AnatomicalCrimson else OnAmberSoft
                            )
                        }
                    }
                }
            }

            // Interactive Sets & Load Logger Card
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
                            Text("Séries e Cargas", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(
                                onClick = { onStartTimer(exercise.restSeconds) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("manual_rest_timer_btn")
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${exercise.restSeconds}s", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily))
                            }
                        }

                        sets.forEachIndexed { idx, setItem ->
                            SetRowItem(
                                setProgress = setItem,
                                onToggleDone = { onToggleSet(idx) },
                                onLoadDelta = { delta -> onAdjustLoad(idx, delta) },
                                onRepsDelta = { delta -> onAdjustReps(idx, delta) }
                            )
                        }
                    }
                }
            }

            // Mind-Muscle Activation Cue (Crimson Accent)
            if (exercise.muscleActivationCue.isNotBlank()) {
                item {
                    InstructionHighlightCard(
                        icon = Icons.Rounded.Psychology,
                        iconTint = AnatomicalCrimson,
                        containerColor = CrimsonSoftContainer.copy(alpha = 0.55f),
                        title = "Como Acionar o Músculo Alvo",
                        body = exercise.muscleActivationCue
                    )
                }
            }

            // Step-by-step Execution Guide
            if (exercise.executionSteps.isNotEmpty()) {
                item {
                    InstructionListCard(
                        icon = Icons.Rounded.FormatListNumbered,
                        iconTint = ClinicalSage,
                        title = "Execução Passo a Passo",
                        numbered = true,
                        items = exercise.executionSteps
                    )
                }
            }

            // Posture Checkpoints
            if (exercise.postureCues.isNotEmpty()) {
                item {
                    InstructionListCard(
                        icon = Icons.Rounded.AccessibilityNew,
                        iconTint = ClinicalSage,
                        title = "Cuidados com a Postura",
                        numbered = false,
                        items = exercise.postureCues
                    )
                }
            }

            // Common Mistakes to Avoid
            if (exercise.mistakesToAvoid.isNotEmpty()) {
                item {
                    InstructionListCard(
                        icon = Icons.Rounded.WarningAmber,
                        iconTint = TherapeuticAmber,
                        title = "O Que Evitar",
                        numbered = false,
                        items = exercise.mistakesToAvoid
                    )
                }
            }

            // Live Biomechanics AI Coach CTA
            item {
                OutlinedButton(
                    onClick = { showCoachSheet = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("ask_biomechanics_coach_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, ClinicalSage)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ClinicalSage)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tirar Dúvida de Postura com Tutor IA", color = ClinicalSage)
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showSwapSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSwapSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            SwapExerciseSheetContent(
                exerciseName = exercise.name,
                swapState = swapState,
                onDismiss = { showSwapSheet = false },
                onConfirmSwap = { reason ->
                    onSwapExercise(reason)
                }
            )
        }
    }

    if (showCoachSheet && activeProfile != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCoachSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            BiomechanicsCoachSheetContent(
                exerciseName = exercise.name,
                postpartumMode = workout.postpartumSafeApplied,
                coachState = coachState,
                onSendQuestion = onAskCoach
            )
        }
    }
}

@Composable
private fun AiAnatomicalPlateCard(
    imageGenState: ImageGenUiState,
    exerciseName: String,
    onGenerate: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, EditorialHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (imageGenState) {
                is ImageGenUiState.Idle -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFAF9F6)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = AnatomicalCrimson,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Prancha Anatômica IA",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Gere sob demanda um desenho técnico em preto e branco com os músculos ativos destacados em vermelho para \"$exerciseName\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Button(
                        onClick = onGenerate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_ai_plate_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicalSage)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gerar Ilustração Anatômica (IA)")
                    }
                }

                is ImageGenUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFAF9F6)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            CircularProgressIndicator(color = AnatomicalCrimson)
                            Text(
                                text = "Desenhando prancha anatômica em P&B com músculos vermelhos...",
                                style = MaterialTheme.typography.titleSmall,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "A geração de imagem por IA leva cerca de 30–60 segundos. Você pode voltar à aba 'Anatomia Animada' enquanto espera.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                is ImageGenUiState.Success -> {
                    Image(
                        bitmap = imageGenState.bitmap.asImageBitmap(),
                        contentDescription = "Prancha anatômica IA de $exerciseName",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White),
                        contentScale = ContentScale.Fit
                    )
                    OutlinedButton(
                        onClick = onGenerate,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Gerar nova variação IA")
                    }
                }

                is ImageGenUiState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = CrimsonSoftContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = AnatomicalCrimson)
                            Text(
                                text = "Não foi possível gerar a imagem IA",
                                style = MaterialTheme.typography.titleSmall,
                                color = AnatomicalCrimson
                            )
                            Text(
                                text = imageGenState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = AnatomicalCrimson,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(onClick = onGenerate, shape = RoundedCornerShape(12.dp)) {
                                Text("Tentar novamente")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RestTimerCard(
    state: RestTimerState,
    onTogglePause: () -> Unit,
    onAdd15s: () -> Unit,
    onDismiss: () -> Unit
) {
    val progress = if (state.totalSeconds > 0) {
        state.remainingSeconds.toFloat() / state.totalSeconds
    } else 0f

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ClinicalSage
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(54.dp)) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        strokeWidth = 4.dp
                    )
                    Text(
                        text = "${state.remainingSeconds}s",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                        color = Color.White
                    )
                }
                Column {
                    Text(
                        text = if (state.remainingSeconds == 0) "Descanso concluído!" else "Descanso Ativo",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Respire fundo e prepare a próxima série",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onAdd15s, modifier = Modifier.testTag("timer_add_15")) {
                    Text(
                        "+15",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = Color.White
                    )
                }
                IconButton(onClick = onTogglePause, modifier = Modifier.testTag("timer_pause_resume")) {
                    Icon(
                        imageVector = if (state.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.running) "Pausar cronômetro" else "Retomar cronômetro",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("timer_dismiss")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar cronômetro", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun SetRowItem(
    setProgress: SetProgress,
    onToggleDone: () -> Unit,
    onLoadDelta: (Double) -> Unit,
    onRepsDelta: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (setProgress.completed) PaleMintContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onToggleDone,
                    modifier = Modifier.testTag("set_checkbox_${setProgress.setNumber}")
                ) {
                    Icon(
                        imageVector = if (setProgress.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "Marcar série ${setProgress.setNumber}",
                        tint = if (setProgress.completed) ClinicalSage else MaterialTheme.colorScheme.outline
                    )
                }
                Text(
                    text = "S${setProgress.setNumber}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                )
            }

            // Load adjuster (kg)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FilledTonalIconButton(
                    onClick = { onLoadDelta(-1.0) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Diminuir carga", modifier = Modifier.size(16.dp))
                }
                Text(
                    text = "${"%.0f".format(setProgress.loadKg)}kg",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                )
                FilledTonalIconButton(
                    onClick = { onLoadDelta(1.0) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Aumentar carga", modifier = Modifier.size(16.dp))
                }
            }

            // Reps adjuster
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FilledTonalIconButton(
                    onClick = { onRepsDelta(-1) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Diminuir repetições", modifier = Modifier.size(16.dp))
                }
                Text(
                    text = "${setProgress.repsDone}x",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                )
                FilledTonalIconButton(
                    onClick = { onRepsDelta(1) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Aumentar repetições", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun InstructionHighlightCard(
    icon: ImageVector,
    iconTint: Color,
    containerColor: Color,
    title: String,
    body: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, iconTint.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = iconTint)
            }
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun InstructionListCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    numbered: Boolean,
    items: List<String>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, EditorialHairline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            items.forEachIndexed { idx, step ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = iconTint.copy(alpha = 0.14f),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (numbered) "${idx + 1}" else "•",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = iconTint
                            )
                        }
                    }
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwapExerciseSheetContent(
    exerciseName: String,
    swapState: GenerationUiState,
    onDismiss: () -> Unit,
    onConfirmSwap: (String) -> Unit
) {
    val quickReasons = listOf(
        "Senti pressão no abdômen / linha alba",
        "Aparelho ocupado no condomínio",
        "Desconforto articular ou na lombar",
        "Quero alternativa usando halteres"
    )
    var selectedReason by remember { mutableStateOf(quickReasons.first()) }
    var customReason by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Substituir Exercício com IA", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Atual: $exerciseName",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickReasons.forEach { reason ->
                FilterChip(
                    selected = selectedReason == reason && customReason.isBlank(),
                    onClick = {
                        selectedReason = reason
                        customReason = ""
                    },
                    label = { Text(reason) }
                )
            }
        }

        OutlinedTextField(
            value = customReason,
            onValueChange = { customReason = it.take(150) },
            label = { Text("Ou descreva outro motivo") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (swapState is GenerationUiState.Error) {
            Text(swapState.message, style = MaterialTheme.typography.bodySmall, color = AnatomicalCrimson)
        }

        val isSwapping = swapState is GenerationUiState.Loading
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isSwapping,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancelar")
            }
            Button(
                onClick = { onConfirmSwap(customReason.ifBlank { selectedReason }) },
                enabled = !isSwapping,
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("confirm_swap_exercise_btn")
            ) {
                if (isSwapping) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Trocando...")
                } else {
                    Text("Gerar Substituto Seguro")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BiomechanicsCoachSheetContent(
    exerciseName: String,
    postpartumMode: Boolean,
    coachState: CoachStreamUiState,
    onSendQuestion: (String) -> Unit
) {
    val quickPrompts = if (postpartumMode) {
        listOf(
            "Como saber se minha barriga está estufando (diástase)?",
            "Como ajustar a altura da polia ou banco?",
            "Como respirar corretamente nesse exercício?"
        )
    } else {
        listOf(
            "Como ajustar a altura da polia ou banco?",
            "Não estou sentindo o músculo alvo, o que corrigir?",
            "Qual cadência ideal de descida e subida?"
        )
    }
    var question by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Tutor Biomecânico IA", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Pergunte sobre execução, postura ou segurança em: $exerciseName",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickPrompts.forEach { q ->
                FilterChip(
                    selected = false,
                    onClick = { onSendQuestion(q) },
                    label = { Text(q) }
                )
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
                label = { Text("Sua dúvida sobre este exercício") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            FilledTonalIconButton(
                onClick = {
                    if (question.isNotBlank()) {
                        onSendQuestion(question.trim())
                        question = ""
                    }
                },
                enabled = coachState !is CoachStreamUiState.Loading && coachState !is CoachStreamUiState.Streaming,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar pergunta")
            }
        }

        when (coachState) {
            is CoachStreamUiState.Idle -> Unit
            is CoachStreamUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Analisando biomecânica...", style = MaterialTheme.typography.bodyMedium)
                }
            }
            is CoachStreamUiState.Streaming -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = PaleMintContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = coachState.text,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            is CoachStreamUiState.Success -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = PaleMintContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = coachState.text,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            is CoachStreamUiState.Error -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonSoftContainer
                ) {
                    Text(
                        text = coachState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = AnatomicalCrimson,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}
