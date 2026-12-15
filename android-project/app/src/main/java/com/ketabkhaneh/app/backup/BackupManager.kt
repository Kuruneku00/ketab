package com.ketabkhaneh.app.backup

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class BackupBookDto(
    val title: String,
    val author: String,
    val isbn: String,
    val totalPages: Int,
    val currentPage: Int,
    val genre: String,
    val status: String,
    val personalRating: Float
)

@Serializable
data class BackupNoteDto(
    val type: String,
    val content: String,
    val bookTitle: String,
    val authorName: String,
    val pageNumber: Int?,
    val tagsCsv: String
)

@Serializable
data class BackupSessionDto(
    val bookTitleSnapshot: String,
    val pagesRead: Int,
    val durationMinutes: Int,
    val startedAt: Long
)

@Serializable
data class BackupBundle(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val profileName: String,
    val books: List<BackupBookDto>,
    val notes: List<BackupNoteDto>,
    val sessions: List<BackupSessionDto>
)

data class BackupPreviewSummary(
    val profileName: String,
    val bookCount: Int,
    val noteCount: Int,
    val sessionCount: Int,
    val exportedAt: Long,
    val isEncrypted: Boolean
)

class BackupManager(private val context: Context) {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private val backupDir: File
        get() = File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }

    fun exportBackup(bundle: BackupBundle, password: String? = null): File {
        val rawJson = json.encodeToString(bundle)
        val payload = if (!password.isNullOrBlank()) {
            "KETABKHANEH_ENC_V1:" + encryptAesGcm(rawJson, password)
        } else {
            rawJson
        }
        val file = File(backupDir, "ketabkhaneh_backup_${System.currentTimeMillis()}.json")
        file.writeText(payload, Charsets.UTF_8)
        return file
    }

    fun inspectBackup(rawContent: String, password: String? = null): Result<Pair<BackupPreviewSummary, BackupBundle>> {
        return runCatching {
            val isEncrypted = rawContent.startsWith("KETABKHANEH_ENC_V1:")
            val decrypted = if (isEncrypted) {
                require(!password.isNullOrBlank()) { "رمز عبور پشتیبان مورد نیاز است." }
                decryptAesGcm(rawContent.removePrefix("KETABKHANEH_ENC_V1:"), password)
            } else {
                rawContent
            }
            val bundle = json.decodeFromString<BackupBundle>(decrypted)
            val summary = BackupPreviewSummary(
                profileName = bundle.profileName,
                bookCount = bundle.books.size,
                noteCount = bundle.notes.size,
                sessionCount = bundle.sessions.size,
                exportedAt = bundle.exportedAt,
                isEncrypted = isEncrypted
            )
            summary to bundle
        }
    }

    fun listBackupFiles(): List<File> {
        return backupDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    private fun deriveKey(password: String): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    private fun encryptAesGcm(plainText: String, password: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password))
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + cipherBytes.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
        return Base64.getEncoder().encodeToString(combined)
    }

    private fun decryptAesGcm(encoded: String, password: String): String {
        val combined = Base64.getDecoder().decode(encoded)
        val iv = combined.copyOfRange(0, 12)
        val cipherBytes = combined.copyOfRange(12, combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }
}
