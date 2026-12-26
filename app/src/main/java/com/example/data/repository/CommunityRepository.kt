package com.example.data.repository

import com.example.data.local.AppNotificationEntity
import com.example.data.local.BlockedUserEntity
import com.example.data.local.DirectMessageEntity
import com.example.data.local.GroupEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.GroupMessageEntity
import com.example.data.local.JsonReactionsCodec
import com.example.data.local.JsonStringListCodec
import com.example.data.local.PasswordSecurity
import com.example.data.local.PostCommentEntity
import com.example.data.local.PostEntity
import com.example.data.local.PostLikeEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.ReportEntity
import com.example.data.local.RitualRequestEntity
import com.example.data.local.RitualServiceEntity
import com.example.data.local.SavedPostEntity
import com.example.data.local.ScheduledMessageEntity
import com.example.data.local.SeedData
import com.example.data.local.UserEntity
import com.example.data.local.VigiliaDao
import com.example.domain.model.AppNotificationItem
import com.example.domain.model.BlockedUserItem
import com.example.domain.model.DirectConversationItem
import com.example.domain.model.DirectMessageItem
import com.example.domain.model.GroupItem
import com.example.domain.model.GroupMemberItem
import com.example.domain.model.GroupMessageItem
import com.example.domain.model.Hemisphere
import com.example.domain.model.MembershipStatus
import com.example.domain.model.MessageReactionSummary
import com.example.domain.model.ModerationReportItem
import com.example.domain.model.NotificationPreferences
import com.example.domain.model.NotificationType
import com.example.domain.model.PostCategory
import com.example.domain.model.PostCommentItem
import com.example.domain.model.PostItem
import com.example.domain.model.ProviderAvailability
import com.example.domain.model.ProviderAvailabilityCodec
import com.example.domain.model.ReportReason
import com.example.domain.model.ReportStatus
import com.example.domain.model.RitualRequestItem
import com.example.domain.model.RitualRequestStatus
import com.example.domain.model.RitualServiceItem
import com.example.domain.model.RitualType
import com.example.domain.model.ScheduledMessageItem
import com.example.domain.model.ScheduledMessageStatus
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.model.VerificationStatus
import com.example.domain.model.directConversationKey
import com.example.domain.model.validateVerificationRequest
import com.example.domain.tarot.DailyCardState
import com.example.domain.tarot.DailyTarotDeck
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.util.UUID

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CommunityRepository(
    private val dao: VigiliaDao,
    private val prefs: PreferencesStore
) {
    val themeMode: Flow<AppThemeMode> = prefs.themeMode
    val hemisphere: Flow<Hemisphere> = prefs.hemisphere
    val sessionUserId: Flow<String?> = prefs.sessionUserId
    val onboardingDismissed: Flow<Boolean> = prefs.onboardingDismissed
    val draftText: Flow<String> = prefs.draftText
    val draftCategory: Flow<PostCategory> = prefs.draftCategory
    val dailyCardState: Flow<DailyCardState> = prefs.dailyCardState

    val currentUser: Flow<UserProfile?> = combine(dao.observeUsers(), prefs.sessionUserId) { users, sessionId ->
        users.firstOrNull { it.id == sessionId }?.toDomain()
    }

    val allUsers: Flow<List<UserProfile>> = prefs.sessionUserId.flatMapLatest { userId ->
        val blockedFlow = if (userId == null) flowOf(emptyList()) else dao.observeBlockedUsers(userId)
        combine(dao.observeUsers(), blockedFlow) { users, blocks ->
            val blockedIds = blocks.map { it.blockedId }.toSet()
            users.filter { it.id !in blockedIds }.map { it.toDomain() }
        }
    }

    val directConversations: Flow<List<DirectConversationItem>> = prefs.sessionUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(emptyList())
        else combine(
            dao.observeDirectMessagesForUser(userId),
            dao.observeUsers(),
            dao.observeBlockedUsers(userId)
        ) { messages, users, blocks ->
            val userMap = users.associateBy { it.id }
            val blockedIds = blocks.map { it.blockedId }.toSet()
            messages.groupBy { it.conversationKey }
                .mapNotNull { (convKey, convMsgs) ->
                    val latest = convMsgs.maxByOrNull { it.createdAt } ?: return@mapNotNull null
                    val otherId = if (latest.senderId == userId) latest.recipientId else latest.senderId
                    if (otherId in blockedIds) return@mapNotNull null
                    val other = userMap[otherId] ?: return@mapNotNull null
                    val unread = convMsgs.count { it.recipientId == userId && !it.isRead }
                    val preview = when {
                        latest.content.isNotBlank() -> latest.content.replace("\n", " ").trim()
                        !latest.audioUri.isNullOrBlank() -> "Nota de voz"
                        else -> "Foto"
                    }
                    DirectConversationItem(
                        conversationKey = convKey,
                        otherUserId = other.id,
                        otherAlias = other.alias,
                        otherPractice = other.practice,
                        otherRole = UserRole.fromId(other.role),
                        otherAvatarUri = other.avatarUri,
                        lastMessagePreview = preview,
                        lastMessageSenderId = latest.senderId,
                        lastMessageAt = latest.createdAt,
                        unreadCount = unread,
                        lastMessageIsRead = latest.isRead
                    )
                }
                .sortedByDescending { it.lastMessageAt }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    val unreadDirectCount: Flow<Int> = directConversations.map { list ->
        list.sumOf { it.unreadCount }
    }

    val ritualServices: Flow<List<RitualServiceItem>> = prefs.sessionUserId.flatMapLatest { userId ->
        val blockedFlow = if (userId == null) flowOf(emptyList()) else dao.observeBlockedUsers(userId)
        combine(
            dao.observeRitualServices(),
            dao.observeUsers(),
            blockedFlow
        ) { services, users, blocks ->
            val userMap = users.associateBy { it.id }
            val blockedIds = blocks.map { it.blockedId }.toSet()
            services.filter { it.practitionerId !in blockedIds }.mapNotNull { service ->
                val practitioner = userMap[service.practitionerId] ?: return@mapNotNull null
                if (UserRole.fromId(practitioner.role) != UserRole.PRACTITIONER) return@mapNotNull null
                RitualServiceItem(
                    id = service.id,
                    practitionerId = service.practitionerId,
                    practitionerAlias = practitioner.alias,
                    practitionerPractice = practitioner.practice,
                    practitionerAvatarUri = practitioner.avatarUri,
                    title = service.title,
                    ritualType = RitualType.fromLabel(service.ritualType),
                    description = service.description,
                    priceClp = service.priceClp,
                    createdAt = service.createdAt,
                    updatedAt = service.updatedAt,
                    practitionerVerificationStatus = VerificationStatus.fromId(practitioner.verificationStatus),
                    durationMinutes = service.durationMinutes,
                    modality = service.modality.ifBlank { "Online" }
                )
            }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    val ritualRequests: Flow<List<RitualRequestItem>> = prefs.sessionUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(emptyList())
        else combine(
            dao.observeRitualRequests(),
            dao.observeUsers(),
            dao.observeBlockedUsers(userId)
        ) { requests, users, blocks ->
            val userMap = users.associateBy { it.id }
            val blockedIds = blocks.map { it.blockedId }.toSet()
            requests.filter { req ->
                (req.clientId == userId || req.practitionerId == userId) &&
                    req.clientId !in blockedIds &&
                    req.practitionerId !in blockedIds
            }.mapNotNull { req ->
                val practitionerAlias = userMap[req.practitionerId]?.alias ?: "brujo"
                val clientAlias = userMap[req.clientId]?.alias ?: "cliente"
                RitualRequestItem(
                    id = req.id,
                    serviceId = req.serviceId,
                    serviceTitle = req.serviceTitle,
                    ritualType = RitualType.fromLabel(req.ritualType),
                    practitionerId = req.practitionerId,
                    practitionerAlias = practitionerAlias,
                    clientId = req.clientId,
                    clientAlias = clientAlias,
                    priceClp = req.priceClp,
                    note = req.note,
                    status = RitualRequestStatus.fromId(req.status),
                    createdAt = req.createdAt
                )
            }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    val blockedUsers: Flow<List<BlockedUserItem>> = prefs.sessionUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(emptyList())
        else combine(dao.observeBlockedUsers(userId), dao.observeUsers()) { blocks, users ->
            val usersMap = users.associateBy { it.id }
            blocks.mapNotNull { block ->
                val target = usersMap[block.blockedId] ?: return@mapNotNull null
                BlockedUserItem(
                    userId = target.id,
                    alias = target.alias,
                    practice = target.practice,
                    blockedAt = block.createdAt
                )
            }
        }
    }

    val feedPosts: Flow<List<PostItem>> = prefs.sessionUserId.flatMapLatest { userId ->
        val savedFlow = if (userId == null) flowOf(emptyList()) else dao.observeSavedPosts(userId)
        val blockedFlow = if (userId == null) flowOf(emptyList()) else dao.observeBlockedUsers(userId)
        val baseFlow = combine(
            dao.observePosts(),
            dao.observeUsers(),
            dao.observeGroups(),
            savedFlow,
            blockedFlow
        ) { posts, users, groups, saved, blocks ->
            Tuple5(posts, users, groups, saved, blocks)
        }
        combine(baseFlow, dao.observeAllLikes(), dao.observeAllComments()) { base, likes, comments ->
            val (posts, users, groups, saved, blocks) = base
            val userMap = users.associateBy { it.id }
            val groupMap = groups.associateBy { it.id }
            val savedMap = saved.associateBy { it.postId }
            val blockedIds = blocks.map { it.blockedId }.toSet()
            val likesByPost = likes.groupBy { it.postId }
            val commentsByPost = comments.groupBy { it.postId }
            val visiblePosts = posts.filter { post ->
                post.authorId !in blockedIds && (post.originalAuthorId == null || post.originalAuthorId !in blockedIds)
            }
            val repostCountByPost = visiblePosts.mapNotNull { it.repostOfPostId }.groupingBy { it }.eachCount()

            visiblePosts.mapNotNull { post ->
                val author = userMap[post.authorId] ?: return@mapNotNull null
                val savedEntry = savedMap[post.id]
                val postLikes = likesByPost[post.id].orEmpty().filter { it.userId !in blockedIds }
                val visibleComments = commentsByPost[post.id].orEmpty().filter { it.authorId !in blockedIds }
                PostItem(
                    id = post.id,
                    authorId = post.authorId,
                    authorAlias = author.alias,
                    authorPractice = author.practice,
                    authorAvatarUri = author.avatarUri,
                    category = PostCategory.fromLabel(post.category),
                    content = post.content,
                    imageUris = JsonStringListCodec.decode(post.imageUrisJson),
                    repostOfPostId = post.repostOfPostId,
                    originalAuthorId = post.originalAuthorId,
                    originalAuthorAlias = post.originalAuthorAlias,
                    quoteComment = post.quoteComment,
                    targetGroupId = post.targetGroupId,
                    targetGroupName = post.targetGroupId?.let { groupMap[it]?.name },
                    createdAt = post.createdAt,
                    updatedAt = post.updatedAt,
                    isSaved = savedEntry != null,
                    savedFolder = savedEntry?.folderName,
                    likeCount = postLikes.size,
                    isLiked = userId != null && postLikes.any { it.userId == userId },
                    commentCount = visibleComments.size,
                    repostCount = repostCountByPost[post.id] ?: 0
                )
            }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    private data class Tuple5<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)

    val groups: Flow<List<GroupItem>> = prefs.sessionUserId.flatMapLatest { userId ->
        val blockedFlow = if (userId == null) flowOf(emptyList()) else dao.observeBlockedUsers(userId)
        combine(
            dao.observeGroups(),
            dao.observeAllGroupMembers(),
            dao.observeUsers(),
            dao.observeAllGroupMessages(),
            blockedFlow
        ) { groups, members, users, allMessages, blocks ->
            val userMap = users.associateBy { it.id }
            val blockedIds = blocks.map { it.blockedId }.toSet()
            val latestByGroup = linkedMapOf<String, GroupMessageEntity>()
            for (msg in allMessages) {
                if (msg.senderId !in blockedIds && msg.groupId !in latestByGroup) {
                    latestByGroup[msg.groupId] = msg
                }
            }
            groups.map { group ->
                val groupMembers = members.filter { it.groupId == group.id && it.userId !in blockedIds }
                val activeCount = groupMembers.count { it.status == "active" }
                val pendingCount = groupMembers.count { it.status == "pending" }
                val myMember = userId?.let { uid -> groupMembers.firstOrNull { it.userId == uid } }
                val adminAlias = userMap[group.adminId]?.alias ?: "admin"
                val latestMsg = latestByGroup[group.id]
                val previewText = latestMsg?.let { msg ->
                    when {
                        msg.content.isNotBlank() -> msg.content.replace("\n", " ").trim()
                        !msg.audioUri.isNullOrBlank() -> "Nota de voz"
                        else -> "Foto"
                    }
                }
                val previewAlias = latestMsg?.let { userMap[it.senderId]?.alias }
                GroupItem(
                    id = group.id,
                    name = group.name,
                    description = group.description,
                    focus = group.focus,
                    isApprovalRequired = group.isApprovalRequired,
                    adminId = group.adminId,
                    adminAlias = adminAlias,
                    memberCount = activeCount,
                    pendingCount = pendingCount,
                    membershipStatus = MembershipStatus.fromId(myMember?.status),
                    isAdmin = userId != null && group.adminId == userId,
                    createdAt = group.createdAt,
                    lastMessagePreview = previewText,
                    lastMessageSenderAlias = previewAlias,
                    lastMessageAt = latestMsg?.createdAt
                )
            }.sortedByDescending { maxOf(it.lastMessageAt ?: 0L, it.createdAt) }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    fun observeGroupMembers(groupId: String): Flow<List<GroupMemberItem>> =
        prefs.sessionUserId.flatMapLatest { userId ->
            val blockedFlow = if (userId == null) flowOf(emptyList()) else dao.observeBlockedUsers(userId)
            combine(dao.observeAllGroupMembers(), dao.observeUsers(), blockedFlow) { members, users, blocks ->
                val userMap = users.associateBy { it.id }
                val blockedIds = blocks.map { it.blockedId }.toSet()
                members.filter { it.groupId == groupId && it.userId !in blockedIds }.mapNotNull { member ->
                    val user = userMap[member.userId] ?: return@mapNotNull null
                    GroupMemberItem(
                        groupId = member.groupId,
                        userId = member.userId,
                        alias = user.alias,
                        practice = user.practice,
                        avatarUri = user.avatarUri,
                        role = member.role,
                        status = MembershipStatus.fromId(member.status),
                        joinedAt = member.joinedAt
                    )
                }
            }
        }

    fun observeGroupMessages(groupId: String): Flow<List<GroupMessageItem>> =
        prefs.sessionUserId.flatMapLatest { userId ->
            val blockedFlow = if (userId == null) flowOf(emptyList()) else dao.observeBlockedUsers(userId)
            combine(
                dao.observeGroupMessages(groupId),
                dao.observeUsers(),
                blockedFlow
            ) { messages, users, blocks ->
                val userMap = users.associateBy { it.id }
                val blockedIds = blocks.map { it.blockedId }.toSet()
                messages.filter { it.senderId !in blockedIds }.mapNotNull { msg ->
                    val sender = userMap[msg.senderId] ?: return@mapNotNull null
                    val decodedReactions = JsonReactionsCodec.decode(msg.reactionsJson)
                        .map { (emoji, userIds) ->
                            MessageReactionSummary(
                                emoji = emoji,
                                count = userIds.size,
                                reactedByMe = userId != null && userId in userIds
                            )
                        }
                    GroupMessageItem(
                        id = msg.id,
                        groupId = msg.groupId,
                        senderId = msg.senderId,
                        senderAlias = sender.alias,
                        senderAvatarUri = sender.avatarUri,
                        content = msg.content,
                        imageUri = msg.imageUri,
                        isPinned = msg.isPinned,
                        createdAt = msg.createdAt,
                        replyToMessageId = msg.replyToMessageId,
                        replyToSenderAlias = msg.replyToSenderAlias,
                        replyToPreview = msg.replyToPreview,
                        reactions = decodedReactions,
                        editedAt = msg.editedAt,
                        audioUri = msg.audioUri,
                        audioDurationMs = msg.audioDurationMs
                    )
                }
            }
        }

    suspend fun initSeedIfNeeded() {
        SeedData.ensureSeeded(dao)
    }

    suspend fun setThemeMode(mode: AppThemeMode) = prefs.setThemeMode(mode)
    suspend fun setHemisphere(hemisphere: Hemisphere) = prefs.setHemisphere(hemisphere)
    suspend fun setOnboardingDismissed(dismissed: Boolean) = prefs.setOnboardingDismissed(dismissed)
    suspend fun saveDraft(userId: String, text: String, category: PostCategory) =
        prefs.saveDraft(userId, text, category)

    suspend fun clearDraft(userId: String) =
        prefs.clearDraft(userId)

    suspend fun revealDailyCardToday(userId: String) {
        val todayKey = DailyTarotDeck.todayKey()
        val randomIdx = DailyTarotDeck.cards.indices.random()
        prefs.lockDailyCardForToday(userId, todayKey, randomIdx)
    }

    suspend fun signInDemo(): Result<UserProfile> {
        SeedData.ensureSeeded(dao)
        val user = dao.getUserById(SeedData.DEMO_USER_ID)
            ?: return Result.failure(IllegalStateException("No se pudo iniciar la cuenta de prueba."))
        prefs.setSessionUserId(user.id)
        return Result.success(user.toDomain())
    }

    suspend fun login(email: String, password: String): Result<UserProfile> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Ingresa tu correo y contraseña."))
        }
        val user = dao.getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No encontramos una cuenta con ese correo."))
        if (!PasswordSecurity.verify(password, user.passwordSalt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("La contraseña no coincide."))
        }
        prefs.setSessionUserId(user.id)
        return Result.success(user.toDomain())
    }

    suspend fun verifyUserPassword(userId: String, password: String): Result<Unit> {
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Ingresa tu contraseña para confirmar."))
        }
        val user = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("No encontramos tu cuenta local."))
        if (!PasswordSecurity.verify(password, user.passwordSalt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("La contraseña no es correcta."))
        }
        return Result.success(Unit)
    }

    suspend fun register(
        email: String,
        password: String,
        alias: String,
        bio: String,
        practice: String,
        role: UserRole,
        avatarUri: String?
    ): Result<UserProfile> {
        val cleanEmail = email.trim()
        val cleanAlias = alias.trim().lowercase().replace(" ", "_").removePrefix("@")
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Ingresa un correo electrónico válido."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("La contraseña debe tener al menos 6 caracteres."))
        }
        if (cleanAlias.length < 3) {
            return Result.failure(IllegalArgumentException("El alias público debe tener al menos 3 caracteres."))
        }
        if (dao.getUserByEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("Ese correo ya está registrado."))
        }
        if (dao.getUserByAlias(cleanAlias) != null) {
            return Result.failure(IllegalArgumentException("Ese alias ya está en uso. Elige otro."))
        }

        val salt = PasswordSecurity.generateSalt()
        val entity = UserEntity(
            id = "user_${UUID.randomUUID()}",
            email = cleanEmail,
            passwordHash = PasswordSecurity.hashPassword(password, salt),
            passwordSalt = salt,
            alias = cleanAlias,
            bio = bio.trim(),
            practice = practice.trim(),
            role = role.id,
            avatarUri = avatarUri,
            createdAt = System.currentTimeMillis()
        )
        dao.insertUser(entity)
        prefs.setSessionUserId(entity.id)
        return Result.success(entity.toDomain())
    }

    suspend fun syncLocalPasswordIfPresent(email: String, newPassword: String) {
        if (newPassword.length < 6) return
        val user = dao.getUserByEmail(email.trim()) ?: return
        val salt = PasswordSecurity.generateSalt()
        dao.updateUser(
            user.copy(
                passwordSalt = salt,
                passwordHash = PasswordSecurity.hashPassword(newPassword, salt)
            )
        )
    }

    suspend fun updateProfile(
        userId: String,
        alias: String,
        bio: String,
        practice: String,
        role: UserRole,
        avatarUri: String?,
        coverUri: String?,
        links: List<String>
    ): Result<Unit> {
        val current = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("Sesión no válida."))
        val cleanAlias = alias.trim().lowercase().replace(" ", "_").removePrefix("@")
        if (cleanAlias.length < 3) {
            return Result.failure(IllegalArgumentException("El alias debe tener al menos 3 caracteres."))
        }
        val existingAlias = dao.getUserByAlias(cleanAlias)
        if (existingAlias != null && existingAlias.id != userId) {
            return Result.failure(IllegalArgumentException("Ese alias ya pertenece a otra persona."))
        }
        val cleanLinks = links.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(5)
        dao.updateUser(
            current.copy(
                alias = cleanAlias,
                bio = bio.trim(),
                practice = practice.trim(),
                role = role.id,
                avatarUri = avatarUri,
                coverUri = coverUri,
                linksJson = JsonStringListCodec.encode(cleanLinks)
            )
        )
        return Result.success(Unit)
    }

    suspend fun updateProviderAvailability(
        userId: String,
        availability: ProviderAvailability
    ): Result<ProviderAvailability> {
        val current = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("Sesión no válida."))
        val sanitized = ProviderAvailabilityCodec.sanitize(
            availability.copy(updatedAt = System.currentTimeMillis())
        )
        if (sanitized.acceptingBookings && sanitized.days.isEmpty()) {
            return Result.failure(IllegalArgumentException("Selecciona al menos un día disponible o pausa la agenda."))
        }
        dao.updateUserAvailability(current.id, ProviderAvailabilityCodec.encode(sanitized))
        return Result.success(sanitized)
    }

    suspend fun deleteLocalAccountData(userId: String) {
        dao.deletePostsByAuthor(userId)
        dao.deleteServicesByPractitioner(userId)
        dao.deleteSavedByUser(userId)
        dao.deleteBlocksByUser(userId)
        dao.deleteDirectMessagesForUser(userId)
        dao.deleteScheduledForUser(userId)
        dao.clearNotificationsForUser(userId)
        dao.deleteUserById(userId)
        prefs.setSessionUserId(null)
    }

    suspend fun ensureFirebaseUserSession(
        uid: String,
        email: String?,
        displayName: String?,
        photoUrl: String?
    ): UserProfile {
        val existing = dao.getUserById(uid)
        val rawAlias = (displayName?.trim()?.ifBlank { null }
            ?: email?.substringBefore("@")
            ?: "vigilia_${uid.take(6)}")
            .lowercase()
            .replace(Regex("[^a-z0-9_áéíóúñ]"), "_")
            .trim('_')
            .take(30)
            .ifBlank { "vigilia_user" }
            .let { if (it.length < 3) "${it}_v" else it }

        val finalUser = if (existing == null) {
            val aliasCollision = dao.getUserByAlias(rawAlias)
            val safeAlias = if (aliasCollision == null) rawAlias else "${rawAlias.take(24)}_${uid.take(4)}"
            val salt = PasswordSecurity.generateSalt()
            val entity = UserEntity(
                id = uid,
                email = email.orEmpty().trim().lowercase(),
                passwordSalt = salt,
                passwordHash = PasswordSecurity.hashPassword(UUID.randomUUID().toString(), salt),
                alias = safeAlias,
                bio = "",
                practice = "",
                role = UserRole.CLIENT.id,
                avatarUri = photoUrl,
                coverUri = null,
                linksJson = "[]",
                followersCount = 0,
                followingCount = 0,
                createdAt = System.currentTimeMillis()
            )
            dao.insertUser(entity)
            entity
        } else {
            val updated = existing.copy(
                email = existing.email.ifBlank { email.orEmpty().trim().lowercase() },
                avatarUri = existing.avatarUri ?: photoUrl
            )
            if (updated != existing) dao.updateUser(updated)
            updated
        }
        prefs.setSessionUserId(uid)
        return finalUser.toDomain()
    }

    suspend fun logout() {
        prefs.setSessionUserId(null)
    }

    suspend fun createOrUpdatePost(
        userId: String,
        editPostId: String?,
        category: PostCategory,
        content: String,
        imageUris: List<String>
    ): Result<Unit> {
        val cleanContent = content.trim()
        if (cleanContent.isBlank() && imageUris.isEmpty()) {
            return Result.failure(IllegalArgumentException("Escribe algo o adjunta una foto antes de publicar."))
        }
        if (editPostId != null) {
            val existing = dao.getPostById(editPostId)
                ?: return Result.failure(IllegalStateException("No encontramos el apunte."))
            if (existing.authorId != userId) {
                return Result.failure(IllegalStateException("Solo puedes editar tus propias publicaciones."))
            }
            dao.updatePost(
                existing.copy(
                    category = category.label,
                    content = cleanContent,
                    imageUrisJson = JsonStringListCodec.encode(imageUris.take(4)),
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            val post = PostEntity(
                id = "post_${UUID.randomUUID()}",
                authorId = userId,
                category = category.label,
                content = cleanContent,
                imageUrisJson = JsonStringListCodec.encode(imageUris.take(4)),
                repostOfPostId = null,
                originalAuthorId = null,
                originalAuthorAlias = null,
                quoteComment = null,
                targetGroupId = null,
                createdAt = System.currentTimeMillis(),
                updatedAt = null
            )
            dao.insertPost(post)
            prefs.clearDraft(userId)
        }
        return Result.success(Unit)
    }

    suspend fun deletePost(userId: String, postId: String): Result<Unit> {
        val post = dao.getPostById(postId)
            ?: return Result.failure(IllegalStateException("Apunte no encontrado."))
        if (post.authorId != userId) {
            return Result.failure(IllegalStateException("Solo puedes eliminar tus propios apuntes."))
        }
        dao.deletePostById(postId)
        dao.deleteSavedByPostId(postId)
        return Result.success(Unit)
    }

    suspend fun toggleSavePost(userId: String, postId: String, folder: String = "General"): Boolean {
        val existing = dao.getSavedPost(userId, postId)
        return if (existing != null) {
            dao.deleteSavedPost(userId, postId)
            false
        } else {
            dao.insertSavedPost(
                SavedPostEntity(
                    userId = userId,
                    postId = postId,
                    folderName = folder,
                    savedAt = System.currentTimeMillis()
                )
            )
            true
        }
    }

    suspend fun toggleLikePost(userId: String, postId: String): Boolean {
        val existing = dao.getPostLike(userId, postId)
        return if (existing != null) {
            dao.deletePostLike(userId, postId)
            false
        } else {
            dao.insertPostLike(
                PostLikeEntity(
                    userId = userId,
                    postId = postId,
                    likedAt = System.currentTimeMillis()
                )
            )
            true
        }
    }

    fun observeCommentsForPost(postId: String): Flow<List<PostCommentItem>> =
        prefs.sessionUserId.flatMapLatest { userId ->
            val blockedFlow = if (userId == null) flowOf(emptyList()) else dao.observeBlockedUsers(userId)
            combine(dao.observeCommentsForPost(postId), dao.observeUsers(), blockedFlow) { comments, users, blocks ->
                val userMap = users.associateBy { it.id }
                val blockedIds = blocks.map { it.blockedId }.toSet()
                comments.filter { it.authorId !in blockedIds }.mapNotNull { cmt ->
                    val author = userMap[cmt.authorId] ?: return@mapNotNull null
                    PostCommentItem(
                        id = cmt.id,
                        postId = cmt.postId,
                        authorId = cmt.authorId,
                        authorAlias = author.alias,
                        authorAvatarUri = author.avatarUri,
                        content = cmt.content,
                        createdAt = cmt.createdAt
                    )
                }
            }
        }

    suspend fun addComment(userId: String, postId: String, content: String): Result<Unit> {
        val clean = content.trim()
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Escribe un comentario antes de enviar."))
        }
        dao.insertComment(
            PostCommentEntity(
                id = "cmt_${UUID.randomUUID()}",
                postId = postId,
                authorId = userId,
                content = clean,
                createdAt = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteComment(commentId: String) {
        dao.deleteCommentById(commentId)
    }

    suspend fun repost(
        userId: String,
        sourcePost: PostItem,
        quoteComment: String,
        targetGroupId: String?
    ): Result<Unit> {
        val rootPostId = sourcePost.repostOfPostId ?: sourcePost.id
        val rootAuthorId = sourcePost.originalAuthorId ?: sourcePost.authorId
        val rootAuthorAlias = sourcePost.originalAuthorAlias ?: sourcePost.authorAlias

        val newPost = PostEntity(
            id = "post_${UUID.randomUUID()}",
            authorId = userId,
            category = sourcePost.category.label,
            content = sourcePost.content,
            imageUrisJson = JsonStringListCodec.encode(sourcePost.imageUris),
            repostOfPostId = rootPostId,
            originalAuthorId = rootAuthorId,
            originalAuthorAlias = rootAuthorAlias,
            quoteComment = quoteComment.trim().takeIf { it.isNotBlank() },
            targetGroupId = targetGroupId,
            createdAt = System.currentTimeMillis(),
            updatedAt = null
        )
        dao.insertPost(newPost)

        if (targetGroupId != null) {
            val quotePrefix = quoteComment.trim().takeIf { it.isNotBlank() }?.let { "$it\n\n" }.orEmpty()
            val groupText = "${quotePrefix}Repost de @$rootAuthorAlias:\n${sourcePost.content}"
            dao.insertGroupMessage(
                GroupMessageEntity(
                    id = "msg_${UUID.randomUUID()}",
                    groupId = targetGroupId,
                    senderId = userId,
                    content = groupText,
                    imageUri = sourcePost.imageUris.firstOrNull(),
                    isPinned = false,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun createGroup(
        adminId: String,
        name: String,
        description: String,
        focus: String,
        isApprovalRequired: Boolean
    ): Result<String> {
        val cleanName = name.trim()
        if (cleanName.length < 3) {
            return Result.failure(IllegalArgumentException("El nombre del grupo debe tener al menos 3 caracteres."))
        }
        val groupId = "group_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        dao.insertGroup(
            GroupEntity(
                id = groupId,
                name = cleanName,
                description = description.trim(),
                focus = focus.trim().ifBlank { "General" },
                isApprovalRequired = isApprovalRequired,
                adminId = adminId,
                createdAt = now
            )
        )
        dao.insertGroupMember(
            GroupMemberEntity(
                groupId = groupId,
                userId = adminId,
                role = "admin",
                status = "active",
                joinedAt = now
            )
        )
        return Result.success(groupId)
    }

    suspend fun editGroup(
        adminId: String,
        groupId: String,
        name: String,
        description: String,
        focus: String,
        isApprovalRequired: Boolean
    ): Result<Unit> {
        val cleanName = name.trim()
        if (cleanName.length < 3) {
            return Result.failure(IllegalArgumentException("El nombre del grupo debe tener al menos 3 caracteres."))
        }
        val group = dao.getGroupById(groupId)
            ?: return Result.failure(IllegalStateException("No encontramos el grupo."))
        if (group.adminId != adminId) {
            return Result.failure(IllegalStateException("Solo quien administra puede editar el grupo."))
        }
        dao.updateGroup(
            group.copy(
                name = cleanName,
                description = description.trim(),
                focus = focus.trim().ifBlank { "General" },
                isApprovalRequired = isApprovalRequired
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteGroup(adminId: String, groupId: String): Result<Unit> {
        val group = dao.getGroupById(groupId)
            ?: return Result.failure(IllegalStateException("No encontramos el grupo."))
        if (group.adminId != adminId) {
            return Result.failure(IllegalStateException("Solo quien administra puede eliminar el grupo."))
        }
        dao.deleteGroupMessagesByGroupId(groupId)
        dao.deleteGroupMembersByGroupId(groupId)
        dao.deleteGroupById(groupId)
        return Result.success(Unit)
    }

    suspend fun joinOrRequestGroup(userId: String, group: GroupItem): MembershipStatus {
        val status = if (group.isApprovalRequired) MembershipStatus.PENDING else MembershipStatus.ACTIVE
        dao.insertGroupMember(
            GroupMemberEntity(
                groupId = group.id,
                userId = userId,
                role = "member",
                status = status.id,
                joinedAt = System.currentTimeMillis()
            )
        )
        return status
    }

    suspend fun cancelJoinRequest(userId: String, groupId: String) {
        dao.deleteGroupMember(groupId, userId)
    }

    suspend fun leaveGroup(userId: String, groupId: String) {
        dao.deleteGroupMember(groupId, userId)
    }

    suspend fun approveMember(groupId: String, memberUserId: String) {
        val existing = dao.getGroupMember(groupId, memberUserId) ?: return
        dao.insertGroupMember(existing.copy(status = "active"))
    }

    suspend fun rejectOrRemoveMember(groupId: String, memberUserId: String) {
        dao.deleteGroupMember(groupId, memberUserId)
    }

    suspend fun sendGroupMessage(
        groupId: String,
        senderId: String,
        content: String,
        imageUri: String?,
        replyTo: GroupMessageItem? = null,
        audioUri: String? = null,
        audioDurationMs: Long = 0L,
        customMessageId: String? = null,
        replyToIdOverride: String? = null,
        replyToAliasOverride: String? = null,
        replyToPreviewOverride: String? = null
    ): Result<String> {
        val clean = content.trim()
        if (clean.isBlank() && imageUri.isNullOrBlank() && audioUri.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Escribe un mensaje, adjunta una foto o graba un audio."))
        }
        val replyPreview = replyToPreviewOverride ?: replyTo?.let { target ->
            when {
                target.content.isNotBlank() -> target.content.replace("\n", " ").trim().take(90)
                !target.audioUri.isNullOrBlank() -> "Nota de voz"
                else -> "Foto"
            }
        }
        val msgId = customMessageId ?: "msg_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        dao.insertGroupMessage(
            GroupMessageEntity(
                id = msgId,
                groupId = groupId,
                senderId = senderId,
                content = clean,
                imageUri = imageUri,
                isPinned = false,
                createdAt = now,
                replyToMessageId = replyToIdOverride ?: replyTo?.id,
                replyToSenderAlias = replyToAliasOverride ?: replyTo?.senderAlias,
                replyToPreview = replyPreview,
                audioUri = audioUri,
                audioDurationMs = audioDurationMs.coerceIn(0L, 180_000L)
            )
        )
        val group = dao.getGroupById(groupId)
        val sender = dao.getUserById(senderId)
        if (group != null && sender != null) {
            val preview = when {
                clean.isNotBlank() -> clean.replace("\n", " ").take(110)
                !audioUri.isNullOrBlank() -> "Envió una nota de voz"
                else -> "Envió una foto"
            }
            val activeMembers = dao.observeAllGroupMembers().first()
                .filter { it.groupId == groupId && it.status == "active" && it.userId != senderId }
            activeMembers.forEach { member ->
                createNotificationIfAllowed(
                    recipientUserId = member.userId,
                    actorId = senderId,
                    type = NotificationType.GROUP_MESSAGE,
                    title = group.name,
                    body = "@${sender.alias}: $preview",
                    targetRoute = "group/$groupId",
                    createdAt = now
                )
            }
        }
        return Result.success(msgId)
    }

    suspend fun toggleGroupMessageReaction(userId: String, messageId: String, emoji: String) {
        val existing = dao.getGroupMessageById(messageId) ?: return
        val updatedJson = JsonReactionsCodec.toggleReaction(existing.reactionsJson, emoji, userId)
        dao.updateMessageReactions(messageId, updatedJson)
    }

    suspend fun togglePinMessage(messageId: String, currentlyPinned: Boolean) {
        dao.setMessagePinned(messageId, !currentlyPinned)
    }

    suspend fun editGroupMessage(
        userId: String,
        messageId: String,
        newContent: String
    ): Result<Unit> {
        val existing = dao.getGroupMessageById(messageId)
            ?: return Result.failure(IllegalStateException("Mensaje no encontrado."))
        if (existing.senderId != userId) {
            return Result.failure(IllegalStateException("Solo puedes editar tus propios mensajes."))
        }
        val clean = newContent.trim()
        if (clean.isBlank() && existing.imageUri.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("El mensaje no puede quedar vacío."))
        }
        if (clean == existing.content) {
            return Result.success(Unit)
        }
        dao.updateGroupMessageContent(messageId, clean, System.currentTimeMillis())
        return Result.success(Unit)
    }

    suspend fun deleteGroupMessage(messageId: String) {
        dao.deleteGroupMessage(messageId)
    }

    suspend fun blockUser(blockerId: String, targetUserId: String) {
        if (blockerId == targetUserId) return
        dao.insertBlock(
            BlockedUserEntity(
                blockerId = blockerId,
                blockedId = targetUserId,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun unblockUser(blockerId: String, targetUserId: String) {
        dao.deleteBlock(blockerId, targetUserId)
    }

    val notificationPreferences: Flow<NotificationPreferences> = prefs.notificationPreferences
    val lastNotifiedAt: Flow<Long> = prefs.lastNotifiedAt

    val notifications: Flow<List<AppNotificationItem>> = prefs.sessionUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(emptyList())
        else combine(
            dao.observeNotificationsForUser(userId),
            dao.observeBlockedUsers(userId)
        ) { items, blocks ->
            val blockedIds = blocks.map { it.blockedId }.toSet()
            items.filter { item -> item.actorId == null || item.actorId !in blockedIds }
                .map { entity ->
                    AppNotificationItem(
                        id = entity.id,
                        recipientUserId = entity.recipientUserId,
                        type = NotificationType.fromId(entity.type),
                        title = entity.title,
                        body = entity.body,
                        actorId = entity.actorId,
                        targetRoute = entity.targetRoute,
                        isRead = entity.isRead,
                        createdAt = entity.createdAt
                    )
                }
        }
    }

    val unreadNotificationCount: Flow<Int> = notifications.map { list ->
        list.count { !it.isRead }
    }

    suspend fun setNotificationPreferences(
        userId: String,
        dmEnabled: Boolean,
        groupsEnabled: Boolean,
        ritualsEnabled: Boolean
    ) = prefs.setNotificationPreferences(userId, dmEnabled, groupsEnabled, ritualsEnabled)

    suspend fun setLastNotifiedAt(userId: String, timestamp: Long) =
        prefs.setLastNotifiedAt(userId, timestamp)

    suspend fun markNotificationRead(notificationId: String) =
        dao.markNotificationRead(notificationId)

    suspend fun markAllNotificationsRead(userId: String) =
        dao.markAllNotificationsRead(userId)

    suspend fun clearNotifications(userId: String) =
        dao.clearNotificationsForUser(userId)

    val moderationReports: Flow<List<ModerationReportItem>> = prefs.sessionUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(emptyList())
        else {
            val lookupsA = combine(
                dao.observeReports(),
                dao.observeUsers(),
                dao.observePosts()
            ) { reports, users, posts -> Triple(reports, users, posts) }
            val lookupsB = combine(
                dao.observeAllGroupMessages(),
                dao.observeAllDirectMessages(),
                dao.observeRitualServices()
            ) { gMsgs, dMsgs, rituals -> Triple(gMsgs, dMsgs, rituals) }
            combine(lookupsA, lookupsB) { a, b ->
                val (reports, users, posts) = a
                val (gMsgs, dMsgs, rituals) = b
                val userMap = users.associateBy { it.id }
                val postMap = posts.associateBy { it.id }
                val groupMsgMap = gMsgs.associateBy { it.id }
                val dmMsgMap = dMsgs.associateBy { it.id }
                val ritualMap = rituals.associateBy { it.id }

                reports.map { report ->
                    val reporterAlias = userMap[report.reporterId]?.alias ?: "usuario"
                    val resolvedByAlias = report.resolvedByUserId?.let { userMap[it]?.alias }
                    val reasonEnum = ReportReason.entries.firstOrNull {
                        it.label.equals(report.reason, ignoreCase = true)
                    } ?: ReportReason.SPAM

                    val resolvedTarget = when (report.targetType) {
                        "post" -> {
                            val post = postMap[report.targetId]
                            Triple("Publicación", post?.authorId, post?.content?.take(140) ?: "Contenido ya eliminado") to (post != null)
                        }
                        "message" -> {
                            val msg = groupMsgMap[report.targetId]
                            val preview = msg?.content?.ifBlank { "📷 Foto en grupo" }?.take(140) ?: "Mensaje ya eliminado"
                            Triple("Mensaje de grupo", msg?.senderId, preview) to (msg != null)
                        }
                        "dm_message" -> {
                            val dm = dmMsgMap[report.targetId]
                            val preview = dm?.content?.ifBlank { "📷 Foto privada" }?.take(140) ?: "Mensaje ya eliminado"
                            Triple("Mensaje privado", dm?.senderId, preview) to (dm != null)
                        }
                        "user" -> {
                            val targetUser = userMap[report.targetId]
                            val preview = targetUser?.let { "@${it.alias} · ${it.practice}" } ?: "Usuario no encontrado"
                            Triple("Usuario", targetUser?.id, preview) to (targetUser != null)
                        }
                        "ritual_service" -> {
                            val service = ritualMap[report.targetId]
                            val preview = service?.let { "${it.title} — ${it.description.take(90)}" } ?: "Ritual ya eliminado"
                            Triple("Ritual", service?.practitionerId, preview) to (service != null)
                        }
                        else -> Triple("Contenido", null, report.targetId) to false
                    }
                    val (meta, exists) = resolvedTarget
                    val (typeLabel, authorId, preview) = meta
                    ModerationReportItem(
                        id = report.id,
                        reporterId = report.reporterId,
                        reporterAlias = reporterAlias,
                        targetType = report.targetType,
                        targetTypeLabel = typeLabel,
                        targetId = report.targetId,
                        targetAuthorId = authorId,
                        targetAuthorAlias = authorId?.let { userMap[it]?.alias },
                        targetPreview = preview,
                        targetExists = exists,
                        reason = reasonEnum,
                        details = report.details,
                        status = ReportStatus.fromId(report.status),
                        createdAt = report.createdAt,
                        resolvedAt = report.resolvedAt,
                        resolvedByAlias = resolvedByAlias,
                        resolutionNote = report.resolutionNote
                    )
                }
            }
        }
    }

    val pendingReportsCount: Flow<Int> = moderationReports.map { list ->
        list.count { it.status == ReportStatus.PENDING }
    }

    val verificationRequests: Flow<List<UserProfile>> = dao.observeUsers().map { users ->
        users
            .filter {
                UserRole.fromId(it.role) == UserRole.PRACTITIONER &&
                    VerificationStatus.fromId(it.verificationStatus) != VerificationStatus.NONE
            }
            .sortedWith(
                compareBy<UserEntity> {
                    when (VerificationStatus.fromId(it.verificationStatus)) {
                        VerificationStatus.PENDING -> 0
                        VerificationStatus.REJECTED -> 1
                        VerificationStatus.VERIFIED -> 2
                        VerificationStatus.NONE -> 3
                    }
                }.thenByDescending { it.verifiedAt ?: it.createdAt }
            )
            .map { it.toDomain() }
    }

    val pendingVerificationCount: Flow<Int> = verificationRequests.map { list ->
        list.count { it.verificationStatus == VerificationStatus.PENDING }
    }

    suspend fun submitVerificationRequest(
        userId: String,
        specialty: String,
        credentialsNote: String
    ): Result<Unit> {
        val user = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("Sesión no válida."))
        if (UserRole.fromId(user.role) != UserRole.PRACTITIONER) {
            return Result.failure(IllegalStateException("Cambia tu rol a Brujo / Bruja para solicitar verificación."))
        }
        val cleanSpecialty = specialty.trim()
        val cleanNote = credentialsNote.trim()
        val validationError = validateVerificationRequest(cleanSpecialty, cleanNote)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }
        dao.updateUserVerification(
            userId = userId,
            status = VerificationStatus.PENDING.id,
            specialty = cleanSpecialty,
            note = cleanNote,
            verifiedAt = null
        )
        return Result.success(Unit)
    }

    suspend fun reviewVerification(
        reviewerId: String,
        targetUserId: String,
        approve: Boolean,
        note: String
    ): Result<Unit> {
        val reviewer = dao.getUserById(reviewerId)
            ?: return Result.failure(IllegalStateException("Sesión no válida."))
        val target = dao.getUserById(targetUserId)
            ?: return Result.failure(IllegalStateException("Usuario no encontrado."))
        val now = System.currentTimeMillis()
        val newStatus = if (approve) VerificationStatus.VERIFIED else VerificationStatus.REJECTED
        val storedNote = note.trim().ifBlank { target.verificationNote }
        dao.updateUserVerification(
            userId = targetUserId,
            status = newStatus.id,
            specialty = target.verificationSpecialty.ifBlank { target.practice },
            note = storedNote,
            verifiedAt = if (approve) now else null
        )
        createNotificationIfAllowed(
            recipientUserId = targetUserId,
            actorId = reviewerId,
            type = NotificationType.MODERATION,
            title = if (approve) "Perfil verificado aprobado" else "Solicitud de verificación rechazada",
            body = if (approve) {
                "@${reviewer.alias} aprobó tu insignia de prestador verificado."
            } else {
                note.trim().ifBlank { "Revisa tus referencias y vuelve a intentarlo." }
            },
            targetRoute = "rituals",
            createdAt = now
        )
        return Result.success(Unit)
    }

    suspend fun submitReport(
        reporterId: String,
        targetType: String,
        targetId: String,
        reason: ReportReason,
        details: String
    ) {
        val now = System.currentTimeMillis()
        dao.insertReport(
            ReportEntity(
                id = "rep_${UUID.randomUUID()}",
                reporterId = reporterId,
                targetType = targetType,
                targetId = targetId,
                reason = reason.label,
                details = details.trim(),
                createdAt = now,
                status = ReportStatus.PENDING.id
            )
        )
    }

    suspend fun resolveReport(
        moderatorId: String,
        reportId: String,
        status: ReportStatus,
        resolutionNote: String
    ): Result<Unit> {
        dao.getReportById(reportId)
            ?: return Result.failure(IllegalStateException("Reporte no encontrado."))
        val resolvedAt = if (status == ReportStatus.PENDING) null else System.currentTimeMillis()
        val resolvedBy = if (status == ReportStatus.PENDING) null else moderatorId
        dao.updateReportStatus(
            reportId = reportId,
            status = status.id,
            resolvedAt = resolvedAt,
            resolvedByUserId = resolvedBy,
            resolutionNote = resolutionNote.trim()
        )
        return Result.success(Unit)
    }

    suspend fun takeReportActionAndResolve(
        moderatorId: String,
        reportId: String,
        removeContent: Boolean,
        blockAuthor: Boolean,
        note: String
    ): Result<Unit> {
        val report = dao.getReportById(reportId)
            ?: return Result.failure(IllegalStateException("Reporte no encontrado."))
        val actionsTaken = mutableListOf<String>()

        var authorId: String? = null
        when (report.targetType) {
            "post" -> {
                val post = dao.getPostById(report.targetId)
                authorId = post?.authorId
                if (removeContent && post != null) {
                    dao.deleteSavedByPostId(post.id)
                    dao.deletePostById(post.id)
                    actionsTaken.add("Publicación eliminada")
                }
            }
            "message" -> {
                val msg = dao.getGroupMessageById(report.targetId)
                authorId = msg?.senderId
                if (removeContent && msg != null) {
                    dao.deleteGroupMessage(msg.id)
                    actionsTaken.add("Mensaje de grupo eliminado")
                }
            }
            "dm_message" -> {
                val dm = dao.getDirectMessageById(report.targetId)
                authorId = dm?.senderId
                if (removeContent && dm != null) {
                    dao.deleteDirectMessage(dm.id)
                    actionsTaken.add("Mensaje privado eliminado")
                }
            }
            "ritual_service" -> {
                val service = dao.getRitualServiceById(report.targetId)
                authorId = service?.practitionerId
                if (removeContent && service != null) {
                    dao.deleteRitualServiceById(service.id)
                    actionsTaken.add("Ritual eliminado")
                }
            }
            "user" -> {
                authorId = report.targetId
            }
        }

        if (blockAuthor && authorId != null && authorId != moderatorId) {
            blockUser(moderatorId, authorId)
            actionsTaken.add("Usuario bloqueado")
        }

        val combinedNote = buildString {
            if (actionsTaken.isNotEmpty()) append(actionsTaken.joinToString(" · "))
            val cleanNote = note.trim()
            if (cleanNote.isNotBlank()) {
                if (isNotEmpty()) append(" — ")
                append(cleanNote)
            }
        }.ifBlank { "Revisado y resuelto" }

        dao.updateReportStatus(
            reportId = reportId,
            status = if (actionsTaken.isNotEmpty()) ReportStatus.ACTIONED.id else ReportStatus.REVIEWED.id,
            resolvedAt = System.currentTimeMillis(),
            resolvedByUserId = moderatorId,
            resolutionNote = combinedNote
        )
        return Result.success(Unit)
    }

    suspend fun createOrUpdateRitualService(
        userId: String,
        editServiceId: String?,
        title: String,
        ritualType: RitualType,
        description: String,
        priceClp: Int,
        durationMinutes: Int = 0,
        modality: String = "Online"
    ): Result<Unit> {
        val user = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("Sesión no válida."))
        if (UserRole.fromId(user.role) != UserRole.PRACTITIONER) {
            return Result.failure(IllegalStateException("Cambia tu rol a Brujo / Bruja en Editar perfil para publicar servicios."))
        }
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3) {
            return Result.failure(IllegalArgumentException("El nombre del servicio debe tener al menos 3 caracteres."))
        }
        if (priceClp <= 0) {
            return Result.failure(IllegalArgumentException("Ingresa un precio válido en pesos chilenos (CLP)."))
        }
        val cleanDuration = durationMinutes.coerceIn(0, 480)
        val cleanModality = modality.trim().ifBlank { "Online" }
        if (editServiceId != null) {
            val existing = dao.getRitualServiceById(editServiceId)
                ?: return Result.failure(IllegalStateException("No encontramos ese servicio."))
            if (existing.practitionerId != userId) {
                return Result.failure(IllegalStateException("Solo puedes editar tus propios servicios."))
            }
            dao.updateRitualService(
                existing.copy(
                    title = cleanTitle,
                    ritualType = ritualType.label,
                    description = description.trim(),
                    priceClp = priceClp,
                    updatedAt = System.currentTimeMillis(),
                    durationMinutes = cleanDuration,
                    modality = cleanModality
                )
            )
        } else {
            dao.insertRitualService(
                RitualServiceEntity(
                    id = "ritual_${UUID.randomUUID()}",
                    practitionerId = userId,
                    title = cleanTitle,
                    ritualType = ritualType.label,
                    description = description.trim(),
                    priceClp = priceClp,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = null,
                    durationMinutes = cleanDuration,
                    modality = cleanModality
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun deleteRitualService(userId: String, serviceId: String): Result<Unit> {
        val existing = dao.getRitualServiceById(serviceId)
            ?: return Result.failure(IllegalStateException("Ritual no encontrado."))
        if (existing.practitionerId != userId) {
            return Result.failure(IllegalStateException("Solo puedes eliminar tus propios rituales."))
        }
        dao.deleteRitualServiceById(serviceId)
        return Result.success(Unit)
    }

    suspend fun requestRitualService(
        clientId: String,
        service: RitualServiceItem,
        note: String
    ): Result<Unit> {
        if (clientId == service.practitionerId) {
            return Result.failure(IllegalArgumentException("No puedes solicitar tu propio ritual."))
        }
        val clientBlocked = dao.observeBlockedUsers(clientId).first().any { it.blockedId == service.practitionerId }
        if (clientBlocked) {
            return Result.failure(IllegalStateException("Desbloquea a este usuario para enviar una solicitud."))
        }
        val now = System.currentTimeMillis()
        dao.insertRitualRequest(
            RitualRequestEntity(
                id = "req_${UUID.randomUUID()}",
                serviceId = service.id,
                serviceTitle = service.title,
                ritualType = service.ritualType.label,
                practitionerId = service.practitionerId,
                clientId = clientId,
                priceClp = service.priceClp,
                note = note.trim(),
                status = RitualRequestStatus.PENDING.id,
                createdAt = now
            )
        )
        val client = dao.getUserById(clientId)
        createNotificationIfAllowed(
            recipientUserId = service.practitionerId,
            actorId = clientId,
            type = NotificationType.RITUAL_REQUEST,
            title = "Nueva contratación de servicio",
            body = "@${client?.alias ?: "usuario"} contrató \"${service.title}\"",
            targetRoute = "rituals",
            createdAt = now
        )
        return Result.success(Unit)
    }

    suspend fun updateRitualRequestStatus(
        userId: String,
        requestId: String,
        status: RitualRequestStatus
    ): Result<Unit> {
        val existing = dao.getRitualRequestById(requestId)
            ?: return Result.failure(IllegalStateException("Solicitud no encontrada."))
        if (existing.practitionerId != userId) {
            return Result.failure(IllegalStateException("Solo quien realiza el ritual puede actualizar esta solicitud."))
        }
        dao.updateRitualRequestStatus(requestId, status.id)
        val practitioner = dao.getUserById(userId)
        createNotificationIfAllowed(
            recipientUserId = existing.clientId,
            actorId = userId,
            type = NotificationType.RITUAL_STATUS,
            title = "Solicitud ${status.label.lowercase()}",
            body = "@${practitioner?.alias ?: "brujo"} actualizó \"${existing.serviceTitle}\" a ${status.label}.",
            targetRoute = "rituals",
            createdAt = System.currentTimeMillis()
        )
        return Result.success(Unit)
    }

    fun observePublicUser(userId: String): Flow<UserProfile?> =
        prefs.sessionUserId.flatMapLatest { sessionUid ->
            val blockedFlow = if (sessionUid == null) flowOf(emptyList()) else dao.observeBlockedUsers(sessionUid)
            combine(dao.observeUsers(), blockedFlow) { users, blocks ->
                val blockedIds = blocks.map { it.blockedId }.toSet()
                if (userId in blockedIds) null
                else users.firstOrNull { it.id == userId }?.toDomain()
            }
        }

    fun observeDirectMessages(currentUserId: String, otherUserId: String): Flow<List<DirectMessageItem>> {
        val convKey = directConversationKey(currentUserId, otherUserId)
        return combine(
            dao.observeDirectMessagesInConversation(convKey),
            dao.observeUsers(),
            dao.observeBlockedUsers(currentUserId)
        ) { messages, users, blocks ->
            val blockedIds = blocks.map { it.blockedId }.toSet()
            if (otherUserId in blockedIds) return@combine emptyList()
            val userMap = users.associateBy { it.id }
            messages.mapNotNull { msg ->
                val sender = userMap[msg.senderId] ?: return@mapNotNull null
                DirectMessageItem(
                    id = msg.id,
                    conversationKey = msg.conversationKey,
                    senderId = msg.senderId,
                    recipientId = msg.recipientId,
                    senderAlias = sender.alias,
                    senderAvatarUri = sender.avatarUri,
                    content = msg.content,
                    imageUri = msg.imageUri,
                    replyToMessageId = msg.replyToMessageId,
                    replyToSenderAlias = msg.replyToSenderAlias,
                    replyToPreview = msg.replyToPreview,
                    isRead = msg.isRead,
                    createdAt = msg.createdAt,
                    editedAt = msg.editedAt,
                    audioUri = msg.audioUri,
                    audioDurationMs = msg.audioDurationMs
                )
            }
        }
    }

    suspend fun sendDirectMessage(
        senderId: String,
        recipientId: String,
        content: String,
        imageUri: String?,
        replyTo: DirectMessageItem? = null,
        audioUri: String? = null,
        audioDurationMs: Long = 0L,
        customMessageId: String? = null,
        replyToIdOverride: String? = null,
        replyToAliasOverride: String? = null,
        replyToPreviewOverride: String? = null
    ): Result<String> {
        if (senderId == recipientId) {
            return Result.failure(IllegalArgumentException("No puedes enviarte mensajes a ti mismo."))
        }
        val senderBlocked = dao.observeBlockedUsers(senderId).first().any { it.blockedId == recipientId }
        if (senderBlocked) {
            return Result.failure(IllegalStateException("Desbloquea a este usuario para enviarle mensajes."))
        }
        val clean = content.trim()
        if (clean.isBlank() && imageUri.isNullOrBlank() && audioUri.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Escribe un mensaje, adjunta una foto o graba un audio."))
        }
        val replyPreview = replyToPreviewOverride ?: replyTo?.let { target ->
            when {
                target.content.isNotBlank() -> target.content.replace("\n", " ").trim().take(90)
                !target.audioUri.isNullOrBlank() -> "Nota de voz"
                else -> "Foto"
            }
        }
        val convKey = directConversationKey(senderId, recipientId)
        val msgId = customMessageId ?: "dm_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        dao.insertDirectMessage(
            DirectMessageEntity(
                id = msgId,
                conversationKey = convKey,
                senderId = senderId,
                recipientId = recipientId,
                content = clean,
                imageUri = imageUri,
                replyToMessageId = replyToIdOverride ?: replyTo?.id,
                replyToSenderAlias = replyToAliasOverride ?: replyTo?.senderAlias,
                replyToPreview = replyPreview,
                isRead = false,
                createdAt = now,
                audioUri = audioUri,
                audioDurationMs = audioDurationMs.coerceIn(0L, 180_000L)
            )
        )
        val sender = dao.getUserById(senderId)
        val preview = when {
            clean.isNotBlank() -> clean.replace("\n", " ").take(110)
            !audioUri.isNullOrBlank() -> "Te envió una nota de voz"
            else -> "Te envió una foto"
        }
        createNotificationIfAllowed(
            recipientUserId = recipientId,
            actorId = senderId,
            type = NotificationType.DM,
            title = "Mensaje de @${sender?.alias ?: "usuario"}",
            body = preview,
            targetRoute = "dm/$senderId",
            createdAt = now
        )
        return Result.success(msgId)
    }

    fun observeScheduledForTarget(
        ownerUserId: String,
        targetType: String,
        targetId: String
    ): Flow<List<ScheduledMessageItem>> =
        dao.observeScheduledForTarget(ownerUserId, targetType, targetId).map { list ->
            list.map { it.toDomain() }
        }

    fun observePendingScheduledForUser(ownerUserId: String): Flow<List<ScheduledMessageItem>> =
        dao.observePendingScheduledForUser(ownerUserId).map { list ->
            list.map { it.toDomain() }
        }

    suspend fun insertScheduledMessage(item: ScheduledMessageEntity) {
        dao.insertScheduledMessage(item)
    }

    suspend fun getScheduledById(id: String): ScheduledMessageEntity? = dao.getScheduledById(id)

    suspend fun updateScheduledStatus(id: String, status: String, errorMessage: String? = null) {
        dao.updateScheduledStatus(id, status, errorMessage)
    }

    suspend fun rescheduleMessage(id: String, scheduledAtMillis: Long, workId: String) {
        dao.rescheduleMessage(id, scheduledAtMillis, workId)
    }

    suspend fun deleteScheduledById(id: String) {
        dao.deleteScheduledById(id)
    }

    private fun ScheduledMessageEntity.toDomain(): ScheduledMessageItem = ScheduledMessageItem(
        id = id,
        ownerUserId = ownerUserId,
        targetType = targetType,
        targetId = targetId,
        targetAlias = targetAlias,
        content = content,
        imageUri = imageUri,
        audioUri = audioUri,
        audioDurationMs = audioDurationMs,
        replyToMessageId = replyToMessageId,
        replyToSenderAlias = replyToSenderAlias,
        replyToPreview = replyToPreview,
        scheduledAtMillis = scheduledAtMillis,
        status = ScheduledMessageStatus.fromId(status),
        workId = workId,
        errorMessage = errorMessage,
        createdAt = createdAt
    )

    private suspend fun createNotificationIfAllowed(
        recipientUserId: String,
        actorId: String?,
        type: NotificationType,
        title: String,
        body: String,
        targetRoute: String,
        createdAt: Long
    ) {
        if (recipientUserId.isBlank() || recipientUserId == actorId) return
        if (actorId != null) {
            val recipientBlockedActor = dao.observeBlockedUsers(recipientUserId).first()
                .any { it.blockedId == actorId }
            if (recipientBlockedActor) return
        }
        dao.insertNotification(
            AppNotificationEntity(
                id = "notif_${UUID.randomUUID()}",
                recipientUserId = recipientUserId,
                type = type.id,
                title = title,
                body = body,
                actorId = actorId,
                targetRoute = targetRoute,
                isRead = false,
                createdAt = createdAt
            )
        )
    }

    suspend fun markDirectConversationRead(currentUserId: String, otherUserId: String) {
        val convKey = directConversationKey(currentUserId, otherUserId)
        dao.markConversationRead(convKey, currentUserId)
    }

    suspend fun editDirectMessage(
        userId: String,
        messageId: String,
        newContent: String
    ): Result<Unit> {
        val existing = dao.getDirectMessageById(messageId)
            ?: return Result.failure(IllegalStateException("Mensaje no encontrado."))
        if (existing.senderId != userId) {
            return Result.failure(IllegalStateException("Solo puedes editar tus propios mensajes."))
        }
        val clean = newContent.trim()
        if (clean.isBlank() && existing.imageUri.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("El mensaje no puede quedar vacío."))
        }
        if (clean == existing.content) {
            return Result.success(Unit)
        }
        dao.updateDirectMessageContent(messageId, clean, System.currentTimeMillis())
        return Result.success(Unit)
    }

    suspend fun deleteDirectMessage(userId: String, messageId: String): Result<Unit> {
        val existing = dao.getDirectMessageById(messageId)
            ?: return Result.failure(IllegalStateException("Mensaje no encontrado."))
        if (existing.senderId != userId) {
            return Result.failure(IllegalStateException("Solo puedes eliminar tus propios mensajes."))
        }
        dao.deleteDirectMessage(messageId)
        return Result.success(Unit)
    }

    private fun UserEntity.toDomain() = UserProfile(
        id = id,
        email = email,
        alias = alias,
        bio = bio,
        practice = practice,
        role = UserRole.fromId(role),
        avatarUri = avatarUri,
        coverUri = coverUri,
        links = JsonStringListCodec.decode(linksJson),
        followersCount = followersCount,
        followingCount = followingCount,
        createdAt = createdAt,
        verificationStatus = VerificationStatus.fromId(verificationStatus),
        verificationSpecialty = verificationSpecialty,
        verificationNote = verificationNote,
        verifiedAt = verifiedAt,
        availability = ProviderAvailabilityCodec.decode(availabilityJson)
    )
}
