package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.GroupEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.PostCommentEntity
import com.example.data.local.PostEntity
import com.example.data.local.PostLikeEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.RitualRequestEntity
import com.example.data.local.RitualServiceEntity
import com.example.data.local.UserEntity
import com.example.data.repository.CommunityRepository
import com.example.domain.model.NotificationPreferences
import com.example.domain.model.NotificationType
import com.example.domain.model.ReportReason
import com.example.domain.model.ReportStatus
import com.example.domain.model.RitualRequestStatus
import com.example.domain.model.RitualServiceItem
import com.example.domain.model.RitualType
import com.example.notifications.VigiliaNotifier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModerationAndNotificationsRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var prefs: PreferencesStore
    private lateinit var repository: CommunityRepository

    @Before
    fun setUp() = runTest {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesStore(context)
        repository = CommunityRepository(database.vigiliaDao(), prefs)

        val dao = database.vigiliaDao()
        val now = 1_700_000_000_000L
        dao.insertUser(
            UserEntity(
                id = "user_a",
                email = "a@vigilia.local",
                passwordHash = "h",
                passwordSalt = "s",
                alias = "selene",
                bio = "",
                practice = "Herbolaria",
                role = "practitioner",
                avatarUri = null,
                createdAt = now
            )
        )
        dao.insertUser(
            UserEntity(
                id = "user_b",
                email = "b@vigilia.local",
                passwordHash = "h",
                passwordSalt = "s",
                alias = "mateo",
                bio = "",
                practice = "Tarot",
                role = "practitioner",
                avatarUri = null,
                createdAt = now
            )
        )
        dao.insertUser(
            UserEntity(
                id = "user_c",
                email = "c@vigilia.local",
                passwordHash = "h",
                passwordSalt = "s",
                alias = "coral",
                bio = "",
                practice = "Ecléctica",
                role = "client",
                avatarUri = null,
                createdAt = now
            )
        )
        prefs.setSessionUserId("user_a")
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun blockingUser_hidesThemAcrossEntireApp() = runTest {
        val dao = database.vigiliaDao()
        val now = 1_700_000_100_000L

        dao.insertGroup(GroupEntity("grp_1", "Círculo", "Desc", "Tarot", false, "user_a", now))
        dao.insertGroupMember(GroupMemberEntity("grp_1", "user_a", "admin", "active", now))
        dao.insertGroupMember(GroupMemberEntity("grp_1", "user_b", "member", "active", now))
        dao.insertGroupMember(GroupMemberEntity("grp_1", "user_c", "member", "active", now))

        dao.insertPost(PostEntity("p_a", "user_a", "General", "Post A", "[]", null, null, null, null, null, now, null))
        dao.insertPost(PostEntity("p_b", "user_b", "General", "Post B", "[]", null, null, null, null, null, now + 1, null))
        dao.insertComment(PostCommentEntity("c_b", "p_a", "user_b", "Comentario B", now + 2))
        dao.insertPostLike(PostLikeEntity("user_b", "p_a", now + 3))

        dao.insertRitualService(RitualServiceEntity("r_b", "user_b", "Limpieza", "Limpieza", "Desc", 15000, now, null))
        dao.insertRitualRequest(RitualRequestEntity("rq_b", "r_b", "Limpieza", "Limpieza", "user_b", "user_a", 15000, "", "pending", now))

        repository.sendDirectMessage("user_b", "user_a", "Hola", null)

        // Bloquear a user_b desde user_a
        repository.blockUser("user_a", "user_b")

        assertTrue(repository.allUsers.first().none { it.id == "user_b" })
        assertNull(repository.observePublicUser("user_b").first())
        assertTrue(repository.directConversations.first().isEmpty())
        assertTrue(repository.observeDirectMessages("user_a", "user_b").first().isEmpty())
        assertTrue(repository.observeGroupMembers("grp_1").first().none { it.userId == "user_b" })
        assertEquals(2, repository.groups.first().first().memberCount)

        val feed = repository.feedPosts.first()
        assertEquals(1, feed.size)
        assertEquals("p_a", feed.first().id)
        assertEquals(0, feed.first().commentCount)
        assertEquals(0, feed.first().likeCount)

        assertTrue(repository.ritualServices.first().isEmpty())
        assertTrue(repository.ritualRequests.first().isEmpty())
        assertTrue(repository.notifications.first().none { it.actorId == "user_b" })

        // También impide enviar nuevos DMs o solicitudes al usuario bloqueado
        assertTrue(repository.sendDirectMessage("user_a", "user_b", "Intento", null).isFailure)
        val serviceB = RitualServiceItem("r_b", "user_b", "mateo", "Tarot", null, "Limpieza", RitualType.LIMPIEZA, "Desc", 15000, now)
        assertTrue(repository.requestRitualService("user_a", serviceB, "").isFailure)
    }

    @Test
    fun moderationReportFlow_removesContentBlocksAuthorAndTracksStatus() = runTest {
        val dao = database.vigiliaDao()
        val now = 1_700_000_200_000L
        dao.insertPost(PostEntity("p_bad", "user_b", "General", "Consejo riesgoso", "[]", null, null, null, null, null, now, null))

        repository.submitReport("user_c", "post", "p_bad", ReportReason.DANGEROUS_INGESTION, "Indica ingerir aceite")
        val initial = repository.moderationReports.first()
        assertEquals(1, initial.size)
        assertEquals(ReportStatus.PENDING, initial[0].status)
        assertTrue(initial[0].targetExists)
        assertEquals("user_b", initial[0].targetAuthorId)
        assertEquals("Consejo riesgoso", initial[0].targetPreview)
        assertEquals(1, repository.pendingReportsCount.first())

        val reportId = initial[0].id
        val actionRes = repository.takeReportActionAndResolve(
            moderatorId = "user_a",
            reportId = reportId,
            removeContent = true,
            blockAuthor = true,
            note = "Retirado por seguridad"
        )
        assertTrue(actionRes.isSuccess)
        assertNull(dao.getPostById("p_bad"))
        assertTrue(repository.blockedUsers.first().any { it.userId == "user_b" })

        val resolved = repository.moderationReports.first().first()
        assertEquals(ReportStatus.ACTIONED, resolved.status)
        assertFalse(resolved.targetExists)
        assertNotNull(resolved.resolvedAt)
        assertEquals("selene", resolved.resolvedByAlias)
        assertTrue(resolved.resolutionNote.contains("Publicación eliminada"))
        assertTrue(resolved.resolutionNote.contains("Usuario bloqueado"))
        assertEquals(0, repository.pendingReportsCount.first())

        // Reabrir reporte
        repository.resolveReport("user_a", reportId, ReportStatus.PENDING, "")
        assertEquals(ReportStatus.PENDING, repository.moderationReports.first().first().status)
    }

    @Test
    fun notifications_createdForDmGroupAndRitualsAndFilteredByPrefs() = runTest {
        val dao = database.vigiliaDao()
        val now = 1_700_000_300_000L
        dao.insertGroup(GroupEntity("grp_n", "Herbario", "Desc", "Herbolaria", false, "user_a", now))
        dao.insertGroupMember(GroupMemberEntity("grp_n", "user_a", "admin", "active", now))
        dao.insertGroupMember(GroupMemberEntity("grp_n", "user_b", "member", "active", now))

        // DM de user_b -> user_a
        assertTrue(repository.sendDirectMessage("user_b", "user_a", "Hola Selene", null).isSuccess)
        // Mensaje de grupo de user_b -> notifica a user_a
        assertTrue(repository.sendGroupMessage("grp_n", "user_b", "Nuevo apunte en grupo", null).isSuccess)
        // Solicitud de ritual de user_c -> user_a
        val serviceA = RitualServiceItem("r_a", "user_a", "selene", "Herbolaria", null, "Sahumerio", RitualType.LIMPIEZA, "Desc", 20000, now)
        assertTrue(repository.requestRitualService("user_c", serviceA, "Urgente").isSuccess)

        val notifs = repository.notifications.first()
        assertEquals(3, notifs.size)
        assertEquals(3, repository.unreadNotificationCount.first())
        assertTrue(notifs.any { it.type == NotificationType.DM && it.targetRoute == "dm/user_b" })
        assertTrue(notifs.any { it.type == NotificationType.GROUP_MESSAGE && it.targetRoute == "group/grp_n" })
        assertTrue(notifs.any { it.type == NotificationType.RITUAL_REQUEST && it.targetRoute == "rituals" })

        // Actualizar estado de ritual notifica al cliente (user_c)
        val reqId = dao.observeRitualRequests().first().first().id
        assertTrue(repository.updateRitualRequestStatus("user_a", reqId, RitualRequestStatus.ACCEPTED).isSuccess)
        prefs.setSessionUserId("user_c")
        val clientNotifs = repository.notifications.first()
        assertEquals(1, clientNotifs.size)
        assertEquals(NotificationType.RITUAL_STATUS, clientNotifs.first().type)

        // Marcar leídas y limpiar
        prefs.setSessionUserId("user_a")
        repository.markAllNotificationsRead("user_a")
        assertEquals(0, repository.unreadNotificationCount.first())
        repository.clearNotifications("user_a")
        assertTrue(repository.notifications.first().isEmpty())

        // Preferencias de notificación
        val customPrefs = NotificationPreferences(dmEnabled = true, groupsEnabled = false, ritualsEnabled = true)
        assertTrue(VigiliaNotifier.shouldNotifyForType(NotificationType.DM, customPrefs))
        assertFalse(VigiliaNotifier.shouldNotifyForType(NotificationType.GROUP_MESSAGE, customPrefs))
        assertTrue(VigiliaNotifier.shouldNotifyForType(NotificationType.RITUAL_REQUEST, customPrefs))
    }
}
