package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GeminiTutorService
import com.example.data.TreinosRepository
import com.example.domain.AbdominalComfortStatus
import com.example.domain.CustomEquipmentItem
import com.example.domain.ExerciseInstruction
import com.example.domain.ExerciseLogEntry
import com.example.domain.GymEquipmentConfig
import com.example.domain.StudentProfile
import com.example.domain.WorkoutIntensity
import com.example.domain.WorkoutPlan
import com.example.domain.WorkoutSessionLog
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "TreinosViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Loading(val statusMessage: String) : GenerationUiState
    data class Success(val workoutId: String) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

sealed interface CustomEquipAnalyzeUiState {
    data object Idle : CustomEquipAnalyzeUiState
    data object Loading : CustomEquipAnalyzeUiState
    data class Error(val message: String) : CustomEquipAnalyzeUiState
}

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

sealed interface CoachStreamUiState {
    data object Idle : CoachStreamUiState
    data object Loading : CoachStreamUiState
    data class Streaming(val text: String) : CoachStreamUiState
    data class Success(val text: String) : CoachStreamUiState
    data class Error(val message: String) : CoachStreamUiState
}

data class SetProgress(
    val setNumber: Int,
    val completed: Boolean = false,
    val loadKg: Double = 5.0,
    val repsDone: Int = 12
)

data class RestTimerState(
    val active: Boolean = false,
    val running: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 60,
    val exerciseName: String = ""
)

