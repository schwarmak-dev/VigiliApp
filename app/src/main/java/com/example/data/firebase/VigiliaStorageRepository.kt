package com.example.data.firebase

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class VigiliaStorageRepository(
    private val context: Context
) {
    private val storage by lazy { Firebase.storage }

    suspend fun uploadImageIfLocal(
        source: String?,
        folder: String
    ): String? {
        if (source.isNullOrBlank()) return source
        if (
            source.startsWith("https://", ignoreCase = true) ||
            source.startsWith("http://", ignoreCase = true) ||
            source.startsWith("drawable://", ignoreCase = true)
        ) {
            return source
        }

        val uid = Firebase.auth.currentUser?.uid ?: return source
        val safeFolder = when (folder) {
            "profile", "posts", "groups", "dms" -> folder
            else -> "posts"
        }

        return withContext(Dispatchers.IO) {
            try {
                val uri = if (source.startsWith("content://") || source.startsWith("file://")) {
                    Uri.parse(source)
                } else {
                    val file = File(source)
                    if (!file.exists()) return@withContext source
                    Uri.fromFile(file)
                }

                val objectName = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
                val ref = storage.reference
                    .child("users")
                    .child(uid)
                    .child(safeFolder)
                    .child(objectName)

                val metadata = StorageMetadata.Builder()
                    .setContentType("image/jpeg")
                    .setCacheControl("public,max-age=604800")
                    .build()

                ref.putFile(uri, metadata).await()
                ref.downloadUrl.await().toString()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo subir imagen a Firebase Storage ($safeFolder): ${e.message}")
                source
            }
        }
    }

    suspend fun uploadImagesIfLocal(
        sources: List<String>,
        folder: String
    ): List<String> = sources.mapNotNull { uploadImageIfLocal(it, folder) }

    suspend fun uploadAudioIfLocal(source: String?): String? {
        if (source.isNullOrBlank()) return source
        if (source.startsWith("https://", ignoreCase = true) || source.startsWith("http://", ignoreCase = true)) {
            return source
        }
        val uid = Firebase.auth.currentUser?.uid ?: return source
        return withContext(Dispatchers.IO) {
            try {
                val uri = if (source.startsWith("content://") || source.startsWith("file://")) {
                    Uri.parse(source)
                } else {
                    val file = File(source)
                    if (!file.exists()) return@withContext source
                    Uri.fromFile(file)
                }
                val objectName = "voice_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.m4a"
                val ref = storage.reference
                    .child("users")
                    .child(uid)
                    .child("audio")
                    .child(objectName)

                val metadata = StorageMetadata.Builder()
                    .setContentType("audio/mp4")
                    .setCacheControl("public,max-age=604800")
                    .build()

                ref.putFile(uri, metadata).await()
                ref.downloadUrl.await().toString()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo subir nota de voz: ${e.message}")
                source
            }
        }
    }

    suspend fun deleteUserMediaPrefix(uid: String) {
        withContext(Dispatchers.IO) {
            val folders = listOf("profile", "posts", "groups", "dms", "audio")
            for (folder in folders) {
                try {
                    val listResult = storage.reference
                        .child("users")
                        .child(uid)
                        .child(folder)
                        .listAll()
                        .await()
                    listResult.items.forEach { item ->
                        runCatching { item.delete().await() }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Omitiendo limpieza de Storage ($folder): ${e.message}")
                }
            }
        }
    }

    companion object {
        private const val TAG = "VigiliaStorageRepo"
    }
}
