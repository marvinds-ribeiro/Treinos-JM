package com.example.domain

enum class EquipmentCategory(val labelPt: String) {
    ALL("Todos"),
    TOWERS_CABLES("Torres & Polias"),
    LEGS_GLUTES("Pernas & Glúteos"),
    BARS_WEIGHTS("Barras & Pesos"),
    CARDIO("Cardio"),
    CORE_REHAB("Core & Apoio")
}

enum class EquipmentVectorType {
    MULTISTATION_ATHLETIC,
    PULLEY_ACCESSORIES,
    SMITH_MACHINE,
    LEG_PRESS,
    LEG_EXTENSION,
    LEG_CURL,
    ABDUCTOR_ADDUCTOR,
    BARBELL_PLATES,
    DUMBBELLS,
    KETTLEBELL,
    ANKLE_WEIGHTS,
    TREADMILL,
    STATIONARY_BIKE,
    ELLIPTICAL,
    ADJUSTABLE_BENCH,
    MAT_BANDS,
    SWISS_BALL,
    CUSTOM_GENERIC
}

data class GymEquipmentItem(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val category: EquipmentCategory,
    val recognitionTip: String,
    val capabilities: List<String>,
    val vectorType: EquipmentVectorType
)

object GymEquipmentCatalog {
    val items: List<GymEquipmentItem> = listOf(
        // --- TORRES & POLIAS ---
        GymEquipmentItem(
            id = "multistation_athletic",
            displayName = "Estação Multifuncional (Torre de Polias)",
            shortLabel = "Torre Multifuncional",
            category = EquipmentCategory.TOWERS_CABLES,
            recognitionTip = "Aparelho grande central estilo Athletic Dinamic com colunas de peso em placas, polia alta, polia baixa, supino/voador sentado e extensão de pernas.",
            capabilities = listOf(
                "Puxador alto (costas)",
                "Remada baixa na polia",
                "Supino sentado / Voador",
                "Tríceps pulley e Rosca bíceps",
                "Glúteo coice na polia baixa"
            ),
            vectorType = EquipmentVectorType.MULTISTATION_ATHLETIC
        ),
        GymEquipmentItem(
            id = "pulley_accessories",
            displayName = "Acessórios de Polia (Corda, Triângulo e Tornozeleira)",
            shortLabel = "Acessórios de Polia",
            category = EquipmentCategory.TOWERS_CABLES,
            recognitionTip = "Peças soltas que engatam no mosquetão do cabo da torre: corda trançada, triângulo metálico, barra curta e tornozeleira de velcro.",
            capabilities = listOf(
                "Face pull e Tríceps corda",
                "Remada fechada com triângulo",
                "Abdução e extensão de quadril com tornozeleira"
            ),
            vectorType = EquipmentVectorType.PULLEY_ACCESSORIES
        ),
        GymEquipmentItem(
            id = "smith_machine",
            displayName = "Barra Guiada (Smith Machine)",
            shortLabel = "Smith Machine",
            category = EquipmentCategory.TOWERS_CABLES,
            recognitionTip = "Estrutura com duas colunas verticais metálicas onde uma barra desliza presa em trilhos com travas de segurança laterais.",
            capabilities = listOf(
                "Agachamento guiado estável",
                "Supino reto ou inclinado guiado",
                "Elevação pélvica e avanço controlado"
            ),
            vectorType = EquipmentVectorType.SMITH_MACHINE
        ),

        // --- PERNAS & GLÚTEOS ---
        GymEquipmentItem(
            id = "leg_press",
            displayName = "Leg Press (45° ou Horizontal)",
            shortLabel = "Leg Press",
            category = EquipmentCategory.LEGS_GLUTES,
            recognitionTip = "Aparelho onde você senta ou reclina com as costas apoiadas no encosto e empurra uma plataforma larga com os dois pés.",
            capabilities = listOf(
                "Fortalecimento de quadríceps e glúteos com lombar apoiada",
                "Panturrilha na plataforma",
                "Segurança extra para postura e core pós-parto"
            ),
            vectorType = EquipmentVectorType.LEG_PRESS
        ),
        GymEquipmentItem(
            id = "leg_extension",
            displayName = "Cadeira Extensora",
            shortLabel = "Cadeira Extensora",
            category = EquipmentCategory.LEGS_GLUTES,
            recognitionTip = "Cadeira com encosto e rolo acolchoado apoiado na frente dos tornozelos para estender os joelhos para cima.",
            capabilities = listOf(
                "Isolamento de quadríceps (parte anterior da coxa)",
                "Fortalecimento articular de joelhos",
                "Zero sobrecarga na coluna e na linha alba"
            ),
            vectorType = EquipmentVectorType.LEG_EXTENSION
        ),
        GymEquipmentItem(
            id = "leg_curl",
            displayName = "Mesa ou Cadeira Flexora",
            shortLabel = "Flexora",
            category = EquipmentCategory.LEGS_GLUTES,
            recognitionTip = "Aparelho sentado ou deitado com rolo atrás dos calcanhares para dobrar os joelhos trabalhando a parte de trás da coxa.",
            capabilities = listOf(
                "Posterior de coxa (isquiotibiais)",
                "Equilíbrio muscular com o quadríceps",
                "Versão sentada ideal para proteção pós-cesárea"
            ),
            vectorType = EquipmentVectorType.LEG_CURL
        ),
        GymEquipmentItem(
            id = "abductor_adductor",
            displayName = "Cadeira Abdutora / Adutora",
            shortLabel = "Abdutora / Adutora",
            category = EquipmentCategory.LEGS_GLUTES,
            recognitionTip = "Cadeira com dois apoios acolchoados nas laterais dos joelhos para abrir (abdutora) ou fechar (adutora) as pernas sentado.",
            capabilities = listOf(
                "Glúteo médio e estabilidade de quadril",
                "Adutores (interno de coxa) e assoalho pélvico",
                "Execução sentada super estável"
            ),
            vectorType = EquipmentVectorType.ABDUCTOR_ADDUCTOR
        ),

        // --- BARRAS & PESOS LIVRES ---
        GymEquipmentItem(
            id = "barbell_plates",
            displayName = "Barra Livre de Supino e Anilhas",
            shortLabel = "Barra & Anilhas",
            category = EquipmentCategory.BARS_WEIGHTS,
            recognitionTip = "Barra reta metálica (ou barra W) solta com anilhas/discos de peso e presilhas — usada no banco de supino ou no solo.",
            capabilities = listOf(
                "Supino reto/inclinado com barra",
                "Remada curvada, rosca direta e levantamento terra romeno",
                "Hip thrust (elevação pélvica) com barra"
            ),
            vectorType = EquipmentVectorType.BARBELL_PLATES
        ),
        GymEquipmentItem(
            id = "dumbbells",
            displayName = "Halteres (Pesos Livres)",
            shortLabel = "Halteres",
            category = EquipmentCategory.BARS_WEIGHTS,
            recognitionTip = "Pares de pesos individuais emborrachados ou sextavados organizados no suporte/rack da academia.",
            capabilities = listOf(
                "Elevação lateral e desenvolvimento",
                "Agachamento goblet e avanço",
                "Remada unilateral apoiada e rosca alternada"
            ),
            vectorType = EquipmentVectorType.DUMBBELLS
        ),
        GymEquipmentItem(
            id = "kettlebell",
            displayName = "Kettlebell",
            shortLabel = "Kettlebell",
            category = EquipmentCategory.BARS_WEIGHTS,
            recognitionTip = "Peso de ferro ou emborrachado em formato de esfera com alça fixa na parte superior.",
            capabilities = listOf(
                "Agachamento goblet e terra romeno",
                "Carregada unilateral (farmer walk) para core profundo",
                "Remada unilateral"
            ),
            vectorType = EquipmentVectorType.KETTLEBELL
        ),
        GymEquipmentItem(
            id = "ankle_weights",
            displayName = "Caneleiras com Peso",
            shortLabel = "Caneleiras",
            category = EquipmentCategory.BARS_WEIGHTS,
            recognitionTip = "Faixas acolchoadas com peso interno (1 kg a 5 kg) fechadas com velcro ao redor dos tornozelos.",
            capabilities = listOf(
                "Elevação lateral de perna (glúteo médio)",
                "Extensão de quadril em quatro apoios ou em pé",
                "Flexão de joelho em pé"
            ),
            vectorType = EquipmentVectorType.ANKLE_WEIGHTS
        ),

        // --- CARDIO ---
        GymEquipmentItem(
            id = "treadmill",
            displayName = "Esteira Ergométrica",
            shortLabel = "Esteira",
            category = EquipmentCategory.CARDIO,
            recognitionTip = "Aparelho de caminhada ou corrida com painel frontal e ajuste de velocidade e inclinação.",
            capabilities = listOf(
                "Caminhada inclinada segura pós-parto (baixo impacto)",
                "Aquecimento articular 5–8 min",
                "Cardio moderado ou intervalado"
            ),
            vectorType = EquipmentVectorType.TREADMILL
        ),
        GymEquipmentItem(
            id = "stationary_bike",
            displayName = "Bicicleta Ergométrica (Vertical ou Spinning)",
            shortLabel = "Bicicleta",
            category = EquipmentCategory.CARDIO,
            recognitionTip = "Bicicleta fixa com selim ajustável e seletor de resistência/carga para pedalar sem impacto articular.",
            capabilities = listOf(
                "Cardio sem impacto nas articulações e no assoalho pélvico",
                "Aquecimento de pernas pré-treino",
                "Condicionamento aeróbico progressivo"
            ),
            vectorType = EquipmentVectorType.STATIONARY_BIKE
        ),
        GymEquipmentItem(
            id = "elliptical",
            displayName = "Elíptico (Transport)",
            shortLabel = "Elíptico",
            category = EquipmentCategory.CARDIO,
            recognitionTip = "Aparelho com pedais largos deslizantes e duas hastes verticais móveis para os braços, simulando passada contínua sem impacto.",
            capabilities = listOf(
                "Cardio de corpo inteiro sem impacto",
                "Ativação simultânea de braços e pernas",
                "Excelente opção de baixo impacto pós-parto"
            ),
            vectorType = EquipmentVectorType.ELLIPTICAL
        ),

        // --- CORE & APOIO ---
        GymEquipmentItem(
            id = "adjustable_bench",
            displayName = "Banco Regulável (Reto / Inclinado)",
            shortLabel = "Banco Regulável",
            category = EquipmentCategory.CORE_REHAB,
            recognitionTip = "Banco individual com encosto que levanta em diferentes ângulos (reto, 30°, 45°, 90°).",
            capabilities = listOf(
                "Apoio seguro para costas e ombros com halteres ou barra",
                "Remada serrote apoiada",
                "Elevação pélvica apoiada (hip thrust)"
            ),
            vectorType = EquipmentVectorType.ADJUSTABLE_BENCH
        ),
        GymEquipmentItem(
            id = "mat_bands",
            displayName = "Colchonete e Faixas Elásticas (Mini-Band)",
            shortLabel = "Colchonete & Elásticos",
            category = EquipmentCategory.CORE_REHAB,
            recognitionTip = "Tapete acolchoado de solo e faixas circulares de tecido ou látex usadas nos joelhos/tornozelo.",
            capabilities = listOf(
                "Ativação do transverso e respiração diafragmática",
                "Ponte de glúteos com mini-band",
                "Mobilidade de quadril e alongamento seguro"
            ),
            vectorType = EquipmentVectorType.MAT_BANDS
        ),
        GymEquipmentItem(
            id = "swiss_ball",
            displayName = "Bola Suíça (Pilates / Estabilidade)",
            shortLabel = "Bola Suíça",
            category = EquipmentCategory.CORE_REHAB,
            recognitionTip = "Bola grande inflável de ginástica usada para apoio de parede, postura sentada e estabilidade pélvica.",
            capabilities = listOf(
                "Agachamento apoiado na parede (baixo estresse lombar)",
                "Estabilidade pélvica sentada",
                "Ponte de isquiotibiais controlada"
            ),
            vectorType = EquipmentVectorType.SWISS_BALL
        )
    )