class TreinosViewModel(
    private val repository: TreinosRepository,
    private val aiService: GeminiTutorService
) : ViewModel() {

    val profilesState: StateFlow<DataUiState<List<StudentProfile>>> =
        repository.observeProfiles()
            .map<List<StudentProfile>, DataUiState<List<StudentProfile>>> { DataUiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                emit(DataUiState.Error(root.message ?: "Falha ao carregar perfis."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val gymEquipmentState: StateFlow<DataUiState<GymEquipmentConfig>> =
        repository.observeGymEquipment()
            .map<GymEquipmentConfig, DataUiState<GymEquipmentConfig>> { DataUiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                emit(DataUiState.Error(root.message ?: "Falha ao carregar equipamentos."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val workoutsState: StateFlow<DataUiState<List<WorkoutPlan>>> =
        repository.observeWorkouts()
            .map<List<WorkoutPlan>, DataUiState<List<WorkoutPlan>>> { DataUiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                emit(DataUiState.Error(root.message ?: "Falha ao carregar treinos salvos."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val sessionsState: StateFlow<DataUiState<List<WorkoutSessionLog>>> =
        repository.observeSessions()
            .map<List<WorkoutSessionLog>, DataUiState<List<WorkoutSessionLog>>> { DataUiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                emit(DataUiState.Error(root.message ?: "Falha ao carregar histórico."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    private val _selectedProfileId = MutableStateFlow<String?>(null)
    val activeProfile: StateFlow<StudentProfile?> = combine(
        profilesState,
        _selectedProfileId
    ) { state, selectedId ->
        val list = (state as? DataUiState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _swapState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val swapState: StateFlow<GenerationUiState> = _swapState.asStateFlow()

    private val _imageGenMap = MutableStateFlow<Map<String, ImageGenUiState>>(emptyMap())
    val imageGenMap: StateFlow<Map<String, ImageGenUiState>> = _imageGenMap.asStateFlow()

    private val _customEquipAnalyzeState = MutableStateFlow<CustomEquipAnalyzeUiState>(CustomEquipAnalyzeUiState.Idle)
    val customEquipAnalyzeState: StateFlow<CustomEquipAnalyzeUiState> = _customEquipAnalyzeState.asStateFlow()

    private val _pendingCreatedWorkouts = MutableStateFlow<Map<String, WorkoutPlan>>(emptyMap())
    val pendingCreatedWorkouts: StateFlow<Map<String, WorkoutPlan>> = _pendingCreatedWorkouts.asStateFlow()

    private val _coachState = MutableStateFlow<CoachStreamUiState>(CoachStreamUiState.Idle)
    val coachState: StateFlow<CoachStreamUiState> = _coachState.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    // Active workout execution set logs: key = "$workoutId:$exerciseId"
    private val _setProgressMap = MutableStateFlow<Map<String, List<SetProgress>>>(emptyMap())
    val setProgressMap: StateFlow<Map<String, List<SetProgress>>> = _setProgressMap.asStateFlow()

    private val _workoutStartEpochMs = MutableStateFlow<Map<String, Long>>(emptyMap())

    // Rest timer state
    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()
    private var timerJob: Job? = null

    fun selectProfile(profileId: String) {
        _selectedProfileId.value = profileId
    }

    fun clearBannerMessage() {
        _bannerMessage.value = null
    }

    fun resetGenerationState() {
        _generationState.value = GenerationUiState.Idle
    }

    fun resetSwapState() {
        _swapState.value = GenerationUiState.Idle
    }

    fun resetCoachState() {
        _coachState.value = CoachStreamUiState.Idle
    }

    fun resetCustomEquipAnalyzeState() {
        _customEquipAnalyzeState.value = CustomEquipAnalyzeUiState.Idle
    }

    fun saveProfile(profile: StudentProfile, onSuccess: (String) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.saveProfile(profile)
            result.onSuccess { id ->
                _selectedProfileId.value = id
                _bannerMessage.value = "Perfil de ${profile.name} salvo na nuvem."
                onSuccess(id)
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Erro ao salvar perfil."
            }
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
                .onSuccess {
                    if (_selectedProfileId.value == profileId) {
                        _selectedProfileId.value = null
                    }
                    _bannerMessage.value = "Perfil removido."
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Erro ao remover perfil."
                }
        }
    }

    fun saveGymEquipment(config: GymEquipmentConfig, silent: Boolean = false) {
        viewModelScope.launch {
            repository.saveGymEquipment(config)
                .onSuccess {
                    if (!silent) {
                        _bannerMessage.value = "Equipamentos da academia sincronizados."
                    }
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Erro ao salvar equipamentos."
                }
        }
    }

    fun analyzeAndAddCustomEquipment(queryName: String, onAdded: () -> Unit = {}) {
        val current = (gymEquipmentState.value as? DataUiState.Success)?.data ?: GymEquipmentConfig()
        viewModelScope.launch {
            _customEquipAnalyzeState.value = CustomEquipAnalyzeUiState.Loading
            try {
                val analyzed = aiService.analyzeCustomEquipment(queryName)
                val updated = current.copy(
                    customEquipment = (current.customEquipment + analyzed).take(15)
                )
                repository.saveGymEquipment(updated)
                    .onSuccess {
                        _customEquipAnalyzeState.value = CustomEquipAnalyzeUiState.Idle
                        _bannerMessage.value = "${analyzed.name} pesquisado pela IA e adicionado à sua academia!"
                        onAdded()
                    }
                    .onFailure { err ->
                        _customEquipAnalyzeState.value = CustomEquipAnalyzeUiState.Error(
                            err.localizedMessage ?: "Equipamento analisado, mas falhou ao salvar na nuvem."
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to analyze custom equipment", e)
                _customEquipAnalyzeState.value = CustomEquipAnalyzeUiState.Error(
                    e.localizedMessage ?: "Não foi possível pesquisar este aparelho com a IA."
                )
            }
        }
    }

    fun removeCustomEquipment(equipmentId: String) {
        val current = (gymEquipmentState.value as? DataUiState.Success)?.data ?: return
        val updated = current.copy(
            customEquipment = current.customEquipment.filterNot { it.id == equipmentId }
        )
        saveGymEquipment(updated, silent = false)
    }

    fun generateWorkout(
        profile: StudentProfile,
        focus: String,
        durationMinutes: Int,
        intensity: WorkoutIntensity
    ) {
        val equipment = (gymEquipmentState.value as? DataUiState.Success)?.data ?: GymEquipmentConfig()
        viewModelScope.launch {
            val statusMsg = if (profile.postpartumFilterEnabled) {
                "Aplicando Escudo Anti-Diástase (${profile.monthsPostpartum} meses pós-parto) e montando exercícios seguros..."
            } else {
                "Calibrando treino $focus para ${profile.name} com os equipamentos da sua academia..."
            }
            _generationState.value = GenerationUiState.Loading(statusMsg)
            try {
                val plan = aiService.generateWorkoutPlan(
                    profile = profile,
                    equipment = equipment,
                    focus = focus,
                    durationMinutes = durationMinutes,
                    intensity = intensity
                )
                val saveResult = repository.saveNewWorkoutPlan(plan)
                saveResult.onSuccess { workoutId ->
                    val savedPlan = plan.copy(id = workoutId)
                    _pendingCreatedWorkouts.update { it + (workoutId to savedPlan) }
                    _generationState.value = GenerationUiState.Success(workoutId)
                }.onFailure { err ->
                    _generationState.value = GenerationUiState.Error(
                        "Treino gerado, mas falhou ao salvar na nuvem: ${err.localizedMessage ?: err.javaClass.simpleName}"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate workout", e)
                _generationState.value = GenerationUiState.Error(
                    e.localizedMessage ?: "Não foi possível gerar o treino agora. Tente novamente."
                )
            }
        }
    }

    fun swapExerciseInWorkout(
        workout: WorkoutPlan,
        profile: StudentProfile,
        exerciseIndex: Int,
        reason: String,
        onSwapped: () -> Unit = {}
    ) {
        val target = workout.exercises.getOrNull(exerciseIndex) ?: return
        val equipment = (gymEquipmentState.value as? DataUiState.Success)?.data ?: GymEquipmentConfig()
        viewModelScope.launch {
            _swapState.value = GenerationUiState.Loading("Buscando substituição segura na academia...")
            try {
                val replacement = aiService.swapExercise(
                    profile = profile,
                    equipment = equipment,
                    currentExercise = target,
                    reason = reason
                )
                val updatedList = workout.exercises.toMutableList().apply {
                    set(exerciseIndex, replacement)
                }
                val saveRes = repository.updateWorkoutExercises(
                    workoutId = workout.id,
                    exercises = updatedList,
                    safetySummary = workout.safetySummary
                )
                saveRes.onSuccess {
                    // Clear stale cached AI illustration for replaced exercise
                    _imageGenMap.update { it - target.exerciseId - replacement.exerciseId }
                    _swapState.value = GenerationUiState.Success(workout.id)
                    _bannerMessage.value = "Exercício substituído por ${replacement.name}."
                    onSwapped()
                }.onFailure { err ->
                    _swapState.value = GenerationUiState.Error(
                        err.localizedMessage ?: "Falha ao atualizar treino na nuvem."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to swap exercise", e)
                _swapState.value = GenerationUiState.Error(
                    e.localizedMessage ?: "Erro ao substituir exercício."
                )
            }
        }
    }

    fun deleteWorkout(workoutId: String) {
        viewModelScope.launch {
            _pendingCreatedWorkouts.update { it - workoutId }
            repository.deleteWorkoutPlan(workoutId)
                .onSuccess { _bannerMessage.value = "Treino excluído." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Erro ao excluir treino." }
        }
    }

    fun generateAnatomicalPlate(workout: WorkoutPlan, exercise: ExerciseInstruction) {
        val key = "${workout.id}:${exercise.exerciseId}"
        viewModelScope.launch {
            _imageGenMap.update { it + (key to ImageGenUiState.Loading) }
            try {
                val bitmap = aiService.generateAnatomicalIllustration(
                    exercise = exercise,
                    sex = workout.sexEnum,
                    postpartumMode = workout.postpartumSafeApplied
                )
                _imageGenMap.update { it + (key to ImageGenUiState.Success(bitmap)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Anatomical plate generation failed", e)
                _imageGenMap.update {
                    it + (key to ImageGenUiState.Error(
                        e.localizedMessage ?: "Falha ao gerar ilustração anatômica via IA."
                    ))
                }
            }
        }
    }

    fun askBiomechanicsCoach(profile: StudentProfile, exercise: ExerciseInstruction, question: String) {
        if (question.isBlank()) return
        viewModelScope.launch {
            _coachState.value = CoachStreamUiState.Loading
            var finalText = ""
            try {
                aiService.askBiomechanicsCoachStream(profile, exercise, question).collect { partial ->
                    finalText = partial
                    _coachState.value = CoachStreamUiState.Streaming(partial)
                }
                if (finalText.isNotBlank()) {
                    _coachState.value = CoachStreamUiState.Success(finalText)
                } else {
                    _coachState.value = CoachStreamUiState.Error("O tutor não retornou texto.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach stream error", e)
                _coachState.value = CoachStreamUiState.Error(
                    e.localizedMessage ?: "Erro ao consultar o tutor biomecânico."
                )
            }
        }
    }

    // --- SET LOGGING & REST TIMER ---

    fun getOrInitSets(workoutId: String, exercise: ExerciseInstruction): List<SetProgress> {
        val key = "$workoutId:${exercise.exerciseId}"
        val existing = _setProgressMap.value[key]
        if (existing != null && existing.size == exercise.sets) return existing

        val defaultLoad = Regex("""(\d+(?:[.,]\d+)?)""")
            .find(exercise.suggestedLoad)
            ?.groupValues?.getOrNull(1)
            ?.replace(",", ".")
            ?.toDoubleOrNull() ?: 5.0
        val defaultReps = Regex("""(\d+)""")
            .find(exercise.reps)
            ?.groupValues?.getOrNull(1)
            ?.toIntOrNull() ?: 12

        val initial = (1..exercise.sets.coerceAtLeast(1)).map { setNum ->
            SetProgress(setNumber = setNum, completed = false, loadKg = defaultLoad, repsDone = defaultReps)
        }
        _setProgressMap.update { it + (key to initial) }
        _workoutStartEpochMs.update { map ->
            if (workoutId in map) map else map + (workoutId to System.currentTimeMillis())
        }
        return initial
    }

    fun toggleSetCompleted(
        workoutId: String,
        exercise: ExerciseInstruction,
        setIndex: Int
    ) {
        val key = "$workoutId:${exercise.exerciseId}"
        val current = getOrInitSets(workoutId, exercise).toMutableList()
        if (setIndex !in current.indices) return
        val toggled = !current[setIndex].completed
        current[setIndex] = current[setIndex].copy(completed = toggled)
        _setProgressMap.update { it + (key to current) }
        if (toggled) {
            startRestTimer(exercise.restSeconds, exercise.name)
        }
    }

    fun updateSetLoad(workoutId: String, exercise: ExerciseInstruction, setIndex: Int, deltaKg: Double) {
        val key = "$workoutId:${exercise.exerciseId}"
        val current = getOrInitSets(workoutId, exercise).toMutableList()
        if (setIndex !in current.indices) return
        val newLoad = (current[setIndex].loadKg + deltaKg).coerceIn(0.0, 200.0)
        current[setIndex] = current[setIndex].copy(loadKg = newLoad)
        _setProgressMap.update { it + (key to current) }
    }

    fun updateSetReps(workoutId: String, exercise: ExerciseInstruction, setIndex: Int, deltaReps: Int) {
        val key = "$workoutId:${exercise.exerciseId}"
        val current = getOrInitSets(workoutId, exercise).toMutableList()
        if (setIndex !in current.indices) return
        val newReps = (current[setIndex].repsDone + deltaReps).coerceIn(1, 100)
        current[setIndex] = current[setIndex].copy(repsDone = newReps)
        _setProgressMap.update { it + (key to current) }
    }

    fun startRestTimer(seconds: Int, exerciseName: String) {
        timerJob?.cancel()
        val total = seconds.coerceIn(10, 300)
        _restTimer.value = RestTimerState(
            active = true,
            running = true,
            remainingSeconds = total,
            totalSeconds = total,
            exerciseName = exerciseName
        )
        runTimerLoop()
    }

    fun togglePauseRestTimer() {
        val state = _restTimer.value
        if (!state.active) return
        if (state.running) {
            timerJob?.cancel()
            _restTimer.update { it.copy(running = false) }
        } else {
            _restTimer.update { it.copy(running = true) }
            runTimerLoop()
        }
    }

    fun addRestSeconds(extra: Int) {
        _restTimer.update { state ->
            if (!state.active) state
            else {
                val next = (state.remainingSeconds + extra).coerceIn(0, 600)
                state.copy(
                    remainingSeconds = next,
                    totalSeconds = maxOf(state.totalSeconds, next)
                )
            }
        }
    }

    fun dismissRestTimer() {
        timerJob?.cancel()
        _restTimer.value = RestTimerState()
    }

    private fun runTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_restTimer.value.active && _restTimer.value.running && _restTimer.value.remainingSeconds > 0) {
                delay(1000L)
                _restTimer.update { state ->
                    val next = (state.remainingSeconds - 1).coerceAtLeast(0)
                    state.copy(remainingSeconds = next, running = next > 0)
                }
            }
        }
    }

    fun completeWorkoutSession(
        workout: WorkoutPlan,
        perceivedExertion: Int,
        comfortStatus: AbdominalComfortStatus,
        notes: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            var completedSets = 0
            var totalVolume = 0.0
            val exerciseLogs = workout.exercises.map { ex ->
                val sets = _setProgressMap.value["${workout.id}:${ex.exerciseId}"].orEmpty()
                val doneSets = sets.filter { it.completed }
                completedSets += doneSets.size
                doneSets.forEach { s -> totalVolume += s.loadKg * s.repsDone }
                val peak = doneSets.maxOfOrNull { it.loadKg } ?: 0.0
                ExerciseLogEntry(
                    exerciseName = ex.name,
                    completedSets = doneSets.size,
                    maxLoadKg = peak
                )
            }

            val startMs = _workoutStartEpochMs.value[workout.id]
            val elapsedMin = if (startMs != null) {
                ((System.currentTimeMillis() - startMs) / 60_000L).toInt().coerceIn(5, 180)
            } else {
                workout.durationMinutes.coerceIn(10, 120)
            }

            val session = WorkoutSessionLog(
                profileId = workout.profileId,
                profileName = workout.profileName,
                workoutId = workout.id,
                workoutTitle = workout.title,
                durationMinutes = elapsedMin,
                completedSets = completedSets,
                totalVolumeKg = totalVolume,
                perceivedExertion = perceivedExertion.coerceIn(1, 10),
                postpartumFilterUsed = workout.postpartumSafeApplied,
                abdominalComfortStatus = if (workout.postpartumSafeApplied) {
                    comfortStatus.name
                } else {
                    AbdominalComfortStatus.NOT_APPLICABLE.name
                },
                sessionNotes = notes,
                exerciseLogs = exerciseLogs
            )

            repository.logCompletedSession(session)
                .onSuccess {
                    dismissRestTimer()
                    _bannerMessage.value = "Treino registrado no histórico com sucesso!"
                    onComplete()
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Erro ao registrar sessão."
                }
        }
    }

    private fun unwrapFirestoreOrRethrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TreinosViewModel(
                    repository = TreinosRepository(context.applicationContext),
                    aiService = GeminiTutorService()
                )
            }
        }
    }
}
