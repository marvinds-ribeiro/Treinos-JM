package com.example.data

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.domain.ExerciseInstruction
import com.example.domain.ExerciseLogEntry
import com.example.domain.GymEquipmentConfig
import com.example.domain.StudentProfile
import com.example.domain.WorkoutPlan
import com.example.domain.WorkoutSessionLog
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TreinosRepository(private val db: FirebaseFirestore) : TreinosDataSource {

    // CRITICAL: Always initialize using the named database resource R.string.firestore_database_id
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Faça login com o Google para acessar seus treinos na nuvem.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- STUDENT PROFILES ---

    override fun observeProfiles(): Flow<List<StudentProfile>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/profiles"
        emitAll(
            userDoc(uid).collection("profiles")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        parseStudentProfile(doc, uid)
                    }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun parseStudentProfile(doc: DocumentSnapshot, uid: String): StudentProfile? {
        val data = doc.data ?: return null
        return StudentProfile(
            id = doc.id,
            userId = data["userId"]?.toString().orEmpty().ifBlank { uid },
            name = data["name"]?.toString().orEmpty(),
            sex = data["sex"]?.toString() ?: "FEMALE",
            age = (data["age"] as? Number)?.toInt() ?: 30,
            heightCm = (data["heightCm"] as? Number)?.toInt() ?: 165,
            weightKg = (data["weightKg"] as? Number)?.toDouble() ?: 65.0,
            fitnessLevel = data["fitnessLevel"]?.toString() ?: "BEGINNER",
            goal = data["goal"]?.toString() ?: "STRENGTH_TONING",
            postpartumFilterEnabled = (data["postpartumFilterEnabled"] as? Boolean) ?: false,
            deliveryType = data["deliveryType"]?.toString() ?: "NONE",
            monthsPostpartum = (data["monthsPostpartum"] as? Number)?.toInt() ?: 0,
            diastasisProtectionLevel = data["diastasisProtectionLevel"]?.toString() ?: "NONE",
            cSectionScarSensitivity = (data["cSectionScarSensitivity"] as? Boolean) ?: false,
            notes = data["notes"]?.toString().orEmpty(),
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    override suspend fun saveProfile(profile: StudentProfile): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/profiles"
        return try {
            val uid = requireUserId()
            val cleanName = profile.name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Informe o nome do aluno." }
            val safeAge = profile.age.coerceIn(14, 100)
            val safeHeight = profile.heightCm.coerceIn(120, 230)
            val safeWeight = profile.weightKg.coerceIn(30.0, 250.0)
            val safeMonths = profile.monthsPostpartum.coerceIn(0, 60)
            val cleanNotes = profile.notes.trim().take(300)

            val collection = userDoc(uid).collection("profiles")
            val isNew = profile.id.isBlank()
            val docRef = if (isNew) collection.document() else collection.document(profile.id)
            docPath = docRef.path

            if (isNew) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "name" to cleanName,
                    "sex" to profile.sex,
                    "age" to safeAge,
                    "heightCm" to safeHeight,
                    "weightKg" to safeWeight,
                    "fitnessLevel" to profile.fitnessLevel,
                    "goal" to profile.goal,
                    "postpartumFilterEnabled" to profile.postpartumFilterEnabled,
                    "deliveryType" to profile.deliveryType,
                    "monthsPostpartum" to safeMonths,
                    "diastasisProtectionLevel" to profile.diastasisProtectionLevel,
                    "cSectionScarSensitivity" to profile.cSectionScarSensitivity,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNotes.isNotEmpty()) {
                    payload["notes"] = cleanNotes
                }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "sex" to profile.sex,
                    "age" to safeAge,
                    "heightCm" to safeHeight,
                    "weightKg" to safeWeight,
                    "fitnessLevel" to profile.fitnessLevel,
                    "goal" to profile.goal,
                    "postpartumFilterEnabled" to profile.postpartumFilterEnabled,
                    "deliveryType" to profile.deliveryType,
                    "monthsPostpartum" to safeMonths,
                    "diastasisProtectionLevel" to profile.diastasisProtectionLevel,
                    "cSectionScarSensitivity" to profile.cSectionScarSensitivity,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (profile.id.isBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    override suspend fun deleteProfile(profileId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/profiles/$profileId"
        return try {
            val uid = requireUserId()
            require(profileId.isNotBlank()) { "ID de perfil inválido." }
            val docRef = userDoc(uid).collection("profiles").document(profileId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- CONDOMINIUM GYM EQUIPMENT CONFIG ---

    override fun observeGymEquipment(): Flow<GymEquipmentConfig> = flow {
        val uid = requireUserId()
        val path = "users/$uid/gymEquipment/condo_gym"
        emitAll(
            userDoc(uid).collection("gymEquipment").document("condo_gym")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        parseGymEquipment(snapshot, uid)
                    } else {
                        GymEquipmentConfig(userId = uid)
                    }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseGymEquipment(doc: DocumentSnapshot, uid: String): GymEquipmentConfig {
        val data = doc.data ?: return GymEquipmentConfig(userId = uid)
        val selected = (data["selectedIds"] as? List<*>)?.mapNotNull { it?.toString() }
            ?: com.example.domain.GymEquipmentCatalog.defaultSelectedIds
        val customStrings = (data["customItems"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
        val customRich = (data["customEquipment"] as? List<*>)
            ?.mapNotNull { item ->
                (item as? Map<String, Any?>)?.let { com.example.domain.CustomEquipmentItem.fromRawMap(it) }
            }
            ?: emptyList()
        return GymEquipmentConfig(
            id = doc.id,
            userId = data["userId"]?.toString().orEmpty().ifBlank { uid },
            selectedIds = selected,
            customItems = customStrings,
            customEquipment = customRich,
            maxDumbbellKg = (data["maxDumbbellKg"] as? Number)?.toInt() ?: 14,
            gymNotes = data["gymNotes"]?.toString().orEmpty(),
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    override suspend fun saveGymEquipment(config: GymEquipmentConfig): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/gymEquipment/condo_gym"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("gymEquipment").document("condo_gym")
            docPath = docRef.path
            val safeSelected = config.selectedIds.distinct().take(30)
            val safeCustom = config.customItems.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(15)
            val safeCustomEquip = config.customEquipment.take(15).map { it.toFirestoreMap() }
            val safeMaxKg = config.maxDumbbellKg.coerceIn(0, 100)
            val safeNotes = config.gymNotes.trim().take(300)

            val exists = docRef.get().await().exists()
            if (!exists) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "selectedIds" to safeSelected,
                    "customItems" to safeCustom,
                    "customEquipment" to safeCustomEquip,
                    "maxDumbbellKg" to safeMaxKg,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeNotes.isNotEmpty()) {
                    payload["gymNotes"] = safeNotes
                }
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "selectedIds" to safeSelected,
                    "customItems" to safeCustom,
                    "customEquipment" to safeCustomEquip,
                    "maxDumbbellKg" to safeMaxKg,
                    "gymNotes" to safeNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- WORKOUT PLANS ---

    override fun observeWorkouts(): Flow<List<WorkoutPlan>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/workouts"
        emitAll(
            userDoc(uid).collection("workouts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        parseWorkoutPlan(doc)
                    }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseWorkoutPlan(doc: DocumentSnapshot): WorkoutPlan? {
        val data = doc.data ?: return null
        val rawExercises = (data["exercises"] as? List<*>)
            ?.mapNotNull { item -> (item as? Map<String, Any?>)?.let { ExerciseInstruction.fromRawMap(it) } }
            ?: emptyList()
        val blocked = (data["blockedPatterns"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

        return WorkoutPlan(
            id = doc.id,
            userId = data["userId"]?.toString().orEmpty(),
            profileId = data["profileId"]?.toString().orEmpty(),
            profileName = data["profileName"]?.toString().orEmpty(),
            profileSex = data["profileSex"]?.toString() ?: "FEMALE",
            postpartumSafeApplied = (data["postpartumSafeApplied"] as? Boolean) ?: false,
            title = data["title"]?.toString().orEmpty(),
            focus = data["focus"]?.toString().orEmpty(),
            durationMinutes = (data["durationMinutes"] as? Number)?.toInt() ?: 40,
            intensity = data["intensity"]?.toString() ?: "MODERATE",
            safetySummary = data["safetySummary"]?.toString().orEmpty(),
            blockedPatterns = blocked,
            exercises = rawExercises,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    override suspend fun saveNewWorkoutPlan(plan: WorkoutPlan): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workouts"
        return try {
            val uid = requireUserId()
            require(plan.exercises.isNotEmpty()) { "O treino precisa ter pelo menos 1 exercício." }
            val docRef = userDoc(uid).collection("workouts").document()
            docPath = docRef.path

            val safeProfileId = plan.profileId.trim().take(128).ifBlank { "default_profile" }
            val safeProfileName = plan.profileName.trim().take(60).ifBlank { "Aluno" }
            val safeProfileSex = if (plan.profileSex in setOf("FEMALE", "MALE")) plan.profileSex else "FEMALE"
            val safeTitle = plan.title.trim().take(120).ifBlank { "Treino Personalizado" }
            val safeFocus = plan.focus.trim().take(80).ifBlank { "Corpo Todo" }
            val safeIntensity = if (plan.intensity in setOf("LIGHT", "MODERATE", "CHALLENGING")) plan.intensity else "MODERATE"
            val safeSummary = plan.safetySummary.trim().take(1000)
            val safeBlocked = plan.blockedPatterns.map { it.trim() }.filter { it.isNotEmpty() }.take(15)

            val payload = mapOf(
                "userId" to uid,
                "profileId" to safeProfileId,
                "profileName" to safeProfileName,
                "profileSex" to safeProfileSex,
                "postpartumSafeApplied" to plan.postpartumSafeApplied,
                "title" to safeTitle,
                "focus" to safeFocus,
                "durationMinutes" to plan.durationMinutes.coerceIn(10, 120),
                "intensity" to safeIntensity,
                "safetySummary" to safeSummary,
                "blockedPatterns" to safeBlocked,
                "exercises" to plan.exercises.take(15).map { it.toFirestoreMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateWorkoutExercises(
        workoutId: String,
        exercises: List<ExerciseInstruction>,
        safetySummary: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workouts/$workoutId"
        return try {
            val uid = requireUserId()
            require(workoutId.isNotBlank()) { "ID do treino inválido." }
            require(exercises.isNotEmpty()) { "Lista de exercícios não pode estar vazia." }
            val docRef = userDoc(uid).collection("workouts").document(workoutId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "exercises" to exercises.take(15).map { it.toFirestoreMap() },
                    "safetySummary" to safetySummary.take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteWorkoutPlan(workoutId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workouts/$workoutId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("workouts").document(workoutId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- WORKOUT SESSIONS / HISTORY ---

    override fun observeSessions(): Flow<List<WorkoutSessionLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/sessions"
        emitAll(
            userDoc(uid).collection("sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> parseSessionLog(doc) }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseSessionLog(doc: DocumentSnapshot): WorkoutSessionLog? {
        val data = doc.data ?: return null
        val logs = (data["exerciseLogs"] as? List<*>)
            ?.mapNotNull { item -> (item as? Map<String, Any?>)?.let { ExerciseLogEntry.fromRawMap(it) } }
            ?: emptyList()

        return WorkoutSessionLog(
            id = doc.id,
            userId = data["userId"]?.toString().orEmpty(),
            profileId = data["profileId"]?.toString().orEmpty(),
            profileName = data["profileName"]?.toString().orEmpty(),
            workoutId = data["workoutId"]?.toString().orEmpty(),
            workoutTitle = data["workoutTitle"]?.toString().orEmpty(),
            durationMinutes = (data["durationMinutes"] as? Number)?.toInt() ?: 30,
            completedSets = (data["completedSets"] as? Number)?.toInt() ?: 0,
            totalVolumeKg = (data["totalVolumeKg"] as? Number)?.toDouble() ?: 0.0,
            perceivedExertion = (data["perceivedExertion"] as? Number)?.toInt() ?: 7,
            postpartumFilterUsed = (data["postpartumFilterUsed"] as? Boolean) ?: false,
            abdominalComfortStatus = data["abdominalComfortStatus"]?.toString() ?: "NOT_APPLICABLE",
            sessionNotes = data["sessionNotes"]?.toString().orEmpty(),
            exerciseLogs = logs,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    override suspend fun logCompletedSession(session: WorkoutSessionLog): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("sessions").document()
            docPath = docRef.path
            val cleanNotes = session.sessionNotes.trim().take(400)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "profileId" to session.profileId.take(128),
                "profileName" to session.profileName.take(60),
                "workoutId" to session.workoutId.take(128),
                "workoutTitle" to session.workoutTitle.take(120),
                "durationMinutes" to session.durationMinutes.coerceIn(1, 240),
                "completedSets" to session.completedSets.coerceIn(0, 200),
                "totalVolumeKg" to session.totalVolumeKg.coerceIn(0.0, 100000.0),
                "perceivedExertion" to session.perceivedExertion.coerceIn(1, 10),
                "postpartumFilterUsed" to session.postpartumFilterUsed,
                "abdominalComfortStatus" to session.abdominalComfortStatus,
                "exerciseLogs" to session.exerciseLogs.take(20).map { it.toFirestoreMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNotes.isNotEmpty()) {
                payload["sessionNotes"] = cleanNotes
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfAuthenticated(
        error: Throwable,
        uid: String,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
