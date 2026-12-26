package com.example

import com.example.domain.model.RITUAL_DURATION_PRESETS_MIN
import com.example.domain.model.RITUAL_MODALITY_OPTIONS
import com.example.domain.model.RITUAL_PRICE_PRESETS_CLP
import com.example.domain.model.RITUAL_SERVICE_TEMPLATES
import com.example.domain.model.RitualType
import com.example.domain.model.formatDurationEs
import com.example.domain.model.validateRitualServiceDraft
import com.example.domain.model.validateVerificationRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PractitionerTemplatesTest {

    @Test
    fun allTemplatesCoverEveryRitualTypeAndAreValid() {
        val coveredTypes = RITUAL_SERVICE_TEMPLATES.map { it.ritualType }.toSet()
        assertEquals(RitualType.entries.toSet(), coveredTypes)

        val uniqueIds = RITUAL_SERVICE_TEMPLATES.map { it.id }.toSet()
        assertEquals(RITUAL_SERVICE_TEMPLATES.size, uniqueIds.size)

        RITUAL_SERVICE_TEMPLATES.forEach { tpl ->
            val validation = validateRitualServiceDraft(
                title = tpl.title,
                priceClp = tpl.suggestedPriceClp,
                description = tpl.description
            )
            assertNull("Template ${tpl.id} should be valid but got: $validation", validation)
            assertTrue(tpl.durationMinutes in RITUAL_DURATION_PRESETS_MIN)
            assertTrue(tpl.modality in RITUAL_MODALITY_OPTIONS)
        }
    }

    @Test
    fun pricePresetsAndDurationFormatterAreValid() {
        assertTrue(RITUAL_PRICE_PRESETS_CLP.isNotEmpty())
        assertTrue(RITUAL_PRICE_PRESETS_CLP.all { it > 0 })
        assertEquals(RITUAL_PRICE_PRESETS_CLP.sorted(), RITUAL_PRICE_PRESETS_CLP)
        assertEquals("", formatDurationEs(0))
        assertEquals("45 min", formatDurationEs(45))
        assertEquals("1h", formatDurationEs(60))
        assertEquals("1h 30 min", formatDurationEs(90))
    }

    @Test
    fun validateRitualServiceDraftAndVerificationRequests() {
        assertNotNull(validateRitualServiceDraft("ab", 15_000, "Descripción válida para el ritual."))
        assertNotNull(validateRitualServiceDraft("Tarot", 0, "Descripción válida para el ritual."))
        assertNotNull(validateRitualServiceDraft("Tarot", 15_000, "Corta"))
        assertNull(validateRitualServiceDraft("Mentoría lunar", 35_000, "Sesión individual con guía práctica y seguimiento."))

        assertNotNull(validateVerificationRequest("ab", "Experiencia suficiente para revisión."))
        assertNotNull(validateVerificationRequest("Tarot", "Muy corta"))
        assertNull(validateVerificationRequest("Tarot y mentoría", "Más de 4 años acompañando lecturas y talleres grupales."))
    }
}
