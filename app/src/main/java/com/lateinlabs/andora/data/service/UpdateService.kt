package com.lateinlabs.andora.data.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseAsset(
    val name: String,
    val size: Long,
    val apiUrl: String,
    val browserDownloadUrl: String
)

data class GitHubRelease(
    val tagName: String,
    val version: String,
    val name: String,
    val body: String,
    val publishedAt: String?,
    val isPrerelease: Boolean,
    val assets: List<GitHubReleaseAsset>
)

data class UpdateCheckResult(
    val authenticated: Boolean = true,
    val error: String? = null,
    val infoMessage: String? = null,
    val hasUpdate: Boolean = false,
    val usedFallbackList: Boolean = false,
    val latest: GitHubRelease? = null
)

enum class DiagnosticStatus { OK, WARN, ERROR }

data class PatDiagnosticStep(
    val label: String,
    val status: DiagnosticStatus,
    val detail: String
)

data class PatDiagnosticsReport(
    val steps: List<PatDiagnosticStep>,
    val summary: String
)

/**
 * GitHub auto-updater for `Grinsefein/andora`.
 *
 * Fixes the fine-grained PAT HTTP 404 failures by:
 * 1. Sending `X-GitHub-Api-Version: 2022-11-28` and sanitizing pasted tokens.
 * 2. Checking `/releases/latest`, then falling back to `/releases?per_page=10`
 *    (supporting prereleases and repos without a marked "Latest" release) and
 *    `/tags?per_page=5` so the user gets an exact explanation instead of a blind 404.
 * 3. Providing a 3-step PAT diagnostics probe (`/user` -> `/repos/...` -> `/releases`).
 * 4. Handling HTTP 301/302/303/307/308 redirects manually when downloading release
 *    APKs so the `Authorization: Bearer` header is never forwarded to external CDN hosts.
 */
object UpdateService {
    const val REPO = "Grinsefein/andora"
    private const val API_BASE = "https://api.github.com"
    private const val API_VERSION = "2022-11-28"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 25_000
    private const val MAX_REDIRECTS = 5

    private val json = Json { ignoreUnknownKeys = true }

    fun sanitizeToken(raw: String): String =
        raw.replace(Regex("\\s+"), "").trim()

    fun stripV(tag: String): String =
        tag.trim().removePrefix("v").removePrefix("V")

    fun compareVersions(a: String, b: String): Int {
        val va = parseSemver(a)
        val vb = parseSemver(b)
        for (i in 0 until 3) {
            if (va[i] != vb[i]) return va[i].compareTo(vb[i])
        }
        return 0
    }

    private fun parseSemver(version: String): IntArray {
        val core = stripV(version).substringBefore('-').substringBefore('+')
        val parts = core.split('.')
        return IntArray(3) { i -> parts.getOrNull(i)?.toIntOrNull() ?: 0 }
    }

    fun installedVersion(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.0.0"
    }.getOrDefault("0.0.0")

    fun pickAssetForDevice(assets: List<GitHubReleaseAsset>): GitHubReleaseAsset? {
        val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (apks.isEmpty()) return null
        val abis = Build.SUPPORTED_ABIS.orEmpty()
        for (abi in abis) {
            apks.firstOrNull { it.name.contains(abi, ignoreCase = true) }?.let { return it }
        }
        apks.firstOrNull {
            val n = it.name.lowercase()
            n == "app-release.apk" || n == "app.apk" || n.contains("universal")
        }?.let { return it }
        return apks.firstOrNull()
    }

    private fun openGitHubGet(
        urlStr: String,
        token: String,
        accept: String = "application/vnd.github+json",
        userAgent: String = "Andora-Android"
    ): HttpURLConnection {
        val url = URL(urlStr)
        require(url.protocol == "https") { "Nur HTTPS-Verbindungen erlaubt." }
        return (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = false
            setRequestProperty("Accept", accept)
            setRequestProperty("X-GitHub-Api-Version", API_VERSION)
            setRequestProperty("User-Agent", userAgent)
            if (token.isNotBlank() && url.host.equals("api.github.com", ignoreCase = true)) {
                setRequestProperty("Authorization", "Bearer $token")
            }
        }
    }

    private fun readBody(conn: HttpURLConnection): String = runCatching {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    }.getOrDefault("")

