package com.example

import com.example.domain.model.ProviderAvailability
import com.example.domain.model.ProviderAvailabilityCodec
import com.example.domain.model.RitualRequestItem
import com.example.domain.model.RitualRequestStatus
import com.example.domain.model.RitualType
import com.example.domain.model.computeProviderEarnings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderDashboardTest {

    @Test
    fun availabilityCodec_roundTripsAndEscapesSpecialCharacters() {
        val original = ProviderAvailability(
            acceptingBookings = true,
            days = listOf(5, 1, 3, 3),
            startHour = 18,
            endHour = 21,
            note = "Hora Chile | Online=Sí; cupos 100%",
            updatedAt = 1_700_000_000_000L
        )
        val encoded = ProviderAvailabilityCodec.encode(original)
        val decoded = ProviderAvailabilityCodec.decode(encoded)

        assertTrue(decoded.acceptingBookings)
        assertEquals(listOf(1, 3, 5), decoded.days)
        assertEquals(18, decoded.startHour)
        assertEquals(21, decoded.endHour)
        assertEquals("Hora Chile | Online=Sí; cupos 100%", decoded.note)
        assertEquals(1_700_000_000_000L, decoded.updatedAt)
        assertEquals("Lun, Mié, Vie · 18:00–21:00", decoded.summaryLabel)
    }

    @Test
    fun availabilityCodec_sanitizesBoundsAndFormatsPresets() {
        val invalid = ProviderAvailability(
            acceptingBookings = true,
            days = listOf(0, 1, 2, 3, 4, 5, 9),
            startHour = 22,
            endHour = 10,
            note = "a".repeat(250)
        )
        val sanitized = ProviderAvailabilityCodec.sanitize(invalid)

        assertEquals(listOf(1, 2, 3, 4, 5), sanitized.days)
        assertEquals(22, sanitized.startHour)
        assertEquals(23, sanitized.endHour)
        assertEquals(200, sanitized.note.length)
        assertEquals("Lun a Vie · 22:00–23:00", sanitized.summaryLabel)

        val weekend = ProviderAvailability(acceptingBookings = true, days = listOf(6, 7), startHour = 10, endHour = 14)
        assertEquals("Fines de semana · 10:00–14:00", weekend.summaryLabel)

        val paused = weekend.copy(acceptingBookings = false)
        assertFalse(paused.acceptingBookings)
        assertEquals("Agenda pausada temporalmente", paused.summaryLabel)
    }

    @Test
    fun computeProviderEarnings_aggregatesOnlyTargetProviderAndSplitsMentorships() {
        val requests = listOf(
            sampleRequest("r1", "p1", RitualType.MENTORIA, 35000, RitualRequestStatus.COMPLETED),
            sampleRequest("r2", "p1", RitualType.TAROT, 25000, RitualRequestStatus.COMPLETED),
            sampleRequest("r3", "p1", RitualType.MENTORIA, 40000, RitualRequestStatus.ACCEPTED),
            sampleRequest("r4", "p1", RitualType.MENTORIA, 30000, RitualRequestStatus.PENDING),
            sampleRequest("r5", "p1", RitualType.LIMPIEZA, 20000, RitualRequestStatus.REJECTED),
            sampleRequest("r6", "other_provider", RitualType.MENTORIA, 99000, RitualRequestStatus.COMPLETED)
        )

        val summary = computeProviderEarnings(requests, "p1")

        assertEquals(60000, summary.completedClp)
        assertEquals(40000, summary.acceptedClp)
        assertEquals(30000, summary.pendingClp)
        assertEquals(100000, summary.projectedTotalClp)
        assertEquals(130000, summary.totalPipelineClp)
        assertEquals(35000, summary.mentorshipCompletedClp)
        assertEquals(25000, summary.otherCompletedClp)
        assertEquals(2, summary.completedCount)
        assertEquals(1, summary.acceptedCount)
        assertEquals(1, summary.pendingCount)
        assertEquals(1, summary.rejectedCount)
        assertEquals(1, summary.mentorshipPendingCount)
        assertEquals(3, summary.mentorshipTotalCount)
        assertEquals(5, summary.totalRequestsCount)
        assertEquals(33333, summary.averageTicketClp)
    }

    @Test
    fun computeProviderEarnings_emptyReturnsZeros() {
        val summary = computeProviderEarnings(emptyList(), "p1")
        assertEquals(0, summary.projectedTotalClp)
        assertEquals(0, summary.averageTicketClp)
        assertEquals(0, summary.totalRequestsCount)
    }

    private fun sampleRequest(
        id: String,
        practitionerId: String,
        type: RitualType,
        priceClp: Int,
        status: RitualRequestStatus
    ) = RitualRequestItem(
        id = id,
        serviceId = "svc_$id",
        serviceTitle = "Servicio $id",
        ritualType = type,
        practitionerId = practitionerId,
        practitionerAlias = "selene",
        clientId = "client_1",
        clientAlias = "cliente",
        priceClp = priceClp,
        note = "",
        status = status,
        createdAt = 1_700_000_000_000L
    )
}
