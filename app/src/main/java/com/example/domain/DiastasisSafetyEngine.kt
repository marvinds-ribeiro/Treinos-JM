package com.example.domain

data class DiastasisBlockedRule(
    val title: String,
    val whyBlocked: String,
    val safeAlternative: String,
    val forbiddenKeywords: List<String>
)

data class DiastasisAuditResult(
    val auditedExercises: List<ExerciseInstruction>,
    val flaggedCount: Int,
    val blockedPatternsApplied: List<String>
)

object DiastasisSafetyEngine {

    val blockedRules: List<DiastasisBlockedRule> = listOf(
        DiastasisBlockedRule(
            title = "Abdominais tradicionais (Crunch, Sit-up, Supra, Bicicleta)",
            whyBlocked = "Flexões repetidas do tronco aumentam abruptamente a pressão intra-abdominal e empurram a linha alba para fora, agravando ou abrindo a diástase.",
            safeAlternative = "Ativação do transverso na expiração, Pallof Press na polia e Dead Bug adaptado com calcanhar deslizando.",
            forbiddenKeywords = listOf(
                "crunch", "sit-up", "situp", "abdominal tradicional", "abdominal supra",
                "abdominal infra", "abdominal bicicleta", "bicycle", "v-up", "canivete",
                "abdominal na polia", "cable crunch", "russian twist", "rotação russa"
            )
        ),
        DiastasisBlockedRule(
            title = "Prancha frontal completa e flexões de braço no solo",
            whyBlocked = "A gravidade puxa a parede abdominal para baixo em 4–5 meses pós-cesárea, gerando estufamento (coning/doming) sobre a cicatriz e linha alba.",
            safeAlternative = "Prancha inclinada com mãos apoiadas no banco alto ou puxadas/empurradas sentadas na torre de polias.",
            forbiddenKeywords = listOf(
                "prancha frontal", "full plank", "prancha tradicional", "flexão de braço no solo",
                "mountain climber", "alpinista", "burpee"
            )
        ),
        DiastasisBlockedRule(
            title = "Elevação bilateral de pernas estendidas",
            whyBlocked = "Alavanca longa das duas pernas sobrecarrega o reto abdominal superficial e arqueia a lombar, gerando separação abdominal.",
            safeAlternative = "Marcha controlada em decúbito dorsal (toe taps alternados) ou extensão de quadril na polia baixa em pé.",
            forbiddenKeywords = listOf(
                "elevação de pernas", "leg raise", "elevação bilateral", "infra na barra"
            )
        ),
        DiastasisBlockedRule(
            title = "Corrida intensa, saltos e alto impacto na esteira",
            whyBlocked = "Entre 4 e 5 meses pós-cesárea, o assoalho pélvico e a fáscia abdominal ainda estão consolidando colágeno; impactos repetidos aumentam pressão pélvica.",
            safeAlternative = "Caminhada inclinada vigorosa na esteira (inclinação 4%–8%, baixo impacto articular e pélvico).",
            forbiddenKeywords = listOf(
                "salto", "jump", "pliometria", "tiro de corrida", "sprint", "polichinelo"
            )
        ),
        DiastasisBlockedRule(
            title = "Manobra de Valsalva (prender a respiração com carga pesada)",
            whyBlocked = "Travar o ar durante o esforço dispara a pressão interna contra a parede abdominal e o assoalho pélvico.",
            safeAlternative = "Cadência 'Expire no Esforço' — solte o ar suavemente pela boca enquanto puxa ou empurra a carga.",
            forbiddenKeywords = listOf("valsalva", "carga máxima", "1rm")
        )
    )

    val clinicalCheckpoints: List<Pair<String, String>> = listOf(
        "Teste do Cone / Estufamento (Doming)" to
            "Observe o centro da barriga durante cada repetição. Se surgir uma crista ou abaulamento na linha média, reduza a carga imediatamente ou use o botão 'Trocar com IA'.",
        "Respiração Conexão Core (Expire no Esforço)" to
            "Inspire expandindo as costelas laterais antes do movimento. Comece a expirar (como se assoprasse uma vela devagar) e acione suavemente o assoalho pélvico ANTES de puxar ou empurrar.",
        "Proteção da Cicatriz da Cesárea (4–5+ meses)" to
            "Priorize exercícios com tronco apoiado ou alinhado na torre de polias e banco regulável. Evite qualquer sensação de puxão, ardência ou pressão direta na região da cicatriz."
    )

