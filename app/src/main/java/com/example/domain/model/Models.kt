package com.example.domain.model

enum class PostCategory(val label: String) {
    GENERAL("General"),
    INFORMACION("Información"),
    RITUALES("Rituales"),
    TAROT("Tarot");

    companion object {
        fun fromLabel(label: String?): PostCategory = when (label?.trim()?.lowercase()) {
            "general", "reflexión", "reflexion", "pregunta" -> GENERAL
            "información", "informacion", "hierbas" -> INFORMACION
            "rituales", "ritual", "conjuro" -> RITUALES
            "tarot" -> TAROT
            else -> entries.firstOrNull {
                it.label.equals(label, ignoreCase = true) || it.name.equals(label, ignoreCase = true)
            } ?: GENERAL
        }
    }
}

enum class Hemisphere(val id: String, val label: String, val shortLabel: String) {
    NORTH("north", "Hemisferio Norte", "Norte"),
    SOUTH("south", "Hemisferio Sur", "Sur");

    companion object {
        fun fromId(id: String?): Hemisphere =
            entries.firstOrNull { it.id == id } ?: NORTH
    }
}

enum class MembershipStatus(val id: String) {
    NONE("none"),
    PENDING("pending"),
    ACTIVE("active");

    companion object {
        fun fromId(id: String?): MembershipStatus =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class ReportReason(val label: String) {
    DANGEROUS_INGESTION("Ingestión peligrosa o toxicidad"),
    MEDICAL_SCAM("Promesa médica falsa o estafa"),
    HARASSMENT_DOXXING("Acoso, odio o doxxing"),
    SPAM("Spam o fuera de lugar")
}

enum class UserRole(val id: String, val label: String, val badgeLabel: String) {
    CLIENT("client", "Cliente", "Cliente"),
    PRACTITIONER("practitioner", "Brujo / Bruja", "Brujo/a");

    companion object {
        fun fromId(id: String?): UserRole =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CLIENT
    }
}

enum class VerificationStatus(val id: String, val label: String) {
    NONE("none", "Sin verificar"),
    PENDING("pending", "En revisión"),
    VERIFIED("verified", "Verificado/a"),
    REJECTED("rejected", "Rechazada");

    companion object {
        fun fromId(id: String?): VerificationStatus =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class RitualType(val label: String) {
    MENTORIA("Mentoría"),
    LECTURA("Lectura"),
    TALLER("Taller"),
    LIMPIEZA("Limpieza"),
    PROTECCION("Protección"),
    TAROT("Tarot"),
    AMOR("Amor"),
    PROSPERIDAD("Prosperidad"),
    APERTURA("Apertura");

    companion object {
        fun fromLabel(label: String?): RitualType =
            entries.firstOrNull {
                it.label.equals(label?.trim(), ignoreCase = true) ||
                    it.name.equals(label?.trim(), ignoreCase = true)
            } ?: LIMPIEZA
    }
}

enum class RitualSortOption(val label: String) {
    RECENT("Recientes"),
    PRICE_ASC("Menor precio"),
    PRICE_DESC("Mayor precio")
}

enum class RitualRequestStatus(val id: String, val label: String) {
    PENDING("pending", "Pendiente"),
    ACCEPTED("accepted", "Aceptada"),
    COMPLETED("completed", "Completada"),
    REJECTED("rejected", "Rechazada");

    companion object {
        fun fromId(id: String?): RitualRequestStatus =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PENDING
    }
}

data class UserProfile(
    val id: String,
    val email: String,
    val alias: String,
    val bio: String,
    val practice: String,
    val role: UserRole = UserRole.CLIENT,
    val avatarUri: String?,
    val coverUri: String? = null,
    val links: List<String> = emptyList(),
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val createdAt: Long,
    val verificationStatus: VerificationStatus = VerificationStatus.NONE,
    val verificationSpecialty: String = "",
    val verificationNote: String = "",
    val verifiedAt: Long? = null,
    val availability: ProviderAvailability = ProviderAvailability()
) {
    val isVerifiedPractitioner: Boolean
        get() = role == UserRole.PRACTITIONER && verificationStatus == VerificationStatus.VERIFIED
}

data class PostItem(
    val id: String,
    val authorId: String,
    val authorAlias: String,
    val authorPractice: String,
    val authorAvatarUri: String?,
    val category: PostCategory,
    val content: String,
    val imageUris: List<String>,
    val repostOfPostId: String?,
    val originalAuthorId: String?,
    val originalAuthorAlias: String?,
    val quoteComment: String?,
    val targetGroupId: String?,
    val targetGroupName: String?,
    val createdAt: Long,
    val updatedAt: Long?,
    val isSaved: Boolean,
    val savedFolder: String?,
    val likeCount: Int = 0,
    val isLiked: Boolean = false,
    val commentCount: Int = 0,
    val repostCount: Int = 0
)

data class PostCommentItem(
    val id: String,
    val postId: String,
    val authorId: String,
    val authorAlias: String,
    val authorAvatarUri: String?,
    val content: String,
    val createdAt: Long
)

data class MessageReactionSummary(
    val emoji: String,
    val count: Int,
    val reactedByMe: Boolean
)

data class GroupItem(
    val id: String,
    val name: String,
    val description: String,
    val focus: String,
    val isApprovalRequired: Boolean,
    val adminId: String,
    val adminAlias: String,
    val memberCount: Int,
    val pendingCount: Int,
    val membershipStatus: MembershipStatus,
    val isAdmin: Boolean,
    val createdAt: Long,
    val lastMessagePreview: String? = null,
    val lastMessageSenderAlias: String? = null,
    val lastMessageAt: Long? = null
)

data class GroupMemberItem(
    val groupId: String,
    val userId: String,
    val alias: String,
    val practice: String,
    val avatarUri: String?,
    val role: String,
    val status: MembershipStatus,
    val joinedAt: Long
)

data class GroupMessageItem(
    val id: String,
    val groupId: String,
    val senderId: String,
    val senderAlias: String,
    val senderAvatarUri: String?,
    val content: String,
    val imageUri: String?,
    val isPinned: Boolean,
    val createdAt: Long,
    val replyToMessageId: String? = null,
    val replyToSenderAlias: String? = null,
    val replyToPreview: String? = null,
    val reactions: List<MessageReactionSummary> = emptyList(),
    val editedAt: Long? = null,
    val audioUri: String? = null,
    val audioDurationMs: Long = 0L
)

data class BlockedUserItem(
    val userId: String,
    val alias: String,
    val practice: String,
    val blockedAt: Long
)

data class RitualServiceItem(
    val id: String,
    val practitionerId: String,
    val practitionerAlias: String,
    val practitionerPractice: String,
    val practitionerAvatarUri: String?,
    val title: String,
    val ritualType: RitualType,
    val description: String,
    val priceClp: Int,
    val createdAt: Long,
    val updatedAt: Long? = null,
    val practitionerVerificationStatus: VerificationStatus = VerificationStatus.NONE,
    val durationMinutes: Int = 0,
    val modality: String = "Online"
) {
    val isVerifiedPractitioner: Boolean
        get() = practitionerVerificationStatus == VerificationStatus.VERIFIED
}

data class RitualRequestItem(
    val id: String,
    val serviceId: String,
    val serviceTitle: String,
    val ritualType: RitualType,
    val practitionerId: String,
    val practitionerAlias: String,
    val clientId: String,
    val clientAlias: String,
    val priceClp: Int,
    val note: String,
    val status: RitualRequestStatus,
    val createdAt: Long
)

data class DirectConversationItem(
    val conversationKey: String,
    val otherUserId: String,
    val otherAlias: String,
    val otherPractice: String,
    val otherRole: UserRole,
    val otherAvatarUri: String?,
    val lastMessagePreview: String,
    val lastMessageSenderId: String,
    val lastMessageAt: Long,
    val unreadCount: Int,
    val lastMessageIsRead: Boolean = false
)

data class DirectMessageItem(
    val id: String,
    val conversationKey: String,
    val senderId: String,
    val recipientId: String,
    val senderAlias: String,
    val senderAvatarUri: String?,
    val content: String,
    val imageUri: String?,
    val replyToMessageId: String? = null,
    val replyToSenderAlias: String? = null,
    val replyToPreview: String? = null,
    val isRead: Boolean,
    val createdAt: Long,
    val editedAt: Long? = null,
    val audioUri: String? = null,
    val audioDurationMs: Long = 0L
)

enum class ScheduledMessageStatus(val id: String, val label: String) {
    PENDING("pending", "Programado"),
    SENDING("sending", "Enviando"),
    SENT("sent", "Enviado"),
    FAILED("failed", "Error"),
    CANCELLED("cancelled", "Cancelado");

    companion object {
        fun fromId(id: String?): ScheduledMessageStatus =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PENDING
    }
}

data class ScheduledMessageItem(
    val id: String,
    val ownerUserId: String,
    val targetType: String, // "dm" or "group"
    val targetId: String,
    val targetAlias: String,
    val content: String,
    val imageUri: String? = null,
    val audioUri: String? = null,
    val audioDurationMs: Long = 0L,
    val replyToMessageId: String? = null,
    val replyToSenderAlias: String? = null,
    val replyToPreview: String? = null,
    val scheduledAtMillis: Long,
    val status: ScheduledMessageStatus = ScheduledMessageStatus.PENDING,
    val workId: String? = null,
    val errorMessage: String? = null,
    val createdAt: Long
)

fun directConversationKey(userA: String, userB: String): String =
    if (userA <= userB) "${userA}__${userB}" else "${userB}__${userA}"

enum class ReportStatus(val id: String, val label: String) {
    PENDING("pending", "Pendiente"),
    REVIEWED("reviewed", "Revisado"),
    ACTIONED("actioned", "Acción aplicada"),
    DISMISSED("dismissed", "Descartado");

    companion object {
        fun fromId(id: String?): ReportStatus =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PENDING
    }
}

data class ModerationReportItem(
    val id: String,
    val reporterId: String,
    val reporterAlias: String,
    val targetType: String,
    val targetTypeLabel: String,
    val targetId: String,
    val targetAuthorId: String?,
    val targetAuthorAlias: String?,
    val targetPreview: String,
    val targetExists: Boolean,
    val reason: ReportReason,
    val details: String,
    val status: ReportStatus,
    val createdAt: Long,
    val resolvedAt: Long? = null,
    val resolvedByAlias: String? = null,
    val resolutionNote: String = ""
)

enum class NotificationType(val id: String, val label: String) {
    DM("dm", "Mensaje privado"),
    GROUP_MESSAGE("group_message", "Grupo"),
    RITUAL_REQUEST("ritual_request", "Solicitud de ritual"),
    RITUAL_STATUS("ritual_status", "Estado de ritual"),
    MODERATION("moderation", "Moderación");

    companion object {
        fun fromId(id: String?): NotificationType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DM
    }
}

data class AppNotificationItem(
    val id: String,
    val recipientUserId: String,
    val type: NotificationType,
    val title: String,
    val body: String,
    val actorId: String?,
    val targetRoute: String,
    val isRead: Boolean,
    val createdAt: Long
)

data class NotificationPreferences(
    val dmEnabled: Boolean = true,
    val groupsEnabled: Boolean = true,
    val ritualsEnabled: Boolean = true
)

