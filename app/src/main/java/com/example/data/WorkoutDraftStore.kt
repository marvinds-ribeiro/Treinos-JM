package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Série marcada durante o treino. */
data class SetProgress(
    val setNumber: Int,
    val completed: Boolean = false,
    val loadKg: Double = 0.0,
    val repsDone: Int = 12
)

data class WorkoutDraft(
    /** Chave: "<id do treino>:<id do exercício>". */
    val sets: Map<String, List<SetProgress>> = emptyMap(),
    /** Chave: id do treino. Valor: início em milissegundos. */
    val startedAt: Map<String, Long> = emptyMap()
)

/**
 * Guarda no aparelho o treino em andamento (séries marcadas e cargas), para que nada se perca
 * se o Android fechar o app no meio do treino. Também lembra o último perfil usado neste celular.
 */
class WorkoutDraftStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("workout_draft", Context.MODE_PRIVATE)

    fun load(): WorkoutDraft = runCatching {
        val root = JSONObject(prefs.getString(KEY_DRAFT, null) ?: return WorkoutDraft())
        val setsNode = root.optJSONObject("sets") ?: JSONObject()
        val sets = HashMap<String, List<SetProgress>>()
        setsNode.keys().forEach { key ->
            val arr = setsNode.optJSONArray(key) ?: return@forEach
            sets[key] = (0 until arr.length()).mapNotNull { idx ->
                val item = arr.optJSONObject(idx) ?: return@mapNotNull null
                SetProgress(
                    setNumber = item.optInt("n", idx + 1),
                    completed = item.optBoolean("done", false),
                    loadKg = item.optDouble("kg", 0.0),
                    repsDone = item.optInt("reps", 12)
                )
            }
        }
        val startedNode = root.optJSONObject("startedAt") ?: JSONObject()
        val started = HashMap<String, Long>()
        startedNode.keys().forEach { key -> started[key] = startedNode.optLong(key, 0L) }
        WorkoutDraft(sets, started)
    }.getOrDefault(WorkoutDraft())

    fun save(draft: WorkoutDraft) {
        val setsNode = JSONObject()
        draft.sets.forEach { (key, list) ->
            setsNode.put(key, JSONArray(list.map { set ->
                JSONObject()
                    .put("n", set.setNumber)
                    .put("done", set.completed)
                    .put("kg", set.loadKg)
                    .put("reps", set.repsDone)
            }))
        }
        val startedNode = JSONObject()
        draft.startedAt.forEach { (key, value) -> startedNode.put(key, value) }
        prefs.edit()
            .putString(KEY_DRAFT, JSONObject().put("sets", setsNode).put("startedAt", startedNode).toString())
            .apply()
    }

    var lastProfileId: String?
        get() = prefs.getString(KEY_PROFILE, null)
        set(value) {
            prefs.edit().putString(KEY_PROFILE, value).apply()
        }

    private companion object {
        const val KEY_DRAFT = "draft_json"
        const val KEY_PROFILE = "last_profile_id"
    }
}
