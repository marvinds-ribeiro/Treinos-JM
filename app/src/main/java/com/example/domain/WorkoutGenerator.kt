package com.example.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

enum class WorkoutFocus(val labelPt: String, val detailPt: String) {
    FULL_BODY("Corpo todo", "Pernas, costas, peito e core"),
    UPPER("Superiores", "Peito, costas, ombros e braços"),
    LOWER("Pernas e glúteos", "Quadríceps, posterior e glúteos"),
    BACK_POSTURE("Costas e postura", "Dorsal, ombros e estabilidade"),
    CORE("Core e respiração", "Core profundo, glúteos e equilíbrio"),
    CARDIO_STRENGTH("Cardio e força", "Aeróbico com circuito leve");

    companion object {
        fun fromLabel(label: String?): WorkoutFocus? =
            entries.firstOrNull { it.labelPt.equals(label?.trim(), ignoreCase = true) }
    }
}

data class GeneratorInput(
    val profile: StudentProfile,
    val equipment: GymEquipmentConfig,
    val focus: WorkoutFocus,
    val durationMinutes: Int,
    val intensity: WorkoutIntensity,
    /** Exercícios do último treino deste perfil: evitados para variar. */
    val recentLibraryIds: Set<String> = emptySet(),
    /** Última carga registrada por exercício da biblioteca, em kg. */
    val lastLoads: Map<String, Double> = emptyMap(),
    val dateLabel: String = "",
    val seed: Long = System.nanoTime()
)

/**
 * Monta o treino na hora, no próprio aparelho, a partir da biblioteca embutida.
 * Sem rede e sem IA: o resultado sai em milissegundos e todo exercício tem mídia conhecida.
 */
object WorkoutGenerator {

    private data class Slot(
        val patterns: List<MovementPattern>,
        val preferCompound: Boolean = false
    )

    private fun slot(vararg patterns: MovementPattern, compound: Boolean = false) =
        Slot(patterns.toList(), compound)

