package com.example.domain.tarot

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyTarotCard(
    val index: Int,
    val numeral: String,
    val name: String,
    val briefDescription: String
)

data class DailyCardState(
    val todayKey: String,
    val lockedDateKey: String?,
    val lockedCardIndex: Int?
) {
    val isRevealedToday: Boolean
        get() = lockedDateKey == todayKey && lockedCardIndex != null

    val revealedCard: DailyTarotCard?
        get() = if (isRevealedToday) {
            DailyTarotDeck.cardAt(lockedCardIndex!!)
        } else {
            null
        }
}

object DailyTarotDeck {
    val cards: List<DailyTarotCard> = listOf(
        DailyTarotCard(
            index = 0,
            numeral = "0",
            name = "El Loco",
            briefDescription = "Jornada propicia para dar un paso nuevo sin cargas antiguas. Confía en tu criterio y mantén la mente ligera."
        ),
        DailyTarotCard(
            index = 1,
            numeral = "I",
            name = "El Mago",
            briefDescription = "Cuentas con las herramientas necesarias para concretar lo que planeas. Pasa de la intención a una acción clara hoy."
        ),
        DailyTarotCard(
            index = 2,
            numeral = "II",
            name = "La Sacerdotisa",
            briefDescription = "Día de observación serena antes de responder. Escucha tu intuición y resguarda tus proyectos en discreción."
        ),
        DailyTarotCard(
            index = 3,
            numeral = "III",
            name = "La Emperatriz",
            briefDescription = "Energía fértil para crear, cuidar tu entorno y nutrir vínculos sinceros. Dedica tiempo a algo que florezca con calma."
        ),
        DailyTarotCard(
            index = 4,
            numeral = "IV",
            name = "El Emperador",
            briefDescription = "Orden, estructura y límites firmes te darán tranquilidad hoy. Prioriza lo esencial y sostén tu palabra."
        ),
        DailyTarotCard(
            index = 5,
            numeral = "V",
            name = "El Hierofante",
            briefDescription = "Busca el consejo de una fuente confiable o apóyate en una práctica constante. La disciplina sencilla da frutos."
        ),
        DailyTarotCard(
            index = 6,
            numeral = "VI",
            name = "Los Enamorados",
            briefDescription = "Momento de elegir en coherencia con lo que valoras de verdad. Busca acuerdos honestos y evita las dudas prolongadas."
        ),
        DailyTarotCard(
            index = 7,
            numeral = "VII",
            name = "El Carro",
            briefDescription = "Avance decidido si mantienes el enfoque en una sola dirección. Canaliza tu impulso sin dispersarte."
        ),
        DailyTarotCard(
            index = 8,
            numeral = "VIII",
            name = "La Fuerza",
            briefDescription = "La templanza y el trato amable superan hoy cualquier choque frontal. Sostén tu centro ante situaciones exigentes."
        ),
        DailyTarotCard(
            index = 9,
            numeral = "IX",
            name = "El Ermitaño",
            briefDescription = "Una pausa breve en silencio te ayudará a ordenar ideas. No hace falta apurar respuestas que necesitan madurar."
        ),
        DailyTarotCard(
            index = 10,
            numeral = "X",
            name = "La Rueda de la Fortuna",
            briefDescription = "Movimiento imprevisto en la rutina que abre una oportunidad distinta. Adapta el paso con soltura."
        ),
        DailyTarotCard(
            index = 11,
            numeral = "XI",
            name = "La Justicia",
            briefDescription = "Evalúa los hechos con objetividad antes de decidir. La claridad y el equilibrio hoy evitan malentendidos."
        ),
        DailyTarotCard(
            index = 12,
            numeral = "XII",
            name = "El Colgado",
            briefDescription = "Mirar el problema desde otro ángulo destraba el camino. Acepta una demora breve como tiempo de perspectiva."
        ),
        DailyTarotCard(
            index = 13,
            numeral = "XIII",
            name = "La Muerte",
            briefDescription = "Cierre natural de una etapa o hábito que ya cumplió su ciclo. Haz espacio para lo nuevo soltando sin aferrarte."
        ),
        DailyTarotCard(
            index = 14,
            numeral = "XIV",
            name = "La Templanza",
            briefDescription = "Armonía entre extremos y ritmo pausado. Combina paciencia con constancia para recuperar tu bienestar."
        ),
        DailyTarotCard(
            index = 15,
            numeral = "XV",
            name = "El Diablo",
            briefDescription = "Observa qué atadura, prisa o costumbre te está restando calma. Reconocerla con lucidez te devuelve el control."
        ),
        DailyTarotCard(
            index = 16,
            numeral = "XVI",
            name = "La Torre",
            briefDescription = "Una verdad clara despeja falsas seguridades. Aunque incomode al inicio, deja terreno firme para reconstruir."
        ),
        DailyTarotCard(
            index = 17,
            numeral = "XVII",
            name = "La Estrella",
            briefDescription = "Renovación tranquila y esperanza realista. Confía en el proceso que estás sembrando paso a paso."
        ),
        DailyTarotCard(
            index = 18,
            numeral = "XVIII",
            name = "La Luna",
            briefDescription = "Las emociones pueden amplificar sombras hoy; no saques conclusiones apresuradas sin verificar los hechos."
        ),
        DailyTarotCard(
            index = 19,
            numeral = "XIX",
            name = "El Sol",
            briefDescription = "Claridad, vitalidad y acuerdos transparentes. Comparte tu trabajo o alegría con naturalidad."
        ),
        DailyTarotCard(
            index = 20,
            numeral = "XX",
            name = "El Juicio",
            briefDescription = "Despertar a una decisión importante que venías postergando. Perdona errores pasados y responde al llamado."
        ),
        DailyTarotCard(
            index = 21,
            numeral = "XXI",
            name = "El Mundo",
            briefDescription = "Sensación de cierre logrado e integración. Reconoce el camino recorrido antes de iniciar el siguiente ciclo."
        )
    )

    fun cardAt(index: Int): DailyTarotCard =
        cards[index.mod(cards.size)]

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
}
