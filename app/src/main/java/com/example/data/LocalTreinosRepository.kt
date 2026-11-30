package com.example.data

import android.content.Context
import android.util.Log
import com.example.domain.CustomEquipmentItem
import com.example.domain.ExerciseInstruction
import com.example.domain.ExerciseLogEntry
import com.example.domain.GymEquipmentCatalog
import com.example.domain.GymEquipmentConfig
import com.example.domain.StudentProfile
import com.example.domain.WorkoutPlan
import com.example.domain.WorkoutSessionLog
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID

private const val TAG = "LocalTreinosRepository"

/**
 * Guarda tudo em um arquivo JSON dentro do aparelho. Não precisa de conta nem de internet.
 * Os dados não sincronizam com outro celular; para isso existe o modo nuvem.
 */
class LocalTreinosRepository private constructor(private val file: File) : TreinosDataSource {

    private data class Snapshot(
        val profiles: List<StudentProfile> = emptyList(),
        val gym: GymEquipmentConfig = GymEquipmentConfig(userId = LOCAL_USER),
        val workouts: List<WorkoutPlan> = emptyList(),
        val sessions: List<WorkoutSessionLog> = emptyList()
    )

    private val state = MutableStateFlow(readFromDisk())
    private val writeLock = Mutex()

    override fun observeProfiles(): Flow<List<StudentProfile>> = state.map { it.profiles }

    override suspend fun saveProfile(profile: StudentProfile): Result<String> = runCatching {
        val cleanName = profile.name.trim().take(60)
        require(cleanName.isNotEmpty()) { "Informe o nome do aluno." }
        val now = Timestamp(Date())
        val id = profile.id.ifBlank { newId("p") }
        val clean = profile.copy(
            id = id,
            userId = LOCAL_USER,
            name = cleanName,
            age = profile.age.coerceIn(14, 100),
            heightCm = profile.heightCm.coerceIn(120, 230),
            weightKg = profile.weightKg.coerceIn(30.0, 250.0),
            monthsPostpartum = profile.monthsPostpartum.coerceIn(0, 60),
            notes = profile.notes.trim().take(300),
            createdAt = profile.createdAt ?: now,
            updatedAt = now
        )
        mutate { snap ->
            val exists = snap.profiles.any { it.id == id }
            snap.copy(
                profiles = if (exists) snap.profiles.map { if (it.id == id) clean else it } else snap.profiles + clean
            )
        }
        id
    }

    override suspend fun deleteProfile(profileId: String): Result<Unit> = runCatching {
        mutate { snap -> snap.copy(profiles = snap.profiles.filterNot { it.id == profileId }) }
    }

    override fun observeGymEquipment(): Flow<GymEquipmentConfig> = state.map { it.gym }

    override suspend fun saveGymEquipment(config: GymEquipmentConfig): Result<Unit> = runCatching {
        val now = Timestamp(Date())
        mutate { snap ->
            snap.copy(
                gym = config.copy(
                    userId = LOCAL_USER,
                    selectedIds = config.selectedIds.distinct().take(30),
                    customItems = config.customItems.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(15),
                    customEquipment = config.customEquipment.take(15),
                    maxDumbbellKg = config.maxDumbbellKg.coerceIn(0, 100),
                    gymNotes = config.gymNotes.trim().take(300),
                    createdAt = snap.gym.createdAt ?: now,
                    updatedAt = now
                )
            )
        }
    }

    override fun observeWorkouts(): Flow<List<WorkoutPlan>> = state.map { it.workouts }

    override suspend fun saveNewWorkoutPlan(plan: WorkoutPlan): Result<String> = runCatching {
        require(plan.exercises.isNotEmpty()) { "O treino precisa ter pelo menos 1 exercício." }
        val now = Timestamp(Date())
        val id = newId("w")
        val saved = plan.copy(id = id, userId = LOCAL_USER, createdAt = now, updatedAt = now)
        mutate { snap -> snap.copy(workouts = listOf(saved) + snap.workouts) }
        id
    }

