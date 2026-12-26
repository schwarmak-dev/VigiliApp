package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VigiliaDao {
    // Users
    @Query("SELECT * FROM users")
    fun observeUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(alias) = LOWER(:alias) LIMIT 1")
    suspend fun getUserByAlias(alias: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query(
        "UPDATE users SET verificationStatus = :status, verificationSpecialty = :specialty, " +
            "verificationNote = :note, verifiedAt = :verifiedAt WHERE id = :userId"
    )
    suspend fun updateUserVerification(
        userId: String,
        status: String,
        specialty: String,
        note: String,
        verifiedAt: Long?
    )

    @Query("UPDATE users SET availabilityJson = :availabilityJson WHERE id = :userId")
    suspend fun updateUserAvailability(userId: String, availabilityJson: String)

    // Posts
    @Query("SELECT * FROM posts ORDER BY createdAt DESC")
    fun observePosts(): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE id = :postId LIMIT 1")
    suspend fun getPostById(postId: String): PostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: PostEntity)

    @Update
    suspend fun updatePost(post: PostEntity)

    @Query("DELETE FROM posts WHERE id = :postId")
    suspend fun deletePostById(postId: String)

    // Saved Posts
    @Query("SELECT * FROM saved_posts WHERE userId = :userId ORDER BY savedAt DESC")
    fun observeSavedPosts(userId: String): Flow<List<SavedPostEntity>>

    @Query("SELECT * FROM saved_posts WHERE userId = :userId AND postId = :postId LIMIT 1")
    suspend fun getSavedPost(userId: String, postId: String): SavedPostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPost(saved: SavedPostEntity)

    @Query("DELETE FROM saved_posts WHERE userId = :userId AND postId = :postId")
    suspend fun deleteSavedPost(userId: String, postId: String)

    @Query("DELETE FROM saved_posts WHERE postId = :postId")
    suspend fun deleteSavedByPostId(postId: String)

    // Groups & Members
    @Query("SELECT * FROM groups ORDER BY createdAt DESC")
    fun observeGroups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups WHERE id = :groupId LIMIT 1")
    suspend fun getGroupById(groupId: String): GroupEntity?

    @Query("SELECT * FROM group_members")
    fun observeAllGroupMembers(): Flow<List<GroupMemberEntity>>

    @Query("SELECT * FROM group_members WHERE groupId = :groupId AND userId = :userId LIMIT 1")
    suspend fun getGroupMember(groupId: String, userId: String): GroupMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: GroupEntity)

    @Update
    suspend fun updateGroup(group: GroupEntity)

    @Query("DELETE FROM groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroupMember(member: GroupMemberEntity)

    @Query("DELETE FROM group_members WHERE groupId = :groupId AND userId = :userId")
    suspend fun deleteGroupMember(groupId: String, userId: String)

    @Query("DELETE FROM group_members WHERE groupId = :groupId")
    suspend fun deleteGroupMembersByGroupId(groupId: String)

    // Group Messages
    @Query("SELECT * FROM group_messages ORDER BY createdAt DESC")
    fun observeAllGroupMessages(): Flow<List<GroupMessageEntity>>

    @Query("SELECT * FROM group_messages WHERE groupId = :groupId ORDER BY createdAt ASC")
    fun observeGroupMessages(groupId: String): Flow<List<GroupMessageEntity>>

    @Query("SELECT * FROM group_messages WHERE id = :messageId LIMIT 1")
    suspend fun getGroupMessageById(messageId: String): GroupMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroupMessage(message: GroupMessageEntity)

    @Query("UPDATE group_messages SET isPinned = :isPinned WHERE id = :messageId")
    suspend fun setMessagePinned(messageId: String, isPinned: Boolean)

    @Query("UPDATE group_messages SET reactionsJson = :reactionsJson WHERE id = :messageId")
    suspend fun updateMessageReactions(messageId: String, reactionsJson: String)

    @Query("UPDATE group_messages SET content = :content, editedAt = :editedAt WHERE id = :messageId")
    suspend fun updateGroupMessageContent(messageId: String, content: String, editedAt: Long)

    @Query("DELETE FROM group_messages WHERE id = :messageId")
    suspend fun deleteGroupMessage(messageId: String)

    @Query("DELETE FROM group_messages WHERE groupId = :groupId")
    suspend fun deleteGroupMessagesByGroupId(groupId: String)

    // Blocks & Reports
    @Query("SELECT * FROM blocked_users WHERE blockerId = :blockerId ORDER BY createdAt DESC")
    fun observeBlockedUsers(blockerId: String): Flow<List<BlockedUserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlock(block: BlockedUserEntity)

    @Query("DELETE FROM blocked_users WHERE blockerId = :blockerId AND blockedId = :blockedId")
    suspend fun deleteBlock(blockerId: String, blockedId: String)

    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeReports(): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports WHERE id = :reportId LIMIT 1")
    suspend fun getReportById(reportId: String): ReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity)

    @Query("UPDATE reports SET status = :status, resolvedAt = :resolvedAt, resolvedByUserId = :resolvedByUserId, resolutionNote = :resolutionNote WHERE id = :reportId")
    suspend fun updateReportStatus(
        reportId: String,
        status: String,
        resolvedAt: Long?,
        resolvedByUserId: String?,
        resolutionNote: String
    )

    // Post Likes
    @Query("SELECT * FROM post_likes")
    fun observeAllLikes(): Flow<List<PostLikeEntity>>

    @Query("SELECT * FROM post_likes WHERE userId = :userId AND postId = :postId LIMIT 1")
    suspend fun getPostLike(userId: String, postId: String): PostLikeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPostLike(like: PostLikeEntity)

    @Query("DELETE FROM post_likes WHERE userId = :userId AND postId = :postId")
    suspend fun deletePostLike(userId: String, postId: String)

    // Post Comments
    @Query("SELECT * FROM post_comments ORDER BY createdAt ASC")
    fun observeAllComments(): Flow<List<PostCommentEntity>>

    @Query("SELECT * FROM post_comments WHERE postId = :postId ORDER BY createdAt ASC")
    fun observeCommentsForPost(postId: String): Flow<List<PostCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: PostCommentEntity)

    @Query("DELETE FROM post_comments WHERE id = :commentId")
    suspend fun deleteCommentById(commentId: String)

    // Ritual Services & Requests
    @Query("SELECT * FROM ritual_services ORDER BY createdAt DESC")
    fun observeRitualServices(): Flow<List<RitualServiceEntity>>

    @Query("SELECT * FROM ritual_services WHERE id = :serviceId LIMIT 1")
    suspend fun getRitualServiceById(serviceId: String): RitualServiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRitualService(service: RitualServiceEntity)

    @Update
    suspend fun updateRitualService(service: RitualServiceEntity)

    @Query("DELETE FROM ritual_services WHERE id = :serviceId")
    suspend fun deleteRitualServiceById(serviceId: String)

    @Query("SELECT * FROM ritual_requests ORDER BY createdAt DESC")
    fun observeRitualRequests(): Flow<List<RitualRequestEntity>>

    @Query("SELECT * FROM ritual_requests WHERE id = :requestId LIMIT 1")
    suspend fun getRitualRequestById(requestId: String): RitualRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRitualRequest(request: RitualRequestEntity)

    @Query("UPDATE ritual_requests SET status = :status WHERE id = :requestId")
    suspend fun updateRitualRequestStatus(requestId: String, status: String)

    // Direct Messages (DM)
    @Query("SELECT * FROM direct_messages ORDER BY createdAt DESC")
    fun observeAllDirectMessages(): Flow<List<DirectMessageEntity>>

    @Query("SELECT * FROM direct_messages WHERE senderId = :userId OR recipientId = :userId ORDER BY createdAt ASC")
    fun observeDirectMessagesForUser(userId: String): Flow<List<DirectMessageEntity>>

    @Query("SELECT * FROM direct_messages WHERE conversationKey = :conversationKey ORDER BY createdAt ASC")
    fun observeDirectMessagesInConversation(conversationKey: String): Flow<List<DirectMessageEntity>>

    @Query("SELECT * FROM direct_messages WHERE id = :messageId LIMIT 1")
    suspend fun getDirectMessageById(messageId: String): DirectMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDirectMessage(message: DirectMessageEntity)

    @Query("UPDATE direct_messages SET isRead = 1 WHERE conversationKey = :conversationKey AND recipientId = :recipientId AND isRead = 0")
    suspend fun markConversationRead(conversationKey: String, recipientId: String)

    @Query("UPDATE direct_messages SET content = :content, editedAt = :editedAt WHERE id = :messageId")
    suspend fun updateDirectMessageContent(messageId: String, content: String, editedAt: Long)

    @Query("DELETE FROM direct_messages WHERE id = :messageId")
    suspend fun deleteDirectMessage(messageId: String)

    // App Notifications
    @Query("SELECT * FROM app_notifications WHERE recipientUserId = :userId ORDER BY createdAt DESC")
    fun observeNotificationsForUser(userId: String): Flow<List<AppNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotificationEntity)

    @Query("UPDATE app_notifications SET isRead = 1 WHERE id = :notificationId")
    suspend fun markNotificationRead(notificationId: String)

    @Query("UPDATE app_notifications SET isRead = 1 WHERE recipientUserId = :userId AND isRead = 0")
    suspend fun markAllNotificationsRead(userId: String)

    @Query("DELETE FROM app_notifications WHERE id = :notificationId")
    suspend fun deleteNotificationById(notificationId: String)

    @Query("DELETE FROM app_notifications WHERE recipientUserId = :userId")
    suspend fun clearNotificationsForUser(userId: String)

    // Account Deletion Cleanup
    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: String)

    @Query("DELETE FROM posts WHERE authorId = :userId")
    suspend fun deletePostsByAuthor(userId: String)

    @Query("DELETE FROM ritual_services WHERE practitionerId = :userId")
    suspend fun deleteServicesByPractitioner(userId: String)

    @Query("DELETE FROM saved_posts WHERE userId = :userId")
    suspend fun deleteSavedByUser(userId: String)

    @Query("DELETE FROM blocked_users WHERE blockerId = :userId")
    suspend fun deleteBlocksByUser(userId: String)

    @Query("DELETE FROM direct_messages WHERE senderId = :userId OR recipientId = :userId")
    suspend fun deleteDirectMessagesForUser(userId: String)

    // Scheduled Messages
    @Query(
        "SELECT * FROM scheduled_messages " +
            "WHERE ownerUserId = :ownerUserId AND targetType = :targetType AND targetId = :targetId " +
            "AND status IN ('pending', 'sending', 'failed') " +
            "ORDER BY scheduledAtMillis ASC"
    )
    fun observeScheduledForTarget(
        ownerUserId: String,
        targetType: String,
        targetId: String
    ): Flow<List<ScheduledMessageEntity>>

    @Query(
        "SELECT * FROM scheduled_messages " +
            "WHERE ownerUserId = :ownerUserId AND status IN ('pending', 'sending', 'failed') " +
            "ORDER BY scheduledAtMillis ASC"
    )
    fun observePendingScheduledForUser(ownerUserId: String): Flow<List<ScheduledMessageEntity>>

    @Query("SELECT * FROM scheduled_messages WHERE id = :id LIMIT 1")
    suspend fun getScheduledById(id: String): ScheduledMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduledMessage(item: ScheduledMessageEntity)

    @Query(
        "UPDATE scheduled_messages SET status = :status, errorMessage = :errorMessage WHERE id = :id"
    )
    suspend fun updateScheduledStatus(id: String, status: String, errorMessage: String? = null)

    @Query(
        "UPDATE scheduled_messages SET scheduledAtMillis = :scheduledAtMillis, workId = :workId, " +
            "status = 'pending', errorMessage = NULL WHERE id = :id"
    )
    suspend fun rescheduleMessage(id: String, scheduledAtMillis: Long, workId: String)

    @Query("DELETE FROM scheduled_messages WHERE id = :id")
    suspend fun deleteScheduledById(id: String)

    @Query("DELETE FROM scheduled_messages WHERE ownerUserId = :userId")
    suspend fun deleteScheduledForUser(userId: String)
}
