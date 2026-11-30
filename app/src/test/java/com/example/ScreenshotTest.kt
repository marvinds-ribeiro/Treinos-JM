package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiSettings
import com.example.data.ExerciseMediaStore
import com.example.data.SetProgress
import com.example.domain.BiologicalSex
import com.example.domain.DeliveryType
import com.example.domain.DiastasisProtectionLevel
import com.example.domain.ExerciseLibrary
import com.example.domain.ExerciseLogEntry
import com.example.domain.FitnessLevel
import com.example.domain.GeneratorInput
import com.example.domain.GymEquipmentConfig
import com.example.domain.StudentProfile
import com.example.domain.TrainingGoal
import com.example.domain.WorkoutFocus
import com.example.domain.WorkoutGenerator
import com.example.domain.WorkoutIntensity
import com.example.domain.WorkoutPlan
import com.example.domain.WorkoutSessionLog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExerciseTutorScreen
import com.example.ui.screens.GymEquipmentScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.TrainScreen
import com.example.ui.screens.WorkoutDetailScreen
import com.example.ui.theme.TreinosMvTheme
import com.example.ui.viewmodel.CoachStreamUiState
import com.example.ui.viewmodel.CustomEquipAnalyzeUiState
import com.example.ui.viewmodel.GenerationUiState
import com.example.ui.viewmodel.MediaLibraryState
import com.example.ui.viewmodel.RestTimerState
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.firebase.Timestamp
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Date

private const val PHONE = "w411dp-h891dp-420dpi"
private const val TALL = "w411dp-h2700dp-420dpi"

