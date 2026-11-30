package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.domain.BiologicalSex
import com.example.domain.CustomEquipmentItem
import com.example.domain.DiastasisSafetyEngine
import com.example.domain.ExerciseInstruction
import com.example.domain.GymEquipmentCatalog
import com.example.domain.GymEquipmentConfig
import com.example.domain.MuscleGroupId
import com.example.domain.StudentProfile
import com.example.domain.WorkoutIntensity
import com.example.domain.WorkoutPlan
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiTutorService"

class GeminiTutorService {

    private val allowedMuscleIds = MuscleGroupId.entries.map { it.id }

    // Keep Schema compact with optionalProperties on secondary fields so constrained decoding
    // stays fast and never triggers grammar state explosion (HTTP 400).
    private val exerciseSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "name" to Schema.string(description = "Nome claro do exercício em português"),
                "phase" to Schema.string(description = "WARMUP, MAIN ou COOLDOWN"),
                "equipmentName" to Schema.string(description = "Equipamento e posição/regulagem na academia"),
                "equipmentKey" to Schema.string(description = "Chave do equipamento do inventário"),
                "sets" to Schema.integer(description = "Séries (2 a 4)"),
                "reps" to Schema.string(description = "Repetições ou tempo"),
                "restSeconds" to Schema.integer(description = "Descanso em segundos (30 a 90)"),
                "suggestedLoad" to Schema.string(description = "Carga inicial sugerida"),
                "primaryMuscles" to Schema.array(
                    items = Schema.string(),
                    description = "1 a 3 IDs de músculos principais"
                ),
                "secondaryMuscles" to Schema.array(
                    items = Schema.string(),
                    description = "1 a 2 IDs de músculos secundários"
                ),
                "movementPattern" to Schema.string(description = "Padrão biomecânico curto"),
                "executionSteps" to Schema.array(
                    items = Schema.string(),
                    description = "3 passos objetivos de execução"
                ),
                "postureCues" to Schema.array(
                    items = Schema.string(),
                    description = "2 a 3 cuidados de postura"
                ),
                "muscleActivationCue" to Schema.string(description = "Dica mente-músculo"),
                "breathingCue" to Schema.string(description = "Respiração: expire no esforço"),
                "mistakesToAvoid" to Schema.array(
                    items = Schema.string(),
                    description = "2 erros a evitar"
                ),
                "postpartumSafetyNote" to Schema.string(description = "Nota clínica de segurança anti-diástase")
            ),
            optionalProperties = listOf(
                "secondaryMuscles",
                "movementPattern",
                "mistakesToAvoid",
                "postpartumSafetyNote"
            )
        )
    }

    private val workoutPlanSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Título curto do treino em português"),
                "safetySummary" to Schema.string(description = "Resumo objetivo de segurança e calibração"),
                "exercises" to Schema.array(
                    items = exerciseSchema,
                    description = "Lista ordenada de 5 exercícios (1 WARMUP + 4 MAIN)"
                )
            )
        )
    }

    private val customEquipmentSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "standardizedName" to Schema.string(description = "Nome padronizado do aparelho em português"),
                "category" to Schema.string(description = "Torres & Polias, Pernas & Glúteos, Barras & Pesos, Cardio ou Core & Apoio"),
                "recognitionTip" to Schema.string(description = "Como reconhecer visualmente na academia (1 a 2 frases)"),
                "capabilities" to Schema.array(
                    items = Schema.string(),
                    description = "3 a 4 principais exercícios permitidos"
                ),
                "postpartumNote" to Schema.string(description = "Orientação prática pós-parto/diástase")
            ),
            optionalProperties = listOf("postpartumNote")
        )
    }

    private val googleAi by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
    }

    // Stage 1: Gemini 3.8 Flash with LOW thinking (prevents 60s timeouts from default HIGH thinking)
    private val workoutPrimaryModel by lazy {
        googleAi.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = workoutPlanSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    // Stage 2 (Real-AI fallback): Gemini 3.5 Flash-Lite with JSON MIME type and no strict schema lock
    private val workoutFallbackModel by lazy {
        googleAi.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                responseMimeType = "application/json"
            }
        )
    }

    private val exerciseSwapPrimaryModel by lazy {
        googleAi.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                maxOutputTokens = 1536
                responseMimeType = "application/json"
                responseSchema = exerciseSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val exerciseSwapFallbackModel by lazy {
        googleAi.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 1536
                responseMimeType = "application/json"
            }
        )
    }

    private val customEquipmentPrimaryModel by lazy {
        googleAi.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                responseMimeType = "application/json"
                responseSchema = customEquipmentSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val customEquipmentFallbackModel by lazy {
        googleAi.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                responseMimeType = "application/json"
            }
        )
    }

    private val coachChatModel by lazy {
        googleAi.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                maxOutputTokens = 768
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val imageGenModel by lazy {
        googleAi.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun generateWorkoutPlan(
        profile: StudentProfile,
        equipment: GymEquipmentConfig,
        focus: String,
        durationMinutes: Int,
        intensity: WorkoutIntensity
    ): WorkoutPlan {
        val postpartumRules = DiastasisSafetyEngine.buildPostpartumPromptRules(profile)
        val inventoryText = GymEquipmentCatalog.buildPromptInventory(equipment)
        val validMusclesCsv = allowedMuscleIds.joinToString(", ")
        val targetExerciseCount = if (durationMinutes >= 50) 6 else 5

        val basePrompt = """
            Você é Fisioterapeuta Pélvico e Personal Trainer especialista em Biomecânica do app Treinos JM.
            Monte um treino completo, extremamente didático e 100% personalizado em PORTUGUÊS DO BRASIL.

            ALUNO:
            - Nome: ${profile.name} | Sexo: ${profile.sexEnum.labelPt} | Idade: ${profile.age} anos
            - Altura: ${profile.heightCm} cm | Peso: ${"%.1f".format(profile.weightKg)} kg (IMC ${"%.1f".format(profile.bmi)})
            - Nível: ${profile.levelEnum.labelPt} | Objetivo: ${profile.goalEnum.labelPt}
            - Observações: ${profile.notes.ifBlank { "Nenhuma" }}

            PEDIDO DE HOJE:
            - Foco: $focus | Duração: $durationMinutes min | Intensidade: ${intensity.labelPt}

            EQUIPAMENTOS DA ACADEMIA (USE SOMENTE ESTES):
            $inventoryText

            $postpartumRules

            IDs VÁLIDOS DE MÚSCULOS (use apenas estes em primaryMuscles e secondaryMuscles):
            $validMusclesCsv

            REGRAS DE FORMATO E CONCISÃO:
            - Gere exatamente $targetExerciseCount exercícios: o 1º com phase="WARMUP" e os demais com phase="MAIN".
            - Seja objetivo e direto (1 frase curta por passo ou dica).
            - Em equipmentKey, use exatamente a chave listada no inventário acima.
            - Informe a regulagem exata em equipmentName (ex: "Polia baixa da Estação Multifuncional com triângulo").
        """.trimIndent()

        val fallbackJsonPrompt = """
            $basePrompt

            RETORNE EXCLUSIVAMENTE UM JSON VÁLIDO (sem texto antes ou depois) seguindo exatamente esta estrutura:
            {
              "title": "string",
              "safetySummary": "string",
              "exercises": [
                {
                  "name": "string",
                  "phase": "WARMUP ou MAIN",
                  "equipmentName": "string",
                  "equipmentKey": "string",
                  "sets": 3,
                  "reps": "12 reps",
                  "restSeconds": 60,
                  "suggestedLoad": "string",
                  "primaryMuscles": ["mid_back"],
                  "secondaryMuscles": ["biceps"],
                  "movementPattern": "cable_row",
                  "executionSteps": ["passo 1", "passo 2", "passo 3"],
                  "postureCues": ["postura 1", "postura 2"],
                  "muscleActivationCue": "dica mente-músculo",
                  "breathingCue": "Expire no esforço e inspire no retorno.",
                  "mistakesToAvoid": ["erro 1", "erro 2"],
                  "postpartumSafetyNote": "nota de segurança"
                }
              ]
            }
        """.trimIndent()

        var primaryFailure: Exception? = null
        try {
            val rawPrimary = withTimeout(45_000L) {
                val response = workoutPrimaryModel.generateContent(basePrompt)
                response.text ?: throw IllegalStateException("Resposta vazia do modelo principal.")
            }
            return parseWorkoutPlanJson(
                rawJson = rawPrimary,
                profile = profile,
                focus = focus,
                durationMinutes = durationMinutes,
                intensity = intensity
            )
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            primaryFailure = e
            Log.w(TAG, "Primary workout model timed out; trying fallback model", e)
        } catch (e: Exception) {
            primaryFailure = e
            Log.w(TAG, "Primary workout model failed (${e.javaClass.simpleName}: ${e.message}); trying fallback model", e)
        }

        // Stage 2: Automatic retry with Gemini 3.5 Flash-Lite (fast JSON mode without heavy schema grammar)
        return try {
            val rawFallback = withTimeout(45_000L) {
                val response = workoutFallbackModel.generateContent(fallbackJsonPrompt)
                response.text ?: throw IllegalStateException("Resposta vazia do modelo alternativo.")
            }
            parseWorkoutPlanJson(
                rawJson = rawFallback,
                profile = profile,
                focus = focus,
                durationMinutes = durationMinutes,
                intensity = intensity
            )
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Log.e(TAG, "Fallback workout model timed out", e)
            throw IllegalStateException(
                "A geração do treino excedeu o tempo limite. Verifique sua internet e tente novamente."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Both primary and fallback workout generation failed", e)
            throw IllegalStateException(
                formatReadableAiError(e, "gerar o treino", primaryFailure),
                e
            )
        }
    }

    suspend fun swapExercise(
        profile: StudentProfile,
        equipment: GymEquipmentConfig,
        currentExercise: ExerciseInstruction,
        reason: String
    ): ExerciseInstruction {
        val postpartumRules = DiastasisSafetyEngine.buildPostpartumPromptRules(profile)
        val inventoryText = GymEquipmentCatalog.buildPromptInventory(equipment)
        val validMusclesCsv = allowedMuscleIds.joinToString(", ")

        val basePrompt = """
            Você é o Tutor Biomecânico do Treinos JM. Substitua o exercício abaixo por UMA alternativa diferente, segura e eficaz em PORTUGUÊS DO BRASIL.

            EXERCÍCIO ATUAL A SUBSTITUIR:
            - Nome: ${currentExercise.name} | Fase: ${currentExercise.phase}
            - Equipamento atual: ${currentExercise.equipmentName}
            - Músculos alvo: ${currentExercise.primaryMuscles.joinToString(", ")}

            MOTIVO DA TROCA: "$reason"
            ALUNO: ${profile.name}, ${profile.sexEnum.labelPt}, ${profile.age} anos, ${profile.heightCm} cm, ${profile.weightKg} kg, nível ${profile.levelEnum.labelPt}.

            EQUIPAMENTOS DISPONÍVEIS:
            $inventoryText

            IDs VÁLIDOS DE MÚSCULOS: $validMusclesCsv
            $postpartumRules
        """.trimIndent()

        val fallbackPrompt = """
            $basePrompt

            Retorne SOMENTE um objeto JSON válido com os campos:
            name, phase, equipmentName, equipmentKey, sets, reps, restSeconds, suggestedLoad,
            primaryMuscles (array), secondaryMuscles (array), movementPattern, executionSteps (array),
            postureCues (array), muscleActivationCue, breathingCue, mistakesToAvoid (array), postpartumSafetyNote.
        """.trimIndent()

        var primaryFailure: Exception? = null
        val rawJson = try {
            withTimeout(45_000L) {
                val response = exerciseSwapPrimaryModel.generateContent(basePrompt)
                response.text ?: throw IllegalStateException("Resposta vazia ao gerar substituição.")
            }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            primaryFailure = e
            null
        } catch (e: Exception) {
            primaryFailure = e
            Log.w(TAG, "Primary swap model failed; retrying with fallback", e)
            null
        } ?: try {
            withTimeout(45_000L) {
                val response = exerciseSwapFallbackModel.generateContent(fallbackPrompt)
                response.text ?: throw IllegalStateException("Resposta vazia do modelo alternativo.")
            }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            throw IllegalStateException("A substituição excedeu o tempo limite. Tente novamente.")
        } catch (e: Exception) {
            Log.e(TAG, "Exercise swap failed", e)
            throw IllegalStateException(formatReadableAiError(e, "substituir o exercício", primaryFailure), e)
        }

        val parsed = parseSingleExercise(extractJsonObject(rawJson))
        val audited = DiastasisSafetyEngine.auditWorkoutSafety(profile, listOf(parsed)).auditedExercises.first()
        return audited.copy(exerciseId = currentExercise.exerciseId.ifBlank { UUID.randomUUID().toString().take(8) })
    }

    suspend fun analyzeCustomEquipment(queryName: String): CustomEquipmentItem {
        val cleanQuery = queryName.trim()
        require(cleanQuery.isNotEmpty()) { "Informe o nome do aparelho ou equipamento." }

        val basePrompt = """
            Você é especialista em equipamentos de musculação e fisioterapia pós-parto do app Treinos JM.
            O usuário quer cadastrar o seguinte equipamento na academia do condomínio: "$cleanQuery".
            Retorne em PORTUGUÊS DO BRASIL:
            - standardizedName: nome claro e correto do equipamento
            - category: exatamente uma entre "Torres & Polias", "Pernas & Glúteos", "Barras & Pesos", "Cardio" ou "Core & Apoio"
            - recognitionTip: como reconhecer visualmente na academia (1 a 2 frases)
            - capabilities: 3 a 4 principais exercícios ou músculos trabalhados nele
            - postpartumNote: recomendação objetiva de segurança para pós-cesárea/diástase
        """.trimIndent()

        val fallbackPrompt = """
            $basePrompt

            Retorne SOMENTE um objeto JSON válido com: standardizedName, category, recognitionTip, capabilities (array de strings), postpartumNote.
        """.trimIndent()

        var primaryFailure: Exception? = null
        val rawJson = try {
            withTimeout(45_000L) {
                val response = customEquipmentPrimaryModel.generateContent(basePrompt)
                response.text ?: throw IllegalStateException("A IA não retornou os dados do equipamento.")
            }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            primaryFailure = e
            null
        } catch (e: Exception) {
            primaryFailure = e
            Log.w(TAG, "Primary custom equipment model failed; retrying with fallback", e)
            null
        } ?: try {
            withTimeout(45_000L) {
                val response = customEquipmentFallbackModel.generateContent(fallbackPrompt)
                response.text ?: throw IllegalStateException("A IA não retornou os dados do equipamento.")
            }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            throw IllegalStateException("A pesquisa do aparelho excedeu o tempo limite. Tente novamente.")
        } catch (e: Exception) {
            Log.e(TAG, "Custom equipment analysis failed", e)
            throw IllegalStateException(formatReadableAiError(e, "pesquisar o equipamento", primaryFailure), e)
        }

        val json = extractJsonObject(rawJson)
        val capsArr = json.optJSONArray("capabilities")
        val caps = if (capsArr != null) {
            (0 until capsArr.length()).mapNotNull { i ->
                capsArr.optString(i)?.trim()?.takeIf { it.isNotEmpty() }
            }
        } else {
            emptyList()
        }

        val slug = cleanQuery.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "equip" }

        return CustomEquipmentItem(
            id = "custom_${slug}_${UUID.randomUUID().toString().take(4)}",
            name = json.optString("standardizedName", cleanQuery).trim().ifBlank { cleanQuery },
            category = json.optString("category", "Personalizado").trim().ifBlank { "Personalizado" },
            recognitionTip = json.optString(
                "recognitionTip",
                "Equipamento personalizado cadastrado para os treinos do condomínio."
            ).trim(),
            capabilities = caps.ifEmpty { listOf("Exercícios personalizados conforme o objetivo do treino") },
            postpartumNote = json.optString(
                "postpartumNote",
                "Manter coluna neutra e expirar durante o esforço para proteger a linha alba."
            ).trim()
        )
    }

    fun askBiomechanicsCoachStream(
        profile: StudentProfile,
        exercise: ExerciseInstruction,
        question: String
    ): Flow<String> = flow {
        val postpartumContext = if (profile.postpartumFilterEnabled) {
            "A aluna está com ${profile.monthsPostpartum} meses de pós-parto (${profile.deliveryEnum.labelPt}) e filtro anti-diástase ${profile.protectionEnum.labelPt} ativo."
        } else {
            "Aluno sem restrição pós-parto."
        }

        val prompt = """
            Você é o Tutor Biomecânico do Treinos JM. Responda de forma direta, acolhedora, clínica e prática em PORTUGUÊS DO BRASIL (máximo 120 palavras, em tópicos curtos se ajudar).
            Contexto do aluno: ${profile.name}, ${profile.sexEnum.labelPt}, ${profile.age} anos. $postpartumContext
            Exercício atual: ${exercise.name} (${exercise.equipmentName}).
            Músculos alvo: ${exercise.primaryMuscles.joinToString(", ") { MuscleGroupId.labelFor(it) }}.

            Pergunta do aluno durante o treino:
            "$question"
        """.trimIndent()

        val acc = StringBuilder()
        try {
            withTimeout(60_000L) {
                coachChatModel.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        acc.append(piece)
                        emit(acc.toString())
                    }
                }
            }
            if (acc.isBlank()) {
                throw IllegalStateException("O tutor não retornou resposta.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Coach stream timed out", e)
            throw IllegalStateException("A resposta do tutor excedeu 60 segundos. Tente novamente.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Coach stream failed", e)
            throw IllegalStateException(formatReadableAiError(e, "consultar o tutor"), e)
        }
    }

    suspend fun generateAnatomicalIllustration(
        exercise: ExerciseInstruction,
        sex: BiologicalSex,
        postpartumMode: Boolean
    ): Bitmap {
        val figureDesc = if (sex == BiologicalSex.FEMALE) {
            if (postpartumMode) {
                "an athletic postpartum woman in proper upright neutral-spine alignment wearing simple minimal monochrome athletic wear"
            } else {
                "an athletic woman wearing simple minimal monochrome athletic wear"
            }
        } else {
            "an athletic man wearing simple minimal monochrome athletic wear"
        }

        val primaryNames = exercise.primaryMuscles.joinToString(", ") { MuscleGroupId.labelFor(it) }
            .ifBlank { "target muscles" }
        val secondaryNames = exercise.secondaryMuscles.joinToString(", ") { MuscleGroupId.labelFor(it) }

        val prompt = """
            Clean medical textbook anatomical exercise illustration on a pure white background.
            Style: crisp black-and-white clinical pen-and-ink line art with fine anatomical hatching and minimal shading, EXCEPT the active target muscles which are vividly highlighted in solid medical crimson red (#C63637) with subtle anatomical muscle fiber lines.
            Subject: $figureDesc performing the gym exercise "${exercise.name}" using "${exercise.equipmentName}".
            Primary muscles highlighted brightly in crimson red: $primaryNames.
            ${if (secondaryNames.isNotBlank()) "Secondary stabilizer muscles subtly tinted in light coral pink: $secondaryNames." else ""}
            Include clean directional motion arrows showing the exact safe path of movement and neutral spine posture.
            Strictly NO text, NO letters, NO words, NO watermarks, high anatomical clarity.
        """.trimIndent()

        return try {
            withTimeout(60_000L) {
                val response = imageGenModel.generateContent(prompt)
                val imagePart = response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                imagePart?.image
                    ?: throw IllegalStateException("O modelo de imagem não retornou nenhuma ilustração.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Anatomical image generation timed out", e)
            throw IllegalStateException("A geração da prancha anatômica expirou após 60 segundos.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Anatomical image generation failed", e)
            throw IllegalStateException(formatReadableAiError(e, "gerar a prancha anatômica"), e)
        }
    }

    internal fun parseWorkoutPlanJson(
        rawJson: String,
        profile: StudentProfile,
        focus: String,
        durationMinutes: Int,
        intensity: WorkoutIntensity
    ): WorkoutPlan {
        val json = extractJsonObject(rawJson)
        val title = json.optString("title", "Treino $focus").trim().ifBlank { "Treino $focus" }
        val safetySummary = json.optString("safetySummary", "").trim()
        val exercisesArr = json.optJSONArray("exercises")
            ?: throw IllegalStateException("Nenhum exercício foi retornado no plano.")
        val parsedExercises = parseExercisesArray(exercisesArr)
        require(parsedExercises.isNotEmpty()) { "Nenhum exercício foi gerado pelo modelo." }

        val audit = DiastasisSafetyEngine.auditWorkoutSafety(profile, parsedExercises)

        return WorkoutPlan(
            profileId = profile.id,
            profileName = profile.name.ifBlank { "Aluno" },
            profileSex = profile.sexEnum.name,
            postpartumSafeApplied = profile.postpartumFilterEnabled,
            title = title,
            focus = focus,
            durationMinutes = durationMinutes,
            intensity = intensity.name,
            safetySummary = safetySummary.ifBlank {
                if (profile.postpartumFilterEnabled) {
                    "Protocolo anti-diástase pós-cesárea aplicado com foco em postura neutra, polias e expiração no esforço."
                } else {
                    "Treino calibrado aos dados biométricos do aluno e aos equipamentos do condomínio."
                }
            },
            blockedPatterns = audit.blockedPatternsApplied,
            exercises = audit.auditedExercises
        )
    }

    internal fun extractJsonObject(raw: String): JSONObject {
        val trimmed = raw.trim()
        // Fast path: direct JSON from structured output
        try {
            return JSONObject(trimmed)
        } catch (_: Exception) {
            // Fallback path for non-schema JSON responses with fences or wrapper prose
        }
        val firstBrace = trimmed.indexOf('{')
        val lastBrace = trimmed.lastIndexOf('}')
        if (firstBrace in 0 until lastBrace) {
            return JSONObject(trimmed.substring(firstBrace, lastBrace + 1))
        }
        throw IllegalStateException("A IA retornou um formato inesperado. Toque para gerar novamente.")
    }

    private fun parseExercisesArray(arr: JSONArray): List<ExerciseInstruction> {
        val list = mutableListOf<ExerciseInstruction>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(parseSingleExercise(obj))
        }
        return list
    }

    private fun parseSingleExercise(obj: JSONObject): ExerciseInstruction {
        fun strList(key: String): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { idx ->
                arr.optString(idx)?.trim()?.takeIf { it.isNotEmpty() }
            }
        }

        val rawPhase = obj.optString("phase", "MAIN").trim().uppercase()
        val normalizedPhase = when {
            rawPhase.contains("WARM") || rawPhase.contains("AQUEC") -> "WARMUP"
            rawPhase.contains("COOL") || rawPhase.contains("VOLTA") || rawPhase.contains("ALONG") -> "COOLDOWN"
            else -> "MAIN"
        }

        val normalizedPrimary = strList("primaryMuscles")
            .mapNotNull { normalizeMuscleId(it) }
            .distinct()
            .ifEmpty { listOf("mid_back") }

        val normalizedSecondary = strList("secondaryMuscles")
            .mapNotNull { normalizeMuscleId(it) }
            .filter { it !in normalizedPrimary }
            .distinct()

        return ExerciseInstruction(
            exerciseId = "ex_${UUID.randomUUID().toString().take(8)}",
            name = obj.optString("name", "Exercício Guiado").trim().ifBlank { "Exercício Guiado" },
            phase = normalizedPhase,
            equipmentName = obj.optString("equipmentName", "Estação Multifuncional").trim(),
            equipmentKey = obj.optString("equipmentKey", "multistation_athletic").trim().ifBlank { "multistation_athletic" },
            sets = obj.optInt("sets", 3).coerceIn(1, 6),
            reps = obj.optString("reps", "12 reps").trim().ifBlank { "12 reps" },
            restSeconds = obj.optInt("restSeconds", 60).coerceIn(20, 180),
            suggestedLoad = obj.optString("suggestedLoad", "Moderada e controlada").trim(),
            primaryMuscles = normalizedPrimary,
            secondaryMuscles = normalizedSecondary,
            movementPattern = obj.optString("movementPattern", "controlled_pull").trim(),
            executionSteps = strList("executionSteps"),
            postureCues = strList("postureCues"),
            muscleActivationCue = obj.optString("muscleActivationCue", "").trim(),
            breathingCue = obj.optString("breathingCue", "Expire no esforço e inspire no retorno.").trim(),
            mistakesToAvoid = strList("mistakesToAvoid"),
            postpartumSafetyNote = obj.optString("postpartumSafetyNote", "").trim(),
            safetyVerified = true
        )
    }

    private fun normalizeMuscleId(raw: String): String? {
        val clean = raw.trim().lowercase().replace(" ", "_").replace("-", "_")
        MuscleGroupId.fromId(clean)?.let { return it.id }
        return when {
            clean.contains("peit") || clean.contains("pec") -> MuscleGroupId.CHEST.id
            clean.contains("ombro") || clean.contains("delt") -> MuscleGroupId.SIDE_DELTS.id
            clean.contains("bicep") -> MuscleGroupId.BICEPS.id
            clean.contains("tricep") -> MuscleGroupId.TRICEPS.id
            clean.contains("dorsal") || clean.contains("lat") -> MuscleGroupId.LATS.id
            clean.contains("costa") || clean.contains("romboid") -> MuscleGroupId.MID_BACK.id
            clean.contains("trapez") -> MuscleGroupId.UPPER_BACK.id
            clean.contains("lombar") -> MuscleGroupId.LOWER_BACK.id
            clean.contains("transvers") || clean.contains("core") || clean.contains("abdom") -> MuscleGroupId.TRANSVERSE_ABDOMINIS.id
            clean.contains("obliq") -> MuscleGroupId.OBLIQUES.id
            clean.contains("glut") -> MuscleGroupId.GLUTES.id
            clean.contains("quad") || clean.contains("coxa") -> MuscleGroupId.QUADS.id
            clean.contains("posterior") || clean.contains("isquio") || clean.contains("ham") -> MuscleGroupId.HAMSTRINGS.id
            clean.contains("adut") -> MuscleGroupId.ADDUCTORS.id
            clean.contains("pantur") || clean.contains("calv") -> MuscleGroupId.CALVES.id
            else -> null
        }
    }

    private fun formatReadableAiError(
        e: Exception,
        actionPt: String,
        primaryError: Exception? = null
    ): String {
        val raw = buildString {
            append(e.localizedMessage ?: e.message ?: e.javaClass.simpleName)
            val causeMsg = e.cause?.localizedMessage ?: e.cause?.message
            if (!causeMsg.isNullOrBlank() && !contains(causeMsg)) {
                append(" | ")
                append(causeMsg)
            }
            if (primaryError != null) {
                val pMsg = primaryError.localizedMessage ?: primaryError.message
                if (!pMsg.isNullOrBlank() && !contains(pMsg)) {
                    append(" (1ª tentativa: ")
                    append(pMsg.take(100))
                    append(")")
                }
            }
        }
        return when {
            raw.contains("403", ignoreCase = true) || raw.contains("app check", ignoreCase = true) || raw.contains("attestation", ignoreCase = true) ->
                "Falha de verificação de segurança (App Check) ao $actionPt. Feche e reabra o app para renovar o token. Detalhe: ${raw.take(160)}"
            raw.contains("429", ignoreCase = true) || raw.contains("quota", ignoreCase = true) || raw.contains("resource_exhausted", ignoreCase = true) ->
                "Limite temporário da IA atingido ao $actionPt. Aguarde alguns segundos e tente novamente."
            raw.contains("network", ignoreCase = true) || raw.contains("unable to resolve host", ignoreCase = true) || raw.contains("connect", ignoreCase = true) ->
                "Sem conexão estável com a internet ao $actionPt. Verifique a rede e tente novamente."
            else ->
                "Não foi possível $actionPt (${e.javaClass.simpleName}): ${raw.take(220)}"
        }
    }
}
