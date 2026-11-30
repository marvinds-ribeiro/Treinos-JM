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
    POSTPARTUM_RECOVERY("Recuperação Pós-Parto Segura"),
    STRENGTH_TONING("Força e Tonificação"),
    HYPERTROPHY("Hipertrofia Muscular"),
    FAT_LOSS_CONDITIONING("Condicionamento e Gasto Calórico"),
    POSTURE_MOBILITY("Postura, Lombar e Mobilidade");

    companion object {
        fun fromRaw(raw: String?): TrainingGoal =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STRENGTH_TONING
    }
}

enum class DeliveryType(val labelPt: String) {
    NONE("Não se aplica"),
    CESAREAN("Parto Cesárea"),
    VAGINAL("Parto Normal");

    companion object {
        fun fromRaw(raw: String?): DeliveryType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class DiastasisProtectionLevel(val labelPt: String, val summaryPt: String) {
    NONE("Desativado", "Sem restrição abdominal pós-gestacional."),
    PREVENTIVE(
        "Preventivo",
        "Evita sobrecarga abdominal e prioriza controle respiratório na linha alba."
    ),
    ACTIVE_RECOVERY(
        "Recuperação Ativa",
        "Bloqueia flexões de tronco e pranchas frontais; foca em transverso e postura neutra."
    ),
    STRICT_PROTECTIVE(
        "Proteção Máxima Pós-Cesárea",
        "Escudo rígido anti-diástase: zero pressão intra-abdominal alta, zero Valsalva, foco em polias e apoio seguro."
    );

    companion object {
        fun fromRaw(raw: String?): DiastasisProtectionLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class WorkoutIntensity(val labelPt: String) {
    LIGHT("Leve / Restaurativo"),
    MODERATE("Moderado / Seguro"),
    CHALLENGING("Intenso / Desafiador");

    companion object {
        fun fromRaw(raw: String?): WorkoutIntensity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MODERATE
    }
}

enum class AbdominalComfortStatus(val labelPt: String) {
    NOT_APPLICABLE("Não aplicável"),
    COMFORTABLE("Confortável — sem estufamento ou dor"),
    MILD_TENSION("Tensão leve controlada"),
    CONING_NOTICED("Notei estufamento/cone na linha alba");

    companion object {
        fun fromRaw(raw: String?): AbdominalComfortStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMFORTABLE
    }
}

enum class MuscleGroupId(
    val id: String,
    val labelPt: String,
    val isPosteriorPrimary: Boolean
) {
    CHEST("chest", "Peitoral", false),
    FRONT_DELTS("front_delts", "Deltoide Anterior", false),
    SIDE_DELTS("side_delts", "Deltoide Lateral", false),
    REAR_DELTS("rear_delts", "Deltoide Posterior", true),
    BICEPS("biceps", "Bíceps", false),
    TRICEPS("triceps", "Tríceps", true),
    FOREARMS("forearms", "Antebraços", false),
    UPPER_BACK("upper_back", "Trapézio Superior", true),
    LATS("lats", "Grande Dorsal", true),
    MID_BACK("mid_back", "Romboides e Meio das Costas", true),
    LOWER_BACK("lower_back", "Lombar / Eretores", true),
    TRANSVERSE_ABDOMINIS("transverse_abdominis", "Transverso do Abdômen (Core Profundo)", false),
    OBLIQUES("obliques", "Oblíquos", false),
    GLUTES("glutes", "Glúteos", true),
    QUADS("quads", "Quadríceps", false),
    HAMSTRINGS("hamstrings", "Posterior de Coxa", true),
    ADDUCTORS("adductors", "Adutores de Coxa", false),
    CALVES("calves", "Panturrilhas", true);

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
    val gymNotes: String = "Estação multifuncional de 4 torres estilo Athletic Dinamic, halteres e esteira.",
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
    val safetyVerified: Boolean = true
) {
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
        "safetyVerified" to safetyVerified
    )

    companion object {
        @Suppress("UNCHECKED_CAST")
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
                safetyVerified = (raw["safetyVerified"] as? Boolean) ?: true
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
}

@Keep
@IgnoreExtraProperties
data class ExerciseLogEntry(
    val exerciseName: String = "",
    val completedSets: Int = 0,
    val maxLoadKg: Double = 0.0
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "exerciseName" to exerciseName,
        "completedSets" to completedSets,
        "maxLoadKg" to maxLoadKg
    )

    companion object {
        fun fromRawMap(raw: Map<String, Any?>): ExerciseLogEntry = ExerciseLogEntry(
            exerciseName = raw["exerciseName"]?.toString().orEmpty(),
            completedSets = (raw["completedSets"] as? Number)?.toInt() ?: 0,
            maxLoadKg = (raw["maxLoadKg"] as? Number)?.toDouble() ?: 0.0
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
