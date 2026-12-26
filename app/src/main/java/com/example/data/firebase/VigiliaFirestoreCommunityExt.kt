package com.example.data.firebase

import com.example.domain.model.BlockedUserItem
import com.example.domain.model.GroupItem
import com.example.domain.model.GroupMemberItem
import com.example.domain.model.GroupMessageItem
import com.example.domain.model.MembershipStatus
import com.example.domain.model.PostCommentItem
import com.example.notifications.VigiliaMessagingService
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

// --- Post Likes & Comments ---

fun VigiliaFirestoreRepository.observePostLikes(postId: String): Flow<Set<String>> {
    val safePostId = sanitizeId(postId, "post")
    return db.collection("posts").document(safePostId)
        .collection("likes")
        .snapshots()
        .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
        .catch { error ->
            val fe = unwrapFirestoreError(error)
            if (fe == null && error is CancellationException) throw error
            emit(emptySet())
        }
}

suspend fun VigiliaFirestoreRepository.setPostLiked(postId: String, liked: Boolean): Result<Unit> {
    val safePostId = sanitizeId(postId, "post")
    return try {
        val uid = requireUserId()
        val likeRef = db.collection("posts").document(safePostId).collection("likes").document(uid)
        if (liked) {
            likeRef.set(
                mapOf(
                    "postId" to safePostId,
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            likeRef.delete().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "posts/$safePostId/likes")
        Result.failure(e)
    }
}

fun VigiliaFirestoreRepository.observePostComments(postId: String): Flow<List<PostCommentItem>> {
    val safePostId = sanitizeId(postId, "post")
    return db.collection("posts").document(safePostId)
        .collection("comments")
        .snapshots()
        .map { snapshot ->
            snapshot.toObjects(
                CloudPostComment::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { comment ->
                PostCommentItem(
                    id = comment.id,
                    postId = comment.postId.ifBlank { safePostId },
                    authorId = comment.authorId,
                    authorAlias = comment.authorAlias.ifBlank { "vigilia" },
                    authorAvatarUri = comment.authorAvatarUri.ifBlank { null },
                    content = comment.content,
                    createdAt = comment.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }.sortedBy { it.createdAt }
        }
        .catch { error ->
            val fe = unwrapFirestoreError(error)
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
}

suspend fun VigiliaFirestoreRepository.addPostComment(
    commentId: String,
    postId: String,
    authorAlias: String,
    authorAvatarUri: String?,
    content: String
): Result<Unit> {
    val safePostId = sanitizeId(postId, "post")
    val safeCommentId = sanitizeId(commentId, "cmt")
    return try {
        val uid = requireUserId()
        val cleanContent = content.trim().take(1200)
        require(cleanContent.isNotEmpty()) { "Escribe un comentario." }
        val payload = mapOf<String, Any?>(
            "postId" to safePostId,
            "authorId" to uid,
            "authorAlias" to authorAlias.trim().take(40).ifBlank { "vigilia" },
            "authorAvatarUri" to authorAvatarUri?.take(500),
            "content" to cleanContent,
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        db.collection("posts").document(safePostId)
            .collection("comments").document(safeCommentId)
            .set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "posts/$safePostId/comments/$safeCommentId")
        Result.failure(e)
    }
}

suspend fun VigiliaFirestoreRepository.deletePostComment(postId: String, commentId: String): Result<Unit> {
    val safePostId = sanitizeId(postId, "post")
    val safeCommentId = sanitizeId(commentId, "cmt")
    return try {
        requireUserId()
        db.collection("posts").document(safePostId)
            .collection("comments").document(safeCommentId)
            .delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "posts/$safePostId/comments/$safeCommentId")
        Result.failure(e)
    }
}

// --- Groups, Members & Group Messages ---

fun VigiliaFirestoreRepository.observeGroups(currentUserId: String): Flow<List<GroupItem>> =
    db.collection("groups")
        .whereEqualTo("visibility", "community")
        .snapshots()
        .map { snapshot ->
            snapshot.toObjects(
                CloudGroup::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { group ->
                GroupItem(
                    id = group.id,
                    name = group.name,
                    description = group.description,
                    focus = group.focus,
                    isApprovalRequired = group.isApprovalRequired,
                    adminId = group.adminId,
                    adminAlias = group.adminAlias.ifBlank { "vigilia" },
                    memberCount = 1,
                    pendingCount = 0,
                    membershipStatus = if (group.adminId == currentUserId) MembershipStatus.ACTIVE else MembershipStatus.NONE,
                    isAdmin = group.adminId == currentUserId,
                    createdAt = group.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }.sortedByDescending { it.createdAt }
        }
        .catch { error ->
            val fe = unwrapFirestoreError(error)
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }

suspend fun VigiliaFirestoreRepository.saveGroup(
    groupId: String,
    name: String,
    description: String,
    focus: String,
    isApprovalRequired: Boolean,
    adminAlias: String,
    adminPractice: String,
    adminAvatarUri: String?,
    isEdit: Boolean
): Result<Unit> {
    val safeId = sanitizeId(groupId, "grp")
    return try {
        val uid = requireUserId()
        val cleanName = name.trim().take(80)
        require(cleanName.length >= 2) { "Nombre de grupo muy corto." }
        val groupRef = db.collection("groups").document(safeId)
        if (isEdit) {
            groupRef.update(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(500),
                    "focus" to focus.trim().take(60),
                    "isApprovalRequired" to isApprovalRequired,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            groupRef.set(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(500),
                    "focus" to focus.trim().take(60),
                    "isApprovalRequired" to isApprovalRequired,
                    "adminId" to uid,
                    "adminAlias" to adminAlias.trim().take(40).ifBlank { "vigilia" },
                    "visibility" to "community",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val memberPayload = mapOf<String, Any?>(
                "groupId" to safeId,
                "userId" to uid,
                "alias" to adminAlias.trim().take(40).ifBlank { "vigilia" },
                "practice" to adminPractice.trim().take(120),
                "avatarUri" to adminAvatarUri?.take(500),
                "role" to "admin",
                "status" to MembershipStatus.ACTIVE.id,
                "joinedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            groupRef.collection("members").document(uid).set(memberPayload).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, "groups/$safeId")
        Result.failure(e)
    }
}

suspend fun VigiliaFirestoreRepository.deleteGroup(groupId: String): Result<Unit> {
    val safeId = sanitizeId(groupId, "grp")
    return try {
        requireUserId()
        db.collection("groups").document(safeId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "groups/$safeId")
        Result.failure(e)
    }
}

fun VigiliaFirestoreRepository.observeGroupMembers(groupId: String): Flow<List<GroupMemberItem>> {
    val safeId = sanitizeId(groupId, "grp")
    return db.collection("groups").document(safeId)
        .collection("members")
        .snapshots()
        .map { snapshot ->
            snapshot.toObjects(
                CloudGroupMember::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { m ->
                GroupMemberItem(
                    groupId = m.groupId.ifBlank { safeId },
                    userId = m.userId.ifBlank { m.id },
                    alias = m.alias.ifBlank { "vigilia" },
                    practice = m.practice,
                    avatarUri = m.avatarUri.ifBlank { null },
                    role = m.role,
                    status = MembershipStatus.fromId(m.status),
                    joinedAt = m.joinedAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }.sortedBy { it.joinedAt }
        }
        .catch { error ->
            val fe = unwrapFirestoreError(error)
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
}

suspend fun VigiliaFirestoreRepository.upsertGroupMember(
    groupId: String,
    memberUid: String,
    alias: String,
    practice: String,
    avatarUri: String?,
    role: String,
    status: MembershipStatus
): Result<Unit> {
    val safeGroupId = sanitizeId(groupId, "grp")
    val safeMemberId = sanitizeId(memberUid, "usr")
    return try {
        requireUserId()
        val payload = mapOf<String, Any?>(
            "groupId" to safeGroupId,
            "userId" to safeMemberId,
            "alias" to alias.trim().take(40).ifBlank { "vigilia" },
            "practice" to practice.trim().take(120),
            "avatarUri" to avatarUri?.take(500),
            "role" to role,
            "status" to status.id,
            "joinedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        db.collection("groups").document(safeGroupId)
            .collection("members").document(safeMemberId)
            .set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "groups/$safeGroupId/members/$safeMemberId")
        Result.failure(e)
    }
}

suspend fun VigiliaFirestoreRepository.removeGroupMember(groupId: String, memberUid: String): Result<Unit> {
    val safeGroupId = sanitizeId(groupId, "grp")
    val safeMemberId = sanitizeId(memberUid, "usr")
    return try {
        requireUserId()
        db.collection("groups").document(safeGroupId)
            .collection("members").document(safeMemberId)
            .delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "groups/$safeGroupId/members/$safeMemberId")
        Result.failure(e)
    }
}

fun VigiliaFirestoreRepository.observeGroupMessages(groupId: String): Flow<List<GroupMessageItem>> {
    val safeId = sanitizeId(groupId, "grp")
    return db.collection("groups").document(safeId)
        .collection("messages")
        .snapshots()
        .map { snapshot ->
            snapshot.toObjects(
                CloudGroupMessage::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { msg ->
                GroupMessageItem(
                    id = msg.id,
                    groupId = msg.groupId.ifBlank { safeId },
                    senderId = msg.senderId,
                    senderAlias = msg.senderAlias.ifBlank { "vigilia" },
                    senderAvatarUri = msg.senderAvatarUri.ifBlank { null },
                    content = msg.content,
                    imageUri = msg.imageUri.ifBlank { null },
                    isPinned = msg.isPinned,
                    createdAt = msg.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    replyToMessageId = msg.replyToMessageId.ifBlank { null },
                    replyToSenderAlias = msg.replyToSenderAlias.ifBlank { null },
                    replyToPreview = msg.replyToPreview.ifBlank { null },
                    editedAt = msg.editedAt?.toDate()?.time,
                    audioUri = msg.audioUri.ifBlank { null },
                    audioDurationMs = msg.audioDurationMs
                )
            }.sortedBy { it.createdAt }
        }
        .catch { error ->
            val fe = unwrapFirestoreError(error)
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
}

suspend fun VigiliaFirestoreRepository.sendGroupMessage(
    groupId: String,
    messageId: String,
    senderAlias: String,
    senderAvatarUri: String?,
    content: String,
    imageUri: String?,
    replyTo: GroupMessageItem?,
    audioUri: String? = null,
    audioDurationMs: Long = 0L,
    replyToIdOverride: String? = null,
    replyToAliasOverride: String? = null,
    replyToPreviewOverride: String? = null
): Result<Unit> {
    val safeGroupId = sanitizeId(groupId, "grp")
    val safeMsgId = sanitizeId(messageId, "gmsg")
    return try {
        val uid = requireUserId()
        val safeImage = imageUri?.takeIf {
            it.startsWith("https://", ignoreCase = true) || it.startsWith("drawable://", ignoreCase = true)
        }?.take(500)
        val safeAudio = audioUri?.takeIf {
            it.startsWith("https://", ignoreCase = true)
        }?.take(500)
        val cleanContent = content.trim().take(2000)
        require(cleanContent.isNotEmpty() || !safeImage.isNullOrBlank() || !safeAudio.isNullOrBlank()) {
            "Escribe un mensaje, adjunta una imagen o graba un audio."
        }
        val payload = mapOf<String, Any?>(
            "groupId" to safeGroupId,
            "senderId" to uid,
            "senderAlias" to senderAlias.trim().take(40).ifBlank { "vigilia" },
            "senderAvatarUri" to senderAvatarUri?.take(500),
            "content" to cleanContent,
            "imageUri" to safeImage,
            "audioUri" to safeAudio,
            "audioDurationMs" to (if (safeAudio != null) audioDurationMs.coerceIn(0L, 180_000L) else null),
            "isPinned" to false,
            "replyToMessageId" to (replyToIdOverride ?: replyTo?.id)?.take(128),
            "replyToSenderAlias" to (replyToAliasOverride ?: replyTo?.senderAlias)?.take(40),
            "replyToPreview" to (replyToPreviewOverride ?: replyTo?.content)?.take(160),
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        db.collection("groups").document(safeGroupId)
            .collection("messages").document(safeMsgId)
            .set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "groups/$safeGroupId/messages/$safeMsgId")
        Result.failure(e)
    }
}

suspend fun VigiliaFirestoreRepository.editGroupMessage(
    groupId: String,
    messageId: String,
    newContent: String
): Result<Unit> {
    val safeGroupId = sanitizeId(groupId, "grp")
    val safeMsgId = sanitizeId(messageId, "gmsg")
    return try {
        requireUserId()
        db.collection("groups").document(safeGroupId)
            .collection("messages").document(safeMsgId)
            .update(
                mapOf(
                    "content" to newContent.trim().take(2000),
                    "editedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "groups/$safeGroupId/messages/$safeMsgId")
        Result.failure(e)
    }
}

suspend fun VigiliaFirestoreRepository.deleteGroupMessage(
    groupId: String,
    messageId: String
): Result<Unit> {
    val safeGroupId = sanitizeId(groupId, "grp")
    val safeMsgId = sanitizeId(messageId, "gmsg")
    return try {
        requireUserId()
        db.collection("groups").document(safeGroupId)
            .collection("messages").document(safeMsgId)
            .delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "groups/$safeGroupId/messages/$safeMsgId")
        Result.failure(e)
    }
}

// --- Blocked Users (strictly owner-only, also read by Cloud Functions push triggers) ---

fun VigiliaFirestoreRepository.observeBlockedUsers(uid: String): Flow<List<BlockedUserItem>> =
    db.collection("users").document(uid)
        .collection("blockedUsers")
        .snapshots()
        .map { snapshot ->
            snapshot.toObjects(
                CloudBlockedUser::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { item ->
                BlockedUserItem(
                    userId = item.blockedId.ifBlank { item.id },
                    alias = item.alias.ifBlank { "usuario" },
                    practice = item.practice,
                    blockedAt = item.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }.sortedByDescending { it.blockedAt }
        }
        .catch { error ->
            val fe = unwrapFirestoreError(error)
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }

suspend fun VigiliaFirestoreRepository.setBlockedUser(
    targetUserId: String,
    alias: String,
    blocked: Boolean
): Result<Unit> {
    val safeTarget = sanitizeId(targetUserId, "usr")
    return try {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("blockedUsers").document(safeTarget)
        if (blocked) {
            ref.set(
                mapOf(
                    "blockedId" to safeTarget,
                    "alias" to alias.trim().take(40).ifBlank { "usuario" },
                    "practice" to "",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.delete().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/blockedUsers/$safeTarget")
        Result.failure(e)
    }
}

// --- FCM Tokens ---

suspend fun VigiliaFirestoreRepository.registerFcmToken(token: String): Result<Unit> {
    if (token.isBlank()) return Result.success(Unit)
    val safeId = VigiliaMessagingService.sanitizeTokenId(token)
    return try {
        val uid = requireUserId()
        db.collection("users").document(uid)
            .collection("fcmTokens").document(safeId)
            .set(
                mapOf(
                    "token" to token,
                    "platform" to "android",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/fcmTokens")
        Result.failure(e)
    }
}

suspend fun VigiliaFirestoreRepository.unregisterFcmToken(token: String): Result<Unit> {
    if (token.isBlank()) return Result.success(Unit)
    val safeId = VigiliaMessagingService.sanitizeTokenId(token)
    return try {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        db.collection("users").document(uid)
            .collection("fcmTokens").document(safeId)
            .delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

// --- Play Store Mandatory Account Deletion (Firestore cleanup) ---

suspend fun VigiliaFirestoreRepository.deleteAllUserData(uid: String): Result<Unit> {
    return try {
        val tokenSnap = db.collection("users").document(uid).collection("fcmTokens").get().await()
        tokenSnap.documents.forEach { doc -> runCatching { doc.reference.delete().await() } }

        val blockedSnap = db.collection("users").document(uid).collection("blockedUsers").get().await()
        blockedSnap.documents.forEach { doc -> runCatching { doc.reference.delete().await() } }

        val myPosts = db.collection("posts").whereEqualTo("authorId", uid).get().await()
        myPosts.documents.forEach { doc -> runCatching { doc.reference.delete().await() } }

        val myServices = db.collection("ritual_services").whereEqualTo("practitionerId", uid).get().await()
        myServices.documents.forEach { doc -> runCatching { doc.reference.delete().await() } }

        runCatching { db.collection("verifications").document(uid).delete().await() }
        runCatching { db.collection("public_profiles").document(uid).delete().await() }
        runCatching { db.collection("users").document(uid).delete().await() }

        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/$uid")
        Result.failure(e)
    }
}

fun generateCloudId(prefix: String): String =
    "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"
