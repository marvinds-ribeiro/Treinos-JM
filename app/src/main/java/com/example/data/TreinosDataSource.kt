package com.example.data

import com.example.domain.ExerciseInstruction
import com.example.domain.GymEquipmentConfig
import com.example.domain.StudentProfile
import com.example.domain.WorkoutPlan
import com.example.domain.WorkoutSessionLog
import kotlinx.coroutines.flow.Flow

/**
 * Onde os dados moram. Há duas implementações com o mesmo contrato:
 * a nuvem (Firestore, sincroniza entre celulares) e o próprio aparelho (sem conta).
 */
interface TreinosDataSource {
    fun observeProfiles(): Flow<List<StudentProfile>>
    suspend fun saveProfile(profile: StudentProfile): Result<String>
    suspend fun deleteProfile(profileId: String): Result<Unit>

    fun observeGymEquipment(): Flow<GymEquipmentConfig>
    suspend fun saveGymEquipment(config: GymEquipmentConfig): Result<Unit>

    fun observeWorkouts(): Flow<List<WorkoutPlan>>
    suspend fun saveNewWorkoutPlan(plan: WorkoutPlan): Result<String>
    suspend fun updateWorkoutExercises(
        workoutId: String,
        exercises: List<ExerciseInstruction>,
        safetySummary: String
    ): Result<Unit>
    suspend fun deleteWorkoutPlan(workoutId: String): Result<Unit>

    fun observeSessions(): Flow<List<WorkoutSessionLog>>
    suspend fun logCompletedSession(session: WorkoutSessionLog): Result<String>
}
