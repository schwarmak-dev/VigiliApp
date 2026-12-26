package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val alias: String,
    val bio: String,
    val practice: String,
    val role: String = "client",
    val avatarUri: String?,
    val coverUri: String? = null,
    val linksJson: String = "[]",
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val createdAt: Long,
    val verificationStatus: String = "none",
    val verificationSpecialty: String = "",
    val verificationNote: String = "",
    val verifiedAt: Long? = null,
    val availabilityJson: String = ""
)

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val category: String,
    val content: String,
    val imageUrisJson: String,
    val repostOfPostId: String?,
    val originalAuthorId: String?,
    val originalAuthorAlias: String?,
    val quoteComment: String?,
    val targetGroupId: String?,
    val createdAt: Long,
    val updatedAt: Long?
)

@Entity(tableName = "saved_posts", primaryKeys = ["userId", "postId"])
data class SavedPostEntity(
    val userId: String,
    val postId: String,
    val folderName: String,
    val savedAt: Long
)

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val focus: String,
    val isApprovalRequired: Boolean,
    val adminId: String,
    val createdAt: Long
)

@Entity(tableName = "group_members", primaryKeys = ["groupId", "userId"])
data class GroupMemberEntity(
    val groupId: String,
    val userId: String,
    val role: String,
    val status: String,
    val joinedAt: Long
)

@Entity(tableName = "group_messages")
data class GroupMessageEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val senderId: String,
    val content: String,
    val imageUri: String?,
    val isPinned: Boolean,
    val createdAt: Long,
    val replyToMessageId: String? = null,
    val replyToSenderAlias: String? = null,
    val replyToPreview: String? = null,
    val reactionsJson: String = "{}",
    val editedAt: Long? = null,
    val audioUri: String? = null,
    val audioDurationMs: Long = 0L
)

@Entity(tableName = "blocked_users", primaryKeys = ["blockerId", "blockedId"])
data class BlockedUserEntity(
    val blockerId: String,
    val blockedId: String,
    val createdAt: Long
)

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String,
    val reporterId: String,
    val targetType: String,
    val targetId: String,
    val reason: String,
    val details: String,
    val createdAt: Long,
    val status: String = "pending",
    val resolvedAt: Long? = null,
    val resolvedByUserId: String? = null,
    val resolutionNote: String = ""
)

@Entity(tableName = "post_likes", primaryKeys = ["userId", "postId"])
data class PostLikeEntity(
    val userId: String,
    val postId: String,
    val likedAt: Long
)

@Entity(tableName = "post_comments")
data class PostCommentEntity(
    @PrimaryKey val id: String,
    val postId: String,
    val authorId: String,
    val content: String,
    val createdAt: Long
)

@Entity(tableName = "ritual_services")
data class RitualServiceEntity(
    @PrimaryKey val id: String,
    val practitionerId: String,
    val title: String,
    val ritualType: String,
    val description: String,
    val priceClp: Int,
    val createdAt: Long,
    val updatedAt: Long?,
    val durationMinutes: Int = 0,
    val modality: String = "Online"
)

@Entity(tableName = "ritual_requests")
data class RitualRequestEntity(
    @PrimaryKey val id: String,
    val serviceId: String,
    val serviceTitle: String,
    val ritualType: String,
    val practitionerId: String,
    val clientId: String,
    val priceClp: Int,
    val note: String,
    val status: String,
    val createdAt: Long
)

@Entity(tableName = "direct_messages")
data class DirectMessageEntity(
    @PrimaryKey val id: String,
    val conversationKey: String,
    val senderId: String,
    val recipientId: String,
    val content: String,
    val imageUri: String?,
    val replyToMessageId: String? = null,
    val replyToSenderAlias: String? = null,
    val replyToPreview: String? = null,
    val isRead: Boolean = false,
    val createdAt: Long,
    val editedAt: Long? = null,
    val audioUri: String? = null,
    val audioDurationMs: Long = 0L
)

@Entity(tableName = "app_notifications")
data class AppNotificationEntity(
    @PrimaryKey val id: String,
    val recipientUserId: String,
    val type: String,
    val title: String,
    val body: String,
    val actorId: String? = null,
    val targetRoute: String,
    val isRead: Boolean = false,
    val createdAt: Long
)

@Entity(tableName = "scheduled_messages")
data class ScheduledMessageEntity(
    @PrimaryKey val id: String,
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
    val status: String = "pending", // pending, sending, sent, failed, cancelled
    val workId: String? = null,
    val errorMessage: String? = null,
    val createdAt: Long
)
