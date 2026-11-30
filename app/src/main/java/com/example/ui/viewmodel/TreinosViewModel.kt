package com.example.ui.viewmodel

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiSettings
import com.example.data.AiSettingsStore
import com.example.data.AiTutorService
import com.example.data.ExerciseMediaStore
import com.example.data.LocalTreinosRepository
import com.example.data.SetProgress
import com.example.data.TreinosDataSource
import com.example.data.TreinosRepository
import com.example.data.WorkoutDraft
import com.example.data.WorkoutDraftStore
import com.example.domain.AbdominalComfortStatus
import com.example.domain.ExerciseInstruction
import com.example.domain.ExerciseLibrary
import com.example.domain.ExerciseLogEntry
import com.example.domain.GeneratorInput
import com.example.domain.GymEquipmentConfig
import com.example.domain.LibraryExercise
import com.example.domain.StudentProfile
import com.example.domain.WorkoutFocus
import com.example.domain.WorkoutGenerator
import com.example.domain.WorkoutIntensity
import com.example.domain.WorkoutPlan
import com.example.domain.WorkoutSessionLog
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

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

sealed interface CoachStreamUiState {
    data object Idle : CoachStreamUiState
    data class Loading(val question: String) : CoachStreamUiState
    data class Streaming(val question: String, val text: String) : CoachStreamUiState
    data class Success(val question: String, val text: String) : CoachStreamUiState
    data class Error(val question: String, val message: String) : CoachStreamUiState
}

data class RestTimerState(
    val active: Boolean = false,
    val running: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 60,
    val exerciseName: String = ""
)

data class MediaLibraryState(
    val storedFiles: Int = 0,
    val storedBytes: Long = 0L,
    val downloading: Boolean = false,
    val done: Int = 0,
    val total: Int = 0
)

