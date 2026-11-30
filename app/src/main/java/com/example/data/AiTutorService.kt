package com.example.data

import android.content.Context
import android.util.Log
import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.PermissionDeniedException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.OutputConfig
import com.example.domain.CustomEquipmentItem
import com.example.domain.ExerciseInstruction
import com.example.domain.MuscleGroupId
import com.example.domain.StudentProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiTutorService"

enum class AiProvider(val labelPt: String) {
    GOOGLE("Google Gemini"),
    CLAUDE("Claude (Anthropic)")
}

data class AiSettings(
    val provider: AiProvider = AiProvider.GOOGLE,
    val claudeApiKey: String = "",
    val claudeModel: String = AiTutorService.CLAUDE_DEFAULT_MODEL
) {
    val claudeReady: Boolean get() = claudeApiKey.isNotBlank()
    val effectiveProvider: AiProvider
        get() = if (provider == AiProvider.CLAUDE && claudeReady) AiProvider.CLAUDE else AiProvider.GOOGLE
}

/** Preferências da IA. A chave fica só neste aparelho e fora do backup do Android. */
class AiSettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AiSettings = AiSettings(
        provider = runCatching { AiProvider.valueOf(prefs.getString("provider", null) ?: "GOOGLE") }
            .getOrDefault(AiProvider.GOOGLE),
        claudeApiKey = prefs.getString("claude_api_key", "").orEmpty(),
        claudeModel = prefs.getString("claude_model", null) ?: AiTutorService.CLAUDE_DEFAULT_MODEL
    )

    fun save(settings: AiSettings) {
        prefs.edit()
            .putString("provider", settings.provider.name)
            .putString("claude_api_key", settings.claudeApiKey.trim())
            .putString("claude_model", settings.claudeModel)
            .apply()
    }

    companion object {
        const val PREFS_NAME = "ai_settings"
    }
}

/**
 * IA do app: só o tutor de dúvidas e a ficha de aparelhos personalizados.
 * O treino em si não passa por aqui (é montado no aparelho, na hora).
 */
class AiTutorService(private val settings: () -> AiSettings) {

    private val googleAi by lazy { Firebase.ai(backend = GenerativeBackend.googleAI()) }

