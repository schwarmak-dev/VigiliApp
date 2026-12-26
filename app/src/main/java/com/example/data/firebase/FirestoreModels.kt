package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudPrivateUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val alias: String = "",
    val role: String = "client",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val alias: String = "",
    val bio: String = "",
    val practice: String = "",
    val role: String = "client",
    val avatarUri: String = "",
    val coverUri: String = "",
    val verificationStatus: String = "none",
    val verificationSpecialty: String = "",
    val verificationNote: String = "",
    val verifiedAt: Timestamp? = null,
    val acceptingBookings: Boolean = true,
    val availabilityDays: List<Long> = listOf(1L, 3L, 5L),
    val availabilityStart: Long = 18L,
    val availabilityEnd: Long = 21L,
    val availabilityNote: String = "",
    val availabilitySummary: String = "",
    @get:PropertyName("isPublic")
    @PropertyName("isPublic")
    val isPublic: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorAlias: String = "",
    val authorPractice: String = "",
    val authorAvatarUri: String = "",
    val category: String = "General",
    val content: String = "",
    val imageUris: List<String> = emptyList(),
    val visibility: String = "community",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudRitualService(
    @DocumentId val id: String = "",
    val practitionerId: String = "",
    val practitionerAlias: String = "",
    val practitionerPractice: String = "",
    val practitionerAvatarUri: String = "",
    val title: String = "",
    val ritualType: String = "Limpieza",
    val description: String = "",
    val priceClp: Long = 0L,
    val durationMinutes: Long = 0L,
    val modality: String = "Online",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudRitualRequest(
    @DocumentId val id: String = "",
    val serviceId: String = "",
    val serviceTitle: String = "",
    val ritualType: String = "Limpieza",
    val practitionerId: String = "",
    val practitionerAlias: String = "",
    val clientId: String = "",
    val clientAlias: String = "",
    val priceClp: Long = 0L,
    val note: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDirectMessage(
    @DocumentId val id: String = "",
    val conversationKey: String = "",
    val participantUids: List<String> = emptyList(),
    val senderId: String = "",
    val recipientId: String = "",
    val senderAlias: String = "",
    val senderAvatarUri: String = "",
    val content: String = "",
    val imageUri: String = "",
    val audioUri: String = "",
    val audioDurationMs: Long = 0L,
    val replyToMessageId: String = "",
    val replyToSenderAlias: String = "",
    val replyToPreview: String = "",
    val readByRecipient: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val editedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterAlias: String = "",
    val targetType: String = "post",
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "pending",
    val resolutionNote: String = "",
    val resolvedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val resolvedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudVerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val alias: String = "",
    val specialty: String = "",
    val note: String = "",
    val status: String = "pending",
    val reviewNote: String = "",
    val reviewedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val reviewedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPostLike(
    @DocumentId val id: String = "",
    val postId: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorAlias: String = "",
    val authorAvatarUri: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val focus: String = "",
    val isApprovalRequired: Boolean = false,
    val adminId: String = "",
    val adminAlias: String = "",
    val visibility: String = "community",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudGroupMember(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val userId: String = "",
    val alias: String = "",
    val practice: String = "",
    val avatarUri: String = "",
    val role: String = "member",
    val status: String = "active",
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudGroupMessage(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val senderId: String = "",
    val senderAlias: String = "",
    val senderAvatarUri: String = "",
    val content: String = "",
    val imageUri: String = "",
    val audioUri: String = "",
    val audioDurationMs: Long = 0L,
    val isPinned: Boolean = false,
    val replyToMessageId: String = "",
    val replyToSenderAlias: String = "",
    val replyToPreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val editedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBlockedUser(
    @DocumentId val id: String = "",
    val blockedId: String = "",
    val alias: String = "",
    val practice: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudFcmToken(
    @DocumentId val id: String = "",
    val token: String = "",
    val platform: String = "android",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