/** Renderiza as telas com dados de exemplo e salva PNGs para conferência visual. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private val him = StudentProfile(
        id = "p_him", name = "Marvin", sex = BiologicalSex.MALE.name, age = 36, heightCm = 178, weightKg = 82.0,
        fitnessLevel = FitnessLevel.INTERMEDIATE.name, goal = TrainingGoal.HYPERTROPHY.name
    )

    private val her = StudentProfile(
        id = "p_her", name = "Júlia", sex = BiologicalSex.FEMALE.name, age = 33, heightCm = 165, weightKg = 64.0,
        fitnessLevel = FitnessLevel.BEGINNER.name, goal = TrainingGoal.POSTPARTUM_RECOVERY.name,
        postpartumFilterEnabled = true, deliveryType = DeliveryType.CESAREAN.name, monthsPostpartum = 5,
        diastasisProtectionLevel = DiastasisProtectionLevel.ACTIVE_RECOVERY.name
    )

    private val gym = GymEquipmentConfig()

    private fun plan(profile: StudentProfile, focus: WorkoutFocus, id: String, seed: Long): WorkoutPlan =
        WorkoutGenerator.generate(
            ExerciseLibrary.all(context),
            GeneratorInput(profile, gym, focus, 40, WorkoutIntensity.MODERATE, dateLabel = "30 nov.", seed = seed)
        ).copy(id = id)

    @Before
    fun setUp() {
        ExerciseMediaStore.networkEnabled = false
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.setContent {
            TreinosMvTheme {
                Surface(color = MaterialTheme.colorScheme.background) { content() }
            }
        }
        compose.waitForIdle()
        Thread.sleep(900)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Composable
    private fun Exercise(workout: WorkoutPlan, index: Int, timer: RestTimerState, done: Int) {
        val exercise = workout.exercises[index]
        ExerciseTutorScreen(
            workout = workout,
            exerciseIndex = index,
            exercise = exercise,
            activeProfile = him,
            sets = (1..exercise.sets).map { SetProgress(it, completed = it <= done, loadKg = 10.0, repsDone = 12) },
            restTimer = timer,
            coachState = CoachStreamUiState.Idle,
            alternatives = { emptyList() },
            onBack = {},
            onGoToExercise = {},
            onToggleSet = {},
            onAdjustLoad = { _, _ -> },
            onAdjustReps = { _, _ -> },
            onTogglePauseTimer = {},
            onAddTimerSeconds = {},
            onDismissTimer = {},
            onReplaceExercise = {},
            onAskCoach = {},
            onResetCoach = {}
        )
    }

    @Test
    fun exercise_rest_timer() {
        val workout = plan(him, WorkoutFocus.FULL_BODY, "w1", 7L)
        shot("01_exercicio_descanso") {
            Exercise(workout, 1, RestTimerState(active = true, running = true, remainingSeconds = 47, totalSeconds = 60, exerciseName = workout.exercises[1].name), done = 1)
        }
    }

    @Test
    fun exercise_top() {
        val workout = plan(him, WorkoutFocus.FULL_BODY, "w1", 7L)
        shot("02_exercicio_topo") { Exercise(workout, 1, RestTimerState(), done = 0) }
    }

    @Test
    @Config(sdk = [36], qualifiers = TALL)
    fun exercise_full() {
        val workout = plan(him, WorkoutFocus.FULL_BODY, "w1", 7L)
        shot("03_exercicio_completo") { Exercise(workout, 1, RestTimerState(), done = 1) }
    }

    @Test
    @Config(sdk = [36], qualifiers = TALL)
    fun exercise_postpartum_full() {
        val workout = plan(her, WorkoutFocus.CORE, "w2", 9L)
        shot("04_exercicio_pos_parto") { Exercise(workout, 2, RestTimerState(), done = 0) }
    }

    @Test
    fun exercise_timer_finished() {
        val workout = plan(him, WorkoutFocus.FULL_BODY, "w1", 7L)
        shot("05_descanso_concluido") {
            Exercise(workout, 1, RestTimerState(active = true, running = false, remainingSeconds = 0, totalSeconds = 60), done = 2)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = TALL)
    fun workout_detail() {
        val workout = plan(him, WorkoutFocus.FULL_BODY, "w1", 7L)
        val progress = mapOf(
            "w1:${workout.exercises[0].exerciseId}" to listOf(SetProgress(1, true, 0.0, 300)),
            "w1:${workout.exercises[1].exerciseId}" to (1..workout.exercises[1].sets).map { SetProgress(it, it <= 2, 10.0, 12) }
        )
        shot("06_treino") {
            WorkoutDetailScreen(
                workout = workout,
                setProgressMap = progress,
                restTimer = RestTimerState(),
                onBack = {},
                onOpenExercise = {},
                onTogglePauseTimer = {},
                onAddTimerSeconds = {},
                onDismissTimer = {},
                onFinishWorkout = { _, _, _ -> }
            )
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = TALL)
    fun train() {
        val first = plan(him, WorkoutFocus.FULL_BODY, "w1", 7L)
        val second = plan(him, WorkoutFocus.UPPER, "w3", 8L)
        val progress = mapOf(
            "w1:${first.exercises[1].exerciseId}" to (1..first.exercises[1].sets).map { SetProgress(it, it <= 2, 10.0, 12) }
        )
        shot("07_treinar") {
            TrainScreen(
                profiles = listOf(him, her),
                activeProfile = him,
                gymEquipment = gym,
                workouts = listOf(first, second),
                setProgressMap = progress,
                generationState = GenerationUiState.Idle,
                onSelectProfile = {},
                onGoToProfiles = {},
                onGoToEquipment = {},
                onGenerateWorkout = { _, _, _, _ -> },
                onOpenWorkout = {},
                onDeleteWorkout = {}
            )
        }
    }

    @Test
    fun train_postpartum() {
        shot("08_treinar_pos_parto") {
            TrainScreen(
                profiles = listOf(him, her),
                activeProfile = her,
                gymEquipment = gym,
                workouts = emptyList(),
                setProgressMap = emptyMap(),
                generationState = GenerationUiState.Idle,
                onSelectProfile = {},
                onGoToProfiles = {},
                onGoToEquipment = {},
                onGenerateWorkout = { _, _, _, _ -> },
                onOpenWorkout = {},
                onDeleteWorkout = {}
            )
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = TALL)
    fun gym() {
        shot("09_academia") {
            GymEquipmentScreen(
                currentConfig = gym,
                customEquipAnalyzeState = CustomEquipAnalyzeUiState.Idle,
                onSaveConfig = { _, _ -> },
                onAnalyzeCustomEquipment = { _, _ -> },
                onRemoveCustomEquipment = {},
                onResetAnalyzeState = {}
            )
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = TALL)
    fun history() {
        val day = 24L * 60 * 60 * 1000
        val now = Date(1_795_000_000_000L)
        val loads = listOf(8.0, 8.0, 9.0, 10.0, 10.0, 12.0)
        val sessions = loads.mapIndexed { index, load ->
            WorkoutSessionLog(
                id = "s$index",
                profileId = him.id,
                profileName = him.name,
                workoutId = "w1",
                workoutTitle = if (index % 2 == 0) "Corpo todo · 30 nov." else "Superiores · 27 nov.",
                durationMinutes = 38 + index,
                completedSets = 15 + index,
                totalVolumeKg = 2400.0 + index * 310,
                perceivedExertion = 6 + index % 3,
                exerciseLogs = listOf(
                    ExerciseLogEntry("Desenvolvimento com halteres", 3, load, "dumbbell-shoulder-press", 12),
                    ExerciseLogEntry("Puxada alta na frente", 3, 30.0 + index * 5, "lat-pulldown", 12),
                    ExerciseLogEntry("Agachamento goblet", 3, 12.0, "goblet-squat", 12)
                ),
                sessionNotes = if (index == 5) "Boa energia, subi a carga no desenvolvimento." else "",
                createdAt = Timestamp(Date(now.time - (loads.size - 1 - index) * 4 * day - day))
            )
        }.reversed()
        shot("10_historico") {
            HistoryScreen(sessions = sessions, activeProfile = him, now = now)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = TALL)
    fun profiles() {
        shot("11_perfis") {
            ProfilesScreen(
                profiles = listOf(him, her),
                activeProfile = him,
                userEmail = null,
                isLocalMode = true,
                aiSettings = AiSettings(),
                mediaState = MediaLibraryState(storedFiles = 42, storedBytes = 7_400_000L),
                appVersion = "2.0",
                onSelectProfile = {},
                onSaveProfile = {},
                onDeleteProfile = {},
                onSaveAiSettings = {},
                onDownloadMedia = {},
                onClearMedia = {},
                onSignOut = {},
                onSignIn = {}
            )
        }
    }

    @Test
    fun auth() {
        shot("12_entrada") {
            AuthScreen(onAuthSuccess = {}, onUseLocal = {}, tryAutoSignIn = false)
        }
    }
}