    private fun template(focus: WorkoutFocus, postpartum: Boolean): List<Slot> = when (focus) {
        WorkoutFocus.FULL_BODY -> listOf(
            slot(MovementPattern.SQUAT, MovementPattern.LUNGE, compound = true),
            slot(MovementPattern.PULL_VERTICAL, MovementPattern.PULL_HORIZONTAL, compound = true),
            slot(MovementPattern.PUSH_HORIZONTAL, MovementPattern.PUSH_VERTICAL, compound = true),
            slot(MovementPattern.HINGE, MovementPattern.GLUTE, compound = true),
            slot(MovementPattern.CORE_STABILITY),
            slot(MovementPattern.SHOULDER_RAISE, MovementPattern.REAR_DELT, MovementPattern.BICEPS, MovementPattern.TRICEPS),
            slot(MovementPattern.KNEE_FLEXION, MovementPattern.KNEE_EXTENSION, MovementPattern.HIP_ABDUCTION),
            slot(MovementPattern.PULL_HORIZONTAL, MovementPattern.PUSH_VERTICAL)
        )

        WorkoutFocus.UPPER -> listOf(
            slot(MovementPattern.PUSH_HORIZONTAL, compound = true),
            slot(MovementPattern.PULL_VERTICAL, compound = true),
            slot(MovementPattern.PUSH_VERTICAL, compound = true),
            slot(MovementPattern.PULL_HORIZONTAL, compound = true),
            slot(MovementPattern.BICEPS),
            slot(MovementPattern.TRICEPS),
            slot(MovementPattern.SHOULDER_RAISE),
            slot(MovementPattern.REAR_DELT, MovementPattern.TRAPS)
        )

        WorkoutFocus.LOWER -> listOf(
            slot(MovementPattern.SQUAT, compound = true),
            slot(MovementPattern.HINGE, MovementPattern.GLUTE, compound = true),
            slot(MovementPattern.LUNGE, MovementPattern.SQUAT, compound = true),
            slot(MovementPattern.KNEE_FLEXION),
            slot(MovementPattern.HIP_ABDUCTION, MovementPattern.GLUTE),
            slot(MovementPattern.KNEE_EXTENSION),
            slot(MovementPattern.CALF),
            slot(MovementPattern.HIP_ADDUCTION, MovementPattern.GLUTE)
        )

        WorkoutFocus.BACK_POSTURE -> listOf(
            slot(MovementPattern.PULL_VERTICAL, compound = true),
            slot(MovementPattern.PULL_HORIZONTAL, compound = true),
            slot(MovementPattern.REAR_DELT),
            slot(MovementPattern.CORE_STABILITY),
            slot(MovementPattern.PUSH_VERTICAL, MovementPattern.SHOULDER_RAISE),
            slot(MovementPattern.PULL_HORIZONTAL, MovementPattern.TRAPS),
            slot(MovementPattern.BICEPS),
            slot(MovementPattern.GLUTE, MovementPattern.HINGE)
        )

        WorkoutFocus.CORE -> if (postpartum) {
            listOf(
                slot(MovementPattern.CORE_STABILITY, MovementPattern.MOBILITY),
                slot(MovementPattern.GLUTE),
                slot(MovementPattern.CORE_STABILITY),
                slot(MovementPattern.HIP_ABDUCTION),
                slot(MovementPattern.PULL_HORIZONTAL, MovementPattern.PULL_VERTICAL),
                slot(MovementPattern.CORE_STABILITY, MovementPattern.CARRY),
                slot(MovementPattern.SQUAT),
                slot(MovementPattern.GLUTE, MovementPattern.HIP_ADDUCTION)
            )
        } else {
            listOf(
                slot(MovementPattern.CORE_STABILITY),
                slot(MovementPattern.CORE_FLEXION, MovementPattern.CORE_STABILITY),
                slot(MovementPattern.GLUTE, MovementPattern.HINGE),
                slot(MovementPattern.CORE_STABILITY, MovementPattern.CARRY),
                slot(MovementPattern.HIP_ABDUCTION, MovementPattern.GLUTE),
                slot(MovementPattern.CORE_FLEXION, MovementPattern.CORE_STABILITY),
                slot(MovementPattern.PULL_HORIZONTAL),
                slot(MovementPattern.SQUAT)
            )
        }

        WorkoutFocus.CARDIO_STRENGTH -> listOf(
            slot(MovementPattern.SQUAT, MovementPattern.LUNGE, compound = true),
            slot(MovementPattern.PULL_HORIZONTAL, MovementPattern.PULL_VERTICAL, compound = true),
            slot(MovementPattern.PUSH_HORIZONTAL, MovementPattern.PUSH_VERTICAL, compound = true),
            slot(MovementPattern.GLUTE, MovementPattern.HINGE),
            slot(MovementPattern.CORE_STABILITY),
            slot(MovementPattern.SHOULDER_RAISE, MovementPattern.BICEPS, MovementPattern.TRICEPS)
        )
    }

    /** Aparelhos marcados, mais os aparelhos personalizados que equivalem a um item do catálogo. */
    fun selectedEquipment(config: GymEquipmentConfig): Set<String> {
        val inferred = config.customEquipment.mapNotNull { custom ->
            val type = GymEquipmentCatalog.vectorTypeForCustom(custom)
            GymEquipmentCatalog.items.firstOrNull { it.vectorType == type }?.id
        }
        return (config.selectedIds + inferred).toSet()
    }

