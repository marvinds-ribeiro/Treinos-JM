package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BiologicalSex(val labelPt: String) {
    FEMALE("Feminino"),
    MALE("Masculino");

    companion object {
        fun fromRaw(raw: String?): BiologicalSex =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FEMALE
    }
}

enum class FitnessLevel(val labelPt: String) {
    BEGINNER("Iniciante"),
    INTERMEDIATE("Intermediário"),
    ADVANCED("Avançado");

    companion object {
        fun fromRaw(raw: String?): FitnessLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BEGINNER
    }
}

enum class TrainingGoal(val labelPt: String) {
    POSTPARTUM_RECOVERY("Recuperação pós-parto"),
    STRENGTH_TONING("Força e tonificação"),
    HYPERTROPHY("Hipertrofia"),
    FAT_LOSS_CONDITIONING("Condicionamento"),
    POSTURE_MOBILITY("Postura e mobilidade");

    companion object {
        fun fromRaw(raw: String?): TrainingGoal =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STRENGTH_TONING
    }
}

enum class DeliveryType(val labelPt: String) {
    NONE("Não se aplica"),
    CESAREAN("Cesárea"),
    VAGINAL("Parto normal");

    companion object {
        fun fromRaw(raw: String?): DeliveryType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class DiastasisProtectionLevel(val labelPt: String, val summaryPt: String) {
    NONE("Desativada", "Sem restrição abdominal."),
    PREVENTIVE(
        "Leve",
        "Tira só os exercícios de maior risco para a barriga."
    ),
    ACTIVE_RECOVERY(
        "Recuperação",
        "Sem abdominais, pranchas no chão nem impacto. Prioriza core profundo e postura."
    ),
    STRICT_PROTECTIVE(
        "Máxima",
        "Só exercícios com tronco apoiado ou neutro e cargas leves, sem pressão na barriga."
    );

    companion object {
        fun fromRaw(raw: String?): DiastasisProtectionLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class WorkoutIntensity(val labelPt: String) {
    LIGHT("Leve"),
    MODERATE("Moderado"),
    CHALLENGING("Intenso");

    companion object {
        fun fromRaw(raw: String?): WorkoutIntensity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MODERATE
    }
}

enum class AbdominalComfortStatus(val labelPt: String) {
    NOT_APPLICABLE("Não se aplica"),
    COMFORTABLE("Confortável, sem estufar nem doer"),
    MILD_TENSION("Tensão leve"),
    CONING_NOTICED("A barriga estufou (cone)");

    companion object {
        fun fromRaw(raw: String?): AbdominalComfortStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMFORTABLE
    }
}

enum class MuscleGroupId(
    val id: String,
    val labelPt: String,
    val isPosteriorPrimary: Boolean,
    /** Regiões do mapa corporal (frente) que este grupo acende. */
    val frontRegions: List<String> = emptyList(),
    /** Regiões do mapa corporal (costas) que este grupo acende. */
    val backRegions: List<String> = emptyList()
) {
    CHEST("chest", "Peitoral", false, frontRegions = listOf("chest")),
    FRONT_DELTS("front_delts", "Ombro (frente)", false, frontRegions = listOf("deltoids")),
    SIDE_DELTS("side_delts", "Ombro (lateral)", false, frontRegions = listOf("deltoids"), backRegions = listOf("deltoids")),
    REAR_DELTS("rear_delts", "Ombro (posterior)", true, backRegions = listOf("deltoids")),
    BICEPS("biceps", "Bíceps", false, frontRegions = listOf("biceps")),
    TRICEPS("triceps", "Tríceps", true, frontRegions = listOf("triceps"), backRegions = listOf("triceps")),
    FOREARMS("forearms", "Antebraços", false, frontRegions = listOf("forearm"), backRegions = listOf("forearm")),
    UPPER_BACK("upper_back", "Trapézio", true, frontRegions = listOf("trapezius"), backRegions = listOf("trapezius")),
    LATS("lats", "Dorsal", true, backRegions = listOf("upper-back")),
    MID_BACK("mid_back", "Meio das costas", true, backRegions = listOf("upper-back", "trapezius")),
    LOWER_BACK("lower_back", "Lombar", true, backRegions = listOf("lower-back")),
    TRANSVERSE_ABDOMINIS("transverse_abdominis", "Core profundo", false, frontRegions = listOf("abs", "obliques")),
    ABS("abs", "Abdômen", false, frontRegions = listOf("abs")),
    OBLIQUES("obliques", "Oblíquos", false, frontRegions = listOf("obliques")),
    GLUTES("glutes", "Glúteos", true, backRegions = listOf("gluteal")),
    HIP_ABDUCTORS("hip_abductors", "Glúteo médio", true, backRegions = listOf("gluteal")),
    QUADS("quads", "Quadríceps", false, frontRegions = listOf("quadriceps")),
    HAMSTRINGS("hamstrings", "Posterior de coxa", true, backRegions = listOf("hamstring")),
    ADDUCTORS("adductors", "Adutores", false, frontRegions = listOf("adductors"), backRegions = listOf("adductors")),
    CALVES("calves", "Panturrilhas", true, frontRegions = listOf("calves"), backRegions = listOf("calves"));

    companion object {
        fun fromId(raw: String?): MuscleGroupId? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }

        fun labelFor(raw: String): String =
            fromId(raw)?.labelPt ?: raw.replace("_", " ").replaceFirstChar { it.uppercase() }

        fun prefersPosteriorView(primaryMuscles: List<String>): Boolean {
            val mapped = primaryMuscles.mapNotNull { fromId(it) }
            if (mapped.isEmpty()) return false
            val backCount = mapped.count { it.isPosteriorPrimary }
            return backCount > mapped.size / 2
        }
    }
}

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val sex: String = BiologicalSex.FEMALE.name,
    val age: Int = 30,
    val heightCm: Int = 165,
    val weightKg: Double = 65.0,
    val fitnessLevel: String = FitnessLevel.BEGINNER.name,
    val goal: String = TrainingGoal.STRENGTH_TONING.name,
    val postpartumFilterEnabled: Boolean = false,
    val deliveryType: String = DeliveryType.NONE.name,
    val monthsPostpartum: Int = 0,
    val diastasisProtectionLevel: String = DiastasisProtectionLevel.NONE.name,
    val cSectionScarSensitivity: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sexEnum: BiologicalSex get() = BiologicalSex.fromRaw(sex)
    val levelEnum: FitnessLevel get() = FitnessLevel.fromRaw(fitnessLevel)
    val goalEnum: TrainingGoal get() = TrainingGoal.fromRaw(goal)
    val deliveryEnum: DeliveryType get() = DeliveryType.fromRaw(deliveryType)
    val protectionEnum: DiastasisProtectionLevel get() = DiastasisProtectionLevel.fromRaw(diastasisProtectionLevel)

    val bmi: Double
        get() {
            val h = heightCm / 100.0
            return if (h > 0.5) weightKg / (h * h) else 0.0
        }

    val firstName: String get() = name.trim().substringBefore(' ').ifBlank { "Aluno" }
}

@Keep
@IgnoreExtraProperties
data class CustomEquipmentItem(
    val id: String = "",
    val name: String = "",
    val category: String = "Personalizado",
    val recognitionTip: String = "",
    val capabilities: List<String> = emptyList(),
    val postpartumNote: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name.take(80),
        "category" to category.take(40),
        "recognitionTip" to recognitionTip.take(220),
        "capabilities" to capabilities.take(6).map { it.take(80) },
        "postpartumNote" to postpartumNote.take(220)
    )

    companion object {
        fun fromRawMap(raw: Map<String, Any?>): CustomEquipmentItem {
            val caps = (raw["capabilities"] as? List<*>)?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
                ?: emptyList()
            return CustomEquipmentItem(
                id = raw["id"]?.toString().orEmpty().ifBlank { "custom_${raw["name"]?.toString()?.hashCode() ?: 0}" },
                name = raw["name"]?.toString().orEmpty(),
                category = raw["category"]?.toString().orEmpty().ifBlank { "Personalizado" },
                recognitionTip = raw["recognitionTip"]?.toString().orEmpty(),
                capabilities = caps,
                postpartumNote = raw["postpartumNote"]?.toString().orEmpty()
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class GymEquipmentConfig(
    @DocumentId val id: String = "condo_gym",
    val userId: String = "",
    val selectedIds: List<String> = GymEquipmentCatalog.defaultSelectedIds,
    val customItems: List<String> = emptyList(),
    val customEquipment: List<CustomEquipmentItem> = emptyList(),
    val maxDumbbellKg: Int = 14,
    val gymNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalActiveCount: Int
        get() = selectedIds.size + customEquipment.size + customItems.size
}

@Keep
@IgnoreExtraProperties
data class ExerciseInstruction(
    val exerciseId: String = "",
    val name: String = "",
    val phase: String = "MAIN",
    val equipmentName: String = "",
    val equipmentKey: String = "multistation_athletic",
    val sets: Int = 3,
    val reps: String = "12",
    val restSeconds: Int = 60,
    val suggestedLoad: String = "Leve a moderada",
    val primaryMuscles: List<String> = emptyList(),
    val secondaryMuscles: List<String> = emptyList(),
    val movementPattern: String = "controlled_pull",
    val executionSteps: List<String> = emptyList(),
    val postureCues: List<String> = emptyList(),
    val muscleActivationCue: String = "",
    val breathingCue: String = "",
    val mistakesToAvoid: List<String> = emptyList(),
    val postpartumSafetyNote: String = "",
    val safetyVerified: Boolean = true,
    /** Id na biblioteca embutida (liga o exercício ao vídeo). Vazio em treinos antigos gerados por IA. */
    val libraryId: String = "",
    /** Maior que zero quando a série é contada por tempo, em segundos. */
    val timedSeconds: Int = 0,
    val perSide: Boolean = false,
    /** Incremento de carga do aparelho; zero quando o exercício não usa carga. */
    val loadStepKg: Double = 1.0
) {
    val isTimed: Boolean get() = timedSeconds > 0
    val usesLoad: Boolean get() = loadStepKg > 0.0
    val isWarmup: Boolean get() = phase == "WARMUP"

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "exerciseId" to exerciseId,
        "name" to name,
        "phase" to phase,
        "equipmentName" to equipmentName,
        "equipmentKey" to equipmentKey,
        "sets" to sets,
        "reps" to reps,
        "restSeconds" to restSeconds,
        "suggestedLoad" to suggestedLoad,
        "primaryMuscles" to primaryMuscles,
        "secondaryMuscles" to secondaryMuscles,
        "movementPattern" to movementPattern,
        "executionSteps" to executionSteps,
        "postureCues" to postureCues,
        "muscleActivationCue" to muscleActivationCue,
        "breathingCue" to breathingCue,
        "mistakesToAvoid" to mistakesToAvoid,
        "postpartumSafetyNote" to postpartumSafetyNote,
        "safetyVerified" to safetyVerified,
        "libraryId" to libraryId,
        "timedSeconds" to timedSeconds,
        "perSide" to perSide,
        "loadStepKg" to loadStepKg
    )

    companion object {
        fun fromRawMap(raw: Map<String, Any?>): ExerciseInstruction {
            fun listOfStrings(key: String): List<String> =
                (raw[key] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

            return ExerciseInstruction(
                exerciseId = raw["exerciseId"]?.toString().orEmpty(),
                name = raw["name"]?.toString().orEmpty(),
                phase = raw["phase"]?.toString() ?: "MAIN",
                equipmentName = raw["equipmentName"]?.toString().orEmpty(),
                equipmentKey = raw["equipmentKey"]?.toString() ?: "multistation_athletic",
                sets = (raw["sets"] as? Number)?.toInt() ?: 3,
                reps = raw["reps"]?.toString() ?: "12",
                restSeconds = (raw["restSeconds"] as? Number)?.toInt() ?: 60,
                suggestedLoad = raw["suggestedLoad"]?.toString().orEmpty(),
                primaryMuscles = listOfStrings("primaryMuscles"),
                secondaryMuscles = listOfStrings("secondaryMuscles"),
                movementPattern = raw["movementPattern"]?.toString() ?: "controlled_pull",
                executionSteps = listOfStrings("executionSteps"),
                postureCues = listOfStrings("postureCues"),
                muscleActivationCue = raw["muscleActivationCue"]?.toString().orEmpty(),
                breathingCue = raw["breathingCue"]?.toString().orEmpty(),
                mistakesToAvoid = listOfStrings("mistakesToAvoid"),
                postpartumSafetyNote = raw["postpartumSafetyNote"]?.toString().orEmpty(),
                safetyVerified = (raw["safetyVerified"] as? Boolean) ?: true,
                libraryId = raw["libraryId"]?.toString().orEmpty(),
                timedSeconds = (raw["timedSeconds"] as? Number)?.toInt() ?: 0,
                perSide = (raw["perSide"] as? Boolean) ?: false,
                loadStepKg = (raw["loadStepKg"] as? Number)?.toDouble() ?: 1.0
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WorkoutPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val profileName: String = "",
    val profileSex: String = BiologicalSex.FEMALE.name,
    val postpartumSafeApplied: Boolean = false,
    val title: String = "",
    val focus: String = "",
    val durationMinutes: Int = 40,
    val intensity: String = WorkoutIntensity.MODERATE.name,
    val safetySummary: String = "",
    val blockedPatterns: List<String> = emptyList(),
    val exercises: List<ExerciseInstruction> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sexEnum: BiologicalSex get() = BiologicalSex.fromRaw(profileSex)
    val intensityEnum: WorkoutIntensity get() = WorkoutIntensity.fromRaw(intensity)
    val totalSets: Int get() = exercises.sumOf { it.sets }
}

@Keep
@IgnoreExtraProperties
data class ExerciseLogEntry(
    val exerciseName: String = "",
    val completedSets: Int = 0,
    val maxLoadKg: Double = 0.0,
    val libraryId: String = "",
    val bestReps: Int = 0
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "exerciseName" to exerciseName,
        "completedSets" to completedSets,
        "maxLoadKg" to maxLoadKg,
        "libraryId" to libraryId,
        "bestReps" to bestReps
    )

    companion object {
        fun fromRawMap(raw: Map<String, Any?>): ExerciseLogEntry = ExerciseLogEntry(
            exerciseName = raw["exerciseName"]?.toString().orEmpty(),
            completedSets = (raw["completedSets"] as? Number)?.toInt() ?: 0,
            maxLoadKg = (raw["maxLoadKg"] as? Number)?.toDouble() ?: 0.0,
            libraryId = raw["libraryId"]?.toString().orEmpty(),
            bestReps = (raw["bestReps"] as? Number)?.toInt() ?: 0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class WorkoutSessionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val profileName: String = "",
    val workoutId: String = "",
    val workoutTitle: String = "",
    val durationMinutes: Int = 30,
    val completedSets: Int = 0,
    val totalVolumeKg: Double = 0.0,
    val perceivedExertion: Int = 7,
    val postpartumFilterUsed: Boolean = false,
    val abdominalComfortStatus: String = AbdominalComfortStatus.NOT_APPLICABLE.name,
    val sessionNotes: String = "",
    val exerciseLogs: List<ExerciseLogEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val comfortEnum: AbdominalComfortStatus get() = AbdominalComfortStatus.fromRaw(abdominalComfortStatus)
}
