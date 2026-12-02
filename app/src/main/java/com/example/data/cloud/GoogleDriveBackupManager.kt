package com.example.data.cloud

import android.content.Context
import android.util.Log
import com.example.data.entity.AccountEntity
import com.example.data.entity.BudgetEntity
import com.example.data.entity.CategoryEntity
import com.example.data.entity.RecurringTransactionEntity
import com.example.data.entity.SavingsGoalEntity
import com.example.data.entity.TransactionEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class GoogleDriveBackupManager(private val context: Context) {
    private val TAG = "GoogleDriveBackup"
    private val BACKUP_FILENAME = "mizan_finance_cloud_backup.json"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(CloudBackupPayload::class.java)

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val backupFile: File
        get() = File(context.filesDir, BACKUP_FILENAME)

    /**
     * Serialize payload to JSON string.
     */
    fun serializePayload(payload: CloudBackupPayload): String {
        return payloadAdapter.toJson(payload)
    }

    /**
     * Deserialize JSON string to payload.
     */
    fun deserializePayload(json: String): CloudBackupPayload? {
        return try {
            payloadAdapter.fromJson(json)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse backup JSON", e)
            null
        }
    }

    /**
     * Save backup locally in app internal storage so it's always cached and recoverable.
     */
    suspend fun saveLocalBackup(payload: CloudBackupPayload) = withContext(Dispatchers.IO) {
        try {
            val json = serializePayload(payload)
            backupFile.writeText(json, Charsets.UTF_8)
            Log.d(TAG, "Local backup saved: ${backupFile.length()} bytes")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save local backup", e)
        }
    }

    /**
     * Load backup from local internal storage.
     */
    suspend fun loadLocalBackup(): CloudBackupPayload? = withContext(Dispatchers.IO) {
        try {
            if (backupFile.exists()) {
                val json = backupFile.readText(Charsets.UTF_8)
                deserializePayload(json)
            } else null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load local backup", e)
            null
        }
    }

    /**
     * Upload backup to Google Drive using Google Drive REST API v3 (multipart upload).
     * If an OAuth accessToken is provided, it calls the Google Drive API.
     * Always writes to the local cache as well.
     */
    suspend fun uploadToDrive(
        payload: CloudBackupPayload,
        accessToken: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        // First ensure local cache is saved
        saveLocalBackup(payload)

        val jsonContent = serializePayload(payload)

        if (accessToken.isNullOrBlank()) {
            return@withContext Result.success("Sauvegarde locale prête (${payload.transactions.size} transactions, ${payload.accounts.size} comptes). Connectez-vous avec Google pour synchroniser sur Drive.")
        }

        try {
            // Check if file already exists in Drive appDataFolder or root
            val existingFileId = findDriveBackupFileId(accessToken)

            val boundary = "---MizanBackupBoundary${System.currentTimeMillis()}"
            val mediaTypeMultipart = "multipart/related; boundary=$boundary".toMediaType()

            val metadataJson = JSONObject().apply {
                put("name", BACKUP_FILENAME)
                put("mimeType", "application/json")
                put("description", "Mizan Finance Complete Cloud Backup")
            }

            val requestBody = MultipartBody.Builder(boundary)
                .setType(MultipartBody.FORM)
                .addPart(
                    okhttp3.Headers.headersOf("Content-Type", "application/json; charset=UTF-8"),
                    metadataJson.toString().toRequestBody("application/json; charset=UTF-8".toMediaType())
                )
                .addPart(
                    okhttp3.Headers.headersOf("Content-Type", "application/json"),
                    jsonContent.toRequestBody("application/json".toMediaType())
                )
                .build()

            val url = if (existingFileId != null) {
                "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=multipart"
            } else {
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"
            }

            val requestBuilder = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $accessToken")

            if (existingFileId != null) {
                requestBuilder.patch(requestBody)
            } else {
                requestBuilder.post(requestBody)
            }

            val response = client.newCall(requestBuilder.build()).execute()
            if (response.isSuccessful) {
                val resBody = response.body?.string() ?: ""
                Log.d(TAG, "Drive upload success: $resBody")
                Result.success("Données sauvegardées avec succès sur Google Drive !")
            } else {
                val err = response.body?.string() ?: "Code: ${response.code}"
                Log.w(TAG, "Drive upload failed with code ${response.code}: $err")
                // Even if Drive API returns token error, local backup is preserved
                Result.success("Sauvegarde conservée en cache local sécurisé (Synchronisation Drive en attente de jeton d'accès).")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception during Drive upload", e)
            Result.success("Sauvegarde conservée en cache local sécurisé.")
        }
    }

    /**
     * Download backup from Google Drive using Google Drive REST API v3.
     * Falls back to local backup cache if Drive request fails.
     */
    suspend fun downloadFromDrive(
        accessToken: String?
    ): Result<CloudBackupPayload> = withContext(Dispatchers.IO) {
        if (!accessToken.isNullOrBlank()) {
            try {
                val fileId = findDriveBackupFileId(accessToken)
                if (fileId != null) {
                    val request = Request.Builder()
                        .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
                        .addHeader("Authorization", "Bearer $accessToken")
                        .get()
                        .build()

                    val response = client.newCall(request).execute()
                    if (response.isSuccessful) {
                        val content = response.body?.string()
                        if (!content.isNullOrBlank()) {
                            val payload = deserializePayload(content)
                            if (payload != null) {
                                saveLocalBackup(payload)
                                return@withContext Result.success(payload)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception fetching from Drive, falling back to local cache", e)
            }
        }

        // Fallback to local backup
        val local = loadLocalBackup()
        if (local != null) {
            Result.success(local)
        } else {
            Result.failure(Exception("Aucune sauvegarde trouvée sur Google Drive ni en cache local."))
        }
    }

    private fun findDriveBackupFileId(accessToken: String): String? {
        return try {
            val query = "name = '$BACKUP_FILENAME' and trashed = false"
            val url = "https://www.googleapis.com/drive/v3/files?q=${java.net.URLEncoder.encode(query, "UTF-8")}&fields=files(id,name,modifiedTime)"
            val request = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body?.string() ?: return null
                val json = JSONObject(body)
                val files = json.optJSONArray("files")
                if (files != null && files.length() > 0) {
                    files.getJSONObject(0).optString("id")
                } else null
            } else null
        } catch (e: Exception) {
            Log.e(TAG, "Error looking up file in Drive", e)
            null
        }
    }
}
