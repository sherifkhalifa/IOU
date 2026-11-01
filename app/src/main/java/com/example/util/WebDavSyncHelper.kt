package com.example.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object WebDavSyncHelper {
    private const val PREFS_NAME = "iou_webdav_prefs"
    private const val KEY_ENABLED = "webdav_enabled"
    private const val KEY_SERVER_URL = "webdav_server_url"
    private const val KEY_USERNAME = "webdav_username"
    private const val KEY_PASSWORD = "webdav_password"
    private const val KEY_REMOTE_FOLDER = "webdav_remote_folder"
    private const val KEY_LAST_SYNC_TIME = "webdav_last_sync_time"
    private const val KEY_LAST_SYNC_STATUS = "webdav_last_sync_status"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun getPrefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isWebDavEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_ENABLED, false)
    fun setWebDavEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()

    fun getServerUrl(context: Context): String = getPrefs(context).getString(KEY_SERVER_URL, "") ?: ""
    fun setServerUrl(context: Context, url: String) = getPrefs(context).edit().putString(KEY_SERVER_URL, url.trim()).apply()

    fun getUsername(context: Context): String = getPrefs(context).getString(KEY_USERNAME, "") ?: ""
    fun setUsername(context: Context, user: String) = getPrefs(context).edit().putString(KEY_USERNAME, user.trim()).apply()

    fun getPassword(context: Context): String = getPrefs(context).getString(KEY_PASSWORD, "") ?: ""
    fun setPassword(context: Context, pass: String) = getPrefs(context).edit().putString(KEY_PASSWORD, pass).apply()

    fun getRemoteFolder(context: Context): String = getPrefs(context).getString(KEY_REMOTE_FOLDER, "IOU_Backups") ?: "IOU_Backups"
    fun setRemoteFolder(context: Context, folder: String) {
        val clean = folder.trim().trim('/')
        getPrefs(context).edit().putString(KEY_REMOTE_FOLDER, clean.ifBlank { "IOU_Backups" }).apply()
    }

    fun getLastSyncTime(context: Context): Long = getPrefs(context).getLong(KEY_LAST_SYNC_TIME, 0L)
    fun setLastSyncTime(context: Context, time: Long) = getPrefs(context).edit().putLong(KEY_LAST_SYNC_TIME, time).apply()

    fun getLastSyncStatus(context: Context): String = getPrefs(context).getString(KEY_LAST_SYNC_STATUS, "Never") ?: "Never"
    fun setLastSyncStatus(context: Context, status: String) = getPrefs(context).edit().putString(KEY_LAST_SYNC_STATUS, status).apply()

    fun getLastSyncTimeString(context: Context): String {
        val time = getLastSyncTime(context)
        if (time == 0L) return "Never synced"
        val diff = System.currentTimeMillis() - time
        return when {
            diff < 60_000 -> "Just now"
            diff < 3600_000 -> "${diff / 60_000} min ago"
            diff < 86400_000 -> "${diff / 3600_000} hr ago"
            else -> SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(time))
        }
    }

    private fun normalizeUrl(baseUrl: String, subPath: String = ""): String {
        val base = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val cleanSub = subPath.trim().trim('/')
        return if (cleanSub.isEmpty()) base else "$base$cleanSub/"
    }

    suspend fun testConnection(
        serverUrl: String,
        username: String,
        password: String,
        remoteFolder: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (serverUrl.isBlank() || !serverUrl.startsWith("http")) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid HTTP/HTTPS URL"))
        }

        try {
            val auth = Credentials.basic(username, password)
            val targetUrl = normalizeUrl(serverUrl)

            // Try PROPFIND or HEAD or GET
            val request = Request.Builder()
                .url(targetUrl)
                .header("Authorization", auth)
                .header("Depth", "0")
                .method("PROPFIND", null)
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful || response.code == 207 || response.code == 200 || response.code == 204) {
                    if (remoteFolder.isNotBlank()) {
                        val folderUrl = normalizeUrl(serverUrl, remoteFolder)
                        try {
                            val mkcol = Request.Builder()
                                .url(folderUrl)
                                .header("Authorization", auth)
                                .method("MKCOL", null)
                                .build()
                            client.newCall(mkcol).execute().use { }
                        } catch (_: Exception) {}
                    }
                    Result.success("Connection successful! Server responded HTTP ${response.code}")
                } else if (response.code == 401 || response.code == 403) {
                    Result.failure(Exception("Authentication failed (HTTP ${response.code}). Check username and password."))
                } else {
                    // Try simple GET as fallback
                    val getReq = Request.Builder()
                        .url(targetUrl)
                        .header("Authorization", auth)
                        .get()
                        .build()
                    client.newCall(getReq).execute().use { getResp ->
                        if (getResp.isSuccessful || getResp.code in 200..399) {
                            Result.success("Connected via HTTP ${getResp.code}")
                        } else {
                            Result.failure(Exception("Server returned HTTP ${getResp.code}: ${getResp.message}"))
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("Connection error: ${e.message ?: "Could not reach server"}"))
        }
    }

    suspend fun uploadBackup(context: Context, localFile: File): Result<String> = withContext(Dispatchers.IO) {
        if (!isWebDavEnabled(context)) {
            return@withContext Result.failure(IllegalStateException("WebDAV sync is disabled"))
        }

        val serverUrl = getServerUrl(context)
        val username = getUsername(context)
        val password = getPassword(context)
        val folder = getRemoteFolder(context)

        if (serverUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Server URL is not set"))
        }

        val auth = Credentials.basic(username, password)
        val folderUrl = normalizeUrl(serverUrl, folder)
        val fileUrl = "${folderUrl}${localFile.name}"

        try {
            // Step 1: Ensure remote directory exists by sending MKCOL
            if (folder.isNotBlank()) {
                try {
                    val mkcolReq = Request.Builder()
                        .url(folderUrl)
                        .header("Authorization", auth)
                        .method("MKCOL", null)
                        .build()
                    client.newCall(mkcolReq).execute().use { }
                } catch (_: Exception) {}
            }

            // Step 2: Upload file via HTTP PUT
            val body = localFile.asRequestBody("application/octet-stream".toMediaTypeOrNull())
            val putReq = Request.Builder()
                .url(fileUrl)
                .header("Authorization", auth)
                .put(body)
                .build()

            client.newCall(putReq).execute().use { response ->
                if (response.isSuccessful || response.code == 201 || response.code == 204 || response.code == 200) {
                    val now = System.currentTimeMillis()
                    setLastSyncTime(context, now)
                    setLastSyncStatus(context, "Synced: ${localFile.name}")
                    Result.success("Uploaded ${localFile.name} successfully")
                } else {
                    setLastSyncStatus(context, "Error: HTTP ${response.code}")
                    Result.failure(Exception("Upload failed with HTTP ${response.code}: ${response.message}"))
                }
            }
        } catch (e: Exception) {
            setLastSyncStatus(context, "Error: ${e.message}")
            Result.failure(Exception("Upload error: ${e.message}"))
        }
    }

    suspend fun downloadBackup(context: Context, remoteFileName: String, destFile: File): Result<Boolean> = withContext(Dispatchers.IO) {
        val serverUrl = getServerUrl(context)
        val username = getUsername(context)
        val password = getPassword(context)
        val folder = getRemoteFolder(context)
        val fileUrl = "${normalizeUrl(serverUrl, folder)}$remoteFileName"
        val auth = Credentials.basic(username, password)

        try {
            val req = Request.Builder()
                .url(fileUrl)
                .header("Authorization", auth)
                .get()
                .build()

            client.newCall(req).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body ?: return@withContext Result.failure(Exception("Empty response body"))
                    FileOutputStream(destFile).use { fos ->
                        body.byteStream().use { ins ->
                            ins.copyTo(fos)
                        }
                    }
                    Result.success(true)
                } else {
                    Result.failure(Exception("Download failed HTTP ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
