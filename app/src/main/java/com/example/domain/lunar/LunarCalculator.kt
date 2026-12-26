package com.example.domain.lunar

import com.example.domain.model.Hemisphere
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

enum class LunarPhaseKey(val displayName: String) {
    NEW("Luna nueva"),
    WAXING_CRESCENT("Creciente cóncava"),
    FIRST_QUARTER("Cuarto creciente"),
    WAXING_GIBBOUS("Gibosa creciente"),
    FULL("Luna llena"),
    WANING_GIBBOUS("Gibosa menguante"),
    LAST_QUARTER("Cuarto menguante"),
    WANING_CRESCENT("Menguante cóncava")
}

data class LunarStatus(
    val phaseKey: LunarPhaseKey,
    val phaseName: String,
    val illuminationPercent: Int,
    val lunarAgeDays: Double,
    val phaseFraction: Double,
    val daysToNextFullMoon: Double,
    val daysToNextNewMoon: Double,
    val gmtOffsetLabel: String,
    val timeZoneId: String,
    val localDateTimeLabel: String,
    val hemisphere: Hemisphere
)

object LunarCalculator {
    // Epoca astronomica de referencia (Luna Nueva UTC: 2000-01-06 18:14:00 UTC)
    private const val REFERENCE_NEW_MOON_UTC_MS = 947182440000L
    const val SYNODIC_MONTH_DAYS = 29.53058867
    private const val MS_PER_DAY = 86_400_000.0

    fun calculate(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        hemisphere: Hemisphere = Hemisphere.NORTH
    ): LunarStatus {
        val elapsedDays = (nowMillis - REFERENCE_NEW_MOON_UTC_MS) / MS_PER_DAY
        val rawMod = elapsedDays % SYNODIC_MONTH_DAYS
        val lunarAgeDays = if (rawMod < 0.0) rawMod + SYNODIC_MONTH_DAYS else rawMod
        val phaseFraction = (lunarAgeDays / SYNODIC_MONTH_DAYS).coerceIn(0.0, 1.0)

        val illumination = ((1.0 - cos(2.0 * PI * phaseFraction)) / 2.0 * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        val phaseKey = when {
            phaseFraction < 0.03 || phaseFraction >= 0.97 -> LunarPhaseKey.NEW
            phaseFraction < 0.22 -> LunarPhaseKey.WAXING_CRESCENT
            phaseFraction < 0.28 -> LunarPhaseKey.FIRST_QUARTER
            phaseFraction < 0.47 -> LunarPhaseKey.WAXING_GIBBOUS
            phaseFraction < 0.53 -> LunarPhaseKey.FULL
            phaseFraction < 0.72 -> LunarPhaseKey.WANING_GIBBOUS
            phaseFraction < 0.78 -> LunarPhaseKey.LAST_QUARTER
            else -> LunarPhaseKey.WANING_CRESCENT
        }

        val halfCycle = SYNODIC_MONTH_DAYS / 2.0
        val daysToFull = if (lunarAgeDays <= halfCycle) {
            halfCycle - lunarAgeDays
        } else {
            (SYNODIC_MONTH_DAYS - lunarAgeDays) + halfCycle
        }
        val daysToNew = (SYNODIC_MONTH_DAYS - lunarAgeDays).coerceAtLeast(0.0)

        val offsetMs = timeZone.getOffset(nowMillis)
        val totalMinutes = offsetMs / 60_000
        val sign = if (totalMinutes >= 0) "+" else "-"
        val absMinutes = kotlin.math.abs(totalMinutes)
        val hours = absMinutes / 60
        val minutes = absMinutes % 60
        val gmtOffsetLabel = String.format(Locale.US, "GMT%s%02d:%02d", sign, hours, minutes)

        val formatter = SimpleDateFormat("dd MMM · HH:mm", Locale("es", "ES")).apply {
            this.timeZone = timeZone
        }

        return LunarStatus(
            phaseKey = phaseKey,
            phaseName = phaseKey.displayName,
            illuminationPercent = illumination,
            lunarAgeDays = lunarAgeDays,
            phaseFraction = phaseFraction,
            daysToNextFullMoon = daysToFull,
            daysToNextNewMoon = daysToNew,
            gmtOffsetLabel = gmtOffsetLabel,
            timeZoneId = timeZone.id,
            localDateTimeLabel = formatter.format(Date(nowMillis)),
            hemisphere = hemisphere
        )
    }
}
