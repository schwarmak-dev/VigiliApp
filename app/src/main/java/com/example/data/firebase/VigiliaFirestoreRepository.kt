package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.domain.model.AppNotificationItem
import com.example.domain.model.DirectMessageItem
import com.example.domain.model.ModerationReportItem
import com.example.domain.model.PostCategory
import com.example.domain.model.PostItem
import com.example.domain.model.ProviderAvailability
import com.example.domain.model.ProviderAvailabilityCodec
import com.example.domain.model.ReportReason
import com.example.domain.model.ReportStatus
import com.example.domain.model.RitualRequestItem
import com.example.domain.model.RitualRequestStatus
import com.example.domain.model.RitualServiceItem
import com.example.domain.model.RitualType
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.model.VerificationStatus
import com.example.domain.model.directConversationKey
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class VigiliaFirestoreRepository(
    internal val db: FirebaseFirestore,
    internal val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    internal fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Inicia sesión con Google para sincronizar en la nube.")

    fun isVerifiedBootstrappedAdmin(user: FirebaseUser?): Boolean =
        user != null &&
            user.isEmailVerified &&
            user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)

    fun observeIsAdmin(uid: String): Flow<Boolean> =
        db.collection("admins").document(uid)
            .snapshots()
            .map { snapshot ->
                snapshot.exists() || isVerifiedBootstrappedAdmin(auth.currentUser)
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, "admins/$uid")
                }
                emit(isVerifiedBootstrappedAdmin(auth.currentUser))
            }

    fun observePublicProfiles(): Flow<List<UserProfile>> =
        db.collection("public_profiles")
            .whereEqualTo("isPublic", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CloudPublicProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { it.toDomain() }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "public_profiles")
                }
                throw (firestoreError ?: error)
            }

    fun observePosts(): Flow<List<PostItem>> =
        db.collection("posts")
            .whereEqualTo("visibility", "community")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CloudPost::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { it.toDomain() }
                    .sortedByDescending { it.createdAt }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "posts")
                }
                throw (firestoreError ?: error)
            }

    fun observeRitualServices(profilesById: Map<String, UserProfile>): Flow<List<RitualServiceItem>> =
        db.collection("ritual_services")
            .whereEqualTo("status", "active")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CloudRitualService::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { service ->
                    service.toDomain(profilesById[service.practitionerId])
                }.sortedByDescending { it.updatedAt ?: it.createdAt }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "ritual_services")
                }
                throw (firestoreError ?: error)
            }

    fun observeRitualRequestsForUser(uid: String): Flow<List<RitualRequestItem>> {
        val asClient = db.collection("ritual_requests")
            .whereEqualTo("clientId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CloudRitualRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
        val asPractitioner = db.collection("ritual_requests")
            .whereEqualTo("practitionerId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CloudRitualRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
        return combine(asClient, asPractitioner) { clientList, practitionerList ->
            (clientList + practitionerList)
                .distinctBy { it.id }
                .map { it.toDomain() }
                .sortedByDescending { it.createdAt }
        }.catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "ritual_requests")
            }
            throw (firestoreError ?: error)
        }
    }

    fun observeDirectMessagesForUser(uid: String): Flow<List<DirectMessageItem>> =
        db.collection("direct_messages")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CloudDirectMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { it.toDomain() }
                    .sortedBy { it.createdAt }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "direct_messages")
                }
                throw (firestoreError ?: error)
            }

    fun observeReportsAsAdmin(): Flow<List<ModerationReportItem>> =
        db.collection("reports")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CloudModerationReport::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { it.toDomain() }
                    .sortedByDescending { it.createdAt }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "reports")
                }
                throw (firestoreError ?: error)
            }

    fun observeVerificationsAsAdmin(): Flow<List<UserProfile>> =
        db.collection("verifications")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CloudVerificationRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { it.toProfileSummary() }
                    .sortedByDescending { it.createdAt }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "verifications")
                }
                throw (firestoreError ?: error)
            }

    suspend fun ensureUserDocuments(firebaseUser: FirebaseUser, preferredAlias: String? = null): Result<Unit> {
        val uid = firebaseUser.uid
        val safeAlias = (preferredAlias?.trim()
            ?.ifBlank { null }
            ?: firebaseUser.displayName?.trim()?.ifBlank { null }
            ?: firebaseUser.email?.substringBefore("@")
            ?: "vigilia_${uid.take(6)}")
            .replace(Regex("[^a-zA-Z0-9_áéíóúÁÉÍÓÚñÑ ]"), "")
            .trim()
            .take(40)
            .ifBlank { "vigilia_user" }
            .let { if (it.length < 2) "${it}_v" else it }

        return try {
            val privateRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)

            val privateSnap = privateRef.get().await()
            if (!privateSnap.exists()) {
                val privatePayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "email" to firebaseUser.email?.take(254),
                    "alias" to safeAlias,
                    "role" to UserRole.CLIENT.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                privateRef.set(privatePayload).await()
            }

            val publicSnap = publicRef.get().await()
            if (!publicSnap.exists()) {
                val publicPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "alias" to safeAlias,
                    "bio" to "",
                    "practice" to "",
                    "role" to UserRole.CLIENT.id,
                    "avatarUri" to firebaseUser.photoUrl?.toString()?.take(500),
                    "verificationStatus" to VerificationStatus.NONE.id,
                    "isPublic" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                publicRef.set(publicPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        alias: String,
        bio: String,
        practice: String,
        role: UserRole,
        avatarUri: String?,
        coverUri: String?
    ): Result<Unit> {
        var path = "public_profiles"
        return try {
            val uid = requireUserId()
            val cleanAlias = alias.trim().take(40)
            require(cleanAlias.length >= 2) { "El alias debe tener al menos 2 caracteres." }
            path = "public_profiles/$uid"

            val publicUpdates = mapOf<String, Any?>(
                "alias" to cleanAlias,
                "bio" to bio.trim().take(400),
                "practice" to practice.trim().take(120),
                "role" to role.id,
                "avatarUri" to avatarUri?.take(500),
                "coverUri" to coverUri?.take(500),
                "isPublic" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("public_profiles").document(uid).update(publicUpdates).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "alias" to cleanAlias,
                    "role" to role.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProviderAvailability(availability: ProviderAvailability): Result<Unit> {
        var path = "public_profiles"
        return try {
            val uid = requireUserId()
            val clean = ProviderAvailabilityCodec.sanitize(availability)
            path = "public_profiles/$uid"
            val payload = mapOf<String, Any>(
                "acceptingBookings" to clean.acceptingBookings,
                "availabilityDays" to clean.days.map { it.toLong() },
                "availabilityStart" to clean.startHour.toLong(),
                "availabilityEnd" to clean.endHour.toLong(),
                "availabilityNote" to clean.note,
                "availabilitySummary" to clean.summaryLabel.take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("public_profiles").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePost(
        postId: String,
        authorAlias: String,
        authorPractice: String,
        authorAvatarUri: String?,
        category: PostCategory,
        content: String,
        imageUris: List<String> = emptyList(),
        isEdit: Boolean
    ): Result<Unit> {
        val safeId = sanitizeId(postId, "post")
        val path = "posts/$safeId"
        val safeImages = imageUris
            .filter { it.startsWith("https://", ignoreCase = true) || it.startsWith("drawable://", ignoreCase = true) }
            .take(4)
        return try {
            val uid = requireUserId()
            val cleanContent = content.trim().take(3000)
            require(cleanContent.isNotEmpty() || safeImages.isNotEmpty()) { "Escribe algo o adjunta una imagen antes de publicar." }
            val docRef = db.collection("posts").document(safeId)
            if (isEdit) {
                val updates = mapOf<String, Any?>(
                    "authorAlias" to authorAlias.trim().take(40).ifBlank { "vigilia" },
                    "authorPractice" to authorPractice.trim().take(120),
                    "authorAvatarUri" to authorAvatarUri?.take(500),
                    "category" to category.label.take(40),
                    "content" to cleanContent,
                    "imageUris" to safeImages,
                    "visibility" to "community",
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updates).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "authorId" to uid,
                    "authorAlias" to authorAlias.trim().take(40).ifBlank { "vigilia" },
                    "authorPractice" to authorPractice.trim().take(120),
                    "authorAvatarUri" to authorAvatarUri?.take(500),
                    "category" to category.label.take(40),
                    "content" to cleanContent,
                    "imageUris" to safeImages,
                    "visibility" to "community",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val safeId = sanitizeId(postId, "post")
        val path = "posts/$safeId"
        return try {
            requireUserId()
            db.collection("posts").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRitualService(
        serviceId: String,
        practitionerAlias: String,
        practitionerPractice: String,
        practitionerAvatarUri: String?,
        title: String,
        ritualType: RitualType,
        description: String,
        priceClp: Int,
        durationMinutes: Int,
        modality: String,
        isEdit: Boolean
    ): Result<Unit> {
        val safeId = sanitizeId(serviceId, "svc")
        val path = "ritual_services/$safeId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.length >= 3) { "El título debe tener al menos 3 caracteres." }
            require(priceClp in 1..10_000_000) { "Precio inválido en CLP." }
            val docRef = db.collection("ritual_services").document(safeId)
            val baseFields = mapOf<String, Any?>(
                "practitionerAlias" to practitionerAlias.trim().take(40).ifBlank { "brujo" },
                "practitionerPractice" to practitionerPractice.trim().take(120),
                "practitionerAvatarUri" to practitionerAvatarUri?.take(500),
                "title" to cleanTitle,
                "ritualType" to ritualType.label.take(40),
                "description" to description.trim().take(1500),
                "priceClp" to priceClp.toLong(),
                "durationMinutes" to durationMinutes.coerceIn(0, 480).toLong(),
                "modality" to modality.trim().ifBlank { "Online" }.take(60),
                "status" to "active",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isEdit) {
                docRef.update(baseFields.filterValues { it != null } as Map<String, Any>).await()
            } else {
                val payload = (baseFields + mapOf(
                    "practitionerId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRitualService(serviceId: String): Result<Unit> {
        val safeId = sanitizeId(serviceId, "svc")
        val path = "ritual_services/$safeId"
        return try {
            requireUserId()
            db.collection("ritual_services").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createRitualRequest(
        requestId: String,
        service: RitualServiceItem,
        clientAlias: String,
        note: String
    ): Result<Unit> {
        val safeId = sanitizeId(requestId, "req")
        val path = "ritual_requests/$safeId"
        return try {
            val uid = requireUserId()
            val payload = mapOf<String, Any?>(
                "serviceId" to sanitizeId(service.id, "svc"),
                "serviceTitle" to service.title.trim().take(120),
                "ritualType" to service.ritualType.label.take(40),
                "practitionerId" to service.practitionerId,
                "practitionerAlias" to service.practitionerAlias.trim().take(40).ifBlank { "brujo" },
                "clientId" to uid,
                "clientAlias" to clientAlias.trim().take(40).ifBlank { "cliente" },
                "priceClp" to service.priceClp.coerceIn(1, 10_000_000).toLong(),
                "note" to note.trim().take(1000),
                "status" to RitualRequestStatus.PENDING.id,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("ritual_requests").document(safeId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRitualRequestStatus(requestId: String, status: RitualRequestStatus): Result<Unit> {
        val safeId = sanitizeId(requestId, "req")
        val path = "ritual_requests/$safeId"
        return try {
            requireUserId()
            db.collection("ritual_requests").document(safeId).update(
                mapOf(
                    "status" to status.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDirectMessage(
        messageId: String,
        recipientId: String,
        senderAlias: String,
        senderAvatarUri: String?,
        content: String,
        imageUri: String?,
        replyTo: DirectMessageItem?,
        audioUri: String? = null,
        audioDurationMs: Long = 0L,
        replyToIdOverride: String? = null,
        replyToAliasOverride: String? = null,
        replyToPreviewOverride: String? = null
    ): Result<Unit> {
        val safeId = sanitizeId(messageId, "dm")
        val path = "direct_messages/$safeId"
        return try {
            val uid = requireUserId()
            require(uid != recipientId) { "No puedes enviarte mensajes a ti mismo." }
            val cleanContent = content.trim().take(2000)
            val safeImage = imageUri?.take(500)?.takeIf { it.startsWith("https://") || it.startsWith("drawable://") }
            val safeAudio = audioUri?.take(500)?.takeIf { it.startsWith("https://") }
            require(cleanContent.isNotEmpty() || safeImage != null || safeAudio != null) { "Escribe un mensaje." }
            val participants = listOf(uid, recipientId).sorted()
            val payload = mapOf<String, Any?>(
                "conversationKey" to directConversationKey(uid, recipientId),
                "participantUids" to participants,
                "senderId" to uid,
                "recipientId" to recipientId,
                "senderAlias" to senderAlias.trim().take(40).ifBlank { "vigilia" },
                "senderAvatarUri" to senderAvatarUri?.take(500),
                "content" to cleanContent,
                "imageUri" to safeImage,
                "audioUri" to safeAudio,
                "audioDurationMs" to (if (safeAudio != null) audioDurationMs.coerceIn(0L, 180_000L) else null),
                "replyToMessageId" to (replyToIdOverride ?: replyTo?.id)?.take(128),
                "replyToSenderAlias" to (replyToAliasOverride ?: replyTo?.senderAlias)?.take(40),
                "replyToPreview" to (replyToPreviewOverride ?: replyTo?.content)?.replace("\n", " ")?.trim()?.take(160),
                "readByRecipient" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("direct_messages").document(safeId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markDirectMessageRead(messageId: String): Result<Unit> {
        val safeId = sanitizeId(messageId, "dm")
        val path = "direct_messages/$safeId"
        return try {
            requireUserId()
            db.collection("direct_messages").document(safeId)
                .update(mapOf("readByRecipient" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun editDirectMessage(messageId: String, newContent: String): Result<Unit> {
        val safeId = sanitizeId(messageId, "dm")
        val path = "direct_messages/$safeId"
        return try {
            requireUserId()
            db.collection("direct_messages").document(safeId).update(
                mapOf(
                    "content" to newContent.trim().take(2000),
                    "editedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDirectMessage(messageId: String): Result<Unit> {
        val safeId = sanitizeId(messageId, "dm")
        val path = "direct_messages/$safeId"
        return try {
            requireUserId()
            db.collection("direct_messages").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        reportId: String,
        reporterAlias: String,
        targetType: String,
        targetId: String,
        reason: ReportReason,
        details: String
    ): Result<Unit> {
        val safeId = sanitizeId(reportId, "rep")
        val path = "reports/$safeId"
        return try {
            val uid = requireUserId()
            val validType = targetType.takeIf {
                it in setOf("post", "comment", "message", "dm_message", "ritual_service", "user")
            } ?: "post"
            val payload = mapOf<String, Any?>(
                "reporterId" to uid,
                "reporterAlias" to reporterAlias.trim().take(40).ifBlank { "vigilia" },
                "targetType" to validType,
                "targetId" to sanitizeId(targetId, "target"),
                "reason" to reason.label.take(160),
                "details" to details.trim().take(1000),
                "status" to ReportStatus.PENDING.id,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("reports").document(safeId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReport(
        reportId: String,
        status: ReportStatus,
        note: String
    ): Result<Unit> {
        val safeId = sanitizeId(reportId, "rep")
        val path = "reports/$safeId"
        return try {
            val adminUid = requireUserId()
            db.collection("reports").document(safeId).update(
                mapOf(
                    "status" to status.id,
                    "resolutionNote" to note.trim().take(500),
                    "resolvedByUid" to adminUid,
                    "resolvedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitVerificationRequest(
        alias: String,
        specialty: String,
        credentialsNote: String
    ): Result<Unit> {
        var path = "verifications"
        return try {
            val uid = requireUserId()
            path = "verifications/$uid"
            val cleanAlias = alias.trim().take(40).ifBlank { "brujo" }.let { if (it.length < 2) "${it}_v" else it }
            val cleanSpecialty = specialty.trim().take(120)
            val cleanNote = credentialsNote.trim().take(600)
            require(cleanSpecialty.length >= 2) { "Indica tu especialidad." }

            val verRef = db.collection("verifications").document(uid)
            val existing = verRef.get().await()
            if (existing.exists()) {
                verRef.update(
                    mapOf(
                        "alias" to cleanAlias,
                        "specialty" to cleanSpecialty,
                        "note" to cleanNote,
                        "status" to VerificationStatus.PENDING.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                verRef.set(
                    mapOf(
                        "userId" to uid,
                        "alias" to cleanAlias,
                        "specialty" to cleanSpecialty,
                        "note" to cleanNote,
                        "status" to VerificationStatus.PENDING.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "verificationStatus" to VerificationStatus.PENDING.id,
                    "verificationSpecialty" to cleanSpecialty,
                    "verificationNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewVerification(
        targetUserId: String,
        approve: Boolean,
        note: String
    ): Result<Unit> {
        val safeTarget = sanitizeId(targetUserId, "usr")
        val path = "verifications/$safeTarget"
        return try {
            val adminUid = requireUserId()
            val newStatus = if (approve) VerificationStatus.VERIFIED.id else VerificationStatus.REJECTED.id
            val cleanNote = note.trim().take(500)
            db.collection("verifications").document(safeTarget).update(
                mapOf(
                    "status" to newStatus,
                    "reviewNote" to cleanNote,
                    "reviewedByUid" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val profileUpdates = mutableMapOf<String, Any>(
                "verificationStatus" to newStatus,
                "verificationNote" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (approve) {
                profileUpdates["verifiedAt"] = FieldValue.serverTimestamp()
            }
            db.collection("public_profiles").document(safeTarget).update(profileUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    internal fun sanitizeId(raw: String, prefix: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifBlank { "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
    }

    private fun CloudPublicProfile.toDomain(): UserProfile {
        val resolvedId = id.ifBlank { userId }
        return UserProfile(
            id = resolvedId,
            email = "",
            alias = alias.ifBlank { "vigilia" },
            bio = bio,
            practice = practice,
            role = UserRole.fromId(role),
            avatarUri = avatarUri.ifBlank { null },
            coverUri = coverUri.ifBlank { null },
            createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            verificationStatus = VerificationStatus.fromId(verificationStatus),
            verificationSpecialty = verificationSpecialty,
            verificationNote = verificationNote,
            verifiedAt = verifiedAt?.toDate()?.time,
            availability = ProviderAvailabilityCodec.sanitize(
                ProviderAvailability(
                    acceptingBookings = acceptingBookings,
                    days = availabilityDays.map { it.toInt() },
                    startHour = availabilityStart.toInt(),
                    endHour = availabilityEnd.toInt(),
                    note = availabilityNote,
                    updatedAt = updatedAt?.toDate()?.time
                )
            )
        )
    }

    private fun CloudPost.toDomain(): PostItem = PostItem(
        id = id,
        authorId = authorId,
        authorAlias = authorAlias,
        authorPractice = authorPractice,
        authorAvatarUri = authorAvatarUri.ifBlank { null },
        category = PostCategory.fromLabel(category),
        content = content,
        imageUris = imageUris,
        repostOfPostId = null,
        originalAuthorId = null,
        originalAuthorAlias = null,
        quoteComment = null,
        targetGroupId = null,
        targetGroupName = null,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time,
        isSaved = false,
        savedFolder = null
    )

    private fun CloudRitualService.toDomain(profile: UserProfile?): RitualServiceItem = RitualServiceItem(
        id = id,
        practitionerId = practitionerId,
        practitionerAlias = profile?.alias ?: practitionerAlias,
        practitionerPractice = profile?.practice ?: practitionerPractice,
        practitionerAvatarUri = profile?.avatarUri ?: practitionerAvatarUri.ifBlank { null },
        title = title,
        ritualType = RitualType.fromLabel(ritualType),
        description = description,
        priceClp = priceClp.toInt(),
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time,
        practitionerVerificationStatus = profile?.verificationStatus ?: VerificationStatus.NONE,
        durationMinutes = durationMinutes.toInt(),
        modality = modality.ifBlank { "Online" }
    )

    private fun CloudRitualRequest.toDomain(): RitualRequestItem = RitualRequestItem(
        id = id,
        serviceId = serviceId,
        serviceTitle = serviceTitle,
        ritualType = RitualType.fromLabel(ritualType),
        practitionerId = practitionerId,
        practitionerAlias = practitionerAlias,
        clientId = clientId,
        clientAlias = clientAlias,
        priceClp = priceClp.toInt(),
        note = note,
        status = RitualRequestStatus.fromId(status),
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )

    private fun CloudDirectMessage.toDomain(): DirectMessageItem = DirectMessageItem(
        id = id,
        conversationKey = conversationKey,
        senderId = senderId,
        recipientId = recipientId,
        senderAlias = senderAlias,
        senderAvatarUri = senderAvatarUri.ifBlank { null },
        content = content,
        imageUri = imageUri.ifBlank { null },
        replyToMessageId = replyToMessageId.ifBlank { null },
        replyToSenderAlias = replyToSenderAlias.ifBlank { null },
        replyToPreview = replyToPreview.ifBlank { null },
        isRead = readByRecipient,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        editedAt = editedAt?.toDate()?.time,
        audioUri = audioUri.ifBlank { null },
        audioDurationMs = audioDurationMs
    )

    private fun CloudModerationReport.toDomain(): ModerationReportItem = ModerationReportItem(
        id = id,
        reporterId = reporterId,
        reporterAlias = reporterAlias,
        targetType = targetType,
        targetTypeLabel = when (targetType) {
            "post" -> "Apunte"
            "comment" -> "Comentario"
            "message" -> "Mensaje de grupo"
            "dm_message" -> "Mensaje privado"
            "ritual_service" -> "Servicio"
            "user" -> "Usuario"
            else -> "Contenido"
        },
        targetId = targetId,
        targetAuthorId = null,
        targetAuthorAlias = null,
        targetPreview = details.ifBlank { "$targetType ($targetId)" },
        targetExists = true,
        reason = ReportReason.entries.firstOrNull { it.label.equals(reason, ignoreCase = true) } ?: ReportReason.SPAM,
        details = details,
        status = ReportStatus.fromId(status),
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        resolvedAt = resolvedAt?.toDate()?.time,
        resolvedByAlias = resolvedByUid.ifBlank { null },
        resolutionNote = resolutionNote
    )

    private fun CloudVerificationRequest.toProfileSummary(): UserProfile = UserProfile(
        id = id.ifBlank { userId },
        email = "",
        alias = alias.ifBlank { "vigilia" },
        bio = "",
        practice = specialty,
        role = UserRole.PRACTITIONER,
        avatarUri = null,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        verificationStatus = VerificationStatus.fromId(status),
        verificationSpecialty = specialty,
        verificationNote = note.ifBlank { reviewNote },
        verifiedAt = reviewedAt?.toDate()?.time
    )
}
