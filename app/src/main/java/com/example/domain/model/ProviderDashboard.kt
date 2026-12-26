package com.example.domain.model

data class ProviderAvailability(
    val acceptingBookings: Boolean = true,
    val days: List<Int> = listOf(1, 3, 5), // 1 = Lun .. 7 = Dom
    val startHour: Int = 18,
    val endHour: Int = 21,
    val note: String = "",
    val updatedAt: Long? = null
) {
    val isConfigured: Boolean
        get() = days.isNotEmpty() && endHour > startHour

    val summaryLabel: String
        get() = ProviderAvailabilityCodec.formatSummary(this)
}

object ProviderAvailabilityCodec {
    private const val PREFIX = "v1"
    private const val MAX_NOTE_LENGTH = 200

    val ALL_DAYS: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7)

    fun dayLetter(day: Int): String = when (day) {
        1 -> "L"
        2 -> "M"
        3 -> "X"
        4 -> "J"
        5 -> "V"
        6 -> "S"
        7 -> "D"
        else -> ""
    }

    fun dayShortLabel(day: Int): String = when (day) {
        1 -> "Lun"
        2 -> "Mar"
        3 -> "Mié"
        4 -> "Jue"
        5 -> "Vie"
        6 -> "Sáb"
        7 -> "Dom"
        else -> ""
    }

    fun formatHour(hour: Int): String {
        val clamped = hour.coerceIn(0, 24)
        return "%02d:00".format(clamped)
    }

    fun sanitize(input: ProviderAvailability): ProviderAvailability {
        val cleanDays = input.days.filter { it in 1..7 }.distinct().sorted()
        val safeStart = input.startHour.coerceIn(0, 23)
        val safeEnd = input.endHour.coerceIn(safeStart + 1, 24)
        val safeNote = input.note.trim().replace("\n", " ").take(MAX_NOTE_LENGTH)
        return ProviderAvailability(
            acceptingBookings = input.acceptingBookings,
            days = cleanDays,
            startHour = safeStart,
            endHour = safeEnd,
            note = safeNote,
            updatedAt = input.updatedAt
        )
    }

    fun formatSummary(availability: ProviderAvailability): String {
        val clean = sanitize(availability)
        if (!clean.acceptingBookings) {
            return "Agenda pausada temporalmente"
        }
        if (clean.days.isEmpty()) {
            return "Sin días configurados"
        }
        val daysText = when {
            clean.days == ALL_DAYS -> "Todos los días"
            clean.days == listOf(1, 2, 3, 4, 5) -> "Lun a Vie"
            clean.days == listOf(6, 7) -> "Fines de semana"
            else -> clean.days.joinToString(", ") { dayShortLabel(it) }
        }
        return "$daysText · ${formatHour(clean.startHour)}–${formatHour(clean.endHour)}"
    }

    fun encode(availability: ProviderAvailability): String {
        val clean = sanitize(availability)
        val daysStr = clean.days.joinToString(",")
        val encodedNote = clean.note
            .replace("%", "%25")
            .replace("|", "%7C")
            .replace(";", "%3B")
            .replace("=", "%3D")
        val updatedPart = clean.updatedAt?.toString().orEmpty()
        return "$PREFIX|accepting=${if (clean.acceptingBookings) 1 else 0}|days=$daysStr|start=${clean.startHour}|end=${clean.endHour}|note=$encodedNote|updated=$updatedPart"
    }

    fun decode(raw: String?): ProviderAvailability {
        if (raw.isNullOrBlank() || !raw.startsWith("$PREFIX|")) {
            return ProviderAvailability()
        }
        val map = raw.removePrefix("$PREFIX|")
            .split("|")
            .mapNotNull { token ->
                val idx = token.indexOf('=')
                if (idx <= 0) null else token.substring(0, idx) to token.substring(idx + 1)
            }
            .toMap()

        val accepting = map["accepting"] != "0"
        val days = map["days"].orEmpty()
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .distinct()
            .sorted()
        val start = map["start"]?.toIntOrNull() ?: 18
        val end = map["end"]?.toIntOrNull() ?: 21
        val note = map["note"].orEmpty()
            .replace("%3D", "=")
            .replace("%3B", ";")
            .replace("%7C", "|")
            .replace("%25", "%")
        val updated = map["updated"]?.toLongOrNull()

        return sanitize(
            ProviderAvailability(
                acceptingBookings = accepting,
                days = days,
                startHour = start,
                endHour = end,
                note = note,
                updatedAt = updated
            )
        )
    }
}

data class ProviderEarningsSummary(
    val completedClp: Int = 0,
    val acceptedClp: Int = 0,
    val pendingClp: Int = 0,
    val mentorshipCompletedClp: Int = 0,
    val otherCompletedClp: Int = 0,
    val completedCount: Int = 0,
    val acceptedCount: Int = 0,
    val pendingCount: Int = 0,
    val rejectedCount: Int = 0,
    val mentorshipPendingCount: Int = 0,
    val mentorshipTotalCount: Int = 0,
    val totalRequestsCount: Int = 0
) {
    val projectedTotalClp: Int
        get() = completedClp + acceptedClp

    val totalPipelineClp: Int
        get() = completedClp + acceptedClp + pendingClp

    val averageTicketClp: Int
        get() {
            val billableCount = completedCount + acceptedCount
            return if (billableCount == 0) 0 else projectedTotalClp / billableCount
        }
}

fun computeProviderEarnings(
    requests: List<RitualRequestItem>,
    providerId: String
): ProviderEarningsSummary {
    val mine = requests.filter { it.practitionerId == providerId }
    var completedClp = 0
    var acceptedClp = 0
    var pendingClp = 0
    var mentorshipCompletedClp = 0
    var otherCompletedClp = 0
    var completedCount = 0
    var acceptedCount = 0
    var pendingCount = 0
    var rejectedCount = 0
    var mentorshipPendingCount = 0
    var mentorshipTotalCount = 0

    for (req in mine) {
        val safePrice = req.priceClp.coerceAtLeast(0)
        val isMentorship = req.ritualType == RitualType.MENTORIA
        if (isMentorship) mentorshipTotalCount++

        when (req.status) {
            RitualRequestStatus.COMPLETED -> {
                completedClp += safePrice
                completedCount++
                if (isMentorship) mentorshipCompletedClp += safePrice else otherCompletedClp += safePrice
            }
            RitualRequestStatus.ACCEPTED -> {
                acceptedClp += safePrice
                acceptedCount++
            }
            RitualRequestStatus.PENDING -> {
                pendingClp += safePrice
                pendingCount++
                if (isMentorship) mentorshipPendingCount++
            }
            RitualRequestStatus.REJECTED -> {
                rejectedCount++
            }
        }
    }

    return ProviderEarningsSummary(
        completedClp = completedClp,
        acceptedClp = acceptedClp,
        pendingClp = pendingClp,
        mentorshipCompletedClp = mentorshipCompletedClp,
        otherCompletedClp = otherCompletedClp,
        completedCount = completedCount,
        acceptedCount = acceptedCount,
        pendingCount = pendingCount,
        rejectedCount = rejectedCount,
        mentorshipPendingCount = mentorshipPendingCount,
        mentorshipTotalCount = mentorshipTotalCount,
        totalRequestsCount = mine.size
    )
}
