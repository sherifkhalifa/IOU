package com.example.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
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
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private fun getPrefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isWebDavEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_ENABLED, false)
    fun setWebDavEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()

    fun getServerUrl(context: Context): String = getPrefs(context).getString(KEY_SERVER_URL, "") ?: ""
    fun setServerUrl(context: Context, url: String) = getPrefs(context).edit().putString(KEY_SERVER_URL, url.trim()).apply()

    fun getUsername(context: Context): String = getPrefs(context).getString(KEY_USERNAME, "") ?: ""
    fun setUsername(context: Context, user: String) = getPrefs(context).edit().putString(KEY_USERNAME, user.trim()).apply()

    fun getPassword(context: Context): String = (getPrefs(context).getString(KEY_PASSWORD, "") ?: "").trim()
    fun setPassword(context: Context, pass: String) = getPrefs(context).edit().putString(KEY_PASSWORD, pass.trim()).apply()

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

    fun normalizeUrl(baseUrl: String, subPath: String = ""): String {
        var base = baseUrl.trim()
        if (!base.startsWith("http://", ignoreCase = true) && !base.startsWith("https://", ignoreCase = true)) {
            base = "https://$base"
        }
        if (!base.endsWith("/")) {
            base = "$base/"
        }
        val cleanSub = subPath.trim().trim('/')
        return if (cleanSub.isEmpty()) base else "$base$cleanSub/"
    }

    suspend fun testConnection(
        serverUrl: String,
        username: String,
        password: String,
        remoteFolder: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanUrl = serverUrl.trim()
        if (cleanUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid server URL"))
        }

        val targetUrl = normalizeUrl(cleanUrl)
        val cleanUser = username.trim()
        val auth = Credentials.basic(cleanUser, password, java.nio.charset.StandardCharsets.UTF_8)

        try {
            // Step 1: Standard WebDAV PROPFIND with Depth 0 and null body (compatible with InfiniCLOUD, Nextcloud, ownCloud, Apache)
            val propReq = Request.Builder()
                .url(targetUrl)
                .header("Authorization", auth)
                .header("Depth", "0")
                .method("PROPFIND", null)
                .build()

            client.newCall(propReq).execute().use { response ->
                val code = response.code
                if (response.isSuccessful || code == 207 || code == 200 || code == 204) {
                    return@withContext Result.success("Connection successful! Server responded HTTP $code")
                }

                // Handle redirect (301, 302, 307, 308)
                if (code in listOf(301, 302, 307, 308)) {
                    val redirectLocation = response.header("Location")
                    if (!redirectLocation.isNullOrBlank()) {
                        val newUrl = if (redirectLocation.startsWith("http", ignoreCase = true)) {
                            redirectLocation
                        } else {
                            normalizeUrl(targetUrl, redirectLocation)
                        }
                        val redirectReq = Request.Builder()
                            .url(newUrl)
                            .header("Authorization", auth)
                            .header("Depth", "0")
                            .method("PROPFIND", null)
                            .build()
                        try {
                            client.newCall(redirectReq).execute().use { redResp ->
                                if (redResp.isSuccessful || redResp.code == 207 || redResp.code in 200..299) {
                                    return@withContext Result.success("Connection successful! Server responded HTTP ${redResp.code}")
                                }
                            }
                        } catch (_: Exception) {}
                    }
                }

                if (code == 401 || code == 403) {
                    return@withContext Result.failure(Exception("Authentication failed (HTTP $code). Verify username and InfiniCLOUD Apps Password (ensure 'Apps Connection' is ON in My Page)."))
                }
            }

            // Step 2: Try WebDAV OPTIONS discovery (Apache / InfiniCLOUD / Nextcloud advertise DAV capability)
            val optionsReq = Request.Builder()
                .url(targetUrl)
                .header("Authorization", auth)
                .method("OPTIONS", null)
                .build()
            client.newCall(optionsReq).execute().use { optionsResp ->
                val code = optionsResp.code
                if (optionsResp.isSuccessful || code in 200..299 || optionsResp.header("DAV") != null) {
                    return@withContext Result.success("Connection successful! Verified WebDAV server (HTTP $code)")
                }
                if (code == 401 || code == 403) {
                    return@withContext Result.failure(Exception("Authentication failed (HTTP $code). Verify username and InfiniCLOUD Apps Password."))
                }
            }

            // Step 3: If a remote folder is specified, try testing the folder URL directly
            val cleanFolder = remoteFolder.trim().trim('/')
            if (cleanFolder.isNotBlank()) {
                val folderUrl = normalizeUrl(targetUrl, cleanFolder)
                val folderReq = Request.Builder()
                    .url(folderUrl)
                    .header("Authorization", auth)
                    .header("Depth", "0")
                    .method("PROPFIND", null)
                    .build()
                try {
                    client.newCall(folderReq).execute().use { fResp ->
                        val code = fResp.code
                        if (fResp.isSuccessful || code == 207 || code in 200..299) {
                            return@withContext Result.success("Connection successful! Verified folder '$cleanFolder' (HTTP $code)")
                        }
                    }
                } catch (_: Exception) {}
            }

            // Step 4: Fallback with XML body for servers that require Content-Type and XML payload
            val propfindXml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\n<D:propfind xmlns:D=\"DAV:\"><D:prop><D:resourcetype/></D:prop></D:propfind>"
            val propfindBody = propfindXml.toRequestBody("application/xml; charset=utf-8".toMediaTypeOrNull())
            val xmlReq = Request.Builder()
                .url(targetUrl)
                .header("Authorization", auth)
                .header("Depth", "0")
                .method("PROPFIND", propfindBody)
                .build()
            client.newCall(xmlReq).execute().use { xmlResp ->
                val code = xmlResp.code
                if (xmlResp.isSuccessful || code == 207 || code in 200..299) {
                    return@withContext Result.success("Connection successful! Server responded HTTP $code")
                }
                return@withContext Result.failure(Exception("Server returned HTTP $code: ${xmlResp.message.ifBlank { "Could not connect" }}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Connection error: ${e.message ?: "Could not reach server"}"))
        }
    }

    suspend fun uploadBackup(context: Context, localFile: File): Result<String> = withContext(Dispatchers.IO) {
        if (!isWebDavEnabled(context)) {
            return@withContext Result.failure(IllegalStateException("WebDAV sync is disabled"))
        }

        val rawServerUrl = getServerUrl(context).trim()
        val username = getUsername(context).trim()
        val password = getPassword(context)
        val folder = getRemoteFolder(context).trim().trim('/')

        if (rawServerUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Server URL is not set"))
        }

        val auth = Credentials.basic(username, password.trim(), java.nio.charset.StandardCharsets.UTF_8)
        val folderUrl = normalizeUrl(rawServerUrl, folder)
        val fileUrl = "${folderUrl}${localFile.name}"

        // Aggressively prune remote backups of this extension before uploading so only (max - 1) exist
        val max = ThemeHelper.getMaxRetainedBackups(context)
        if (max > 0) {
            val keepBefore = maxOf(0, max - 1)
            try {
                pruneRemoteBackups(context, targetExtension = localFile.extension.lowercase(), targetKeepOverride = keepBefore)
            } catch (_: Exception) {}
        }

        try {
            // Step 1: Ensure remote directory exists by sending MKCOL
            if (folder.isNotBlank()) {
                try {
                    val mkcolReq = Request.Builder()
                        .url(folderUrl)
                        .header("Authorization", auth)
                        .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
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
                .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
                .put(body)
                .build()

            client.newCall(putReq).execute().use { response ->
                if (response.isSuccessful || response.code in 200..299) {
                    val now = System.currentTimeMillis()
                    setLastSyncTime(context, now)

                    // Prune remote cloud backups past retention limit
                    val pruned = pruneRemoteBackups(context)
                    val statusText = if (pruned > 0) {
                        "Synced: ${localFile.name} (Pruned $pruned cloud)"
                    } else {
                        "Synced: ${localFile.name}"
                    }
                    setLastSyncStatus(context, statusText)

                    val returnMsg = if (pruned > 0) {
                        "Uploaded ${localFile.name} (Pruned $pruned old cloud backup${if (pruned == 1) "" else "s"})"
                    } else {
                        "Uploaded ${localFile.name} successfully"
                    }
                    Result.success(returnMsg)
                } else if (response.code == 401 || response.code == 403) {
                    setLastSyncStatus(context, "Error: Auth (HTTP ${response.code})")
                    Result.failure(Exception("Authentication failed (HTTP ${response.code}). Check credentials."))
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

    suspend fun pruneRemoteBackups(
        context: Context,
        targetExtension: String? = null,
        targetKeepOverride: Int? = null
    ): Int = withContext(Dispatchers.IO) {
        if (!isWebDavEnabled(context)) return@withContext 0

        val max = ThemeHelper.getMaxRetainedBackups(context)
        val rawServerUrl = getServerUrl(context).trim()
        val username = getUsername(context).trim()
        val password = getPassword(context).trim()
        val folder = getRemoteFolder(context).trim().trim('/')

        if (rawServerUrl.isBlank()) return@withContext 0

        val auth = Credentials.basic(username, password, java.nio.charset.StandardCharsets.UTF_8)
        val folderUrl = normalizeUrl(rawServerUrl, folder)

        try {
            // PROPFIND Depth 1 on the backup directory to discover existing backups
            val propReq = Request.Builder()
                .url(folderUrl)
                .header("Authorization", auth)
                .header("Depth", "1")
                .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
                .method("PROPFIND", null)
                .build()

            val responseBody = client.newCall(propReq).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 207) {
                    return@withContext 0
                }
                resp.body?.string() ?: ""
            }

            if (responseBody.isBlank()) return@withContext 0

            val responseBlockRegex = Regex("<(?:[a-zA-Z0-9]+:)?response[^>]*>(.*?)</(?:[a-zA-Z0-9]+:)?response>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            val hrefRegex = Regex("<(?:[a-zA-Z0-9]+:)?href[^>]*>([^<]+)</(?:[a-zA-Z0-9]+:)?href>", RegexOption.IGNORE_CASE)
            val contentLengthRegex = Regex("<(?:[a-zA-Z0-9]+:)?getcontentlength[^>]*>([^<]+)</(?:[a-zA-Z0-9]+:)?getcontentlength>", RegexOption.IGNORE_CASE)
            val isCollectionRegex = Regex("<(?:[a-zA-Z0-9]+:)?collection\\s*/?>", RegexOption.IGNORE_CASE)

            val folderUriPath = try {
                java.net.URI(folderUrl).path?.trimEnd('/') ?: folderUrl.trimEnd('/')
            } catch (_: Exception) {
                folderUrl.trimEnd('/')
            }

            data class RemoteFileInfo(val fullUrl: String, val filename: String, val size: Long)
            val zeroByteFiles = mutableListOf<RemoteFileInfo>()
            val validFiles = mutableListOf<RemoteFileInfo>()
            val seenUrls = mutableSetOf<String>()

            val blocks = responseBlockRegex.findAll(responseBody).toList()
            for (blockMatch in blocks) {
                val blockContent = blockMatch.groupValues[1]
                if (isCollectionRegex.containsMatchIn(blockContent)) continue

                val hrefMatch = hrefRegex.find(blockContent) ?: continue
                val rawHref = hrefMatch.groupValues[1].trim()
                if (rawHref.isBlank() || rawHref.endsWith("/")) continue

                val decodedHref = try {
                    java.net.URLDecoder.decode(rawHref, "UTF-8")
                } catch (_: Exception) {
                    rawHref
                }

                val filename = decodedHref.substringAfterLast('/')
                val isBackupFile = filename.endsWith(".sqlite", ignoreCase = true) ||
                        filename.endsWith(".db", ignoreCase = true) ||
                        filename.endsWith(".json", ignoreCase = true) ||
                        filename.endsWith(".bak", ignoreCase = true) ||
                        filename.endsWith(".txt", ignoreCase = true) ||
                        filename.contains("iou_backup", ignoreCase = true) ||
                        filename.contains("backup", ignoreCase = true)

                if (!isBackupFile) continue

                val pathWithoutSlash = rawHref.trimEnd('/')
                if (pathWithoutSlash.equals(folderUriPath, ignoreCase = true)) continue

                val fullUrl = when {
                    rawHref.startsWith("http://", ignoreCase = true) || rawHref.startsWith("https://", ignoreCase = true) -> rawHref
                    rawHref.startsWith("/") -> {
                        try {
                            val uri = java.net.URI(rawServerUrl)
                            val portStr = if (uri.port != -1 && uri.port != 80 && uri.port != 443) ":${uri.port}" else ""
                            "${uri.scheme}://${uri.host}$portStr$rawHref"
                        } catch (_: Exception) {
                            "${normalizeUrl(rawServerUrl).trimEnd('/')}$rawHref"
                        }
                    }
                    else -> "${folderUrl}${rawHref.trimStart('/')}"
                }

                if (seenUrls.add(fullUrl)) {
                    val sizeStr = contentLengthRegex.find(blockContent)?.groupValues?.getOrNull(1)?.trim()
                    val size = sizeStr?.toLongOrNull() ?: -1L
                    val info = RemoteFileInfo(fullUrl, filename, size)
                    if (size == 0L) {
                        zeroByteFiles.add(info)
                    } else {
                        validFiles.add(info)
                    }
                }
            }

            var deletedCount = 0

            // 1. Aggressively purge all 0-byte remote files
            for (zeroFile in zeroByteFiles) {
                try {
                    val cleanUrl = zeroFile.fullUrl.replace("([^:])//+".toRegex(), "$1/")
                    val delReq = Request.Builder()
                        .url(cleanUrl)
                        .header("Authorization", auth)
                        .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
                        .delete()
                        .build()
                    client.newCall(delReq).execute().use { delResp ->
                        if (delResp.isSuccessful || delResp.code in listOf(200, 202, 204)) {
                            deletedCount++
                        }
                    }
                } catch (_: Exception) {}
            }

            // 2. Group remote backups by extension and aggressively prune each group
            val remoteGrouped = validFiles.groupBy { it.filename.substringAfterLast('.', "").lowercase() }
            for ((ext, files) in remoteGrouped) {
                val sortedFiles = files.sortedWith { a, b ->
                    val timeA = SqliteBackupHelper.extractTimestampFromFilename(a.filename)
                    val timeB = SqliteBackupHelper.extractTimestampFromFilename(b.filename)
                    if (timeA != timeB) timeB.compareTo(timeA) else b.filename.lowercase().compareTo(a.filename.lowercase())
                }
                val effectiveKeep = if (targetKeepOverride != null && (targetExtension == null || targetExtension.equals(ext, ignoreCase = true))) {
                    targetKeepOverride
                } else if (max > 0) max else Int.MAX_VALUE

                if (sortedFiles.size > effectiveKeep) {
                    for (i in effectiveKeep until sortedFiles.size) {
                        val toDelete = sortedFiles[i]
                        try {
                            val cleanUrl = toDelete.fullUrl.replace("([^:])//+".toRegex(), "$1/")
                            val delReq = Request.Builder()
                                .url(cleanUrl)
                                .header("Authorization", auth)
                                .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
                                .delete()
                                .build()
                            client.newCall(delReq).execute().use { delResp ->
                                if (delResp.isSuccessful || delResp.code in listOf(200, 202, 204)) {
                                    deletedCount++
                                }
                            }
                        } catch (_: Exception) {}
                    }
                }
            }

            deletedCount
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    suspend fun downloadBackup(context: Context, remoteFileName: String, destFile: File): Result<Boolean> = withContext(Dispatchers.IO) {
        val rawServerUrl = getServerUrl(context).trim()
        val username = getUsername(context).trim()
        val password = getPassword(context).trim()
        val folder = getRemoteFolder(context).trim().trim('/')
        val fileUrl = "${normalizeUrl(rawServerUrl, folder)}$remoteFileName"
        val auth = Credentials.basic(username, password, java.nio.charset.StandardCharsets.UTF_8)

        try {
            val req = Request.Builder()
                .url(fileUrl)
                .header("Authorization", auth)
                .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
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
