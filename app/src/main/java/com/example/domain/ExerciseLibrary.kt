package com.example.domain

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer

enum class MovementPattern {
    PUSH_HORIZONTAL, PUSH_VERTICAL, PULL_HORIZONTAL, PULL_VERTICAL,
    SQUAT, LUNGE, HINGE, GLUTE, KNEE_EXTENSION, KNEE_FLEXION,
    HIP_ABDUCTION, HIP_ADDUCTION, CALF, BICEPS, TRICEPS,
    SHOULDER_RAISE, REAR_DELT, TRAPS, CORE_STABILITY, CORE_FLEXION,
    CARRY, CARDIO, MOBILITY;

    companion object {
        fun fromRaw(raw: String?): MovementPattern? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

enum class ExerciseRole { COMPOUND, ACCESSORY, CORE, CARDIO, WARMUP }

enum class PostpartumSafety { SAFE, CAUTION, BLOCKED }

/** O que existe de mídia para o exercício na fonte de vídeos. */
enum class ExerciseMedia { VIDEO, IMAGE, NONE }

data class LibraryExercise(
    val id: String,
    val name: String,
    /** Cada item é um id do catálogo; "a|b" quer dizer que qualquer um dos dois serve. */
    val equipment: List<String>,
    val setup: String,
    val primary: List<String>,
    val secondary: List<String>,
    val pattern: MovementPattern,
    val role: ExerciseRole,
    val minLevel: FitnessLevel,
    val postpartum: PostpartumSafety,
    val postpartumNote: String,
    val steps: List<String>,
    val posture: List<String>,
    val avoid: List<String>,
    val cue: String,
    val breathing: String,
    val baseLoadKg: Double,
    val loadStepKg: Double,
    val timedSeconds: Int,
    val perSide: Boolean,
    val media: ExerciseMedia
) {
    /** Verdadeiro quando todos os aparelhos exigidos estão marcados na academia. */
    fun isAvailableWith(selectedEquipment: Set<String>): Boolean =
        equipment.all { requirement ->
            requirement.split('|').any { it.trim() in selectedEquipment }
        }

    /** Aparelho que representa o exercício (para a foto do equipamento). */
    fun mainEquipmentKey(selectedEquipment: Set<String>): String {
        val first = equipment.firstOrNull() ?: return "bodyweight"
        val options = first.split('|').map { it.trim() }
        return options.firstOrNull { it in selectedEquipment } ?: options.first()
    }

    fun allowedFor(profile: StudentProfile): Boolean {
        if (minLevel.ordinal > profile.levelEnum.ordinal) return false
        if (!profile.postpartumFilterEnabled) return true
        return when (postpartum) {
            PostpartumSafety.SAFE -> true
            PostpartumSafety.CAUTION -> profile.protectionEnum == DiastasisProtectionLevel.PREVENTIVE ||
                profile.protectionEnum == DiastasisProtectionLevel.NONE
            PostpartumSafety.BLOCKED -> false
        }
    }
}

object ExerciseLibrary {
    private const val ASSET_NAME = "exercises.json"

    @Volatile
    private var cache: List<LibraryExercise>? = null

    fun all(context: Context): List<LibraryExercise> {
        cache?.let { return it }
        return synchronized(this) {
            cache ?: runCatching {
                context.applicationContext.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { reader ->
                    parse(reader.readText())
                }
            }.getOrDefault(emptyList()).also { cache = it }
        }
    }

    fun byId(context: Context, id: String): LibraryExercise? =
        if (id.isBlank()) null else all(context).firstOrNull { it.id == id }

    /**
     * Treinos antigos (gerados pela IA) não têm id de biblioteca. Tenta achar o exercício
     * equivalente pelo nome para que eles também ganhem vídeo.
     */
    fun matchByName(context: Context, name: String): LibraryExercise? {
        val wanted = normalize(name)
        if (wanted.isBlank()) return null
        val items = all(context)
        items.firstOrNull { normalize(it.name) == wanted }?.let { return it }
        val wantedTokens = wanted.split(' ').filter { it.length > 2 }.toSet()
        if (wantedTokens.isEmpty()) return null
        return items
            .map { item ->
                val tokens = normalize(item.name).split(' ').filter { it.length > 2 }.toSet()
                val common = tokens.intersect(wantedTokens).size
                item to if (tokens.isEmpty()) 0.0 else common.toDouble() / maxOf(tokens.size, wantedTokens.size)
            }
            .filter { it.second >= 0.6 }
            .maxByOrNull { it.second }
            ?.first
    }

    fun resolve(context: Context, exercise: ExerciseInstruction): LibraryExercise? =
        byId(context, exercise.libraryId) ?: matchByName(context, exercise.name)

    fun parse(json: String): List<LibraryExercise> {
        val array = JSONArray(json)
        val result = ArrayList<LibraryExercise>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            parseOne(obj)?.let(result::add)
        }
        return result
    }

    private fun parseOne(obj: JSONObject): LibraryExercise? {
        val id = obj.optString("id").trim()
        val pattern = MovementPattern.fromRaw(obj.optString("pattern")) ?: return null
        if (id.isEmpty()) return null
        return LibraryExercise(
            id = id,
            name = obj.optString("name").trim(),
            equipment = obj.strings("equipment"),
            setup = obj.optString("setup").trim(),
            primary = obj.strings("primary"),
            secondary = obj.strings("secondary"),
            pattern = pattern,
            role = enumOr(obj.optString("role"), ExerciseRole.ACCESSORY),
            minLevel = enumOr(obj.optString("minLevel"), FitnessLevel.BEGINNER),
            postpartum = enumOr(obj.optString("postpartum"), PostpartumSafety.CAUTION),
            postpartumNote = obj.optString("postpartumNote").trim(),
            steps = obj.strings("steps"),
            posture = obj.strings("posture"),
            avoid = obj.strings("avoid"),
            cue = obj.optString("cue").trim(),
            breathing = obj.optString("breathing").trim(),
            baseLoadKg = obj.optDouble("baseLoadKg", 0.0),
            loadStepKg = obj.optDouble("loadStepKg", 0.0),
            timedSeconds = obj.optInt("timedSeconds", 0),
            perSide = obj.optBoolean("perSide", false),
            media = enumOr(obj.optString("media"), ExerciseMedia.NONE)
        )
    }

    private fun JSONObject.strings(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            arr.optString(idx)?.trim()?.takeIf { it.isNotEmpty() }
        }
    }

    private inline fun <reified T : Enum<T>> enumOr(raw: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback

    private fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
