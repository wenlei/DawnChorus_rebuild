package com.dawnchorus.update

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import com.dawnchorus.BuildConfig
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings
import com.dawnchorus.ui.UiStyle
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class ReleaseUpdateInfo(
    val tagName: String,
    val versionClean: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val hasNewerVersion: Boolean
)

object UpdateManager {

    const val ORIGINAL_AUTHOR_GITHUB_URL = "https://github.com/CMP-Studio/DawnChorus"
    const val FORK_GITHUB_URL = "https://github.com/wenlei/DawnChorus_rebuild"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/wenlei/DawnChorus_rebuild/releases/latest"
    private const val AUTO_CHECK_INTERVAL_MS = 4 * 60 * 60 * 1000L // 4 hours throttle for silent launch checks

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var pendingInstallApkFile: File? = null

    @Volatile
    var lastCheckedSummary: String? = null
        private set

    fun currentVersionDisplay(): String =
        "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"

    fun maybeAutoCheckOnLaunch(activity: Activity, onStatusChanged: (() -> Unit)? = null) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        if (!AppSettings.isAutoUpdateEnabled(activity)) return
        val now = System.currentTimeMillis()
        val lastCheck = AppSettings.getLastUpdateCheckMillis(activity)
        if (now - lastCheck < AUTO_CHECK_INTERVAL_MS) return