    fun buildPostpartumPromptRules(profile: StudentProfile): String {
        if (!profile.postpartumFilterEnabled) {
            return """
                FILTRO PÓS-PARTO: Desativado para este aluno.
                Monte um treino seguro, biomecanicamente impecável e adequado ao sexo (${profile.sexEnum.labelPt}), idade (${profile.age} anos), peso (${profile.weightKg} kg), altura (${profile.heightCm} cm), nível (${profile.levelEnum.labelPt}) e objetivo (${profile.goalEnum.labelPt}).
                Ainda assim, forneça instruções de postura, respiração e ativação muscular extremamente claras.
            """.trimIndent()
        }

        val scarNote = if (profile.cSectionScarSensitivity) {
            "A aluna relata sensibilidade/atenção especial à cicatriz da cesárea: evite apoios abdominais diretos em bancos/máquinas (como remada apoiada no peito comprimindo o baixo ventre ou extensão lombar em decúbito ventral)."
        } else {
            "Mantenha conforto total na região pélvica e da cicatriz cirúrgica."
        }

        return """
            === PROTOCOLO CLÍNICO OBRIGATÓRIO: ESCUDO ANTI-DIÁSTASE & PÓS-CESÁREA ===
            - Tipo de parto: ${profile.deliveryEnum.labelPt}
            - Tempo pós-parto: ${profile.monthsPostpartum} meses
            - Nível de proteção: ${profile.protectionEnum.labelPt} (${profile.protectionEnum.summaryPt})
            - $scarNote

            REGRAS INEGOCIÁVEIS (ZERO TOLERÂNCIA A EXERCÍCIOS DE RISCO):
            1. PROIBIDO incluir abdominais tradicionais (crunch, sit-up, supra, infra, bicicleta, abdominal na polia/cable crunch, canivete, V-up, russian twist).
            2. PROIBIDO incluir prancha frontal completa no solo, flexão de braço no solo, burpees, mountain climbers ou elevação bilateral de pernas estendidas.
            3. PROIBIDO corrida de alto impacto ou saltos; se usar a esteira, prescreva EXCLUSIVAMENTE caminhada inclinada ou caminhada ritmada de baixo impacto.
            4. PRIORIZE exercícios na Estação Multifuncional (torre de polias alta/baixa, puxador, remada baixa sentada, tríceps corda, glúteo na polia, Pallof Press em pé/ajoelhado), Halteres em postura neutra apoiada ou sentada, Ponte de glúteos controlada e ativação profunda do Transverso do Abdômen.
            5. Em TODOS os exercícios, o campo `breathingCue` DEVE orientar a técnica "Expire no Esforço" (nunca prender a respiração / zero manobra de Valsalva).
            6. Em TODOS os exercícios, o campo `postpartumSafetyNote` DEVE explicar de forma clara e acolhedora POR QUE aquele exercício protege a linha alba / previne a diástase e o que observar na barriga (ausência de estufamento/cone).
            7. Inclua sempre 1 exercício inicial (phase: "WARMUP") focado em respiração diafragmática + ativação suave do transverso abdominal ou mobilidade torácica/pélvica.
        """.trimIndent()
    }

    fun auditWorkoutSafety(
        profile: StudentProfile,
        exercises: List<ExerciseInstruction>
    ): DiastasisAuditResult {
        if (!profile.postpartumFilterEnabled) {
            return DiastasisAuditResult(
                auditedExercises = exercises.map { it.copy(safetyVerified = true) },
                flaggedCount = 0,
                blockedPatternsApplied = emptyList()
            )
        }

        var flagged = 0
        val audited = exercises.map { ex ->
            val haystack = "${ex.name} ${ex.executionSteps.joinToString(" ")}".lowercase()
            val violatedRule = blockedRules.firstOrNull { rule ->
                rule.forbiddenKeywords.any { kw -> haystack.contains(kw) }
            }
            if (violatedRule != null) {
                flagged++
                ex.copy(
                    safetyVerified = false,
                    postpartumSafetyNote = "Atenção clínica: este padrão (${violatedRule.title}) pode elevar a pressão na linha alba. Recomendamos usar 'Trocar com IA' para uma alternativa segura: ${violatedRule.safeAlternative}"
                )
            } else {
                val enrichedNote = ex.postpartumSafetyNote.ifBlank {
                    "Verificado pelo Escudo Anti-Diástase: postura neutra sem flexão forçada do tronco. Expire durante o esforço e observe ausência de abaulamento abdominal."
                }
                ex.copy(
                    safetyVerified = true,
                    postpartumSafetyNote = enrichedNote
                )
            }
        }

        return DiastasisAuditResult(
            auditedExercises = audited,
            flaggedCount = flagged,
            blockedPatternsApplied = blockedRules.map { it.title }
        )
    }
}