    private fun parseReleaseObject(obj: kotlinx.serialization.json.JsonObject): GitHubRelease {
        val tag = obj["tag_name"]?.jsonPrimitive?.content.orEmpty()
        val assets = obj["assets"]?.jsonArray.orEmpty().mapNotNull { el ->
            runCatching {
                val a = el.jsonObject
                GitHubReleaseAsset(
                    name = a["name"]?.jsonPrimitive?.content.orEmpty(),
                    size = a["size"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L,
                    apiUrl = a["url"]?.jsonPrimitive?.content.orEmpty(),
                    browserDownloadUrl = a["browser_download_url"]?.jsonPrimitive?.content.orEmpty()
                )
            }.getOrNull()
        }
        return GitHubRelease(
            tagName = tag,
            version = stripV(tag),
            name = obj["name"]?.jsonPrimitive?.content.orEmpty().ifBlank { tag },
            body = obj["body"]?.jsonPrimitive?.content.orEmpty(),
            publishedAt = obj["published_at"]?.jsonPrimitive?.content,
            isPrerelease = obj["prerelease"]?.jsonPrimitive?.booleanOrNull ?: false,
            assets = assets
        )
    }

    suspend fun diagnoseToken(context: Context, rawToken: String): PatDiagnosticsReport =
        withContext(Dispatchers.IO) {
            val token = sanitizeToken(rawToken)
            val ua = "Andora/${installedVersion(context)}"
            if (token.isEmpty()) {
                return@withContext PatDiagnosticsReport(
                    steps = listOf(
                        PatDiagnosticStep(
                            label = "Token-Format",
                            status = DiagnosticStatus.ERROR,
                            detail = "Kein Token eingegeben."
                        )
                    ),
                    summary = "Bitte einen Fine-grained GitHub PAT eingeben und erneut testen."
                )
            }

            val steps = mutableListOf<PatDiagnosticStep>()

            // Step 1: Verify token validity via /user
            val userCheck = runCatching {
                val conn = openGitHubGet("$API_BASE/user", token, userAgent = ua)
                val code = conn.responseCode
                val body = readBody(conn)
                conn.disconnect()
                code to body
            }
            val (userCode, userBody) = userCheck.getOrElse {
                steps.add(
                    PatDiagnosticStep(
                        label = "GitHub-Erreichbarkeit",
                        status = DiagnosticStatus.ERROR,
                        detail = "Netzwerkfehler: ${it.message ?: "Unbekannt"}"
                    )
                )
                return@withContext PatDiagnosticsReport(steps, "Keine Verbindung zu api.github.com.")
            }

            when (userCode) {
                200 -> {
                    val login = runCatching {
                        json.parseToJsonElement(userBody).jsonObject["login"]?.jsonPrimitive?.content
                    }.getOrNull() ?: "Unbekannt"
                    steps.add(
                        PatDiagnosticStep(
                            label = "Token gültig",
                            status = DiagnosticStatus.OK,
                            detail = "Angemeldet als @$login"
                        )
                    )
                }
                401 -> {
                    steps.add(
                        PatDiagnosticStep(
                            label = "Token gültig",
                            status = DiagnosticStatus.ERROR,
                            detail = "HTTP 401 — Token ist ungültig oder abgelaufen."
                        )
                    )
                    return@withContext PatDiagnosticsReport(
                        steps,
                        "Erstelle unter github.com → Settings → Developer settings → Fine-grained tokens einen neuen Token."
                    )
                }
                else -> {
                    steps.add(
                        PatDiagnosticStep(
                            label = "Token-Prüfung",
                            status = DiagnosticStatus.WARN,
                            detail = "HTTP $userCode bei /user"
                        )
                    )
                }
            }

            // Step 2: Check repository access
            val repoCheck = runCatching {
                val conn = openGitHubGet("$API_BASE/repos/$REPO", token, userAgent = ua)
                val code = conn.responseCode
                val body = readBody(conn)
                conn.disconnect()
                code to body
            }.getOrNull()

            if (repoCheck == null) {
                steps.add(PatDiagnosticStep("Repository-Zugriff", DiagnosticStatus.ERROR, "Abfrage fehlgeschlagen."))
                return@withContext PatDiagnosticsReport(steps, "Repository konnte nicht geprüft werden.")
            }
            when (repoCheck.first) {
                200 -> {
                    val isPrivate = runCatching {
                        json.parseToJsonElement(repoCheck.second).jsonObject["private"]?.jsonPrimitive?.booleanOrNull
                    }.getOrNull() ?: true
                    steps.add(
                        PatDiagnosticStep(
                            label = "Repository $REPO",
                            status = DiagnosticStatus.OK,
                            detail = if (isPrivate) "Privates Repo erreichbar" else "Öffentliches Repo erreichbar"
                        )
                    )
                }
                404 -> {
                    steps.add(
                        PatDiagnosticStep(
                            label = "Repository $REPO",
                            status = DiagnosticStatus.ERROR,
                            detail = "HTTP 404 — GitHub versteckt private Repos ohne passenden Token-Zugriff."
                        )
                    )
                    return@withContext PatDiagnosticsReport(
                        steps,
                        "Wähle im Fine-grained PAT unter „Repository access“ explizit „$REPO“ aus und aktiviere „Metadata: Read“ sowie „Contents: Read“."
                    )
                }
                403 -> {
                    steps.add(
                        PatDiagnosticStep(
                            label = "Repository $REPO",
                            status = DiagnosticStatus.ERROR,
                            detail = "HTTP 403 — Zugriff verweigert (fehlende Berechtigung oder Rate-Limit)."
                        )
                    )
                    return@withContext PatDiagnosticsReport(
                        steps,
                        "Aktiviere im Fine-grained PAT für $REPO die Berechtigung „Contents: Read“."
                    )
                }
                else -> {
                    steps.add(
                        PatDiagnosticStep(
                            label = "Repository $REPO",
                            status = DiagnosticStatus.WARN,
                            detail = "HTTP ${repoCheck.first}"
                        )
                    )
                }
            }

            // Step 3: Check releases endpoint directly
            val relCheck = runCatching {
                val conn = openGitHubGet("$API_BASE/repos/$REPO/releases?per_page=10", token, userAgent = ua)
                val code = conn.responseCode
                val body = readBody(conn)
                conn.disconnect()
                code to body
            }.getOrNull()

            if (relCheck == null) {
                steps.add(PatDiagnosticStep("Releases-Zugriff", DiagnosticStatus.ERROR, "Abfrage fehlgeschlagen."))
                return@withContext PatDiagnosticsReport(steps, "Releases konnten nicht geladen werden.")
            }

            val summary = when (relCheck.first) {
                200 -> {
                    val list = runCatching {
                        json.parseToJsonElement(relCheck.second).jsonArray
                    }.getOrNull().orEmpty()
                    val nonDraft = list.filter {
                        it.jsonObject["draft"]?.jsonPrimitive?.booleanOrNull != true
                    }
                    if (nonDraft.isEmpty()) {
                        steps.add(
                            PatDiagnosticStep(
                                label = "Releases-Zugriff",
                                status = DiagnosticStatus.WARN,
                                detail = "Zugriff OK, aber noch kein veröffentlichtes Release vorhanden."
                            )
                        )
                        "Token funktioniert! Es wurde in $REPO jedoch noch kein Release veröffentlicht (darum liefert /releases/latest HTTP 404)."
                    } else {
                        val newest = nonDraft.first().jsonObject
                        val tag = newest["tag_name"]?.jsonPrimitive?.content.orEmpty()
                        val pre = newest["prerelease"]?.jsonPrimitive?.booleanOrNull == true
                        val assetCount = newest["assets"]?.jsonArray?.size ?: 0
                        steps.add(
                            PatDiagnosticStep(
                                label = "Releases-Zugriff",
                                status = DiagnosticStatus.OK,
                                detail = "${nonDraft.size} Release(s) gefunden · Neuestes: $tag" +
                                    (if (pre) " (Prerelease)" else "") + " · $assetCount Asset(s)"
                            )
                        )
                        "Alles bereit! Neuestes Release $tag wurde erkannt."
                    }
                }
                403, 404 -> {
                    steps.add(
                        PatDiagnosticStep(
                            label = "Releases-Zugriff",
                            status = DiagnosticStatus.ERROR,
                            detail = "HTTP ${relCheck.first} — Berechtigung „Contents: Read“ fehlt vermutlich."
                        )
                    )
                    "Setze im Fine-grained PAT unter Repository permissions → „Contents“ auf „Read-only“ und speichere den Token."
                }
                else -> {
                    steps.add(
                        PatDiagnosticStep(
                            label = "Releases-Zugriff",
                            status = DiagnosticStatus.ERROR,
                            detail = "HTTP ${relCheck.first}"
                        )
                    )
                    "Unerwartete Antwort von GitHub (HTTP ${relCheck.first})."
                }
            }

            PatDiagnosticsReport(steps = steps, summary = summary)
        }

    suspend fun checkForUpdate(context: Context, rawToken: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            val token = sanitizeToken(rawToken)
            if (token.isEmpty()) {
                return@withContext UpdateCheckResult(authenticated = false)
            }
            val installed = installedVersion(context)
            val ua = "Andora/$installed"

            // 1. Try /releases/latest
            val latestAttempt = runCatching {
                val conn = openGitHubGet("$API_BASE/repos/$REPO/releases/latest", token, userAgent = ua)
                val code = conn.responseCode
                val body = readBody(conn)
                conn.disconnect()
                code to body
            }.getOrElse {
                return@withContext UpdateCheckResult(error = "Prüfung fehlgeschlagen: ${it.message}")
            }

            if (latestAttempt.first == 200) {
                val release = runCatching {
                    parseReleaseObject(json.parseToJsonElement(latestAttempt.second).jsonObject)
                }.getOrNull()
                if (release != null) {
                    return@withContext UpdateCheckResult(
                        latest = release,
                        hasUpdate = compareVersions(release.version, installed) > 0
                    )
                }
            }

            if (latestAttempt.first == 401) {
                return@withContext UpdateCheckResult(
                    error = "Token ungültig oder abgelaufen (HTTP 401). Tippe auf „Token testen“ für Details."
                )
            }

            if (latestAttempt.first == 403) {
                return@withContext UpdateCheckResult(
                    error = "Zugriff verweigert (HTTP 403). Fine-grained PAT benötigt „Contents: Read“ für $REPO."
                )
            }

            // 2. Fallback to /releases?per_page=10 (catches prereleases & missing "latest" flag!)
            val listAttempt = runCatching {
                val conn = openGitHubGet("$API_BASE/repos/$REPO/releases?per_page=10", token, userAgent = ua)
                val code = conn.responseCode
                val body = readBody(conn)
                conn.disconnect()
                code to body
            }.getOrNull()

            if (listAttempt != null && listAttempt.first == 200) {
                val releases = runCatching {
                    json.parseToJsonElement(listAttempt.second).jsonArray
                        .map { it.jsonObject }
                        .filter { it["draft"]?.jsonPrimitive?.booleanOrNull != true }
                        .map { parseReleaseObject(it) }
                }.getOrDefault(emptyList())

                if (releases.isNotEmpty()) {
                    val chosen = releases.maxWithOrNull { a, b -> compareVersions(a.version, b.version) }
                        ?: releases.first()
                    return@withContext UpdateCheckResult(
                        latest = chosen,
                        hasUpdate = compareVersions(chosen.version, installed) > 0,
                        usedFallbackList = true,
                        infoMessage = if (chosen.isPrerelease) {
                            "Hinweis: Nur als Vorabversion (Prerelease) veröffentlicht."
                        } else null
                    )
                }

                // Repo accessible, releases endpoint returned 200, but 0 published releases!
                val tagsCount = runCatching {
                    val tc = openGitHubGet("$API_BASE/repos/$REPO/tags?per_page=5", token, userAgent = ua)
                    val tCode = tc.responseCode
                    val tBody = readBody(tc)
                    tc.disconnect()
                    if (tCode == 200) json.parseToJsonElement(tBody).jsonArray.size else 0
                }.getOrDefault(0)

                val msg = if (tagsCount > 0) {
                    "Verbindung zu $REPO erfolgreich, aber es gibt noch kein veröffentlichtes GitHub-Release (nur $tagsCount Git-Tag(s)). Erstelle ein Release mit APK-Asset."
                } else {
                    "Verbindung zu $REPO erfolgreich, aber es wurde noch kein GitHub-Release veröffentlicht."
                }
                return@withContext UpdateCheckResult(error = msg)
            }

            // 3. Explain HTTP 404 clearly
            if (latestAttempt.first == 404) {
                return@withContext UpdateCheckResult(
                    error = "HTTP 404 für $REPO. Bei privaten Repos tritt das auf, wenn der Fine-grained PAT keinen Zugriff auf das Repo hat oder „Contents: Read“ fehlt. Tippe auf „Token testen“ für die Diagnose."
                )
            }

            UpdateCheckResult(error = "GitHub antwortete mit HTTP ${latestAttempt.first}.")
        }

    /**
     * Downloads the ABI-matching APK into `cacheDir/updates/andora_update.apk`.
     * Strips `Authorization` before following cross-host redirects to GitHub's CDN.
     */
    suspend fun downloadApk(
        context: Context,
        rawToken: String,
        release: GitHubRelease,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val token = sanitizeToken(rawToken)
            val asset = pickAssetForDevice(release.assets)
                ?: error("Kein passendes APK-Asset im Release ${release.tagName} gefunden.")

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updatesDir, "andora_update.apk")
            val tempFile = File(updatesDir, "andora_update.apk.part")
            val ua = "Andora/${installedVersion(context)}"

            var currentUrl = asset.apiUrl.ifBlank { asset.browserDownloadUrl }
            var conn: HttpURLConnection? = null
            var redirects = 0
            try {
                while (true) {
                    val useToken = URL(currentUrl).host.equals("api.github.com", ignoreCase = true)
                    conn = openGitHubGet(
                        urlStr = currentUrl,
                        token = if (useToken) token else "",
                        accept = if (useToken) "application/octet-stream" else "*/*",
                        userAgent = ua
                    )
                    val code = conn.responseCode
                    if (code in setOf(301, 302, 303, 307, 308)) {
                        val loc = conn.getHeaderField("Location")
                            ?: error("Weiterleitung ohne Ziel-URL (HTTP $code).")
                        conn.disconnect()
                        conn = null
                        val nextUrl = URL(URL(currentUrl), loc)
                        require(nextUrl.protocol == "https") { "Unsichere Weiterleitung blockiert." }
                        currentUrl = nextUrl.toString()
                        redirects++
                        if (redirects > MAX_REDIRECTS) {
                            error("Zu viele Weiterleitungen beim Download.")
                        }
                        continue
                    }
                    if (code != 200) {
                        error("APK-Download fehlgeschlagen (HTTP $code).")
                    }
                    break
                }

                val totalBytes = conn.contentLengthLong.takeIf { it > 0 } ?: asset.size
                var received = 0L
                var lastEmitMs = 0L
                val buffer = ByteArray(16 * 1024)

                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            received += read
                            val now = System.currentTimeMillis()
                            if (totalBytes > 0 && now - lastEmitMs >= 80L) {
                                lastEmitMs = now
                                onProgress((received.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f))
                            }
                        }
                        output.flush()
                    }
                }

                // Verify non-empty ZIP/APK magic bytes ("PK")
                require(tempFile.length() > 1024L) { "Heruntergeladene Datei ist unvollständig." }
                val magic = ByteArray(2)
                tempFile.inputStream().use { it.read(magic) }
                require(magic[0] == 'P'.code.toByte() && magic[1] == 'K'.code.toByte()) {
                    "Heruntergeladene Datei ist keine gültige APK-Datei."
                }

                if (targetFile.exists()) targetFile.delete()
                check(tempFile.renameTo(targetFile)) { "APK konnte nicht gespeichert werden." }
                onProgress(1f)
                targetFile
            } finally {
                conn?.disconnect()
                if (tempFile.exists()) tempFile.delete()
            }
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean = runCatching {
        context.packageManager.canRequestPackageInstalls()
    }.getOrDefault(false)

    fun openUnknownAppSources(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun installApk(context: Context, file: File): Result<Unit> = runCatching {
        val updatesDir = File(context.cacheDir, "updates").canonicalPath + File.separator
        require(file.canonicalPath.startsWith(updatesDir)) { "Ungültiger APK-Pfad." }
        require(file.exists() && file.length() > 1024L) { "APK-Datei nicht gefunden." }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openReleaseInBrowser(context: Context, urlString: String): Boolean {
        val parsed = runCatching { Uri.parse(urlString) }.getOrNull() ?: return false
        if (parsed.scheme != "https") return false
        val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
