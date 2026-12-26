package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesStore
import com.example.data.local.RitualServiceEntity
import com.example.data.local.UserEntity
import com.example.data.repository.CommunityRepository
import com.example.domain.model.NotificationType
import com.example.domain.model.RitualType
import com.example.domain.model.VerificationStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PractitionerVerificationRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var prefs: PreferencesStore
    private lateinit var repo: CommunityRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesStore(context)
        repo = CommunityRepository(db.vigiliaDao(), prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun practitionerVerificationFlowApprovesAndNotifies() = runBlocking {
        val now = System.currentTimeMillis()
        db.vigiliaDao().insertUser(
            UserEntity(
                id = "mod_1",
                email = "mod@vigilia.local",
                passwordHash = "h",
                passwordSalt = "s",
                alias = "moderadora",
                bio = "Moderación",
                practice = "Comunidad",
                role = "practitioner",
                avatarUri = null,
                createdAt = now
            )
        )
        db.vigiliaDao().insertUser(
            UserEntity(
                id = "prac_1",
                email = "prac@vigilia.local",
                passwordHash = "h",
                passwordSalt = "s",
                alias = "nora_tarot",
                bio = "Tarot y talleres",
                practice = "Tarot",
                role = "practitioner",
                avatarUri = null,
                createdAt = now
            )
        )
        prefs.setSessionUserId("prac_1")

        val submitRes = repo.submitVerificationRequest(
            userId = "prac_1",
            specialty = "Tarot y mentorías",
            credentialsNote = "Cinco años realizando lecturas y talleres éticos en línea."
        )
        assertTrue(submitRes.isSuccess)
        assertEquals(
            VerificationStatus.PENDING.id,
            db.vigiliaDao().getUserById("prac_1")?.verificationStatus
        )
        assertEquals(1, repo.pendingVerificationCount.first())

        val approveRes = repo.reviewVerification(
            reviewerId = "mod_1",
            targetUserId = "prac_1",
            approve = true,
            note = "Referencias verificadas"
        )
        assertTrue(approveRes.isSuccess)
        val approved = db.vigiliaDao().getUserById("prac_1")
        assertEquals(VerificationStatus.VERIFIED.id, approved?.verificationStatus)
        assertNotNull(approved?.verifiedAt)

        val notifications = db.vigiliaDao().observeNotificationsForUser("prac_1").first()
        assertTrue(notifications.any { it.type == NotificationType.MODERATION.id })
    }

    @Test
    fun createMentoriaAndTallerPersistsDurationAndModality() = runBlocking {
        val now = System.currentTimeMillis()
        db.vigiliaDao().insertUser(
            UserEntity(
                id = "prac_2",
                email = "prac2@vigilia.local",
                passwordHash = "h",
                passwordSalt = "s",
                alias = "alba_guia",
                bio = "Mentorías y talleres",
                practice = "Herbolaria",
                role = "practitioner",
                avatarUri = null,
                createdAt = now,
                verificationStatus = VerificationStatus.VERIFIED.id
            )
        )
        prefs.setSessionUserId("prac_2")

        val createRes = repo.createOrUpdateRitualService(
            userId = "prac_2",
            editServiceId = null,
            title = "Taller de sahumerios naturales",
            ritualType = RitualType.TALLER,
            description = "Taller en vivo con guía descargable y ronda de preguntas.",
            priceClp = 22_000,
            durationMinutes = 90,
            modality = "Online / Presencial"
        )
        assertTrue(createRes.isSuccess)

        val saved = repo.ritualServices.first().single()
        assertEquals(RitualType.TALLER, saved.ritualType)
        assertEquals(22_000, saved.priceClp)
        assertEquals(90, saved.durationMinutes)
        assertEquals("Online / Presencial", saved.modality)
        assertTrue(saved.isVerifiedPractitioner)
    }

    @Test
    fun seedDefaultsAreSafeForLegacyServices() = runBlocking {
        val now = System.currentTimeMillis()
        db.vigiliaDao().insertRitualService(
            RitualServiceEntity(
                id = "legacy_1",
                practitionerId = "prac_x",
                title = "Lectura clásica",
                ritualType = "Lectura",
                description = "Sesión de lectura con informe.",
                priceClp = 18_000,
                createdAt = now,
                updatedAt = null
            )
        )
        val stored = db.vigiliaDao().getRitualServiceById("legacy_1")
        assertNotNull(stored)
        assertEquals(0, stored?.durationMinutes)
        assertEquals("Online", stored?.modality)
    }
}