    override suspend fun updateWorkoutExercises(
        workoutId: String,
        exercises: List<ExerciseInstruction>,
        safetySummary: String
    ): Result<Unit> = runCatching {
        require(exercises.isNotEmpty()) { "A lista de exercícios não pode ficar vazia." }
        mutate { snap ->
            snap.copy(
                workouts = snap.workouts.map { plan ->
                    if (plan.id == workoutId) {
                        plan.copy(exercises = exercises, safetySummary = safetySummary, updatedAt = Timestamp(Date()))
                    } else plan
                }
            )
        }
    }

    override suspend fun deleteWorkoutPlan(workoutId: String): Result<Unit> = runCatching {
        mutate { snap -> snap.copy(workouts = snap.workouts.filterNot { it.id == workoutId }) }
    }

    override fun observeSessions(): Flow<List<WorkoutSessionLog>> = state.map { it.sessions }

    override suspend fun logCompletedSession(session: WorkoutSessionLog): Result<String> = runCatching {
        val now = Timestamp(Date())
        val id = newId("s")
        val saved = session.copy(
            id = id,
            userId = LOCAL_USER,
            sessionNotes = session.sessionNotes.trim().take(400),
            exerciseLogs = session.exerciseLogs.take(20),
            createdAt = now,
            updatedAt = now
        )
        mutate { snap -> snap.copy(sessions = listOf(saved) + snap.sessions) }
        id
    }

    private suspend fun mutate(transform: (Snapshot) -> Snapshot) {
        state.update(transform)
        val snapshot = state.value
        withContext(Dispatchers.IO) {
            writeLock.withLock {
                runCatching {
                    val tmp = File(file.parentFile, file.name + ".tmp")
                    tmp.writeText(toJson(snapshot).toString(), Charsets.UTF_8)
                    if (!tmp.renameTo(file)) {
                        file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                        tmp.delete()
                    }
                }.onFailure { Log.e(TAG, "Falha ao gravar dados locais", it) }
            }
        }
    }

    private fun readFromDisk(): Snapshot {
        if (!file.exists()) return Snapshot()
        return runCatching { fromJson(JSONObject(file.readText(Charsets.UTF_8))) }
            .onFailure { Log.e(TAG, "Arquivo local ilegível; começando vazio", it) }
            .getOrDefault(Snapshot())
    }

    // --- JSON ---

    private fun toJson(snap: Snapshot): JSONObject = JSONObject().apply {
        put("version", 1)
        put("profiles", JSONArray(snap.profiles.map { profileToJson(it) }))
        put("gym", gymToJson(snap.gym))
        put("workouts", JSONArray(snap.workouts.map { workoutToJson(it) }))
        put("sessions", JSONArray(snap.sessions.map { sessionToJson(it) }))
    }

    private fun fromJson(root: JSONObject): Snapshot = Snapshot(
        profiles = root.optJSONArray("profiles").objects().map { profileFromJson(it) },
        gym = root.optJSONObject("gym")?.let { gymFromJson(it) } ?: GymEquipmentConfig(userId = LOCAL_USER),
        workouts = root.optJSONArray("workouts").objects().map { workoutFromJson(it) },
        sessions = root.optJSONArray("sessions").objects().map { sessionFromJson(it) }
    )

    private fun profileToJson(p: StudentProfile) = JSONObject().apply {
        put("id", p.id); put("name", p.name); put("sex", p.sex); put("age", p.age)
        put("heightCm", p.heightCm); put("weightKg", p.weightKg); put("fitnessLevel", p.fitnessLevel)
        put("goal", p.goal); put("postpartumFilterEnabled", p.postpartumFilterEnabled)
        put("deliveryType", p.deliveryType); put("monthsPostpartum", p.monthsPostpartum)
        put("diastasisProtectionLevel", p.diastasisProtectionLevel)
        put("cSectionScarSensitivity", p.cSectionScarSensitivity); put("notes", p.notes)
        put("createdAt", p.createdAt.millis()); put("updatedAt", p.updatedAt.millis())
    }

