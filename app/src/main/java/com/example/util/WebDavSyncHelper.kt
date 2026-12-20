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

    const val RECYCLE_BIN_SUBFOLDER = "recycle_bin"

    fun isWebDavEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_ENABLED, false)
    fun setWebDavEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_ENABLED, enabled).commit()

    fun getServerUrl(context: Context): String = getPrefs(context).getString(KEY_SERVER_URL, "") ?: ""
    fun setServerUrl(context: Context, url: String) = getPrefs(context).edit().putString(KEY_SERVER_URL, url.trim()).commit()

    fun getUsername(context: Context): String = getPrefs(context).getString(KEY_USERNAME, "") ?: ""
    fun setUsername(context: Context, user: String) = getPrefs(context).edit().putString(KEY_USERNAME, user.trim()).commit()

    fun getPassword(context: Context): String = (getPrefs(context).getString(KEY_PASSWORD, "") ?: "").trim()
    fun setPassword(context: Context, pass: String) = getPrefs(context).edit().putString(KEY_PASSWORD, pass.trim()).commit()

    fun getRemoteFolder(context: Context): String = getPrefs(context).getString(KEY_REMOTE_FOLDER, "IOU_Backups") ?: "IOU_Backups"
    fun setRemoteFolder(context: Context, folder: String) {
        val clean = folder.trim().trim('/')
        getPrefs(context).edit().putString(KEY_REMOTE_FOLDER, clean.ifBlank { "IOU_Backups" }).commit()
    }

    fun getLastSyncTime(context: Context): Long = getPrefs(context).getLong(KEY_LAST_SYNC_TIME, 0L)
    fun setLastSyncTime(context: Context, time: Long) = getPrefs(context).edit().putLong(KEY_LAST_SYNC_TIME, time).commit()

    fun getLastSyncStatus(context: Context): String = getPrefs(context).getString(KEY_LAST_SYNC_STATUS, "Never") ?: "Never"
    fun setLastSyncStatus(context: Context, status: String) = getPrefs(context).edit().putString(KEY_LAST_SYNC_STATUS, status).commit()

    fun getLastSyncTimeString(context: Context): String {
        val time = getLastSyncTime(context)
        if (time == 0L) return "Never"
        val diff = System.currentTimeMillis() - time
        return when {
            diff < 60_000 -> "Just now"
            diff < 3600_000 -> "${diff / 60_000}m ago"
            diff < 86400_000 -> "${diff / 3600_000}h ago"
            else -> IouDatePickerDefaults.sanitizeMonthText(
                SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(time))
            )
        }
    }

    private fun encodePathSegment(segment: String): String {
        return java.net.URLEncoder.encode(segment, "UTF-8")
            .replace("+", "%20")
            .replace("%2F", "/")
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
        if (cleanSub.isEmpty()) return base
        val encodedSub = cleanSub.split("/")
            .filter { it.isNotBlank() }
            .joinToString("/") { encodePathSegment(it) }
        return "$base$encodedSub/"
    }

    private fun buildRemoteFileUrl(rawServerUrl: String, folder: String, fileName: String): String {
        return "${normalizeUrl(rawServerUrl, folder)}${encodePathSegment(fileName)}"
    }

    private fun buildRecycleFolderPath(folder: String): String {
        val clean = folder.trim().trim('/')
        return if (clean.isEmpty()) RECYCLE_BIN_SUBFOLDER else "$clean/$RECYCLE_BIN_SUBFOLDER"
    }

    private fun ensureRemoteFolderHierarchy(rawServerUrl: String, folder: String, auth: String): Result<Unit> {
        val segments = folder.trim().trim('/').split("/").filter { it.isNotBlank() }
        var current = ""
        for (segment in segments) {
            current = if (current.isEmpty()) segment else "$current/$segment"
            val dirUrl = normalizeUrl(rawServerUrl, current)
            try {
                val mkcolReq = Request.Builder()
                    .url(dirUrl)
                    .header("Authorization", auth)
                    .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
                    .method("MKCOL", null)
                    .build()
                client.newCall(mkcolReq).execute().use { resp ->
                    val code = resp.code
                    // 201 = created, 200/204 = ok, 405 = already exists, 301/302 = already exists redirect
                    if (code == 401 || code == 403) {
                        return Result.failure(Exception("Folder access denied (HTTP $code) for '$current'"))
                    }
                    if (code >= 500) {
                        return Result.failure(Exception("Server error (HTTP $code) creating folder '$current'"))
                    }
                }
            } catch (e: Exception) {
                return Result.failure(Exception("Cannot reach server to prepare folder '$current': ${e.message}"))
            }
        }
        return Result.success(Unit)
    }

    private fun moveRemoteFile(sourceUrl: String, destinationUrl: String, auth: String): Boolean {
        return try {
            val cleanSrc = sourceUrl.replace("([^:])//+".toRegex(), "$1/")
            val cleanDst = destinationUrl.replace("([^:])//+".toRegex(), "$1/")
            val moveReq = Request.Builder()
                .url(cleanSrc)
                .header("Authorization", auth)
                .header("Destination", cleanDst)
                .header("Overwrite", "T")
                .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
                .method("MOVE", null)
                .build()
            client.newCall(moveReq).execute().use { resp ->
                resp.isSuccessful || resp.code in listOf(200, 201, 204)
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveRemoteFullUrl(rawServerUrl: String, folderUrl: String, rawHref: String): String {
        return when {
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

        if (!localFile.exists() || localFile.length() <= 0L) {
            setLastSyncStatus(context, "Error: Backup file is missing or empty")
            return@withContext Result.failure(IllegalStateException("Backup file is missing or empty"))
        }

        val auth = Credentials.basic(username, password.trim(), java.nio.charset.StandardCharsets.UTF_8)
        val expectedBytes = localFile.length()
        val fileUrl = buildRemoteFileUrl(rawServerUrl, folder, localFile.name)

        try {
            // Step 1: Ensure every nested remote directory exists
            if (folder.isNotBlank()) {
                val dirResult = ensureRemoteFolderHierarchy(rawServerUrl, folder, auth)
                if (dirResult.isFailure) {
                    val reason = dirResult.exceptionOrNull()?.message ?: "Folder error"
                    setLastSyncStatus(context, "Error: $reason")
                    return@withContext Result.failure(Exception(reason))
                }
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
                    // Step 3: Verify uploaded file exists and isn't truncated on the server
                    val verifyResult = verifyRemoteFileSize(fileUrl, auth, expectedBytes)
                    if (verifyResult.isFailure) {
                        val reason = verifyResult.exceptionOrNull()?.message ?: "verification failed"
                        setLastSyncStatus(context, "Error: Upload verify failed ($reason)")
                        return@withContext Result.failure(Exception("Upload verification failed: $reason"))
                    }

                    val now = System.currentTimeMillis()
                    setLastSyncTime(context, now)

                    // Step 4: Prune old cloud backups ONLY AFTER upload + verification succeed
                    val pruned = pruneRemoteBackups(context, protectedFileName = localFile.name)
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

    private fun verifyRemoteFileSize(fileUrl: String, auth: String, expectedBytes: Long): Result<Unit> {
        var lastError: Exception? = null
        for (attempt in 0..1) {
            try {
                val headReq = Request.Builder()
                    .url(fileUrl)
                    .header("Authorization", auth)
                    .header("Accept-Encoding", "identity")
                    .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
                    .head()
                    .build()
                client.newCall(headReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        // Some WebDAV servers disallow HEAD; allow through for 405
                        if (resp.code == 405) return Result.success(Unit)
                        if (resp.code == 404 && attempt == 0) {
                            lastError = Exception("Server returned HTTP 404 on verify")
                            return@use
                        }
                        return Result.failure(Exception("Server returned HTTP ${resp.code} on verify"))
                    }
                    val remoteLength = resp.header("Content-Length")?.trim()?.toLongOrNull()
                    if (remoteLength != null && remoteLength != expectedBytes) {
                        return Result.failure(Exception("Size mismatch (server=$remoteLength, local=$expectedBytes)"))
                    }
                    return Result.success(Unit)
                }
            } catch (e: Exception) {
                lastError = e
            }
            if (attempt == 0) {
                try { Thread.sleep(300L) } catch (_: Exception) {}
            }
        }
        return Result.failure(lastError ?: Exception("Verification failed"))
    }

    suspend fun pruneRemoteBackups(
        context: Context,
        targetExtension: String? = null,
        targetKeepOverride: Int? = null,
        protectedFileName: String? = null
    ): Int = withContext(Dispatchers.IO) {
        if (!isWebDavEnabled(context)) return@withContext 0

        val max = ThemeHelper.getMaxRetainedBackups(context)
        val recycleRetentionDays = ThemeHelper.getBackupRecycleBinDays(context)
        val cutoffMillis = System.currentTimeMillis() - recycleRetentionDays.toLong() * 86_400_000L
        val rawServerUrl = getServerUrl(context).trim()
        val username = getUsername(context).trim()
        val password = getPassword(context).trim()
        val folder = getRemoteFolder(context).trim().trim('/')
        val recycleFolder = buildRecycleFolderPath(folder)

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
                val lowerName = filename.lowercase(Locale.US)
                // Only manage backups actually created by this app inside the active remote folder
                val isBackupFile = lowerName.startsWith(SqliteBackupHelper.BACKUP_FILE_PREFIX) && (
                    lowerName.endsWith(".sqlite") ||
                    lowerName.endsWith(".db") ||
                    lowerName.endsWith(".json") ||
                    lowerName.endsWith(".bak")
                )

                if (!isBackupFile) continue

                val pathWithoutSlash = rawHref.trimEnd('/')
                if (pathWithoutSlash.equals(folderUriPath, ignoreCase = true)) continue

                val fullUrl = resolveRemoteFullUrl(rawServerUrl, folderUrl, rawHref)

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

            var affectedCount = 0

            // 1. Remove 0-byte corrupted remote files (never touch protectedFileName)
            for (zeroFile in zeroByteFiles) {
                if (zeroFile.filename == protectedFileName) continue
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
                            affectedCount++
                        }
                    }
                } catch (_: Exception) {}
            }

            // 2. Move valid remote backups beyond retention limit into `<remote_folder>/recycle_bin/`
            val remoteGrouped = validFiles.groupBy { it.filename.substringAfterLast('.', "").lowercase(Locale.US) }
            val filesToRecycle = mutableListOf<RemoteFileInfo>()
            for ((ext, files) in remoteGrouped) {
                val sortedFiles = files.sortedWith { a, b ->
                    val timeA = SqliteBackupHelper.extractTimestampFromFilename(a.filename)
                    val timeB = SqliteBackupHelper.extractTimestampFromFilename(b.filename)
                    if (timeA != timeB) timeB.compareTo(timeA) else b.filename.lowercase(Locale.US).compareTo(a.filename.lowercase(Locale.US))
                }
                val effectiveKeep = if (targetKeepOverride != null && (targetExtension == null || targetExtension.equals(ext, ignoreCase = true))) {
                    targetKeepOverride
                } else if (max > 0) max else Int.MAX_VALUE

                if (sortedFiles.size > effectiveKeep) {
                    var kept = 0
                    for (candidate in sortedFiles) {
                        if (candidate.filename == protectedFileName || kept < effectiveKeep) {
                            kept++
                        } else {
                            filesToRecycle.add(candidate)
                        }
                    }
                }
            }

            if (filesToRecycle.isNotEmpty()) {
                val recycleDirResult = ensureRemoteFolderHierarchy(rawServerUrl, recycleFolder, auth)
                if (recycleDirResult.isSuccess) {
                    filesToRecycle.forEach { toRecycle ->
                        val recycledName = SqliteBackupHelper.buildRecycledFileName(toRecycle.filename, System.currentTimeMillis())
                        val destUrl = buildRemoteFileUrl(rawServerUrl, recycleFolder, recycledName)
                        if (moveRemoteFile(toRecycle.fullUrl, destUrl, auth)) {
                            affectedCount++
                        }
                    }
                }
            }

            // 3. Permanently delete expired `recycled_*` backups inside `<remote_folder>/recycle_bin/`
            //    and enforce per-day cap if enabled (default: 2 per day).
            val recycledList = listRecycledRemoteBackupsInternal(rawServerUrl, recycleFolder, auth)
            val toDeleteRemotely = LinkedHashSet<RecycledBackupInfo>()
            val remainingRecycled = mutableListOf<RecycledBackupInfo>()
            for (recycled in recycledList) {
                if (recycled.recycledAtMillis in 1L..cutoffMillis && recycled.remoteUrl != null) {
                    toDeleteRemotely.add(recycled)
                } else if (recycled.remoteUrl != null) {
                    remainingRecycled.add(recycled)
                }
            }
            if (ThemeHelper.isBackupRecycleDailyLimitEnabled(context)) {
                val maxPerDay = ThemeHelper.getBackupRecycleMaxPerDay(context)
                val excess = PersonAutoDeleteHelper.findExcessRecycledPerDay(
                    entries = remainingRecycled.map {
                        PersonAutoDeleteHelper.RecycledEntryRef(it, it.recycledAtMillis, it.recycledName)
                    },
                    maxPerDay = maxPerDay
                )
                toDeleteRemotely.addAll(excess)
            }
            for (recycled in toDeleteRemotely) {
                val remoteUrl = recycled.remoteUrl ?: continue
                try {
                    val cleanUrl = remoteUrl.replace("([^:])//+".toRegex(), "$1/")
                    val delReq = Request.Builder()
                        .url(cleanUrl)
                        .header("Authorization", auth)
                        .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
                        .delete()
                        .build()
                    client.newCall(delReq).execute().use { delResp ->
                        if (delResp.isSuccessful || delResp.code in listOf(200, 202, 204)) {
                            affectedCount++
                        }
                    }
                } catch (_: Exception) {}
            }

            affectedCount
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    private fun listRecycledRemoteBackupsInternal(
        rawServerUrl: String,
        recycleFolder: String,
        auth: String
    ): List<RecycledBackupInfo> {
        val recycleUrl = normalizeUrl(rawServerUrl, recycleFolder)
        val propReq = Request.Builder()
            .url(recycleUrl)
            .header("Authorization", auth)
            .header("Depth", "1")
            .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
            .method("PROPFIND", null)
            .build()

        val responseBody = try {
            client.newCall(propReq).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 207) return emptyList()
                resp.body?.string() ?: ""
            }
        } catch (_: Exception) {
            return emptyList()
        }
        if (responseBody.isBlank()) return emptyList()

        val responseBlockRegex = Regex("<(?:[a-zA-Z0-9]+:)?response[^>]*>(.*?)</(?:[a-zA-Z0-9]+:)?response>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val hrefRegex = Regex("<(?:[a-zA-Z0-9]+:)?href[^>]*>([^<]+)</(?:[a-zA-Z0-9]+:)?href>", RegexOption.IGNORE_CASE)
        val contentLengthRegex = Regex("<(?:[a-zA-Z0-9]+:)?getcontentlength[^>]*>([^<]+)</(?:[a-zA-Z0-9]+:)?getcontentlength>", RegexOption.IGNORE_CASE)
        val isCollectionRegex = Regex("<(?:[a-zA-Z0-9]+:)?collection\\s*/?>", RegexOption.IGNORE_CASE)

        val result = mutableListOf<RecycledBackupInfo>()
        val seen = mutableSetOf<String>()
        for (blockMatch in responseBlockRegex.findAll(responseBody)) {
            val blockContent = blockMatch.groupValues[1]
            if (isCollectionRegex.containsMatchIn(blockContent)) continue
            val rawHref = hrefRegex.find(blockContent)?.groupValues?.getOrNull(1)?.trim() ?: continue
            if (rawHref.isBlank() || rawHref.endsWith("/")) continue

            val decodedHref = try { java.net.URLDecoder.decode(rawHref, "UTF-8") } catch (_: Exception) { rawHref }
            val fileName = decodedHref.substringAfterLast('/')
            val parsed = SqliteBackupHelper.parseRecycledFileName(fileName) ?: continue
            val fullUrl = resolveRemoteFullUrl(rawServerUrl, recycleUrl, rawHref)
            if (seen.add(fullUrl)) {
                val size = contentLengthRegex.find(blockContent)?.groupValues?.getOrNull(1)?.trim()?.toLongOrNull() ?: 0L
                result.add(
                    RecycledBackupInfo(
                        originalName = parsed.second,
                        recycledName = fileName,
                        recycledAtMillis = parsed.first,
                        sizeBytes = size,
                        isRemote = true,
                        remoteUrl = fullUrl
                    )
                )
            }
        }
        return result.sortedByDescending { it.recycledAtMillis }
    }

    suspend fun listRecycledRemoteBackups(context: Context): Result<List<RecycledBackupInfo>> = withContext(Dispatchers.IO) {
        if (!isWebDavEnabled(context)) return@withContext Result.success(emptyList())
        val rawServerUrl = getServerUrl(context).trim()
        if (rawServerUrl.isBlank()) return@withContext Result.success(emptyList())
        val auth = Credentials.basic(getUsername(context).trim(), getPassword(context).trim(), java.nio.charset.StandardCharsets.UTF_8)
        val recycleFolder = buildRecycleFolderPath(getRemoteFolder(context))
        try {
            Result.success(listRecycledRemoteBackupsInternal(rawServerUrl, recycleFolder, auth))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreRecycledRemoteBackup(context: Context, info: RecycledBackupInfo): Result<String> = withContext(Dispatchers.IO) {
        val rawServerUrl = getServerUrl(context).trim()
        val srcUrl = info.remoteUrl ?: return@withContext Result.failure(IllegalArgumentException("Missing remote URL"))
        val folder = getRemoteFolder(context).trim().trim('/')
        val destUrl = buildRemoteFileUrl(rawServerUrl, folder, info.originalName)
        val auth = Credentials.basic(getUsername(context).trim(), getPassword(context).trim(), java.nio.charset.StandardCharsets.UTF_8)
        return@withContext if (moveRemoteFile(srcUrl, destUrl, auth)) {
            Result.success("Restored ${info.originalName} on WebDAV")
        } else {
            Result.failure(Exception("Server refused MOVE to restore backup"))
        }
    }

    suspend fun deleteRecycledRemoteBackupPermanently(context: Context, info: RecycledBackupInfo): Result<Unit> = withContext(Dispatchers.IO) {
        val srcUrl = info.remoteUrl ?: return@withContext Result.failure(IllegalArgumentException("Missing remote URL"))
        val auth = Credentials.basic(getUsername(context).trim(), getPassword(context).trim(), java.nio.charset.StandardCharsets.UTF_8)
        return@withContext try {
            val cleanUrl = srcUrl.replace("([^:])//+".toRegex(), "$1/")
            val delReq = Request.Builder()
                .url(cleanUrl)
                .header("Authorization", auth)
                .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
                .delete()
                .build()
            client.newCall(delReq).execute().use { resp ->
                if (resp.isSuccessful || resp.code in listOf(200, 202, 204, 404)) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("HTTP ${resp.code} deleting remote backup"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun emptyRemoteBackupRecycleBin(context: Context): Result<Int> = withContext(Dispatchers.IO) {
        val listResult = listRecycledRemoteBackups(context)
        if (listResult.isFailure) return@withContext Result.failure(listResult.exceptionOrNull()!!)
        var deleted = 0
        for (item in listResult.getOrDefault(emptyList())) {
            if (deleteRecycledRemoteBackupPermanently(context, item).isSuccess) {
                deleted++
            }
        }
        Result.success(deleted)
    }

    suspend fun downloadBackup(context: Context, remoteFileName: String, destFile: File): Result<Boolean> = withContext(Dispatchers.IO) {
        val rawServerUrl = getServerUrl(context).trim()
        val username = getUsername(context).trim()
        val password = getPassword(context).trim()
        val folder = getRemoteFolder(context).trim().trim('/')
        val fileUrl = buildRemoteFileUrl(rawServerUrl, folder, remoteFileName)
        val auth = Credentials.basic(username, password, java.nio.charset.StandardCharsets.UTF_8)
        val tempFile = File(context.cacheDir, "dl_${System.currentTimeMillis()}.tmp")

        try {
            val req = Request.Builder()
                .url(fileUrl)
                .header("Authorization", auth)
                .header("User-Agent", "IOU-Debt-Manager/1.0 (Android)")
                .get()
                .build()

            client.newCall(req).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("Download failed HTTP ${response.code}"))
                }
                val body = response.body ?: return@withContext Result.failure(Exception("Empty response body"))
                val expectedLen = response.header("Content-Length")?.trim()?.toLongOrNull()
                var bytesWritten = 0L
                FileOutputStream(tempFile).use { fos ->
                    body.byteStream().use { ins ->
                        bytesWritten = ins.copyTo(fos)
                    }
                }
                if (bytesWritten <= 0L || (expectedLen != null && bytesWritten != expectedLen)) {
                    tempFile.delete()
                    return@withContext Result.failure(Exception("Downloaded file is incomplete ($bytesWritten bytes)"))
                }
                destFile.parentFile?.mkdirs()
                if (destFile.exists()) destFile.delete()
                if (!tempFile.renameTo(destFile)) {
                    tempFile.copyTo(destFile, overwrite = true)
                    tempFile.delete()
                }
                Result.success(true)
            }
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        }
    }
}