        AppSettings.setLastUpdateCheckMillis(activity, now)
        checkForUpdates(
            activity = activity,
            userInitiated = false,
            onStatusChanged = onStatusChanged
        )
    }

    fun checkForUpdates(
        activity: Activity,
        userInitiated: Boolean,
        onStatusChanged: (() -> Unit)? = null
    ) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        if (userInitiated) {
            lastCheckedSummary = AppStrings.updateChecking(activity)
            onStatusChanged?.invoke()
        }

        executor.execute {
            try {
                val info = fetchLatestRelease()
                AppSettings.setLastUpdateCheckMillis(activity, System.currentTimeMillis())
                mainHandler.post {
                    if (activity.isFinishing || activity.isDestroyed) return@post
                    if (info == null) {
                        lastCheckedSummary = AppStrings.updateUpToDate(activity, BuildConfig.VERSION_NAME)
                        onStatusChanged?.invoke()
                        if (userInitiated) {
                            Toast.makeText(
                                activity,
                                AppStrings.updateUpToDate(activity, BuildConfig.VERSION_NAME),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        return@post
                    }

                    if (info.hasNewerVersion) {
                        lastCheckedSummary = AppStrings.updateFoundNew(activity, info.versionClean)
                        onStatusChanged?.invoke()
                        showUpdateAvailableDialog(activity, info)
                    } else {
                        lastCheckedSummary = AppStrings.updateUpToDate(activity, BuildConfig.VERSION_NAME)
                        onStatusChanged?.invoke()
                        if (userInitiated) {
                            Toast.makeText(
                                activity,
                                AppStrings.updateUpToDate(activity, BuildConfig.VERSION_NAME),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } catch (e: Exception) {
                mainHandler.post {
                    if (activity.isFinishing || activity.isDestroyed) return@post
                    lastCheckedSummary = AppStrings.updateCheckFailedShort(activity)
                    onStatusChanged?.invoke()
                    if (userInitiated) {
                        Toast.makeText(
                            activity,
                            AppStrings.updateCheckFailed(activity, e.message ?: "Network error"),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private fun fetchLatestRelease(): ReleaseUpdateInfo? {
        val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "DawnChorus-Android/${BuildConfig.VERSION_NAME}")
        }
        val code = conn.responseCode
        if (code == 404) {
            conn.disconnect()
            return null
        }
        if (code !in 200..299) {
            conn.disconnect()
            throw RuntimeException("HTTP $code")
        }

        val bodyText = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        conn.disconnect()

        val json = JSONObject(bodyText)
        val tagName = json.optString("tag_name", "").trim()
        if (tagName.isEmpty()) return null

        val cleanRemote = tagName.removePrefix("v").removePrefix("V").trim()
        val title = json.optString("name", tagName).ifBlank { tagName }
        val notes = json.optString("body", "").trim()
        val htmlUrl = json.optString("html_url", FORK_GITHUB_URL)

        var apkUrl: String? = null
        var apkSize = 0L
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "")
                if (assetName.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }

        val isNewer = compareVersions(cleanRemote, BuildConfig.VERSION_NAME) > 0
        return ReleaseUpdateInfo(
            tagName = tagName,
            versionClean = cleanRemote,
            title = title,
            notes = notes,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            hasNewerVersion = isNewer
        )
    }

    fun compareVersions(remoteVer: String, localVer: String): Int {
        val rParts = remoteVer.split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }
        val lParts = localVer.split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val lv = lParts.getOrElse(i) { 0 }
            if (rv != lv) return rv.compareTo(lv)
        }
        return 0
    }

    private fun showUpdateAvailableDialog(activity: Activity, info: ReleaseUpdateInfo) {
        val zh = AppSettings.isChinese(activity)
        val msgBuilder = StringBuilder()
        msgBuilder.append(
            if (zh) "最新版本：v${info.versionClean}（当前：v${BuildConfig.VERSION_NAME}）"
            else "Latest version: v${info.versionClean} (Current: v${BuildConfig.VERSION_NAME})"
        )
        if (info.apkSizeBytes > 0) {
            val mb = String.format("%.1f MB", info.apkSizeBytes / (1024.0 * 1024.0))
            msgBuilder.append(if (zh) "\n安装包大小：$mb" else "\nPackage size: $mb")
        }
        if (info.notes.isNotBlank()) {
            msgBuilder.append("\n\n").append(info.notes.take(500))
        }

        val builder = AlertDialog.Builder(activity)
            .setTitle(AppStrings.updateDialogTitle(activity, info.versionClean))
            .setMessage(msgBuilder.toString())
            .setNegativeButton(AppStrings.updateLater(activity), null)
            .setNeutralButton(AppStrings.updateViewGithub(activity)) { _, _ ->
                runCatching {
                    activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.htmlUrl)))
                }
            }

        if (info.apkDownloadUrl != null) {
            builder.setPositiveButton(AppStrings.updateDownloadInstall(activity)) { _, _ ->
                downloadAndInstallApk(activity, info)
            }
        } else {
            builder.setPositiveButton(AppStrings.updateViewGithub(activity)) { _, _ ->
                runCatching {
                    activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.htmlUrl)))
                }
            }
        }
        builder.show()
    }

    private fun downloadAndInstallApk(activity: Activity, info: ReleaseUpdateInfo) {
        val downloadUrl = info.apkDownloadUrl ?: return
        val cancelled = AtomicBoolean(false)

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val pad = UiStyle.dp(activity, 22f)
            setPadding(pad, UiStyle.dp(activity, 18f), pad, UiStyle.dp(activity, 10f))
        }
        val progressBar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            isIndeterminate = false
        }
        val progressText = TextView(activity).apply {
            typeface = UiStyle.serifLight(activity)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 14.5f
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, UiStyle.dp(activity, 10f), 0, 0)
            text = "0%"
        }
        container.addView(progressBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        container.addView(progressText, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val progressDialog = AlertDialog.Builder(activity)
            .setTitle(AppStrings.updateDownloadingTitle(activity, info.versionClean))
            .setView(container)
            .setCancelable(false)
            .setNegativeButton(AppStrings.cancel(activity)) { d, _ ->
                cancelled.set(true)
                d.dismiss()
            }
            .create()
        progressDialog.show()

        executor.execute {
            val updatesDir = File(activity.cacheDir, "updates").apply { mkdirs() }
            // Clean up old cached APKs
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }
            val outFile = File(updatesDir, "DawnChorus-${info.tagName}.apk")

            try {
                var currentUrl = downloadUrl
                var redirects = 0
                var conn: HttpURLConnection
                while (true) {
                    conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = true
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        setRequestProperty("User-Agent", "DawnChorus-Android/${BuildConfig.VERSION_NAME}")
                    }
                    val status = conn.responseCode
                    if (status in 301..308) {
                        val loc = conn.getHeaderField("Location")
                        conn.disconnect()
                        if (loc.isNullOrBlank() || ++redirects > 6) {
                            throw RuntimeException("Too many redirects")
                        }
                        currentUrl = loc
                    } else if (status in 200..299) {
                        break
                    } else {
                        conn.disconnect()
                        throw RuntimeException("HTTP $status")
                    }
                }

                val totalBytes = conn.contentLengthLong.takeIf { it > 0 } ?: info.apkSizeBytes
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastUiUpdate = 0L
                        while (true) {
                            if (cancelled.get()) {
                                conn.disconnect()
                                runCatching { outFile.delete() }
                                return@execute
                            }
                            val read = input.read(buf)
                            if (read == -1) break
                            output.write(buf, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastUiUpdate > 120L) {
                                lastUiUpdate = now
                                val pct = if (totalBytes > 0) ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100) else -1
                                val dlMb = String.format("%.1f", downloaded / (1024.0 * 1024.0))
                                val totMb = if (totalBytes > 0) String.format("%.1f MB", totalBytes / (1024.0 * 1024.0)) else ""
                                mainHandler.post {
                                    if (pct >= 0) {
                                        progressBar.isIndeterminate = false
                                        progressBar.progress = pct
                                        progressText.text = "$pct% ($dlMb / $totMb)"
                                    } else {
                                        progressBar.isIndeterminate = true
                                        progressText.text = "$dlMb MB"
                                    }
                                }
                            }
                        }
                        output.flush()
                    }
                }
                conn.disconnect()

                if (cancelled.get()) {
                    runCatching { outFile.delete() }
                    return@execute
                }

                mainHandler.post {
                    runCatching { progressDialog.dismiss() }
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        promptInstallApk(activity, outFile)
                    }
                }
            } catch (e: Exception) {
                runCatching { outFile.delete() }
                mainHandler.post {
                    runCatching { progressDialog.dismiss() }
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        Toast.makeText(
                            activity,
                            AppStrings.updateDownloadFailed(activity, e.message ?: "Error"),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    fun promptInstallApk(activity: Activity, apkFile: File) {
        if (!apkFile.exists()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.packageManager.canRequestPackageInstalls()) {
            pendingInstallApkFile = apkFile
            AlertDialog.Builder(activity)
                .setTitle(AppStrings.installPermTitle(activity))
                .setMessage(AppStrings.installPermMessage(activity))
                .setNegativeButton(AppStrings.cancel(activity)) { _, _ ->
                    pendingInstallApkFile = null
                }
                .setPositiveButton(AppStrings.permConfigure(activity)) { _, _ ->
                    val intent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${activity.packageName}")
                    )
                    runCatching { activity.startActivity(intent) }
                }
                .show()
            return
        }

        pendingInstallApkFile = null
        val apkUri = FileProvider.getUriForFile(
            activity,
            "${activity.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { activity.startActivity(installIntent) }
    }

    fun resumePendingInstallIfPermitted(activity: Activity) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        val pending = pendingInstallApkFile ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity.packageManager.canRequestPackageInstalls()) {
            promptInstallApk(activity, pending)
        }
    }
}
