package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.DirectMessageEntity
import com.example.data.local.GroupMessageEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.UserEntity
import com.example.data.repository.CommunityRepository
import com.example.domain.model.PostCategory
import com.example.domain.model.directConversationKey
import com.example.ui.screens.findMatchingMessageIds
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
class ChatAndMigrationRobolectricTest {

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
                passwordHash = "hash",
                passwordSalt = "salt",
                alias = "selene",
                bio = "",
                practice = "Herbolaria",
                avatarUri = null,
                createdAt = now
            )
        )
        dao.insertUser(
            UserEntity(
                id = "user_b",
                email = "b@vigilia.local",
                passwordHash = "hash",
                passwordSalt = "salt",
                alias = "mateo",
                bio = "",
                practice = "Tarot",
                avatarUri = null,
                createdAt = now
            )
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun editGroupMessage_updatesOwnMessageAndRejectsOthers() = runTest {
        val dao = database.vigiliaDao()
        dao.insertGroupMessage(
            GroupMessageEntity(
                id = "gmsg_1",
                groupId = "grp_1",
                senderId = "user_a",
                content = "Texto original",
                imageUri = null,
                isPinned = false,
                createdAt = 1_700_000_001_000L
            )
        )

        // Sin cambios: no marca editedAt
        val noOpResult = repository.editGroupMessage("user_a", "gmsg_1", "  Texto original  ")
        assertTrue(noOpResult.isSuccess)
        assertNull(dao.getGroupMessageById("gmsg_1")?.editedAt)

        // Otro usuario: rechazado
        val forbidden = repository.editGroupMessage("user_b", "gmsg_1", "Cambio ajeno")
        assertTrue(forbidden.isFailure)
        assertEquals("Texto original", dao.getGroupMessageById("gmsg_1")?.content)

        // Texto vacío sin imagen: rechazado
        val blank = repository.editGroupMessage("user_a", "gmsg_1", "   ")
        assertTrue(blank.isFailure)
        assertEquals("Texto original", dao.getGroupMessageById("gmsg_1")?.content)

        // Edición válida del autor: actualiza contenido y guarda editedAt
        val edited = repository.editGroupMessage("user_a", "gmsg_1", "  Texto editado  ")
        assertTrue(edited.isSuccess)
        val updated = dao.getGroupMessageById("gmsg_1")
        assertEquals("Texto editado", updated?.content)
        assertNotNull(updated?.editedAt)
    }

    @Test
    fun editGroupMessage_allowsBlankTextWhenImageAttached() = runTest {
        val dao = database.vigiliaDao()
        dao.insertGroupMessage(
            GroupMessageEntity(
                id = "gmsg_img",
                groupId = "grp_1",
                senderId = "user_a",
                content = "Mira esta foto",
                imageUri = "drawable://img_seed_herbs",
                isPinned = false,
                createdAt = 1_700_000_002_000L
            )
        )

        val result = repository.editGroupMessage("user_a", "gmsg_img", "   ")
        assertTrue(result.isSuccess)
        val updated = dao.getGroupMessageById("gmsg_img")
        assertEquals("", updated?.content)
        assertNotNull(updated?.editedAt)
    }

    @Test
    fun editDirectMessage_enforcesOwnershipAndPersistsEditedAt() = runTest {
        val dao = database.vigiliaDao()
        val key = directConversationKey("user_a", "user_b")
        dao.insertDirectMessage(
            DirectMessageEntity(
                id = "dm_1",
                conversationKey = key,
                senderId = "user_a",
                recipientId = "user_b",
                content = "Hola Mateo",
                imageUri = null,
                isRead = false,
                createdAt = 1_700_000_003_000L
            )
        )

        assertTrue(repository.editDirectMessage("user_b", "dm_1", "Hack").isFailure)
        assertEquals("Hola Mateo", dao.getDirectMessageById("dm_1")?.content)

        val ok = repository.editDirectMessage("user_a", "dm_1", "Hola Mateo, ¿cómo estás?")
        assertTrue(ok.isSuccess)
        val updated = dao.getDirectMessageById("dm_1")
        assertEquals("Hola Mateo, ¿cómo estás?", updated?.content)
        assertNotNull(updated?.editedAt)
    }

    @Test
    fun markDirectConversationRead_onlyMarksIncomingMessages() = runTest {
        val dao = database.vigiliaDao()
        val key = directConversationKey("user_a", "user_b")
        dao.insertDirectMessage(
            DirectMessageEntity(
                id = "dm_in",
                conversationKey = key,
                senderId = "user_b",
                recipientId = "user_a",
                content = "Mensaje entrante",
                imageUri = null,
                isRead = false,
                createdAt = 1_700_000_004_000L
            )
        )
        dao.insertDirectMessage(
            DirectMessageEntity(
                id = "dm_out",
                conversationKey = key,
                senderId = "user_a",
                recipientId = "user_b",
                content = "Mensaje saliente",
                imageUri = null,
                isRead = false,
                createdAt = 1_700_000_005_000L
            )
        )

        repository.markDirectConversationRead(currentUserId = "user_a", otherUserId = "user_b")

        assertTrue(dao.getDirectMessageById("dm_in")!!.isRead)
        assertFalse(dao.getDirectMessageById("dm_out")!!.isRead)
    }

    @Test
    fun findMatchingMessageIds_matchesCaseInsensitiveAndTrims() {
        val messages = listOf(
            "m1" to "Secado de Romero en sombra",
            "m2" to "Hoy revisamos tarot",
            "m3" to "Traer romero y laurel"
        )

        assertEquals(emptyList<String>(), findMatchingMessageIds(messages, "   "))
        assertEquals(listOf("m1", "m3"), findMatchingMessageIds(messages, "  ROMERO "))
        assertEquals(listOf("m2"), findMatchingMessageIds(messages, "Tarot"))
        assertEquals(emptyList<String>(), findMatchingMessageIds(messages, "lavanda"))
    }

    @Test
    fun preferencesStore_isolatesDraftAndDailyCardByUserId() = runTest {
        prefs.saveDraft("user_a", "Borrador de Selene", PostCategory.RITUALES)
        prefs.saveDraft("user_b", "Borrador de Mateo", PostCategory.TAROT)
        prefs.lockDailyCardForToday("user_a", "2026-12-20", 3)
        prefs.lockDailyCardForToday("user_b", "2026-12-20", 14)

        prefs.setSessionUserId("user_a")
        assertEquals("Borrador de Selene", prefs.draftText.first())
        assertEquals(PostCategory.RITUALES, prefs.draftCategory.first())
        assertEquals(3, prefs.dailyCardState.first().lockedCardIndex)

        prefs.setSessionUserId("user_b")
        assertEquals("Borrador de Mateo", prefs.draftText.first())
        assertEquals(PostCategory.TAROT, prefs.draftCategory.first())
        assertEquals(14, prefs.dailyCardState.first().lockedCardIndex)

        prefs.setSessionUserId(null)
        assertEquals("", prefs.draftText.first())
        assertNull(prefs.dailyCardState.first().lockedCardIndex)
    }

    @Test
    fun directConversations_aggregatesUnreadPhotoPreviewReadStateAndBlocks() = runTest {
        val dao = database.vigiliaDao()
        val now = 1_700_000_010_000L
        dao.insertUser(
            UserEntity(
                id = "user_c",
                email = "c@vigilia.local",
                passwordHash = "hash",
                passwordSalt = "salt",
                alias = "bruma",
                bio = "",
                practice = "Velas",
                avatarUri = null,
                createdAt = now
            )
        )
        val keyAB = directConversationKey("user_a", "user_b")
        val keyAC = directConversationKey("user_a", "user_c")

        // Conversación A-B: mensaje entrante sin leer + foto saliente leída como último mensaje
        dao.insertDirectMessage(
            DirectMessageEntity(
                id = "dm_ab_1",
                conversationKey = keyAB,
                senderId = "user_b",
                recipientId = "user_a",
                content = "Hola Selene",
                imageUri = null,
                isRead = false,
                createdAt = now
            )
        )
        dao.insertDirectMessage(
            DirectMessageEntity(
                id = "dm_ab_2",
                conversationKey = keyAB,
                senderId = "user_a",
                recipientId = "user_b",
                content = "",
                imageUri = "drawable://img_seed_herbs",
                replyToMessageId = "dm_ab_1",
                replyToSenderAlias = "mateo",
                replyToPreview = "Hola Selene",
                isRead = true,
                createdAt = now + 5_000L
            )
        )
        // Conversación A-C: mensaje entrante sin leer
        dao.insertDirectMessage(
            DirectMessageEntity(
                id = "dm_ac_1",
                conversationKey = keyAC,
                senderId = "user_c",
                recipientId = "user_a",
                content = "Reunión hoy",
                imageUri = null,
                isRead = false,
                createdAt = now + 10_000L
            )
        )

        prefs.setSessionUserId("user_a")
        val list = repository.directConversations.first()
        assertEquals(2, list.size)
        // Ordenado del más reciente al más antiguo
        assertEquals("user_c", list[0].otherUserId)
        assertEquals(1, list[0].unreadCount)
        assertEquals("user_b", list[1].otherUserId)
        assertEquals("Foto", list[1].lastMessagePreview)
        assertEquals(1, list[1].unreadCount)
        assertTrue(list[1].lastMessageIsRead)

        // Bloquear a user_c lo oculta de la bandeja
        repository.blockUser("user_a", "user_c")
        val afterBlock = repository.directConversations.first()
        assertEquals(1, afterBlock.size)
        assertEquals("user_b", afterBlock[0].otherUserId)
    }

    @Test
    fun onboardingDismissedPersistence_defaultsFalseThenSavesAndResets() = runTest {
        assertFalse(prefs.onboardingDismissed.first())

        prefs.setOnboardingDismissed(true)
        assertTrue(prefs.onboardingDismissed.first())

        prefs.setOnboardingDismissed(false)
        assertFalse(prefs.onboardingDismissed.first())
    }

    @Test
    fun verifyUserPassword_acceptsCorrectPasswordAndRejectsWrongPassword() = runTest {
        val registerResult = repository.register(
            email = "verifica@vigilia.app",
            password = "clave_segura_2026",
            alias = "verifica_user",
            bio = "",
            practice = "Tarot",
            role = com.example.domain.model.UserRole.CLIENT,
            avatarUri = null
        )
        assertTrue(registerResult.isSuccess)
        val userId = registerResult.getOrThrow().id

        assertTrue(repository.verifyUserPassword(userId, "").isFailure)
        assertTrue(repository.verifyUserPassword(userId, "otra_clave").isFailure)
        assertTrue(repository.verifyUserPassword(userId, "clave_segura_2026").isSuccess)
    }

    @Test
    fun voicePlayerSpeedAndWaveform_cyclesAndProducesNormalizedBars() {
        com.example.data.media.VoicePlayerManager.stop()
        val initial = com.example.data.media.VoicePlayerManager.state.value.speed
        assertEquals("1x", com.example.data.media.VoicePlayerManager.formatSpeedLabel(initial))

        com.example.data.media.VoicePlayerManager.cycleSpeed()
        assertEquals(1.5f, com.example.data.media.VoicePlayerManager.state.value.speed, 0.01f)
        assertEquals("1.5x", com.example.data.media.VoicePlayerManager.formatSpeedLabel(1.5f))

        com.example.data.media.VoicePlayerManager.cycleSpeed()
        assertEquals(2.0f, com.example.data.media.VoicePlayerManager.state.value.speed, 0.01f)
        assertEquals("2x", com.example.data.media.VoicePlayerManager.formatSpeedLabel(2.0f))

        com.example.data.media.VoicePlayerManager.cycleSpeed()
        assertEquals(1.0f, com.example.data.media.VoicePlayerManager.state.value.speed, 0.01f)

        val bars = com.example.data.media.VoiceWaveformExtractor.generateFallbackEnvelope("msg_42", 32)
        assertEquals(32, bars.size)
        assertTrue(bars.all { it in 0.15f..1.0f })
    }
}
