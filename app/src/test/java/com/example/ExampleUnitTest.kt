package com.example

import com.example.domain.lunar.LunarCalculator
import com.example.domain.lunar.LunarPhaseKey
import com.example.domain.model.Hemisphere
import com.example.domain.model.RitualType
import com.example.domain.model.UserRole
import com.example.domain.model.directConversationKey
import com.example.domain.tarot.DailyCardState
import com.example.domain.tarot.DailyTarotDeck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class ExampleUnitTest {
    @Test
    fun lunarCalculator_referenceNewMoon_isNewMoon() {
        val refUtc = 947182440000L // 2000-01-06T18:14:00Z
        val status = LunarCalculator.calculate(
            nowMillis = refUtc,
            timeZone = TimeZone.getTimeZone("America/Mexico_City"),
            hemisphere = Hemisphere.NORTH
        )
        assertEquals(LunarPhaseKey.NEW, status.phaseKey)
        assertEquals(0, status.illuminationPercent)
        assertTrue(status.gmtOffsetLabel.startsWith("GMT"))
    }

    @Test
    fun lunarCalculator_halfSynodicMonth_isFullMoon() {
        val refUtc = 947182440000L
        val halfCycleMs = (LunarCalculator.SYNODIC_MONTH_DAYS / 2.0 * 86_400_000.0).toLong()
        val status = LunarCalculator.calculate(
            nowMillis = refUtc + halfCycleMs,
            timeZone = TimeZone.getTimeZone("America/Argentina/Buenos_Aires"),
            hemisphere = Hemisphere.SOUTH
        )
        assertEquals(LunarPhaseKey.FULL, status.phaseKey)
        assertEquals(100, status.illuminationPercent)
        assertEquals(Hemisphere.SOUTH, status.hemisphere)
        assertEquals("GMT-03:00", status.gmtOffsetLabel)
    }

    @Test
    fun lunarCalculator_beforeReferenceDate_handlesNegativeModuloCleanly() {
        val beforeRef = 947182440000L - (5 * 86_400_000L)
        val status = LunarCalculator.calculate(nowMillis = beforeRef)
        assertTrue(status.lunarAgeDays in 0.0..LunarCalculator.SYNODIC_MONTH_DAYS)
        assertTrue(status.illuminationPercent in 0..100)
    }

    @Test
    fun dailyTarotDeck_has22UniqueArcana_andRespectsDayLock() {
        assertEquals(22, DailyTarotDeck.cards.size)
        assertEquals(22, DailyTarotDeck.cards.map { it.name }.toSet().size)
        assertEquals(DailyTarotDeck.cards.first(), DailyTarotDeck.cardAt(22))

        val lockedToday = DailyCardState(todayKey = "2026-12-17", lockedDateKey = "2026-12-17", lockedCardIndex = 17)
        assertTrue(lockedToday.isRevealedToday)
        assertNotNull(lockedToday.revealedCard)
        assertEquals("La Estrella", lockedToday.revealedCard?.name)

        val lockedYesterday = DailyCardState(todayKey = "2026-12-18", lockedDateKey = "2026-12-17", lockedCardIndex = 17)
        assertFalse(lockedYesterday.isRevealedToday)
        assertNull(lockedYesterday.revealedCard)
    }

    @Test
    fun rolesAndRitualTypes_parseFallbackCleanly() {
        assertEquals(UserRole.PRACTITIONER, UserRole.fromId("practitioner"))
        assertEquals(UserRole.CLIENT, UserRole.fromId("unknown"))
        assertEquals(RitualType.PROTECCION, RitualType.fromLabel("Protección"))
        assertEquals(RitualType.LIMPIEZA, RitualType.fromLabel("otra_cosa"))
    }

    @Test
    fun directConversationKey_isSymmetric() {
        val keyAB = directConversationKey("user_selene", "user_mateo")
        val keyBA = directConversationKey("user_mateo", "user_selene")
        assertEquals(keyAB, keyBA)
        assertEquals("user_mateo__user_selene", keyAB)
    }
}
