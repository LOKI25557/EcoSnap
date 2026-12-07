package com.ecosnap.app.firebase

import android.content.Context
import android.net.Uri
import com.google.firebase.storage.StorageMetadata
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class StorageUploadResult(
    val path: String,
    val downloadUrl: String
)

@Singleton
class FirebaseStorageDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firebaseInitializer: FirebaseInitializer
) {
    suspend fun uploadWasteImage(userId: String, recordId: String, uriString: String): StorageUploadResult? {
        val path = "users/$userId/waste/$recordId/${System.currentTimeMillis()}_scan.jpg"
        return uploadFile(path, uriString, maxBytes = 10L * 1024L * 1024L)
    }

    suspend fun uploadReportImage(userId: String, reportId: String, uriString: String): StorageUploadResult? {
        val path = "users/$userId/reports/$reportId/${System.currentTimeMillis()}_report.jpg"
        return uploadFile(path, uriString, maxBytes = 10L * 1024L * 1024L)
    }

    suspend fun uploadProfileImage(userId: String, uriString: String): StorageUploadResult? {
        val path = "users/$userId/profile/${System.currentTimeMillis()}_avatar.jpg"
        return uploadFile(path, uriString, maxBytes = 5L * 1024L * 1024L)
    }

    private suspend fun uploadFile(storagePath: String, uriString: String, maxBytes: Long): StorageUploadResult? {
        val storage = firebaseInitializer.getStorage() ?: return null
        val uri = parseUri(uriString)
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: File(uriString).takeIf { it.exists() }?.readBytes()
            ?: return null

        require(bytes.size <= maxBytes) { "Image exceeds maximum allowed size" }

        val ref = storage.reference.child(storagePath)
        val metadata = StorageMetadata.Builder()
            .setContentType("image/jpeg")
            .build()
        ref.putBytes(bytes, metadata).await()
        val url = ref.downloadUrl.await().toString()
        return StorageUploadResult(path = storagePath, downloadUrl = url)
    }

    private fun parseUri(raw: String): Uri =
        if (raw.startsWith("/")) Uri.fromFile(File(raw)) else Uri.parse(raw)
}
