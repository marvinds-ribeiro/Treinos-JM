package com.example.domain

data class DiastasisBlockedRule(
    val title: String,
    val whyBlocked: String,
    val safeAlternative: String
)

/**
 * Regras de proteção pós-parto mostradas no guia do app.
 * A filtragem em si acontece na biblioteca: cada exercício carrega sua classificação
 * (liberado, com cautela ou bloqueado) e o gerador só usa o que o perfil permite.
 */
object DiastasisSafetyEngine {

    val blockedRules: List<DiastasisBlockedRule> = listOf(
        DiastasisBlockedRule(
            title = "Abdominais tradicionais",
            whyBlocked = "Dobrar o tronco contra a resistência empurra a parede da barriga para fora e pode abrir mais a diástase.",
            safeAlternative = "Respiração com ativação do core profundo, dead bug suave e Pallof press na polia."
        ),
        DiastasisBlockedRule(
            title = "Prancha de frente e flexão de braço no chão",
            whyBlocked = "De barriga para baixo, a gravidade puxa o abdômen e ele pode estufar em cone sobre a cicatriz.",
            safeAlternative = "Flexão com as mãos no banco ou na parede e exercícios sentados na estação."
        ),
        DiastasisBlockedRule(
            title = "Elevação das duas pernas esticadas",
            whyBlocked = "A alavanca longa das pernas sobrecarrega o abdômen e arqueia a lombar.",
            safeAlternative = "Marcha deitada, uma perna por vez, e deslizamento de calcanhar."
        ),
        DiastasisBlockedRule(
            title = "Corrida, saltos e impacto",
            whyBlocked = "O assoalho pélvico e a parede abdominal ainda estão se recuperando; o impacto repetido aumenta a pressão.",
            safeAlternative = "Caminhada inclinada na esteira, bicicleta ou elíptico."
        ),
        DiastasisBlockedRule(
            title = "Cargas que pedem prender o ar",
            whyBlocked = "Travar a respiração no esforço dispara a pressão contra a barriga e o assoalho pélvico.",
            safeAlternative = "Carga em que dá para soltar o ar durante todo o esforço."
        )
    )

    val clinicalCheckpoints: List<Pair<String, String>> = listOf(
        "Olhe a barriga" to
            "Se aparecer um cone ou uma crista no meio da barriga durante a repetição, diminua a carga ou troque o exercício.",
        "Solte o ar no esforço" to
            "Puxe o ar antes de começar e solte devagar enquanto empurra ou puxa, como quem assopra uma vela. Nunca prenda o ar.",
        "Respeite a cicatriz" to
            "Qualquer ardência, puxão ou pressão na região da cesárea é sinal para parar o exercício e conversar com quem acompanha você."
    )
}
