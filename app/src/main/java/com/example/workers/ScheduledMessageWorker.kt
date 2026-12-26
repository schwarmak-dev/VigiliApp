package com.example.workers

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.firebase.VigiliaFirestoreRepository
import com.example.data.firebase.VigiliaStorageRepository
import com.example.data.firebase.sendGroupMessage as sendCloudGroupMessage
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesStore
import com.example.data.repository.CommunityRepository
import com.example.notifications.VigiliaNotifier
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class ScheduledMessageWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val scheduledId = inputData.getString(MessageScheduler.KEY_SCHEDULED_ID)
            ?: return Result.failure()

        val db = AppDatabase.getInstance(applicationContext)
        val dao = db.vigiliaDao()
        val prefs = PreferencesStore(applicationContext)
        val repository = CommunityRepository(dao, prefs)

        val item = dao.getScheduledById(scheduledId) ?: return Result.success()
        if (item.status == "sent" || item.status == "cancelled") {
            return Result.success()
        }

        dao.updateScheduledStatus(item.id, "sending", null)

        return try {
            val firebaseUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            val storageRepo = if (firebaseUser != null) VigiliaStorageRepository(applicationContext) else null
            val firestoreRepo = if (firebaseUser != null) VigiliaFirestoreRepository(applicationContext) else null

            val imageFolder = if (item.targetType == "dm") "dms" else "groups"
            val finalImageUri = if (storageRepo != null && !item.imageUri.isNullOrBlank()) {
                storageRepo.uploadImageIfLocal(item.imageUri, imageFolder)
            } else {
                item.imageUri
            }
            val finalAudioUri = if (storageRepo != null && !item.audioUri.isNullOrBlank()) {
                storageRepo.uploadAudioIfLocal(item.audioUri)
            } else {
                item.audioUri
            }

            val senderProfile = dao.getUserById(item.ownerUserId)
            val senderAlias = senderProfile?.alias ?: "vigilia"
            val senderAvatar = senderProfile?.avatarUri

            if (item.targetType == "dm") {
                val localResult = repository.sendDirectMessage(
                    senderId = item.ownerUserId,
                    recipientId = item.targetId,
                    content = item.content,
                    imageUri = finalImageUri,
                    audioUri = finalAudioUri,
                    audioDurationMs = item.audioDurationMs,
                    replyToIdOverride = item.replyToMessageId,
                    replyToAliasOverride = item.replyToSenderAlias,
                    replyToPreviewOverride = item.replyToPreview
                )
                val msgId = localResult.getOrThrow()
                if (firestoreRepo != null) {
                    firestoreRepo.sendDirectMessage(
                        messageId = msgId,
                        recipientId = item.targetId,
                        senderAlias = senderAlias,
                        senderAvatarUri = senderAvatar,
                        content = item.content,
                        imageUri = finalImageUri,
                        replyTo = null,
                        audioUri = finalAudioUri,
                        audioDurationMs = item.audioDurationMs,
                        replyToIdOverride = item.replyToMessageId,
                        replyToAliasOverride = item.replyToSenderAlias,
                        replyToPreviewOverride = item.replyToPreview
                    ).getOrThrow()
                }
            } else {
                val localResult = repository.sendGroupMessage(
                    groupId = item.targetId,
                    senderId = item.ownerUserId,
                    content = item.content,
                    imageUri = finalImageUri,
                    audioUri = finalAudioUri,
                    audioDurationMs = item.audioDurationMs,
                    replyToIdOverride = item.replyToMessageId,
                    replyToAliasOverride = item.replyToSenderAlias,
                    replyToPreviewOverride = item.replyToPreview
                )
                val msgId = localResult.getOrThrow()
                if (firestoreRepo != null) {
                    firestoreRepo.sendCloudGroupMessage(
                        groupId = item.targetId,
                        messageId = msgId,
                        senderAlias = senderAlias,
                        senderAvatarUri = senderAvatar,
                        content = item.content,
                        imageUri = finalImageUri,
                        replyTo = null,
                        audioUri = finalAudioUri,
                        audioDurationMs = item.audioDurationMs,
                        replyToIdOverride = item.replyToMessageId,
                        replyToAliasOverride = item.replyToSenderAlias,
                        replyToPreviewOverride = item.replyToPreview
                    ).getOrThrow()
                }
            }

            dao.updateScheduledStatus(item.id, "sent", null)
            val route = if (item.targetType == "dm") "dm/${item.targetId}" else "group/${item.targetId}"
            val channel = if (item.targetType == "dm") VigiliaNotifier.CHANNEL_DM else VigiliaNotifier.CHANNEL_GROUPS
            VigiliaNotifier.showNotification(
                context = applicationContext,
                notificationId = ("sched_${item.id}").hashCode(),
                channelId = channel,
                title = "Mensaje programado enviado",
                body = "Se envió tu mensaje a ${item.targetAlias.ifBlank { "tu chat" }}.",
                targetRoute = route
            )
            Result.success()
        } catch (e: Exception) {
            Log.w(TAG, "Error enviando mensaje programado $scheduledId: ${e.message}")
            if (runAttemptCount < 2) {
                dao.updateScheduledStatus(item.id, "pending", e.message)
                Result.retry()
            } else {
                dao.updateScheduledStatus(item.id, "failed", e.message ?: "No se pudo enviar.")
                Result.failure()
            }
        }
    }

    companion object {
        private const val TAG = "ScheduledMsgWorker"
    }
}