    val defaultSelectedIds: List<String> = listOf(
        "multistation_athletic",
        "pulley_accessories",
        "dumbbells",
        "treadmill",
        "adjustable_bench",
        "mat_bands"
    )

    fun findById(id: String): GymEquipmentItem? =
        items.firstOrNull { it.id.equals(id, ignoreCase = true) }

    fun vectorTypeForKey(equipmentKey: String, equipmentName: String): EquipmentVectorType {
        findById(equipmentKey)?.vectorType?.let { return it }
        val normalized = "$equipmentKey $equipmentName".lowercase()
        return when {
            normalized.contains("smith") || normalized.contains("barra guiada") -> EquipmentVectorType.SMITH_MACHINE
            normalized.contains("leg_press") || normalized.contains("leg press") || normalized.contains("hack") -> EquipmentVectorType.LEG_PRESS
            normalized.contains("extens") -> EquipmentVectorType.LEG_EXTENSION
            normalized.contains("flexor") || normalized.contains("curl") -> EquipmentVectorType.LEG_CURL
            normalized.contains("abdut") || normalized.contains("adut") -> EquipmentVectorType.ABDUCTOR_ADDUCTOR
            normalized.contains("kettlebell") -> EquipmentVectorType.KETTLEBELL
            normalized.contains("caneleir") || normalized.contains("ankle") -> EquipmentVectorType.ANKLE_WEIGHTS
            normalized.contains("barra") || normalized.contains("barbell") || normalized.contains("anilha") || normalized.contains("supino livre") -> EquipmentVectorType.BARBELL_PLATES
            normalized.contains("bicicleta") || normalized.contains("bike") || normalized.contains("spinning") -> EquipmentVectorType.STATIONARY_BIKE
            normalized.contains("elipt") || normalized.contains("elípt") || normalized.contains("transport") -> EquipmentVectorType.ELLIPTICAL
            normalized.contains("esteira") || normalized.contains("treadmill") -> EquipmentVectorType.TREADMILL
            normalized.contains("halter") || normalized.contains("dumbbell") -> EquipmentVectorType.DUMBBELLS
            normalized.contains("banco") || normalized.contains("bench") -> EquipmentVectorType.ADJUSTABLE_BENCH
            normalized.contains("bola") || normalized.contains("swiss") -> EquipmentVectorType.SWISS_BALL
            normalized.contains("colchonete") || normalized.contains("faixa") || normalized.contains("band") || normalized.contains("solo") || normalized.contains("tapete") -> EquipmentVectorType.MAT_BANDS
            normalized.contains("corda") || normalized.contains("triângulo") || normalized.contains("triangulo") || normalized.contains("tornozeleira") || normalized.contains("acessório") || normalized.contains("trx") -> EquipmentVectorType.PULLEY_ACCESSORIES
            normalized.contains("polia") || normalized.contains("torre") || normalized.contains("estaç") || normalized.contains("estac") || normalized.contains("puxador") || normalized.contains("crossover") || normalized.contains("remada") -> EquipmentVectorType.MULTISTATION_ATHLETIC
            else -> EquipmentVectorType.CUSTOM_GENERIC
        }
    }

