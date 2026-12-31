package com.dawnchorus.update

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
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
import java.io.FileInputStream
import java.io.FileOutputStream
import java.lang.ref.WeakReference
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

    const val ACTION_INSTALL_STATUS = "com.dawnchorus.action.UPDATE_INSTALL_STATUS"
    const val ORIGINAL_AUTHOR_GITHUB_URL = "https://github.com/CMP-Studio/DawnChorus"
    const val FORK_GITHUB_URL = "https://github.com/wenlei/DawnChorus_rebuild"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/wenlei/DawnChorus_rebuild/releases/latest"
    private const val AUTO_CHECK_INTERVAL_MS = 4 * 60 * 60 * 1000L // 4 hours throttle for silent launch checks

    private const val PREFS_UPDATE = "dawnchorus_updater_prefs"
    private const val KEY_PENDING_APK_PATH = "pending_apk_path"
    private const val KEY_LAST_APK_URL = "last_apk_download_url"

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var lastActiveActivityRef: WeakReference<Activity>? = null

    @Volatile
    var lastCheckedSummary: String? = null
        private set

    fun currentVersionDisplay(): String =
        "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"

    fun clearPendingUpdatePrefs(context: Context) {
        context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PENDING_APK_PATH)
            .apply()
    }

    private fun savePendingApkPath(context: Context, path: String?) {
        context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
            .edit()
            .apply {
                if (path.isNullOrBlank()) remove(KEY_PENDING_APK_PATH)
                else putString(KEY_PENDING_APK_PATH, path)
            }
            .apply()
    }

    private fun getSavedPendingApkFile(context: Context): File? {
        val path = context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
            .getString(KEY_PENDING_APK_PATH, null)
            ?.takeIf { it.isNotBlank() } ?: return null
        return File(path).takeIf { it.exists() && it.length() > 1_000_000L }
    }

    private fun saveLastApkUrl(context: Context, url: String?) {
        if (url.isNullOrBlank()) return
        context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_APK_URL, url)
            .apply()
    }

    private fun getLastApkUrl(context: Context): String =
        context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
            .getString(KEY_LAST_APK_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: "$FORK_GITHUB_URL/releases/latest"

    fun maybeAutoCheckOnLaunch(activity: Activity, onStatusChanged: (() -> Unit)? = null) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        lastActiveActivityRef = WeakReference(activity)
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
        lastActiveActivityRef = WeakReference(activity)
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
                        saveLastApkUrl(activity, info.apkDownloadUrl ?: info.htmlUrl)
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

        val browserTargetUrl = info.apkDownloadUrl ?: info.htmlUrl
        val neutralLabel = if (zh) "浏览器下载" else "Browser Download"

        val builder = AlertDialog.Builder(activity)
            .setTitle(AppStrings.updateDialogTitle(activity, info.versionClean))
            .setMessage(msgBuilder.toString())
            .setNegativeButton(AppStrings.updateLater(activity), null)
            .setNeutralButton(neutralLabel) { _, _ ->
                runCatching {
                    activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(browserTargetUrl)))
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
        lastActiveActivityRef = WeakReference(activity)
        saveLastApkUrl(activity, downloadUrl)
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
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }
            val tempFile = File(updatesDir, "DawnChorus-${info.tagName}.apk.part")
            val outFile = File(updatesDir, "DawnChorus-${info.tagName}.apk")

            try {
                var currentUrl = downloadUrl
                var redirects = 0
                var conn: HttpURLConnection
                while (true) {
                    conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = true
                        connectTimeout = 15_000
                        readTimeout = 35_000
                        setRequestProperty("Accept-Encoding", "identity")
                        setRequestProperty("User-Agent", "DawnChorus-Android/${BuildConfig.VERSION_NAME}")
                    }
                    val status = conn.responseCode
                    if (status in 301..308) {
                        val loc = conn.getHeaderField("Location")
                        conn.disconnect()
                        if (loc.isNullOrBlank() || ++redirects > 6) {
                            throw RuntimeException("Too many redirects")
                        }
                        currentUrl = URL(URL(currentUrl), loc).toString()
                    } else if (status in 200..299) {
                        break
                    } else {
                        conn.disconnect()
                        throw RuntimeException("HTTP $status")
                    }
                }

                val totalBytes = conn.contentLengthLong.takeIf { it > 0 } ?: info.apkSizeBytes
                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buf = ByteArray(32 * 1024)
                        var downloaded = 0L
                        var lastUiUpdate = 0L
                        while (true) {
                            if (cancelled.get()) {
                                conn.disconnect()
                                runCatching { tempFile.delete() }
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
                        runCatching { output.fd.sync() }
                    }
                }
                conn.disconnect()

                if (cancelled.get()) {
                    runCatching { tempFile.delete() }
                    return@execute
                }

                if (totalBytes > 1_000_000L && tempFile.length() < (totalBytes * 98L) / 100L) {
                    throw RuntimeException("安装包下载不完整 (${tempFile.length() / 1024} KB)")
                }
                if (!tempFile.renameTo(outFile)) {
                    tempFile.copyTo(outFile, overwrite = true)
                    runCatching { tempFile.delete() }
                }
                outFile.setReadable(true, false)

                // Verify APK archive header & packageName before invoking system PackageInstaller!
                val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    activity.packageManager.getPackageArchiveInfo(
                        outFile.absolutePath,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    activity.packageManager.getPackageArchiveInfo(outFile.absolutePath, 0)
                }
                if (archiveInfo == null || archiveInfo.packageName != activity.packageName) {
                    throw RuntimeException("APK 校验失败，请尝试浏览器下载")
                }

                mainHandler.post {
                    runCatching { progressDialog.dismiss() }
                    val targetAct = lastActiveActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
                        ?: activity.takeIf { !it.isFinishing && !it.isDestroyed }
                    if (targetAct != null) {
                        promptInstallApk(targetAct, outFile)
                    } else {
                        savePendingApkPath(activity, outFile.absolutePath)
                    }
                }
            } catch (e: Exception) {
                runCatching { tempFile.delete() }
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
        if (!apkFile.exists() || apkFile.length() <= 0L) return
        lastActiveActivityRef = WeakReference(activity)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.packageManager.canRequestPackageInstalls()) {
            // Persist across Activity recreation on Samsung One UI when toggling Unknown Sources!
            savePendingApkPath(activity, apkFile.absolutePath)
            val zh = AppSettings.isChinese(activity)
            val isSamsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
            val msg = if (zh && isSamsung) {
                "${AppStrings.installPermMessage(activity)}\n\n提示：三星手机若开关置灰无法开启，请先前往系统「设置 → 安全与隐私 → 自动拦截程序」将其暂时关闭。"
            } else {
                AppStrings.installPermMessage(activity)
            }
            AlertDialog.Builder(activity)
                .setTitle(AppStrings.installPermTitle(activity))
                .setMessage(msg)
                .setNegativeButton(AppStrings.cancel(activity)) { _, _ ->
                    clearPendingUpdatePrefs(activity)
                }
                .setNeutralButton(if (zh) "浏览器下载" else "Browser Download") { _, _ ->
                    clearPendingUpdatePrefs(activity)
                    openDirectBrowserDownload(activity)
                }
                .setPositiveButton(AppStrings.permConfigure(activity)) { _, _ ->
                    val intent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${activity.packageName}")
                    )
                    runCatching { activity.startActivity(intent) }.onFailure {
                        runCatching {
                            activity.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES))
                        }
                    }
                }
                .show()
            return
        }

        clearPendingUpdatePrefs(activity)
        // Use official PackageInstaller.Session streaming API first (eliminates Samsung One UI FileProvider URI trampoline drops!)
        executor.execute {
            val sessionCommitted = installViaPackageInstallerSession(activity.applicationContext, apkFile)
            if (!sessionCommitted) {
                mainHandler.post {
                    val act = lastActiveActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
                    if (act != null) {
                        installViaHardenedActionView(act, apkFile)
                    }
                }
            }
        }
    }

    private fun installViaPackageInstallerSession(context: Context, apkFile: File): Boolean {
        val packageInstaller = context.packageManager.packageInstaller
        var sessionId = -1
        return try {
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                }
            }
            sessionId = packageInstaller.createSession(params)
            packageInstaller.openSession(sessionId).use { session ->
                FileInputStream(apkFile).use { input ->
                    session.openWrite("dawnchorus_update.apk", 0, apkFile.length()).use { out ->
                        input.copyTo(out, bufferSize = 65_536)
                        session.fsync(out)
                    }
                }
                val callbackIntent = Intent(context, UpdateInstallReceiver::class.java).apply {
                    action = ACTION_INSTALL_STATUS
                    setPackage(context.packageName)
                }
                val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    callbackIntent,
                    piFlags
                )
                session.commit(pendingIntent.intentSender)
            }
            true
        } catch (_: Exception) {
            if (sessionId != -1) {
                runCatching { packageInstaller.abandonSession(sessionId) }
            }
            false
        }
    }

    /**
     * Hardened fallback installer attaching explicit [ClipData] and per-package [Context.grantUriPermission]
     * without `FLAG_ACTIVITY_NEW_TASK` when called from a live [Activity] so Samsung's trampoline retains read access.
     */
    private fun installViaHardenedActionView(activity: Activity, apkFile: File) {
        try {
            val apkUri = FileProvider.getUriForFile(
                activity,
                "${activity.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri("apk", apkUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                putExtra(Intent.EXTRA_INSTALLER_PACKAGE_NAME, activity.packageName)
            }
            val resInfos = activity.packageManager.queryIntentActivities(
                installIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            for (ri in resInfos) {
                val pkg = ri.activityInfo?.packageName ?: continue
                runCatching {
                    activity.grantUriPermission(pkg, apkUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            activity.startActivity(installIntent)
        } catch (e: Exception) {
            showInstallFailureFallbackDialog(
                activity = activity,
                status = PackageInstaller.STATUS_FAILURE,
                detail = e.message.orEmpty()
            )
        }
    }

    fun onSessionInstallFailed(context: Context, status: Int, detail: String) {
        mainHandler.post {
            val act = lastActiveActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
            if (act != null) {
                showInstallFailureFallbackDialog(act, status, detail)
            } else {
                val zh = AppSettings.isChinese(context)
                val msg = if (zh) "更新被系统拦截（代码 $status），可在设置中点击检查更新并选择“浏览器下载”覆盖安装。"
                else "Update blocked by system (code $status). Try Browser Download in Settings."
                Toast.makeText(context.applicationContext, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showInstallFailureFallbackDialog(activity: Activity, status: Int, detail: String) {
        val zh = AppSettings.isChinese(activity)
        val isSamsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
        val title = if (zh) "系统未能完成覆盖更新" else "System Blocked App Update"
        val reason = when (status) {
            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                if (zh) "手机上已安装的旧版本签名与当前正式版不一致（例如早期测试包或同名应用）。请先卸载旧版，再通过浏览器下载新版安装。"
                else "The currently installed version was signed with a different certificate. Please uninstall the existing app first, then install the new APK."
            }
            PackageInstaller.STATUS_FAILURE_BLOCKED -> {
                if (zh) "系统安全策略拦截了应用内自更新。${if (isSamsung) "三星手机请前往「设置 → 安全与隐私 → 自动拦截程序 (Auto Blocker)」将其关闭，或直接点击下方“浏览器下载”通过系统文件安装。" else "请点击下方“浏览器下载”通过系统浏览器直接安装。"}"
                else "System security blocked in-app update.${if (isSamsung) " On Samsung One UI, disable Settings -> Security and Privacy -> Auto Blocker, or use Browser Download below." else " Please use Browser Download below."}"
            }
            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                if (zh) "手机剩余存储空间不足，请清理空间后重试。" else "Insufficient storage space on device."
            }
            else -> {
                if (zh) {
                    val samsungTip = if (isSamsung) "\n\n三星手机常见原因：开启了「设置 → 安全与隐私 → 自动拦截程序」，或旧版包签名不同。您可直接点击“浏览器下载”用系统安装器完成更新。" else ""
                    "安装器返回异常${if (detail.isNotBlank()) "（$detail）" else ""}。$samsungTip"
                } else {
                    "Installer returned an error${if (detail.isNotBlank()) " ($detail)" else ""}. Please use Browser Download to install directly."
                }
            }
        }

        val cachedApk = File(activity.cacheDir, "updates")
            .listFiles()
            ?.firstOrNull { it.name.endsWith(".apk") && it.length() > 1_000_000L }

        val builder = AlertDialog.Builder(activity)
            .setTitle(title)
            .setMessage(reason)
            .setNegativeButton(AppStrings.cancel(activity), null)
            .setPositiveButton(if (zh) "浏览器下载新版" else "Browser Download") { _, _ ->
                openDirectBrowserDownload(activity)
            }

        if (cachedApk != null && status != PackageInstaller.STATUS_FAILURE_CONFLICT) {
            builder.setNeutralButton(if (zh) "兼容模式重试" else "Compat Retry") { _, _ ->
                installViaHardenedActionView(activity, cachedApk)
            }
        }
        builder.show()
    }

    private fun openDirectBrowserDownload(activity: Activity) {
        val url = getLastApkUrl(activity)
        runCatching {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    fun resumePendingInstallIfPermitted(activity: Activity) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        lastActiveActivityRef = WeakReference(activity)
        val pending = getSavedPendingApkFile(activity) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity.packageManager.canRequestPackageInstalls()) {
            promptInstallApk(activity, pending)
        }
    }
}