    private fun profileFromJson(o: JSONObject) = StudentProfile(
        id = o.optString("id"),
        userId = LOCAL_USER,
        name = o.optString("name"),
        sex = o.optString("sex", "FEMALE"),
        age = o.optInt("age", 30),
        heightCm = o.optInt("heightCm", 165),
        weightKg = o.optDouble("weightKg", 65.0),
        fitnessLevel = o.optString("fitnessLevel", "BEGINNER"),
        goal = o.optString("goal", "STRENGTH_TONING"),
        postpartumFilterEnabled = o.optBoolean("postpartumFilterEnabled", false),
        deliveryType = o.optString("deliveryType", "NONE"),
        monthsPostpartum = o.optInt("monthsPostpartum", 0),
        diastasisProtectionLevel = o.optString("diastasisProtectionLevel", "NONE"),
        cSectionScarSensitivity = o.optBoolean("cSectionScarSensitivity", false),
        notes = o.optString("notes"),
        createdAt = o.timestamp("createdAt"),
        updatedAt = o.timestamp("updatedAt")
    )

    private fun gymToJson(g: GymEquipmentConfig) = JSONObject().apply {
        put("selectedIds", JSONArray(g.selectedIds))
        put("customItems", JSONArray(g.customItems))
        put("customEquipment", JSONArray(g.customEquipment.map { JSONObject(it.toFirestoreMap()) }))
        put("maxDumbbellKg", g.maxDumbbellKg)
        put("gymNotes", g.gymNotes)
        put("createdAt", g.createdAt.millis()); put("updatedAt", g.updatedAt.millis())
    }

    private fun gymFromJson(o: JSONObject) = GymEquipmentConfig(
        userId = LOCAL_USER,
        selectedIds = o.optJSONArray("selectedIds")?.strings() ?: GymEquipmentCatalog.defaultSelectedIds,
        customItems = o.optJSONArray("customItems")?.strings().orEmpty(),
        customEquipment = o.optJSONArray("customEquipment").objects().map { CustomEquipmentItem.fromRawMap(it.toRawMap()) },
        maxDumbbellKg = o.optInt("maxDumbbellKg", 14),
        gymNotes = o.optString("gymNotes"),
        createdAt = o.timestamp("createdAt"),
        updatedAt = o.timestamp("updatedAt")
    )

    private fun workoutToJson(w: WorkoutPlan) = JSONObject().apply {
        put("id", w.id); put("profileId", w.profileId); put("profileName", w.profileName)
        put("profileSex", w.profileSex); put("postpartumSafeApplied", w.postpartumSafeApplied)
        put("title", w.title); put("focus", w.focus); put("durationMinutes", w.durationMinutes)
        put("intensity", w.intensity); put("safetySummary", w.safetySummary)
        put("blockedPatterns", JSONArray(w.blockedPatterns))
        put("exercises", JSONArray(w.exercises.map { JSONObject(it.toFirestoreMap()) }))
        put("createdAt", w.createdAt.millis()); put("updatedAt", w.updatedAt.millis())
    }

    private fun workoutFromJson(o: JSONObject) = WorkoutPlan(
        id = o.optString("id"),
        userId = LOCAL_USER,
        profileId = o.optString("profileId"),
        profileName = o.optString("profileName"),
        profileSex = o.optString("profileSex", "FEMALE"),
        postpartumSafeApplied = o.optBoolean("postpartumSafeApplied", false),
        title = o.optString("title"),
        focus = o.optString("focus"),
        durationMinutes = o.optInt("durationMinutes", 40),
        intensity = o.optString("intensity", "MODERATE"),
        safetySummary = o.optString("safetySummary"),
        blockedPatterns = o.optJSONArray("blockedPatterns")?.strings().orEmpty(),
        exercises = o.optJSONArray("exercises").objects().map { ExerciseInstruction.fromRawMap(it.toRawMap()) },
        createdAt = o.timestamp("createdAt"),
        updatedAt = o.timestamp("updatedAt")
    )