    // Flash-Lite primeiro: é o modelo de texto mais rápido para respostas curtas.
    private val coachFastModel by lazy {
        googleAi.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig { maxOutputTokens = 600 }
        )
    }

    private val coachBackupModel by lazy {
        googleAi.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                maxOutputTokens = 700
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val equipmentModel by lazy {
        googleAi.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 900
                responseMimeType = "application/json"
            }
        )
    }

    @Volatile
    private var claudeClient: Pair<String, AnthropicClient>? = null

    private fun claude(apiKey: String): AnthropicClient {
        claudeClient?.let { (key, client) -> if (key == apiKey) return client }
        return AnthropicOkHttpClient.builder().apiKey(apiKey).build().also { claudeClient = apiKey to it }
    }

    /** Emite a resposta acumulada conforme ela chega, para a primeira frase aparecer logo. */
    fun askCoachStream(
        profile: StudentProfile,
        exercise: ExerciseInstruction,
        question: String
    ): Flow<String> {
        val current = settings()
        val system = coachInstructions(profile, exercise)
        return when (current.effectiveProvider) {
            AiProvider.CLAUDE -> claudeStream(current, system, question)
            AiProvider.GOOGLE -> geminiStream(system, question)
        }
    }

    private fun coachInstructions(profile: StudentProfile, exercise: ExerciseInstruction): String {
        val postpartum = if (profile.postpartumFilterEnabled) {
            "Ela está com ${profile.monthsPostpartum} meses de pós-parto (${profile.deliveryEnum.labelPt}) com proteção " +
                "anti-diástase ${profile.protectionEnum.labelPt.lowercase()}: nada de prender o ar, e a barriga não pode estufar em cone. " +
                "Se a dúvida for dor, sangramento ou estufamento persistente, oriente a parar e procurar o médico ou a fisioterapeuta."
        } else {
            "Sem restrição pós-parto."
        }
        val muscles = exercise.primaryMuscles.joinToString(", ") { MuscleGroupId.labelFor(it) }
        return """
            Você é o tutor de treino do app Treinos JM. Responda em português do Brasil, direto ao ponto, em no máximo 90 palavras.
            Use frases curtas, em texto simples: sem markdown, sem asteriscos e sem negrito.
            Vá direto à resposta: sem saudação, sem se apresentar e sem repetir a pergunta.
            A pessoa está no meio do treino, lendo no celular entre as séries: diga o que ajustar agora.
            Não dê diagnóstico médico. Em caso de dor aguda, oriente a parar o exercício.

            Aluno: ${profile.firstName}, ${profile.sexEnum.labelPt.lowercase()}, ${profile.age} anos, nível ${profile.levelEnum.labelPt.lowercase()}. $postpartum
            Exercício atual: ${exercise.name}. Montagem: ${exercise.equipmentName}.
            Prescrição: ${exercise.sets} séries de ${exercise.reps}, carga sugerida ${exercise.suggestedLoad}.
            Músculos principais: $muscles.
            Passos do app: ${exercise.executionSteps.joinToString(" ")}
            Postura: ${exercise.postureCues.joinToString(" ")}
            Erros comuns: ${exercise.mistakesToAvoid.joinToString(" ")}
        """.trimIndent()
    }

    private fun geminiStream(system: String, question: String): Flow<String> = flow {
        val prompt = "$system\n\nPergunta: \"$question\""
        val acc = StringBuilder()
        try {
            try {
                withTimeout(30_000L) {
                    coachFastModel.generateContentStream(prompt).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            acc.append(piece)
                            emit(acc.toString())
                        }
                    }
                }
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                if (acc.isNotBlank()) return@flow
            } catch (e: Exception) {
                if (acc.isNotBlank()) return@flow
                Log.w(TAG, "Modelo rápido falhou; tentando o reserva", e)
            }
            if (acc.isBlank()) {
                withTimeout(45_000L) {
                    coachBackupModel.generateContentStream(prompt).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            acc.append(piece)
                            emit(acc.toString())
                        }
                    }
                }
            }
            if (acc.isBlank()) throw IllegalStateException("O tutor não respondeu. Tente de novo.")
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("O tutor demorou demais para responder. Confira a internet e tente de novo.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Tutor (Gemini) falhou", e)
            throw IllegalStateException(readableGoogleError(e, "consultar o tutor"), e)
        }
    }

    private fun claudeStream(current: AiSettings, system: String, question: String): Flow<String> = flow {
        val params = MessageCreateParams.builder()
            .model(current.claudeModel)
            .maxTokens(4096L)
            .system(system)
            .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
            .addUserMessage(question)
            .build()
        val acc = StringBuilder()
        try {
            claude(current.claudeApiKey).messages().createStreaming(params).use { response ->
                val events = response.stream().iterator()
                while (events.hasNext()) {
                    val delta = events.next().contentBlockDelta().orElse(null) ?: continue
                    val text = delta.delta().text().orElse(null)?.text().orEmpty()
                    if (text.isNotEmpty()) {
                        acc.append(text)
                        emit(acc.toString())
                    }
                }
            }
        } catch (e: UnauthorizedException) {
            throw IllegalStateException("A chave da API do Claude não foi aceita. Confira a chave em Perfis > Inteligência artificial.", e)
        } catch (e: PermissionDeniedException) {
            throw IllegalStateException("A conta do Claude não tem permissão ou crédito para este modelo.", e)
        } catch (e: RateLimitException) {
            throw IllegalStateException("Limite de uso do Claude atingido. Espere um pouco e tente de novo.", e)
        } catch (e: AnthropicServiceException) {
            Log.e(TAG, "Tutor (Claude) recusou a chamada", e)
            throw IllegalStateException("O Claude não conseguiu responder agora. Tente de novo em instantes.", e)
        } catch (e: AnthropicIoException) {
            throw IllegalStateException("Sem conexão com o Claude. Confira a internet e tente de novo.", e)
        }
        if (acc.isBlank()) {
            throw IllegalStateException("O Claude não respondeu a esta pergunta. Tente escrever de outro jeito.")
        }
    }.flowOn(Dispatchers.IO)

    suspend fun analyzeCustomEquipment(queryName: String): CustomEquipmentItem {
        val cleanQuery = queryName.trim()
        require(cleanQuery.isNotEmpty()) { "Informe o nome do aparelho." }

        val prompt = """
            Você conhece equipamentos de musculação. O usuário quer cadastrar este aparelho da academia do condomínio: "$cleanQuery".
            Responda SOMENTE com um objeto JSON válido, em português do Brasil, com os campos:
            - "standardizedName": nome correto e curto do aparelho
            - "category": exatamente uma entre "Torres & Polias", "Pernas & Glúteos", "Barras & Pesos", "Cardio" ou "Core & Apoio"
            - "recognitionTip": como reconhecer o aparelho na academia, em 1 frase
            - "capabilities": lista com 3 ou 4 exercícios principais que ele permite
            - "postpartumNote": 1 frase de cuidado para quem está no pós-parto com diástase
        """.trimIndent()

        val current = settings()
        val raw = when (current.effectiveProvider) {
            AiProvider.CLAUDE -> claudeText(current, prompt)
            AiProvider.GOOGLE -> try {
                withTimeout(40_000L) {
                    equipmentModel.generateContent(prompt).text
                        ?: throw IllegalStateException("A IA não devolveu a ficha do aparelho.")
                }
            } catch (e: TimeoutCancellationException) {
                throw IllegalStateException("A pesquisa do aparelho demorou demais. Tente de novo.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalStateException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Ficha de aparelho falhou", e)
                throw IllegalStateException(readableGoogleError(e, "pesquisar o aparelho"), e)
            }
        }

        val json = extractJsonObject(raw)
        val capsArr = json.optJSONArray("capabilities")
        val caps = if (capsArr != null) {
            (0 until capsArr.length()).mapNotNull { i -> capsArr.optString(i).trim().takeIf { it.isNotEmpty() } }
        } else emptyList()

        val slug = cleanQuery.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "equip" }

        return CustomEquipmentItem(
            id = "custom_${slug}_${UUID.randomUUID().toString().take(4)}",
            name = json.optString("standardizedName", cleanQuery).trim().ifBlank { cleanQuery },
            category = json.optString("category", "Personalizado").trim().ifBlank { "Personalizado" },
            recognitionTip = json.optString("recognitionTip", "").trim(),
            capabilities = caps.ifEmpty { listOf("Exercícios conforme o objetivo do treino") },
            postpartumNote = json.optString("postpartumNote", "").trim()
        )
    }

    private suspend fun claudeText(current: AiSettings, prompt: String): String = withContext(Dispatchers.IO) {
        val params = MessageCreateParams.builder()
            .model(current.claudeModel)
            .maxTokens(4096L)
            .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
            .addUserMessage(prompt)
            .build()
        try {
            val message = claude(current.claudeApiKey).messages().create(params)
            val text = message.content().mapNotNull { block -> block.text().orElse(null)?.text() }.joinToString("")
            text.ifBlank { throw IllegalStateException("O Claude não devolveu a ficha do aparelho.") }
        } catch (e: UnauthorizedException) {
            throw IllegalStateException("A chave da API do Claude não foi aceita. Confira a chave em Perfis > Inteligência artificial.", e)
        } catch (e: RateLimitException) {
            throw IllegalStateException("Limite de uso do Claude atingido. Espere um pouco e tente de novo.", e)
        } catch (e: AnthropicServiceException) {
            throw IllegalStateException("O Claude não conseguiu responder agora. Tente de novo em instantes.", e)
        } catch (e: AnthropicIoException) {
            throw IllegalStateException("Sem conexão com o Claude. Confira a internet e tente de novo.", e)
        }
    }

    internal fun extractJsonObject(raw: String): JSONObject {
        val trimmed = raw.trim()
        runCatching { return JSONObject(trimmed) }
        val firstBrace = trimmed.indexOf('{')
        val lastBrace = trimmed.lastIndexOf('}')
        if (firstBrace in 0 until lastBrace) {
            return JSONObject(trimmed.substring(firstBrace, lastBrace + 1))
        }
        throw IllegalStateException("A IA devolveu um formato inesperado. Tente de novo.")
    }

    private fun readableGoogleError(e: Exception, actionPt: String): String {
        val raw = listOfNotNull(e.localizedMessage ?: e.message, e.cause?.localizedMessage).joinToString(" | ")
        return when {
            raw.contains("403") || raw.contains("app check", ignoreCase = true) || raw.contains("attestation", ignoreCase = true) ->
                "O Google recusou a verificação deste aparelho (App Check) ao $actionPt. Reinstale pelo instalador ou use o Claude em Perfis > Inteligência artificial."
            raw.contains("429") || raw.contains("quota", ignoreCase = true) || raw.contains("resource_exhausted", ignoreCase = true) ->
                "Limite temporário da IA do Google atingido. Espere alguns segundos e tente de novo."
            raw.contains("network", ignoreCase = true) || raw.contains("unable to resolve host", ignoreCase = true) ||
                raw.contains("connect", ignoreCase = true) ->
                "Sem internet estável para $actionPt. Confira a rede e tente de novo."
            else -> "Não foi possível $actionPt agora. Tente de novo em instantes."
        }
    }

    companion object {
        /** Padrão da API do Claude. Haiku é a alternativa mais rápida e barata, escolhida pelo usuário. */
        const val CLAUDE_DEFAULT_MODEL = "claude-opus-5-5"
        const val CLAUDE_FAST_MODEL = "claude-haiku-5-5"
    }
}