    fun generate(library: List<LibraryExercise>, input: GeneratorInput): WorkoutPlan {
        val profile = input.profile
        val postpartum = profile.postpartumFilterEnabled
        val selected = selectedEquipment(input.equipment)
        val rng = Random(input.seed)
        val duration = input.durationMinutes.coerceIn(15, 120)

        val available = library.filter { it.isAvailableWith(selected) && it.allowedFor(profile) }
        val mains = available.filter { it.role != ExerciseRole.WARMUP && it.role != ExerciseRole.CARDIO }
        val cardio = available.filter { it.role == ExerciseRole.CARDIO }
        val warmups = available.filter { it.role == ExerciseRole.WARMUP }

        val result = ArrayList<ExerciseInstruction>()
        val usedIds = HashSet<String>()
        var minutesLeft = duration

        // 1) Aquecimento
        val breathing = warmups.firstOrNull { it.id == "diaphragmatic-breathing" }
        if (postpartum && breathing != null) {
            result += toInstruction(breathing, input, selected, phase = "WARMUP", overrideSets = 2, overrideSeconds = 60)
            usedIds += breathing.id
            minutesLeft -= 3
        } else {
            val warm = cardio.shuffled(rng).maxByOrNull { mediaBonus(it) }
            if (warm != null && input.focus != WorkoutFocus.CARDIO_STRENGTH) {
                result += toInstruction(warm, input, selected, phase = "WARMUP", overrideSets = 1, overrideSeconds = 300)
                usedIds += warm.id
                minutesLeft -= 5
            } else if (warm == null) {
                warmups.shuffled(rng).firstOrNull()?.let { w ->
                    result += toInstruction(w, input, selected, phase = "WARMUP", overrideSets = 2)
                    usedIds += w.id
                    minutesLeft -= 3
                }
            }
        }

        // 2) Bloco aeróbico (só no foco de cardio)
        if (input.focus == WorkoutFocus.CARDIO_STRENGTH) {
            val block = cardio.shuffled(rng).maxByOrNull { mediaBonus(it) }
            if (block != null) {
                val cardioMinutes = when {
                    duration >= 50 -> 20
                    duration >= 40 -> 15
                    duration >= 30 -> 12
                    else -> 8
                }
                result += toInstruction(block, input, selected, phase = "MAIN", overrideSets = 1, overrideSeconds = cardioMinutes * 60)
                usedIds += block.id
                minutesLeft -= cardioMinutes
            }
        }

        // 3) Bloco principal
        val perExerciseMinutes = when (profile.goalEnum) {
            TrainingGoal.HYPERTROPHY -> 7.5
            TrainingGoal.FAT_LOSS_CONDITIONING -> 5.5
            else -> 6.5
        }
        val mainCount = (minutesLeft / perExerciseMinutes).roundToInt().coerceIn(2, 9)
        val slots = template(input.focus, postpartum)
        val focusPatterns = slots.flatMap { it.patterns }.toSet()
        val equipmentUse = HashMap<String, Int>()
        val chosen = ArrayList<LibraryExercise>()

        for (index in 0 until mainCount) {
            val slot = slots[index % slots.size]
            val free = mains.filter { it.id !in usedIds }
            val candidates = free.filter { it.pattern in slot.patterns }
                .ifEmpty { free.filter { it.pattern in focusPatterns } }
                .ifEmpty { free }
            val pick = candidates.maxByOrNull { candidate ->
                score(candidate, slot, input, selected, equipmentUse, rng)
            } ?: break
            chosen += pick
            usedIds += pick.id
            val key = pick.mainEquipmentKey(selected)
            equipmentUse[key] = (equipmentUse[key] ?: 0) + 1
        }

        // Multiarticulares primeiro, isolados depois, core por último.
        val ordered = chosen.withIndex().sortedWith(
            compareBy({ roleOrder(it.value.role) }, { it.index })
        ).map { it.value }
        ordered.forEach { result += toInstruction(it, input, selected, phase = "MAIN") }

        if (result.isEmpty()) {
            throw IllegalStateException(
                "Nenhum exercício combina com os aparelhos marcados. Abra a aba Academia e marque o que existe no seu espaço."
            )
        }

        val title = if (input.dateLabel.isBlank()) input.focus.labelPt else "${input.focus.labelPt} · ${input.dateLabel}"
        return WorkoutPlan(
            profileId = profile.id,
            profileName = profile.name.ifBlank { "Aluno" },
            profileSex = profile.sexEnum.name,
            postpartumSafeApplied = postpartum,
            title = title,
            focus = input.focus.labelPt,
            durationMinutes = duration,
            intensity = input.intensity.name,
            safetySummary = if (postpartum) {
                "Montado com a proteção pós-parto: sem abdominais tradicionais, pranchas no chão, impacto ou carga que peça prender o ar."
            } else {
                "Montado para ${profile.goalEnum.labelPt.lowercase()} com os aparelhos marcados na sua academia."
            },
            blockedPatterns = if (postpartum) DiastasisSafetyEngine.blockedRules.map { it.title } else emptyList(),
            exercises = result
        )
    }

