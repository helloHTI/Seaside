package com.seaside.showcase.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * App 内更新。
 *
 * 更新源有三种写法，填进「更新源」一个框就行：
 *  1. `owner/repo` 或 `https://github.com/owner/repo`：直接读最新 Release，
 *     版本号取 tag、更新说明取 Release 正文、APK 取 assets 里第一个 .apk。
 *     Release 正文里写一行 `[force]` 即强制更新，写 `[min=21]` 表示
 *     低于 versionCode 21 的必须更新。
 *  2. 一个 update.json 的直链（GitHub raw / Gitee / 自建都行）。
 *  3. 本机 APK：完全离线，调试用。
 *
 * 下载走 cache/update，交给 FileProvider + 系统安装器；未授权「安装未知应用」时
 * 由界面跳设置页，不静默失败。
 */
data class UpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val url: String,
    val notes: List<String>,
    val force: Boolean = false,
    val minVersionCode: Long = 0L,
    val sizeBytes: Long = 0L,
    val sha256: String = ""
)

enum class UpdateError(val code: String) {
    NO_SOURCE("no_source"),
    NETWORK("network"),
    NOT_FOUND("not_found"),
    PARSE("parse"),
    NO_APK("no_apk")
}

class UpdateException(val kind: UpdateError) : Exception(kind.code)

object Updater {

    fun currentVersion(context: Context): Pair<Long, String> {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val code = if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
        return code to (info.versionName ?: "")
    }

    /** 远端版本是否比本机新：优先比 versionCode，缺了再比语义化版本名。 */
    fun isNewer(currentCode: Long, currentName: String, remote: UpdateInfo): Boolean {
        if (remote.versionCode > 0) return remote.versionCode > currentCode
        val a = parseVersion(currentName)
        val b = parseVersion(remote.versionName)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (y != x) return y > x
        }
        return false
    }

    private fun parseVersion(v: String): List<Int> =
        Regex("\\d+").findAll(v).map { it.value.toIntOrNull() ?: 0 }.toList()

    private fun String.githubRepo(): String? {
        val trimmed = trim()
        if (trimmed.isEmpty()) return null
        Regex("^(?:https?://)?(?:www\\.)?github\\.com/([^/]+)/([^/\\s]+?)(?:\\.git|/.*)?$")
            .find(trimmed)?.let { return "${it.groupValues[1]}/${it.groupValues[2]}" }
        Regex("^([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)$").find(trimmed)?.let {
            return "${it.groupValues[1]}/${it.groupValues[2]}"
        }
        return null
    }

    /** 读远端清单。source 支持 owner/repo、github 链接、update.json 直链。 */
    suspend fun fetch(source: String): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = source.trim()
            if (trimmed.isEmpty()) throw UpdateException(UpdateError.NO_SOURCE)
            val repo = trimmed.githubRepo()
            if (repo != null) {
                parseGithubRelease(getJson("https://api.github.com/repos/$repo/releases/latest"))
            } else {
                parseManifest(getJson(trimmed))
            }
        }
    }

    private fun getJson(url: String): JSONObject {
        val conn = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 12000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json, application/json")
                setRequestProperty("User-Agent", "Seaside-Updater")
            }
        } catch (e: Exception) {
            throw UpdateException(UpdateError.NETWORK)
        }
        try {
            val code = conn.responseCode
            if (code == 404) throw UpdateException(UpdateError.NOT_FOUND)
            if (code !in 200..299) throw UpdateException(UpdateError.NETWORK)
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            return JSONObject(text)
        } catch (e: UpdateException) {
            throw e
        } catch (e: Exception) {
            throw UpdateException(UpdateError.PARSE)
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    /** update.json：字段见 update.example.json；notes 允许字符串或字符串数组。 */
    private fun parseManifest(json: JSONObject): UpdateInfo {
        val notes = when (val raw = json.opt("notes")) {
            is JSONArray -> (0 until raw.length()).map { raw.optString(it) }.filter { it.isNotBlank() }
            is String -> raw.lines().map { it.trim() }.filter { it.isNotBlank() }
            else -> emptyList()
        }
        val info = UpdateInfo(
            versionCode = json.optLong("versionCode", 0L),
            versionName = json.optString("versionName", ""),
            url = json.optString("url", ""),
            notes = notes,
            force = json.optBoolean("force", false),
            minVersionCode = json.optLong("minVersionCode", 0L),
            sizeBytes = json.optLong("size", 0L),
            sha256 = json.optString("sha256", "")
        )
        if (info.url.isBlank()) throw UpdateException(UpdateError.NO_APK)
        return info
    }

    /** GitHub Release：tag 当版本号，正文当更新说明，assets 里第一个 .apk 当下载地址。 */
    private fun parseGithubRelease(json: JSONObject): UpdateInfo {
        val tag = json.optString("tag_name", "")
        val body = json.optString("body", "")
        val assets = json.optJSONArray("assets") ?: JSONArray()
        var apkUrl = ""
        var size = 0L
        for (i in 0 until assets.length()) {
            val a = assets.optJSONObject(i) ?: continue
            val name = a.optString("name", "")
            if (name.endsWith(".apk", true)) {
                apkUrl = a.optString("browser_download_url", "")
                size = a.optLong("size", 0L)
                break
            }
        }
        if (apkUrl.isBlank()) throw UpdateException(UpdateError.NO_APK)
        val force = Regex("(?im)^\\s*\\[force\\]\\s*$").containsMatchIn(body)
        val minCode = Regex("\\[min=(\\d+)]").find(body)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val notes = body.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("[force]") }
            .map { it.removePrefix("- ").removePrefix("* ") }
        return UpdateInfo(
            versionCode = Regex("\\d+").find(tag)?.value?.toLongOrNull() ?: 0L,
            versionName = tag.removePrefix("v").removePrefix("V"),
            url = apkUrl,
            notes = notes,
            force = force,
            minVersionCode = minCode,
            sizeBytes = size
        )
    }

    /** 下载 APK，带进度回调（0…100，取不到 Content-Length 时一直给 -1）。 */
    suspend fun download(
        context: Context,
        apkUrl: String,
        onProgress: (Int) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (apkUrl.isBlank()) throw UpdateException(UpdateError.NO_APK)
            val dir = File(context.cacheDir, "update").apply { mkdirs() }
            val target = File(dir, "seaside-update.apk")
            if (target.exists()) target.delete()
            val conn = try {
                (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000
                    readTimeout = 30000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Seaside-Updater")
                }
            } catch (e: Exception) {
                throw UpdateException(UpdateError.NETWORK)
            }
            try {
                if (conn.responseCode !in 200..299) throw UpdateException(UpdateError.NETWORK)
                val total = conn.contentLengthLong
                var read = 0L
                conn.inputStream.use { input ->
                    target.outputStream().use { output ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            read += n
                            if (total > 0) onProgress(((read * 100) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
                if (read == 0L) throw UpdateException(UpdateError.NETWORK)
                onProgress(100)
            } finally {
                runCatching { conn.disconnect() }
            }
            target
        }
    }

    fun sha256(file: File): String = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrDefault("")

    /** 把用户挑的 content:// 复制到 cache，返回真实文件。 */
    suspend fun copyPicked(context: Context, uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "update").apply { mkdirs() }
            val target = File(dir, "picked.apk")
            if (target.exists()) target.delete()
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: error("cannot open picked file")
            target
        }
    }

    fun canInstall(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /** 拉起系统安装器；返回 false 表示需要先给「未知来源」授权。 */
    fun install(context: Context, apk: File): Boolean {
        if (!canInstall(context)) {
            openInstallPermission(context)
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }
}