class TreinosViewModel(
    private val repository: TreinosDataSource,
    private val aiSettingsStore: AiSettingsStore,
    private val draftStore: WorkoutDraftStore,
    private val appContext: Context,
    val isLocalMode: Boolean
) : ViewModel() {

    private val _aiSettings = MutableStateFlow(aiSettingsStore.load())
    val aiSettings: StateFlow<AiSettings> = _aiSettings.asStateFlow()
    private val aiService = AiTutorService { _aiSettings.value }

    val profilesState: StateFlow<DataUiState<List<StudentProfile>>> =
        repository.observeProfiles()
            .map<List<StudentProfile>, DataUiState<List<StudentProfile>>> { DataUiState.Success(it) }
            .catch { error -> emit(DataUiState.Error(readable(error, "Não foi possível carregar os perfis."))) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val gymEquipmentState: StateFlow<DataUiState<GymEquipmentConfig>> =
        repository.observeGymEquipment()
            .map<GymEquipmentConfig, DataUiState<GymEquipmentConfig>> { DataUiState.Success(it) }
            .catch { error -> emit(DataUiState.Error(readable(error, "Não foi possível carregar a academia."))) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val workoutsState: StateFlow<DataUiState<List<WorkoutPlan>>> =
        repository.observeWorkouts()
            .map<List<WorkoutPlan>, DataUiState<List<WorkoutPlan>>> { DataUiState.Success(it) }
            .catch { error -> emit(DataUiState.Error(readable(error, "Não foi possível carregar os treinos."))) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val sessionsState: StateFlow<DataUiState<List<WorkoutSessionLog>>> =
        repository.observeSessions()
            .map<List<WorkoutSessionLog>, DataUiState<List<WorkoutSessionLog>>> { DataUiState.Success(it) }
            .catch { error -> emit(DataUiState.Error(readable(error, "Não foi possível carregar o histórico."))) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    private val _selectedProfileId = MutableStateFlow(draftStore.lastProfileId)
    val activeProfile: StateFlow<StudentProfile?> = combine(
        profilesState,
        _selectedProfileId
    ) { state, selectedId ->
        val list = (state as? DataUiState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _customEquipAnalyzeState = MutableStateFlow<CustomEquipAnalyzeUiState>(CustomEquipAnalyzeUiState.Idle)
    val customEquipAnalyzeState: StateFlow<CustomEquipAnalyzeUiState> = _customEquipAnalyzeState.asStateFlow()

    private val _pendingCreatedWorkouts = MutableStateFlow<Map<String, WorkoutPlan>>(emptyMap())
    val pendingCreatedWorkouts: StateFlow<Map<String, WorkoutPlan>> = _pendingCreatedWorkouts.asStateFlow()

    private val _coachState = MutableStateFlow<CoachStreamUiState>(CoachStreamUiState.Idle)
    val coachState: StateFlow<CoachStreamUiState> = _coachState.asStateFlow()
    private var coachJob: Job? = null

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val initialDraft = draftStore.load()
    private val _setProgressMap = MutableStateFlow(initialDraft.sets)
    val setProgressMap: StateFlow<Map<String, List<SetProgress>>> = _setProgressMap.asStateFlow()
    private val _workoutStartEpochMs = MutableStateFlow(initialDraft.startedAt)

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()
    private var timerJob: Job? = null
    private var timerEndsAtMs = 0L
    private var pausedRemainingMs = 0L

    private val _mediaState = MutableStateFlow(MediaLibraryState())
    val mediaState: StateFlow<MediaLibraryState> = _mediaState.asStateFlow()

    init {
        refreshMediaState()
    }

    // --- Perfil, avisos e IA ---

    fun selectProfile(profileId: String) {
        _selectedProfileId.value = profileId
        draftStore.lastProfileId = profileId
    }

    fun clearBannerMessage() {
        _bannerMessage.value = null
    }

    fun resetGenerationState() {
        _generationState.value = GenerationUiState.Idle
    }

    fun resetCoachState() {
        coachJob?.cancel()
        _coachState.value = CoachStreamUiState.Idle
    }

    fun resetCustomEquipAnalyzeState() {
        _customEquipAnalyzeState.value = CustomEquipAnalyzeUiState.Idle
    }

    fun updateAiSettings(settings: AiSettings) {
        aiSettingsStore.save(settings)
        _aiSettings.value = aiSettingsStore.load()
        _bannerMessage.value = "Preferências da inteligência artificial salvas."
    }

    fun saveProfile(profile: StudentProfile, onSuccess: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveProfile(profile)
                .onSuccess { id ->
                    selectProfile(id)
                    _bannerMessage.value = "Perfil de ${profile.name.trim()} salvo."
                    onSuccess(id)
                }
                .onFailure { err -> _bannerMessage.value = readable(err, "Não foi possível salvar o perfil.") }
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
                .onSuccess {
                    if (_selectedProfileId.value == profileId) _selectedProfileId.value = null
                    _bannerMessage.value = "Perfil removido."
                }
                .onFailure { err -> _bannerMessage.value = readable(err, "Não foi possível remover o perfil.") }
        }
    }

    // --- Academia ---

    fun saveGymEquipment(config: GymEquipmentConfig, silent: Boolean = false) {
        viewModelScope.launch {
            repository.saveGymEquipment(config)
                .onSuccess { if (!silent) _bannerMessage.value = "Academia atualizada." }
                .onFailure { err -> _bannerMessage.value = readable(err, "Não foi possível salvar a academia.") }
        }
    }

    fun analyzeAndAddCustomEquipment(queryName: String, onAdded: () -> Unit = {}) {
        val current = (gymEquipmentState.value as? DataUiState.Success)?.data ?: GymEquipmentConfig()
        viewModelScope.launch {
            _customEquipAnalyzeState.value = CustomEquipAnalyzeUiState.Loading
            try {
                val analyzed = aiService.analyzeCustomEquipment(queryName)
                val updated = current.copy(customEquipment = (current.customEquipment + analyzed).take(15))
                repository.saveGymEquipment(updated)
                    .onSuccess {
                        _customEquipAnalyzeState.value = CustomEquipAnalyzeUiState.Idle
                        _bannerMessage.value = "${analyzed.name} adicionado à sua academia."
                        onAdded()
                    }
                    .onFailure { err ->
                        _customEquipAnalyzeState.value =
                            CustomEquipAnalyzeUiState.Error(readable(err, "A ficha foi criada, mas não deu para salvar."))
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao pesquisar aparelho", e)
                _customEquipAnalyzeState.value =
                    CustomEquipAnalyzeUiState.Error(e.localizedMessage ?: "Não foi possível pesquisar este aparelho.")
            }
        }
    }

    fun removeCustomEquipment(equipmentId: String) {
        val current = (gymEquipmentState.value as? DataUiState.Success)?.data ?: return
        saveGymEquipment(current.copy(customEquipment = current.customEquipment.filterNot { it.id == equipmentId }))
    }

    // --- Treinos: montagem instantânea, troca e exclusão ---

    private fun currentEquipment(): GymEquipmentConfig =
        (gymEquipmentState.value as? DataUiState.Success)?.data ?: GymEquipmentConfig()

    /** Última carga usada por exercício neste perfil, a partir do histórico. */
    fun lastLoadsFor(profileId: String): Map<String, Double> {
        val sessions = (sessionsState.value as? DataUiState.Success)?.data.orEmpty()
        val result = HashMap<String, Double>()
        // As sessões chegam da mais recente para a mais antiga: a primeira ocorrência vence.
        sessions.filter { it.profileId == profileId }.forEach { session ->
            session.exerciseLogs.forEach { log ->
                if (log.maxLoadKg > 0.0) {
                    val key = log.libraryId.ifBlank { log.exerciseName }
                    if (key.isNotBlank() && key !in result) result[key] = log.maxLoadKg
                }
            }
        }
        return result
    }

    fun generateWorkout(
        profile: StudentProfile,
        focus: WorkoutFocus,
        durationMinutes: Int,
        intensity: WorkoutIntensity
    ) {
        val equipment = currentEquipment()
        val previous = (workoutsState.value as? DataUiState.Success)?.data.orEmpty()
            .firstOrNull { it.profileId == profile.id }
        val recentIds = previous?.exercises?.map { it.libraryId }?.filter { it.isNotBlank() }?.toSet().orEmpty()
        val lastLoads = lastLoadsFor(profile.id)
        viewModelScope.launch {
            _generationState.value = GenerationUiState.Loading("Montando o treino")
            try {
                val plan = withContext(Dispatchers.Default) {
                    WorkoutGenerator.generate(
                        library = ExerciseLibrary.all(appContext),
                        input = GeneratorInput(
                            profile = profile,
                            equipment = equipment,
                            focus = focus,
                            durationMinutes = durationMinutes,
                            intensity = intensity,
                            recentLibraryIds = recentIds,
                            lastLoads = lastLoads,
                            dateLabel = SimpleDateFormat("d MMM", Locale("pt", "BR")).format(Date())
                        )
                    )
                }
                repository.saveNewWorkoutPlan(plan)
                    .onSuccess { workoutId ->
                        val saved = plan.copy(id = workoutId)
                        _pendingCreatedWorkouts.update { it + (workoutId to saved) }
                        _generationState.value = GenerationUiState.Success(workoutId)
                        prefetchMedia(saved)
                    }
                    .onFailure { err ->
                        _generationState.value =
                            GenerationUiState.Error(readable(err, "O treino foi montado, mas não deu para salvar."))
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao montar treino", e)
                _generationState.value =
                    GenerationUiState.Error(e.localizedMessage ?: "Não foi possível montar o treino agora.")
            }
        }
    }

    fun alternativesFor(workout: WorkoutPlan, exerciseIndex: Int, profile: StudentProfile): List<LibraryExercise> {
        val current = workout.exercises.getOrNull(exerciseIndex) ?: return emptyList()
        val used = workout.exercises.map { it.libraryId }.filter { it.isNotBlank() }.toSet()
        return WorkoutGenerator.alternatives(
            library = ExerciseLibrary.all(appContext),
            current = current,
            usedLibraryIds = used,
            profile = profile,
            equipment = currentEquipment()
        )
    }

    fun replaceExercise(
        workout: WorkoutPlan,
        profile: StudentProfile,
        exerciseIndex: Int,
        candidate: LibraryExercise,
        onDone: () -> Unit = {}
    ) {
        val current = workout.exercises.getOrNull(exerciseIndex) ?: return
        val replacement = WorkoutGenerator.replacement(
            candidate = candidate,
            current = current,
            profile = profile,
            equipment = currentEquipment(),
            intensity = workout.intensityEnum,
            lastLoads = lastLoadsFor(profile.id)
        )
        val updatedList = workout.exercises.toMutableList().apply { set(exerciseIndex, replacement) }
        viewModelScope.launch {
            repository.updateWorkoutExercises(workout.id, updatedList, workout.safetySummary)
                .onSuccess {
                    val key = "${workout.id}:${current.exerciseId}"
                    _setProgressMap.update { it - key }
                    _pendingCreatedWorkouts.update { pending ->
                        if (workout.id in pending) pending + (workout.id to workout.copy(exercises = updatedList)) else pending
                    }
                    persistDraft()
                    _bannerMessage.value = "Trocado por ${replacement.name}."
                    prefetchMedia(workout.copy(exercises = updatedList))
                    onDone()
                }
                .onFailure { err -> _bannerMessage.value = readable(err, "Não foi possível trocar o exercício.") }
        }
    }

    fun deleteWorkout(workoutId: String) {
        viewModelScope.launch {
            _pendingCreatedWorkouts.update { it - workoutId }
            clearDraftFor(workoutId)
            repository.deleteWorkoutPlan(workoutId)
                .onSuccess { _bannerMessage.value = "Treino excluído." }
                .onFailure { err -> _bannerMessage.value = readable(err, "Não foi possível excluir o treino.") }
        }
    }

    // --- Vídeos dos exercícios ---

    fun prefetchMedia(workout: WorkoutPlan) {
        viewModelScope.launch {
            val items = workout.exercises.mapNotNull { ExerciseLibrary.resolve(appContext, it) }
            runCatching { ExerciseMediaStore.prefetch(appContext, items) }
            refreshMediaState()
        }
    }

    fun downloadAllMedia() {
        if (_mediaState.value.downloading) return
        viewModelScope.launch {
            val selected = WorkoutGenerator.selectedEquipment(currentEquipment())
            val items = ExerciseLibrary.all(appContext).filter { it.isAvailableWith(selected) }
            _mediaState.update { it.copy(downloading = true, done = 0, total = items.size) }
            runCatching {
                ExerciseMediaStore.prefetch(appContext, items) { done, total ->
                    _mediaState.update { it.copy(done = done, total = total) }
                }
            }
            refreshMediaState()
            _bannerMessage.value = "Vídeos dos seus aparelhos guardados no celular."
        }
    }

    fun clearMedia() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { ExerciseMediaStore.clear(appContext) }
            refreshMediaState()
            _bannerMessage.value = "Vídeos apagados deste celular."
        }
    }

    private fun refreshMediaState() {
        viewModelScope.launch {
            val (files, bytes) = withContext(Dispatchers.IO) {
                ExerciseMediaStore.storedCount(appContext) to ExerciseMediaStore.storedBytes(appContext)
            }
            _mediaState.value = MediaLibraryState(storedFiles = files, storedBytes = bytes)
        }
    }

    // --- Tutor ---

    fun askCoach(profile: StudentProfile, exercise: ExerciseInstruction, question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        coachJob?.cancel()
        coachJob = viewModelScope.launch {
            _coachState.value = CoachStreamUiState.Loading(clean)
            var finalText = ""
            try {
                aiService.askCoachStream(profile, exercise, clean).collect { partial ->
                    // A tela mostra texto puro: tira marcas de negrito que o modelo às vezes insiste em usar.
                    finalText = partial.replace("**", "").replace("__", "")
                    _coachState.value = CoachStreamUiState.Streaming(clean, finalText)
                }
                _coachState.value = if (finalText.isNotBlank()) {
                    CoachStreamUiState.Success(clean, finalText)
                } else {
                    CoachStreamUiState.Error(clean, "O tutor não respondeu. Tente de novo.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Falha no tutor", e)
                _coachState.value = CoachStreamUiState.Error(
                    clean,
                    e.localizedMessage ?: "Não foi possível falar com o tutor agora."
                )
            }
        }
    }

    // --- Séries, cargas e descanso ---

    private fun defaultLoadFor(profileId: String, exercise: ExerciseInstruction): Double {
        if (!exercise.usesLoad) return 0.0
        val history = lastLoadsFor(profileId)
        history[exercise.libraryId.ifBlank { exercise.name }]?.let { return it }
        return Regex("""(\d+(?:[.,]\d+)?)""")
            .find(exercise.suggestedLoad)
            ?.groupValues?.getOrNull(1)
            ?.replace(",", ".")
            ?.toDoubleOrNull() ?: 0.0
    }

    fun getOrInitSets(workout: WorkoutPlan, exercise: ExerciseInstruction): List<SetProgress> {
        val key = "${workout.id}:${exercise.exerciseId}"
        val existing = _setProgressMap.value[key]
        if (existing != null && existing.size == exercise.sets) return existing

        val load = defaultLoadFor(workout.profileId, exercise)
        val reps = when {
            exercise.isTimed -> exercise.timedSeconds
            else -> Regex("""\d+""").findAll(exercise.reps).mapNotNull { it.value.toIntOrNull() }.lastOrNull() ?: 12
        }
        val initial = (1..exercise.sets.coerceAtLeast(1)).map { number ->
            existing?.getOrNull(number - 1) ?: SetProgress(setNumber = number, loadKg = load, repsDone = reps)
        }
        _setProgressMap.update { it + (key to initial) }
        return initial
    }

    private fun markStarted(workoutId: String) {
        _workoutStartEpochMs.update { map ->
            if (workoutId in map) map else map + (workoutId to System.currentTimeMillis())
        }
    }

    fun toggleSetCompleted(workout: WorkoutPlan, exercise: ExerciseInstruction, setIndex: Int) {
        val key = "${workout.id}:${exercise.exerciseId}"
        val current = getOrInitSets(workout, exercise).toMutableList()
        if (setIndex !in current.indices) return
        val nowDone = !current[setIndex].completed
        current[setIndex] = current[setIndex].copy(completed = nowDone)
        // A carga e as repetições da série feita viram o ponto de partida das seguintes.
        if (nowDone) {
            for (i in setIndex + 1 until current.size) {
                if (!current[i].completed) {
                    current[i] = current[i].copy(loadKg = current[setIndex].loadKg, repsDone = current[setIndex].repsDone)
                }
            }
        }
        _setProgressMap.update { it + (key to current) }
        markStarted(workout.id)
        persistDraft()
        if (nowDone) {
            startRestTimer(exercise.restSeconds, exercise.name)
        }
    }

    fun updateSetLoad(workout: WorkoutPlan, exercise: ExerciseInstruction, setIndex: Int, deltaKg: Double) {
        val key = "${workout.id}:${exercise.exerciseId}"
        val current = getOrInitSets(workout, exercise).toMutableList()
        if (setIndex !in current.indices) return
        current[setIndex] = current[setIndex].copy(loadKg = (current[setIndex].loadKg + deltaKg).coerceIn(0.0, 400.0))
        _setProgressMap.update { it + (key to current) }
        persistDraft()
    }

    fun updateSetReps(workout: WorkoutPlan, exercise: ExerciseInstruction, setIndex: Int, delta: Int) {
        val key = "${workout.id}:${exercise.exerciseId}"
        val current = getOrInitSets(workout, exercise).toMutableList()
        if (setIndex !in current.indices) return
        val limit = if (exercise.isTimed) 3600 else 100
        current[setIndex] = current[setIndex].copy(repsDone = (current[setIndex].repsDone + delta).coerceIn(1, limit))
        _setProgressMap.update { it + (key to current) }
        persistDraft()
    }

    private fun persistDraft() {
        draftStore.save(WorkoutDraft(_setProgressMap.value, _workoutStartEpochMs.value))
    }

    private fun clearDraftFor(workoutId: String) {
        _setProgressMap.update { map -> map.filterKeys { !it.startsWith("$workoutId:") } }
        _workoutStartEpochMs.update { it - workoutId }
        persistDraft()
    }

    fun startRestTimer(seconds: Int, exerciseName: String) {
        val total = seconds.coerceIn(5, 600)
        timerEndsAtMs = SystemClock.elapsedRealtime() + total * 1000L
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
        if (!state.active || state.remainingSeconds <= 0) return
        if (state.running) {
            timerJob?.cancel()
            pausedRemainingMs = (timerEndsAtMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            _restTimer.update { it.copy(running = false) }
        } else {
            timerEndsAtMs = SystemClock.elapsedRealtime() + pausedRemainingMs
            _restTimer.update { it.copy(running = true) }
            runTimerLoop()
        }
    }

    fun addRestSeconds(extra: Int) {
        val state = _restTimer.value
        if (!state.active) return
        val extraMs = extra * 1000L
        if (state.remainingSeconds <= 0) {
            // Já tinha zerado: recomeça só com o tempo extra.
            timerEndsAtMs = SystemClock.elapsedRealtime() + extraMs
            _restTimer.value = state.copy(running = true, remainingSeconds = extra, totalSeconds = extra)
            runTimerLoop()
            return
        }
        if (state.running) timerEndsAtMs += extraMs else pausedRemainingMs += extraMs
        val remaining = (state.remainingSeconds + extra).coerceAtMost(900)
        _restTimer.value = state.copy(
            remainingSeconds = remaining,
            totalSeconds = maxOf(state.totalSeconds, remaining)
        )
    }

    fun dismissRestTimer() {
        timerJob?.cancel()
        _restTimer.value = RestTimerState()
    }

    private fun runTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val state = _restTimer.value
                if (!state.active || !state.running) break
                val remainingMs = timerEndsAtMs - SystemClock.elapsedRealtime()
                val remaining = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(0)
                if (remaining != state.remainingSeconds) {
                    _restTimer.update {
                        it.copy(
                            remainingSeconds = remaining,
                            running = remaining > 0,
                            totalSeconds = maxOf(it.totalSeconds, remaining)
                        )
                    }
                }
                if (remaining <= 0) break
                delay(200L)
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
            val exerciseLogs = workout.exercises.map { exercise ->
                val done = _setProgressMap.value["${workout.id}:${exercise.exerciseId}"].orEmpty().filter { it.completed }
                completedSets += done.size
                if (!exercise.isTimed) done.forEach { set -> totalVolume += set.loadKg * set.repsDone }
                ExerciseLogEntry(
                    exerciseName = exercise.name,
                    completedSets = done.size,
                    maxLoadKg = done.maxOfOrNull { it.loadKg } ?: 0.0,
                    libraryId = exercise.libraryId,
                    bestReps = done.maxOfOrNull { it.repsDone } ?: 0
                )
            }

            val startMs = _workoutStartEpochMs.value[workout.id]
            val elapsedMin = if (startMs != null) {
                ((System.currentTimeMillis() - startMs) / 60_000L).toInt().coerceIn(1, 240)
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
                    clearDraftFor(workout.id)
                    _bannerMessage.value = "Treino registrado no histórico."
                    onComplete()
                }
                .onFailure { err -> _bannerMessage.value = readable(err, "Não foi possível registrar o treino.") }
        }
    }

    private fun readable(error: Throwable, fallback: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (firestoreError != null) {
            return when (firestoreError.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "A nuvem recusou o acesso deste aparelho. Entre de novo com o Google ou reinstale pelo instalador."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Sem conexão com a nuvem. Os dados sincronizam quando a internet voltar."
                else -> fallback
            }
        }
        return (error as? IllegalArgumentException)?.message
            ?: (error as? IllegalStateException)?.message
            ?: fallback
    }

    companion object {
        fun provideFactory(context: Context, localMode: Boolean): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = context.applicationContext
                TreinosViewModel(
                    repository = if (localMode) LocalTreinosRepository.getInstance(app) else TreinosRepository(app),
                    aiSettingsStore = AiSettingsStore(app),
                    draftStore = WorkoutDraftStore(app),
                    appContext = app,
                    isLocalMode = localMode
                )
            }
        }
    }
}
