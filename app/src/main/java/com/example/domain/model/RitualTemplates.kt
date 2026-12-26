package com.example.domain.model

data class RitualServiceTemplate(
    val id: String,
    val chipLabel: String,
    val title: String,
    val ritualType: RitualType,
    val suggestedPriceClp: Int,
    val description: String,
    val durationMinutes: Int = 60,
    val modality: String = "Online"
)

val RITUAL_SERVICE_TEMPLATES: List<RitualServiceTemplate> = listOf(
    RitualServiceTemplate(
        id = "tpl_mentoria_1a1",
        chipLabel = "Mentoría 1:1",
        title = "Mentoría personalizada de práctica",
        ritualType = RitualType.MENTORIA,
        suggestedPriceClp = 35_000,
        description = "Sesión individual de acompañamiento para ordenar tu práctica, resolver dudas y armar un plan realista de estudio y autocuidado.",
        durationMinutes = 60,
        modality = "Online"
    ),
    RitualServiceTemplate(
        id = "tpl_lectura_profunda",
        chipLabel = "Lectura profunda",
        title = "Lectura integral con guía escrita",
        ritualType = RitualType.LECTURA,
        suggestedPriceClp = 25_000,
        description = "Lectura enfocada en tu consulta actual (tarot, oráculo o simbología) con devolución detallada y preguntas de cierre.",
        durationMinutes = 45,
        modality = "Online"
    ),
    RitualServiceTemplate(
        id = "tpl_taller_grupal",
        chipLabel = "Taller práctico",
        title = "Taller práctico en grupo reducido",
        ritualType = RitualType.TALLER,
        suggestedPriceClp = 20_000,
        description = "Encuentro formativo con guía descargable, ejercicios paso a paso y espacio abierto para dudas en vivo.",
        durationMinutes = 90,
        modality = "Online"
    ),
    RitualServiceTemplate(
        id = "tpl_limpieza_hogar",
        chipLabel = "Limpieza de hogar",
        title = "Limpieza energética de hogar",
        ritualType = RitualType.LIMPIEZA,
        suggestedPriceClp = 25_000,
        description = "Sahumo y armonización a distancia del espacio. Incluye guía breve de mantención posterior y cierre con devolución por mensaje.",
        durationMinutes = 60,
        modality = "Online"
    ),
    RitualServiceTemplate(
        id = "tpl_tarot_3",
        chipLabel = "Tarot 3 preguntas",
        title = "Lectura de Tarot (3 preguntas)",
        ritualType = RitualType.TAROT,
        suggestedPriceClp = 15_000,
        description = "Tirada enfocada en tres consultas puntuales. Envío foto de las cartas y explicación detallada por mensaje directo.",
        durationMinutes = 30,
        modality = "Online"
    ),
    RitualServiceTemplate(
        id = "tpl_proteccion",
        chipLabel = "Protección",
        title = "Protección personal y resguardo",
        ritualType = RitualType.PROTECCION,
        suggestedPriceClp = 20_000,
        description = "Trabajo de corte y sello protector para una persona. Incluye velación guiada y recomendaciones simples de cuidado.",
        durationMinutes = 60,
        modality = "Online"
    ),
    RitualServiceTemplate(
        id = "tpl_apertura",
        chipLabel = "Apertura",
        title = "Apertura de caminos",
        ritualType = RitualType.APERTURA,
        suggestedPriceClp = 30_000,
        description = "Ritual orientado a destrabar proyectos, estudios o nuevas etapas. Se coordina fecha lunar y confirmación por chat.",
        durationMinutes = 60,
        modality = "Online"
    ),
    RitualServiceTemplate(
        id = "tpl_armonizacion",
        chipLabel = "Vínculos",
        title = "Armonización de vínculos",
        ritualType = RitualType.AMOR,
        suggestedPriceClp = 35_000,
        description = "Trabajo respetuoso para suavizar tensiones y favorecer el diálogo en una relación. No implica amarres ni coerción.",
        durationMinutes = 60,
        modality = "Online"
    ),
    RitualServiceTemplate(
        id = "tpl_prosperidad",
        chipLabel = "Prosperidad",
        title = "Ritual de prosperidad y trabajo",
        ritualType = RitualType.PROSPERIDAD,
        suggestedPriceClp = 28_000,
        description = "Ofrenda y velación para impulsar estabilidad económica, clientes o búsqueda laboral. Incluye informe al finalizar.",
        durationMinutes = 60,
        modality = "Online"
    )
)

val RITUAL_PRICE_PRESETS_CLP: List<Int> = listOf(
    15_000,
    20_000,
    25_000,
    35_000,
    50_000
)

val RITUAL_DURATION_PRESETS_MIN: List<Int> = listOf(30, 45, 60, 90, 120)

val RITUAL_MODALITY_OPTIONS: List<String> = listOf("Online", "Presencial", "Online / Presencial")

fun formatDurationEs(durationMinutes: Int): String {
    if (durationMinutes <= 0) return ""
    val hours = durationMinutes / 60
    val mins = durationMinutes % 60
    return when {
        hours > 0 && mins == 0 -> "${hours}h"
        hours > 0 -> "${hours}h ${mins} min"
        else -> "$mins min"
    }
}

fun validateRitualServiceDraft(
    title: String,
    priceClp: Int,
    description: String
): String? {
    if (title.trim().length < 3) {
        return "Escribe un nombre de al menos 3 caracteres."
    }
    if (priceClp <= 0) {
        return "Ingresa un precio en CLP mayor a 0."
    }
    if (description.trim().length < 10) {
        return "Describe qué incluye (mínimo 10 caracteres)."
    }
    return null
}

fun validateVerificationRequest(
    specialty: String,
    credentialsNote: String
): String? {
    if (specialty.trim().length < 3) {
        return "Indica tu especialidad principal (mínimo 3 caracteres)."
    }
    if (credentialsNote.trim().length < 15) {
        return "Cuéntanos brevemente tu experiencia o referencias (mínimo 15 caracteres)."
    }
    return null
}