    fun vectorTypeForCustom(item: CustomEquipmentItem): EquipmentVectorType {
        val matched = vectorTypeForKey(item.id, "${item.name} ${item.recognitionTip}")
        if (matched != EquipmentVectorType.CUSTOM_GENERIC) return matched
        val cat = item.category.lowercase()
        return when {
            cat.contains("torre") || cat.contains("polia") -> EquipmentVectorType.MULTISTATION_ATHLETIC
            cat.contains("perna") || cat.contains("glút") -> EquipmentVectorType.LEG_PRESS
            cat.contains("barra") || cat.contains("peso") -> EquipmentVectorType.BARBELL_PLATES
            cat.contains("cardio") -> EquipmentVectorType.TREADMILL
            cat.contains("core") || cat.contains("apoio") -> EquipmentVectorType.ADJUSTABLE_BENCH
            else -> EquipmentVectorType.CUSTOM_GENERIC
        }
    }

    fun buildPromptInventory(config: GymEquipmentConfig): String {
        val selected = items.filter { it.id in config.selectedIds }
        val lines = buildList {
            selected.forEach { item ->
                add("- ${item.displayName} (chave: ${item.id}): ${item.capabilities.joinToString(", ")}")
            }
            config.customEquipment.forEach { custom ->
                val caps = custom.capabilities.joinToString(", ").ifBlank { "uso geral na academia" }
                add("- ${custom.name} (chave: ${custom.id}, personalizado): $caps")
            }
            if (config.customItems.isNotEmpty()) {
                add("- Itens extras informados: ${config.customItems.joinToString(", ")}")
            }
            add("- Carga máxima dos halteres disponíveis: até ${config.maxDumbbellKg} kg cada")
            if (config.gymNotes.isNotBlank()) {
                add("- Observações do condomínio: ${config.gymNotes}")
            }
        }
        return if (lines.isEmpty()) {
            "- Estação Multifuncional com polia alta e baixa, halteres leves e esteira"
        } else {
            lines.joinToString("\n")
        }
    }
}