    /** Opções para trocar um exercício: mesmo movimento ou mesmo músculo, com o que há na academia. */
    fun alternatives(
        library: List<LibraryExercise>,
        current: ExerciseInstruction,
        usedLibraryIds: Set<String>,
        profile: StudentProfile,
        equipment: GymEquipmentConfig,
        limit: Int = 6
    ): List<LibraryExercise> {
        val selected = selectedEquipment(equipment)
        val currentLib = library.firstOrNull { it.id == current.libraryId }
        val pattern = currentLib?.pattern ?: MovementPattern.fromRaw(current.movementPattern)
        val primary = current.primaryMuscles.toSet()
        val wantsCardio = currentLib?.role == ExerciseRole.CARDIO
        val wantsWarmup = currentLib?.role == ExerciseRole.WARMUP
        val currentEquipment = currentLib?.mainEquipmentKey(selected)

        return library.asSequence()
            .filter { it.id != current.libraryId && it.id !in usedLibraryIds }
            .filter { it.isAvailableWith(selected) && it.allowedFor(profile) }
            .filter { candidate ->
                when {
                    wantsCardio -> candidate.role == ExerciseRole.CARDIO
                    wantsWarmup -> candidate.role == ExerciseRole.WARMUP || candidate.role == ExerciseRole.CORE
                    else -> candidate.role != ExerciseRole.CARDIO && candidate.role != ExerciseRole.WARMUP
                }
            }
            .map { candidate ->
                var points = 0.0
                if (pattern != null && candidate.pattern == pattern) points += 3.0
                points += candidate.primary.count { it in primary } * 2.0
                points += candidate.secondary.count { it in primary } * 0.5
                points += mediaBonus(candidate) * 0.4
                if (candidate.mainEquipmentKey(selected) != currentEquipment) points += 0.3
                candidate to points
            }
            .filter { it.second >= if (wantsCardio || wantsWarmup) 0.0 else 2.0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
            .toList()
    }

    /** Converte um exercício da biblioteca na ficha que o treino guarda, mantendo a posição do atual. */
    fun replacement(
        candidate: LibraryExercise,
        current: ExerciseInstruction,
        profile: StudentProfile,
        equipment: GymEquipmentConfig,
        intensity: WorkoutIntensity,
        lastLoads: Map<String, Double>
    ): ExerciseInstruction {
        val input = GeneratorInput(
            profile = profile,
            equipment = equipment,
            focus = WorkoutFocus.FULL_BODY,
            durationMinutes = 40,
            intensity = intensity,
            lastLoads = lastLoads
        )
        val warmupCardio = current.isWarmup && candidate.role == ExerciseRole.CARDIO
        return toInstruction(
            lib = candidate,
            input = input,
            selected = selectedEquipment(equipment),
            phase = current.phase,
            overrideSets = if (current.isWarmup) current.sets else null,
            overrideSeconds = if (warmupCardio) 300 else null
        ).copy(exerciseId = current.exerciseId.ifBlank { newExerciseId() })
    }

    private fun roleOrder(role: ExerciseRole): Int = when (role) {
        ExerciseRole.COMPOUND -> 0
        ExerciseRole.ACCESSORY -> 1
        ExerciseRole.CORE -> 2
        else -> 3
    }

    private fun mediaBonus(lib: LibraryExercise): Double = when (lib.media) {
        ExerciseMedia.VIDEO -> 1.5
        ExerciseMedia.IMAGE -> 0.6
        ExerciseMedia.NONE -> 0.0
    }

    private fun score(
        lib: LibraryExercise,
        slot: Slot,
        input: GeneratorInput,
        selected: Set<String>,
        equipmentUse: Map<String, Int>,
        rng: Random
    ): Double {
        val profile = input.profile
        var points = rng.nextDouble() * 2.2
        points += mediaBonus(lib)
        if (slot.preferCompound && lib.role == ExerciseRole.COMPOUND) points += 2.0
        if (lib.pattern == slot.patterns.first()) points += 0.6
        if (lib.id in input.recentLibraryIds) points -= 2.5
        points -= 0.9 * (equipmentUse[lib.mainEquipmentKey(selected)] ?: 0)
        if (profile.postpartumFilterEnabled && lib.postpartum == PostpartumSafety.SAFE) points += 1.2
        if (profile.levelEnum == FitnessLevel.BEGINNER && lib.perSide) points -= 0.4
        // Quem já treina precisa de carga: exercício sem peso só entra se não houver opção.
        val unloadedStrength = lib.baseLoadKg <= 0.0 && lib.role != ExerciseRole.CORE
        if (unloadedStrength && profile.levelEnum != FitnessLevel.BEGINNER && !profile.postpartumFilterEnabled) {
            points -= 2.4
        }
        when (profile.goalEnum) {
            TrainingGoal.HYPERTROPHY -> if (lib.baseLoadKg > 0.0) points += 1.0
            TrainingGoal.POSTURE_MOBILITY -> if (lib.pattern == MovementPattern.REAR_DELT ||
                lib.pattern == MovementPattern.PULL_HORIZONTAL || lib.pattern == MovementPattern.CORE_STABILITY
            ) points += 0.7
            TrainingGoal.FAT_LOSS_CONDITIONING -> if (lib.role == ExerciseRole.COMPOUND) points += 0.5
            else -> Unit
        }
        return points
    }

    private data class Prescription(val sets: Int, val reps: String, val restSeconds: Int)

    private fun prescribe(lib: LibraryExercise, input: GeneratorInput): Prescription {
        val profile = input.profile
        val goal = if (profile.postpartumFilterEnabled) TrainingGoal.POSTPARTUM_RECOVERY else profile.goalEnum
        val compound = lib.role == ExerciseRole.COMPOUND
        var sets: Int
        val reps: String
        var rest: Int
        when (goal) {
            TrainingGoal.HYPERTROPHY -> {
                sets = 3; reps = if (compound) "8–12" else "10–15"; rest = if (compound) 90 else 60
            }
            TrainingGoal.STRENGTH_TONING -> {
                sets = 3; reps = if (compound) "10–12" else "12–15"; rest = if (compound) 60 else 45
            }
            TrainingGoal.FAT_LOSS_CONDITIONING -> {
                sets = 3; reps = "12–15"; rest = 40
            }
            TrainingGoal.POSTURE_MOBILITY -> {
                sets = 3; reps = "12–15"; rest = 45
            }
            TrainingGoal.POSTPARTUM_RECOVERY -> {
                sets = if (compound) 3 else 2; reps = "10–12"; rest = 60
            }
        }
        if (lib.role == ExerciseRole.CORE) {
            sets = min(sets, 3); rest = min(rest, 45)
        }
        when (input.intensity) {
            WorkoutIntensity.LIGHT -> sets = max(2, sets - 1)
            WorkoutIntensity.CHALLENGING -> if (compound && profile.levelEnum != FitnessLevel.BEGINNER) {
                sets = min(4, sets + 1); rest += 15
            }
            WorkoutIntensity.MODERATE -> Unit
        }
        if (profile.levelEnum == FitnessLevel.BEGINNER) sets = min(sets, 3)
        return Prescription(sets, reps, rest)
    }

    private fun startLoad(lib: LibraryExercise, input: GeneratorInput, selected: Set<String>): Double {
        if (lib.baseLoadKg <= 0.0 || lib.loadStepKg <= 0.0) return 0.0
        input.lastLoads[lib.id]?.takeIf { it > 0.0 }?.let { return it }
        val profile = input.profile
        val lower = lib.pattern in setOf(
            MovementPattern.SQUAT, MovementPattern.LUNGE, MovementPattern.HINGE, MovementPattern.GLUTE,
            MovementPattern.KNEE_EXTENSION, MovementPattern.KNEE_FLEXION, MovementPattern.HIP_ABDUCTION,
            MovementPattern.HIP_ADDUCTION, MovementPattern.CALF
        )
        val sexFactor = when {
            profile.sexEnum == BiologicalSex.FEMALE -> 1.0
            lower -> 1.5
            else -> 1.8
        }
        val levelFactor = when (profile.levelEnum) {
            FitnessLevel.BEGINNER -> 1.0
            FitnessLevel.INTERMEDIATE -> 1.4
            FitnessLevel.ADVANCED -> 1.8
        }
        val intensityFactor = when (input.intensity) {
            WorkoutIntensity.LIGHT -> 0.85
            WorkoutIntensity.MODERATE -> 1.0
            WorkoutIntensity.CHALLENGING -> 1.1
        }
        val postpartumFactor = if (profile.postpartumFilterEnabled) 0.8 else 1.0
        val raw = lib.baseLoadKg * sexFactor * levelFactor * intensityFactor * postpartumFactor
        val step = lib.loadStepKg
        var kg = max(step, (raw / step).roundToInt() * step)
        val usesDumbbells = lib.mainEquipmentKey(selected) == "dumbbells"
        if (usesDumbbells && input.equipment.maxDumbbellKg > 0) {
            kg = min(kg, input.equipment.maxDumbbellKg.toDouble())
        }
        return kg
    }

    private fun toInstruction(
        lib: LibraryExercise,
        input: GeneratorInput,
        selected: Set<String>,
        phase: String,
        overrideSets: Int? = null,
        overrideSeconds: Int? = null
    ): ExerciseInstruction {
        val profile = input.profile
        val plan = prescribe(lib, input)
        val seconds = overrideSeconds ?: lib.timedSeconds
        val timed = seconds > 0
        val cardio = lib.role == ExerciseRole.CARDIO
        val sets = overrideSets ?: if (cardio) 1 else plan.sets
        val reps = when {
            timed && seconds >= 120 -> "${seconds / 60} min"
            timed -> "$seconds s"
            else -> plan.reps
        }
        val kg = if (timed && cardio) 0.0 else startLoad(lib, input, selected)
        val equipmentKey = lib.mainEquipmentKey(selected)
        val loadText = when {
            cardio -> "Ritmo em que dá para conversar"
            kg <= 0.0 -> "Peso do corpo"
            equipmentKey == "dumbbells" -> "${formatKg(kg)} kg em cada mão"
            else -> "${formatKg(kg)} kg"
        }
        val rest = when {
            phase == "WARMUP" -> 20
            cardio -> 30
            else -> plan.restSeconds
        }
        val needsCare = profile.postpartumFilterEnabled && lib.postpartum != PostpartumSafety.SAFE
        return ExerciseInstruction(
            exerciseId = newExerciseId(),
            name = lib.name,
            phase = phase,
            equipmentName = lib.setup,
            equipmentKey = equipmentKey,
            sets = sets.coerceIn(1, 6),
            reps = reps,
            restSeconds = rest.coerceIn(20, 180),
            suggestedLoad = loadText,
            primaryMuscles = lib.primary,
            secondaryMuscles = lib.secondary,
            movementPattern = lib.pattern.name,
            executionSteps = lib.steps,
            postureCues = lib.posture,
            muscleActivationCue = lib.cue,
            breathingCue = lib.breathing,
            mistakesToAvoid = lib.avoid,
            postpartumSafetyNote = if (profile.postpartumFilterEnabled) lib.postpartumNote else "",
            safetyVerified = !needsCare,
            libraryId = lib.id,
            timedSeconds = if (timed) seconds else 0,
            perSide = lib.perSide,
            loadStepKg = if (kg > 0.0) lib.loadStepKg else 0.0
        )
    }

    fun formatKg(kg: Double): String =
        if (kg % 1.0 == 0.0) kg.toInt().toString() else "%.1f".format(kg).replace('.', ',')

    private val idAlphabet = "abcdefghijklmnopqrstuvwxyz0123456789"

    private fun newExerciseId(): String =
        "ex_" + (1..8).map { idAlphabet[Random.nextInt(idAlphabet.length)] }.joinToString("")
}