    private fun sessionToJson(s: WorkoutSessionLog) = JSONObject().apply {
        put("id", s.id); put("profileId", s.profileId); put("profileName", s.profileName)
        put("workoutId", s.workoutId); put("workoutTitle", s.workoutTitle)
        put("durationMinutes", s.durationMinutes); put("completedSets", s.completedSets)
        put("totalVolumeKg", s.totalVolumeKg); put("perceivedExertion", s.perceivedExertion)
        put("postpartumFilterUsed", s.postpartumFilterUsed)
        put("abdominalComfortStatus", s.abdominalComfortStatus); put("sessionNotes", s.sessionNotes)
        put("exerciseLogs", JSONArray(s.exerciseLogs.map { JSONObject(it.toFirestoreMap()) }))
        put("createdAt", s.createdAt.millis()); put("updatedAt", s.updatedAt.millis())
    }

    private fun sessionFromJson(o: JSONObject) = WorkoutSessionLog(
        id = o.optString("id"),
        userId = LOCAL_USER,
        profileId = o.optString("profileId"),
        profileName = o.optString("profileName"),
        workoutId = o.optString("workoutId"),
        workoutTitle = o.optString("workoutTitle"),
        durationMinutes = o.optInt("durationMinutes", 30),
        completedSets = o.optInt("completedSets", 0),
        totalVolumeKg = o.optDouble("totalVolumeKg", 0.0),
        perceivedExertion = o.optInt("perceivedExertion", 7),
        postpartumFilterUsed = o.optBoolean("postpartumFilterUsed", false),
        abdominalComfortStatus = o.optString("abdominalComfortStatus", "NOT_APPLICABLE"),
        sessionNotes = o.optString("sessionNotes"),
        exerciseLogs = o.optJSONArray("exerciseLogs").objects().map { ExerciseLogEntry.fromRawMap(it.toRawMap()) },
        createdAt = o.timestamp("createdAt"),
        updatedAt = o.timestamp("updatedAt")
    )

    companion object {
        const val LOCAL_USER = "local"
        private const val FILE_NAME = "treinos_local.json"

        @Volatile
        private var instance: LocalTreinosRepository? = null

        fun getInstance(context: Context): LocalTreinosRepository =
            instance ?: synchronized(this) {
                instance ?: LocalTreinosRepository(File(context.applicationContext.filesDir, FILE_NAME)).also { instance = it }
            }

        private fun newId(prefix: String): String =
            prefix + "_" + UUID.randomUUID().toString().replace("-", "").take(16)
    }
}

private fun Timestamp?.millis(): Long = this?.toDate()?.time ?: 0L

private fun JSONObject.timestamp(key: String): Timestamp? {
    val ms = optLong(key, 0L)
    return if (ms > 0L) Timestamp(Date(ms)) else null
}

private fun JSONArray?.objects(): List<JSONObject> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { optJSONObject(it) }
}

private fun JSONArray.strings(): List<String> =
    (0 until length()).mapNotNull { idx -> optString(idx).takeIf { it.isNotEmpty() } }

internal fun JSONObject.toRawMap(): Map<String, Any?> {
    val map = LinkedHashMap<String, Any?>()
    val names = keys()
    while (names.hasNext()) {
        val key = names.next()
        map[key] = unwrapJson(opt(key))
    }
    return map
}

private fun unwrapJson(value: Any?): Any? = when (value) {
    null, JSONObject.NULL -> null
    is JSONObject -> value.toRawMap()
    is JSONArray -> (0 until value.length()).map { unwrapJson(value.opt(it)) }
    else -> value
}
