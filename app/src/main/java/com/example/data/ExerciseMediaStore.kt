package com.example.data

import android.content.Context
import android.util.Log
import com.example.domain.ExerciseMedia
import com.example.domain.LibraryExercise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "ExerciseMediaStore"

/**
 * Demonstrações dos exercícios (vídeo curto em loop ou imagem).
 *
 * Os arquivos NÃO fazem parte do app nem do repositório: cada celular busca a mídia na
 * fonte abaixo quando o exercício aparece e guarda uma cópia local para funcionar sem
 * internet na academia. Para usar um pacote próprio (por exemplo, animações licenciadas),
 * basta trocar MEDIA_BASE_URL ou colocar os arquivos em assets/exercise_media/<id>.mp4.
 */
object ExerciseMediaStore {

    const val MEDIA_BASE_URL = "https://www.repcountapp.com"
    private const val BUNDLED_DIR = "exercise_media"

    private val locks = ConcurrentHashMap<String, Mutex>()
    private val failedThisSession = ConcurrentHashMap.newKeySet<String>()

    sealed interface Source {
        data class LocalFile(val file: File) : Source
        data class Asset(val path: String) : Source
    }

    data class Resolved(val video: Source? = null, val image: Source? = null)

    private fun dir(context: Context): File =
        File(context.applicationContext.filesDir, "exercise_media").apply { mkdirs() }

    private fun videoFile(context: Context, id: String) = File(dir(context), "$id.mp4")
    private fun imageFile(context: Context, id: String) = File(dir(context), "$id.jpg")

    private fun bundled(context: Context, name: String): Source.Asset? =
        runCatching {
            val names = context.applicationContext.assets.list(BUNDLED_DIR).orEmpty()
            if (name in names) Source.Asset("$BUNDLED_DIR/$name") else null
        }.getOrNull()

    /** O que já está disponível sem rede. */
    fun local(context: Context, id: String): Resolved {
        if (id.isBlank()) return Resolved()
        val video = bundled(context, "$id.mp4")
            ?: videoFile(context, id).takeIf { it.length() > 0 }?.let { Source.LocalFile(it) }
        val image = bundled(context, "$id.jpg")
            ?: imageFile(context, id).takeIf { it.length() > 0 }?.let { Source.LocalFile(it) }
        return Resolved(video, image)
    }

    /** Garante a mídia do exercício: usa a cópia local ou baixa agora. */
    suspend fun ensure(context: Context, exercise: LibraryExercise): Resolved {
        val existing = local(context, exercise.id)
        return when (exercise.media) {
            ExerciseMedia.VIDEO -> {
                if (existing.video != null) return existing
                val file = download(context, exercise.id, "mp4", "/videos/exercises/${exercise.id}.mp4")
                if (file != null) Resolved(video = Source.LocalFile(file), image = existing.image)
                else ensureImage(context, exercise.id, existing)
            }
            ExerciseMedia.IMAGE -> ensureImage(context, exercise.id, existing)
            ExerciseMedia.NONE -> existing
        }
    }

    private suspend fun ensureImage(context: Context, id: String, existing: Resolved): Resolved {
        if (existing.image != null) return existing
        val file = download(context, id, "jpg", "/images/exercises/$id.jpg")
        return if (file != null) existing.copy(image = Source.LocalFile(file)) else existing
    }

    /** Baixa de uma vez a mídia de vários exercícios (ex.: o treino recém-montado). */
    suspend fun prefetch(context: Context, exercises: List<LibraryExercise>, onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }) {
        val pending = exercises.distinctBy { it.id }.filter { it.media != ExerciseMedia.NONE }
        pending.forEachIndexed { index, exercise ->
            ensure(context, exercise)
            onProgress(index + 1, pending.size)
        }
    }

    fun storedCount(context: Context): Int =
        dir(context).listFiles { f -> f.isFile && f.length() > 0 && !f.name.endsWith(".part") }?.size ?: 0

    fun storedBytes(context: Context): Long =
        dir(context).listFiles()?.sumOf { it.length() } ?: 0L

    fun clear(context: Context) {
        dir(context).listFiles()?.forEach { it.delete() }
        failedThisSession.clear()
    }

    /** Desligado nos testes automáticos, que não devem acessar a rede. */
    @Volatile
    var networkEnabled: Boolean = true

    private suspend fun download(context: Context, id: String, ext: String, path: String): File? {
        val key = "$id.$ext"
        if (!networkEnabled || key in failedThisSession) return null
        val target = if (ext == "mp4") videoFile(context, id) else imageFile(context, id)
        val lock = locks.getOrPut(key) { Mutex() }
        return lock.withLock {
            if (target.length() > 0) return@withLock target
            withContext(Dispatchers.IO) {
                val part = File(target.parentFile, target.name + ".part")
                var connection: HttpURLConnection? = null
                try {
                    connection = (URL(MEDIA_BASE_URL + path).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8_000
                        readTimeout = 15_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) TreinosJM")
                    }
                    val code = connection.responseCode
                    if (code != HttpURLConnection.HTTP_OK) {
                        // 404 não muda durante a sessão; erro de rede pode ser tentado de novo depois.
                        if (code == HttpURLConnection.HTTP_NOT_FOUND) failedThisSession.add(key)
                        return@withContext null
                    }
                    connection.inputStream.use { input ->
                        part.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (part.length() < 1024) {
                        part.delete()
                        return@withContext null
                    }
                    if (!part.renameTo(target)) {
                        part.copyTo(target, overwrite = true)
                        part.delete()
                    }
                    target
                } catch (e: Exception) {
                    Log.w(TAG, "Sem mídia para $key agora: ${e.message}")
                    part.delete()
                    null
                } finally {
                    connection?.disconnect()
                }
            }
        }
    }
}
