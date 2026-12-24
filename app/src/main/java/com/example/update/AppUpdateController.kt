package com.example.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallException
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallErrorCode
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class GithubReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val releasePageUrl: String,
    val assetId: Long = 0L,
    val assetUpdatedAt: String = ""
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState

    data class UpToDate(
        val versionName: String,
        val versionCode: Int,
        val checkedAtMillis: Long
    ) : AppUpdateUiState

    data class UpdateAvailable(
        val availableVersionCode: Int,
        val isFlexibleAllowed: Boolean,
        val stalenessDays: Int?,
        val availableVersionName: String? = null
    ) : AppUpdateUiState

    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytesToDownload: Long
    ) : AppUpdateUiState {
        val progressFraction: Float
            get() = if (totalBytesToDownload > 0L) {
                (bytesDownloaded.toFloat() / totalBytesToDownload.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
    }

    data object DownloadedReadyToInstall : AppUpdateUiState
    data object Installing : AppUpdateUiState

    /**
     * App is running outside Google Play (e.g. sideloaded/debug build or device without Play Store).
     */
    data class StoreUnavailable(
        val versionName: String,
        val versionCode: Int,
        val checkedAtMillis: Long
    ) : AppUpdateUiState

    data class Error(val message: String) : AppUpdateUiState
}

/**
 * Built-in Auto-Update controller supporting:
 * 1. Google Play In-App Updates when installed from Google Play.
 * 2. GitHub Releases APK updates (`hystericmoon/ikhfa`) for sideloaded / direct builds.
 */
class AppUpdateController(
    private val appContext: Context,
    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(appContext),
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    private val _uiState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    private val _bannerDismissed = MutableStateFlow(false)
    val bannerDismissed: StateFlow<Boolean> = _bannerDismissed.asStateFlow()

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeCheckJob: Job? = null
    private var activeDownloadJob: Job? = null
    @Volatile
    private var activeDownloadCall: Call? = null

    private var cachedUpdateInfo: AppUpdateInfo? = null
    private var pendingGithubRelease: GithubReleaseInfo? = null
    private var downloadedApkFile: File? = null
    private var pendingInstallAfterPermission = false
    private var listenerRegistered = false

    private val installStateListener = InstallStateUpdatedListener { state ->
        when (state.installStatus()) {
            InstallStatus.PENDING -> {
                _uiState.value = AppUpdateUiState.Downloading(0L, 0L)
            }
            InstallStatus.DOWNLOADING -> {
                _uiState.value = AppUpdateUiState.Downloading(
                    bytesDownloaded = state.bytesDownloaded(),
                    totalBytesToDownload = state.totalBytesToDownload()
                )
            }
            InstallStatus.DOWNLOADED -> {
                _bannerDismissed.value = false
                _uiState.value = AppUpdateUiState.DownloadedReadyToInstall
            }
            InstallStatus.INSTALLING -> {
                _uiState.value = AppUpdateUiState.Installing
            }
            InstallStatus.INSTALLED -> {
                cachedUpdateInfo = null
                _uiState.value = AppUpdateUiState.UpToDate(
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                    checkedAtMillis = System.currentTimeMillis()
                )
            }
            InstallStatus.FAILED -> {
                _uiState.value = AppUpdateUiState.Error(
                    "Play update failed (code ${state.installErrorCode()})"
                )
            }
            InstallStatus.CANCELED -> {
                val info = cachedUpdateInfo
                if (info != null && info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
                    _uiState.value = AppUpdateUiState.UpdateAvailable(
                        availableVersionCode = info.availableVersionCode(),
                        isFlexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
                        stalenessDays = info.clientVersionStalenessDays()
                    )
                } else {
                    _uiState.value = AppUpdateUiState.Idle
                }
            }
            else -> Unit
        }
    }

    init {
        if (!isSelfUpdateEligible(BuildConfig.DEBUG)) {
            cleanupUpdateCache()
        } else if (isInstalledFromPlayStore()) {
            registerListenerIfNeeded()
        }
    }

    private fun registerListenerIfNeeded() {
        if (!listenerRegistered) {
            runCatching {
                appUpdateManager.registerListener(installStateListener)
                listenerRegistered = true
            }
        }
    }

    private fun isInstalledFromPlayStore(): Boolean {
        return runCatching {
            val pm = appContext.packageManager
            val pkg = appContext.packageName
            val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(pkg).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(pkg)
            }
            installer == PLAY_STORE_PACKAGE
        }.getOrDefault(false)
    }

    fun isOnUnmeteredWifi(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    /**
     * Checks Google Play (if Play-installed) or GitHub Releases (if sideloaded) for updates.
     */
    fun checkForUpdate(
        silent: Boolean,
        wifiOnly: Boolean,
        onChecked: (Long) -> Unit = {}
    ) {
        if (_uiState.value is AppUpdateUiState.Downloading) return
        if (!isSelfUpdateEligible(BuildConfig.DEBUG)) {
            pendingGithubRelease = null
            downloadedApkFile = null
            cleanupUpdateCache()
            val now = System.currentTimeMillis()
            if (!silent) {
                onChecked(now)
                _uiState.value = AppUpdateUiState.UpToDate(
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                    checkedAtMillis = now
                )
            }
            return
        }
        if (silent && wifiOnly && !isOnUnmeteredWifi()) return

        if (!silent) {
            _uiState.value = AppUpdateUiState.Checking
            _bannerDismissed.value = false
        }

        if (isInstalledFromPlayStore()) {
            checkPlayStoreUpdate(silent, onChecked)
        } else {
            checkGithubRelease(silent, onChecked)
        }
    }

    private fun checkPlayStoreUpdate(
        silent: Boolean,
        onChecked: (Long) -> Unit
    ) {
        val now = System.currentTimeMillis()
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                cachedUpdateInfo = info
                onChecked(now)

                when {
                    info.installStatus() == InstallStatus.DOWNLOADED -> {
                        _bannerDismissed.value = false
                        _uiState.value = AppUpdateUiState.DownloadedReadyToInstall
                    }
                    info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
                        info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                        _bannerDismissed.value = false
                        _uiState.value = AppUpdateUiState.UpdateAvailable(
                            availableVersionCode = info.availableVersionCode(),
                            isFlexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
                            stalenessDays = info.clientVersionStalenessDays()
                        )
                    }
                    else -> {
                        _uiState.value = AppUpdateUiState.UpToDate(
                            versionName = BuildConfig.VERSION_NAME,
                            versionCode = BuildConfig.VERSION_CODE,
                            checkedAtMillis = now
                        )
                    }
                }
            }
            .addOnFailureListener { error ->
                val installCode = (error as? InstallException)?.errorCode
                val isStoreMissingOrSideloaded = installCode == InstallErrorCode.ERROR_APP_NOT_OWNED ||
                    installCode == InstallErrorCode.ERROR_PLAY_STORE_NOT_FOUND ||
                    installCode == InstallErrorCode.ERROR_API_NOT_AVAILABLE ||
                    installCode == InstallErrorCode.ERROR_INSTALL_UNAVAILABLE

                if (isStoreMissingOrSideloaded) {
                    checkGithubRelease(silent, onChecked)
                } else {
                    onChecked(now)
                    if (!silent) {
                        _uiState.value = AppUpdateUiState.Error(
                            error.localizedMessage ?: "Unable to reach Google Play"
                        )
                    }
                }
            }
    }

    private fun checkGithubRelease(
        silent: Boolean,
        onChecked: (Long) -> Unit
    ) {
        activeCheckJob?.cancel()
        activeCheckJob = ioScope.launch {
            val now = System.currentTimeMillis()
            val result = runCatching {
                val request = Request.Builder()
                    .url(GITHUB_LATEST_RELEASE_URL)
                    .header("Accept", "application/vnd.github+json")
                    .header("Cache-Control", "no-cache, no-store")
                    .header("User-Agent", "Ikhfa-Android/${BuildConfig.VERSION_NAME}")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    when {
                        response.code == 404 -> GithubCheckOutcome.NoReleasesYet
                        !response.isSuccessful -> GithubCheckOutcome.HttpError(response.code)
                        else -> {
                            val body = response.body?.string().orEmpty()
                            val parsed = parseGithubReleaseJson(body)
                            if (parsed == null) {
                                GithubCheckOutcome.NoReleasesYet
                            } else {
                                GithubCheckOutcome.Found(parsed)
                            }
                        }
                    }
                }
            }

            withContext(Dispatchers.Main) {
                onChecked(now)
                // A check that started earlier must not wipe the files or state of a running download.
                if (activeDownloadJob?.isActive == true) return@withContext
                result.fold(
                    onSuccess = { outcome ->
                        when (outcome) {
                            GithubCheckOutcome.NoReleasesYet -> {
                                pendingGithubRelease = null
                                _uiState.value = AppUpdateUiState.UpToDate(
                                    versionName = BuildConfig.VERSION_NAME,
                                    versionCode = BuildConfig.VERSION_CODE,
                                    checkedAtMillis = now
                                )
                            }
                            is GithubCheckOutcome.HttpError -> {
                                if (!silent) {
                                    _uiState.value = AppUpdateUiState.Error(
                                        "GitHub check failed (HTTP ${outcome.code})"
                                    )
                                }
                            }
                            is GithubCheckOutcome.Found -> {
                                val release = outcome.release
                                if (release.versionCode > BuildConfig.VERSION_CODE) {
                                    pendingGithubRelease = release
                                    val cachedApk = cachedApkFileFor(release.versionCode, release.assetId)
                                    val isAlreadyDownloaded = cachedApk.exists() &&
                                        cachedApk.length() > 0L &&
                                        (release.apkSizeBytes <= 0L || cachedApk.length() == release.apkSizeBytes) &&
                                        verifyApkCompatibleWithInstalled(cachedApk, release.versionCode)
                                    if (!isAlreadyDownloaded) {
                                        downloadedApkFile = null
                                        cleanupUpdateCache()
                                    }

                                    _bannerDismissed.value = false
                                    if (isAlreadyDownloaded) {
                                        downloadedApkFile = cachedApk
                                        _uiState.value = AppUpdateUiState.DownloadedReadyToInstall
                                    } else {
                                        _uiState.value = AppUpdateUiState.UpdateAvailable(
                                            availableVersionCode = release.versionCode,
                                            isFlexibleAllowed = true,
                                            stalenessDays = null,
                                            availableVersionName = release.versionName
                                        )
                                    }
                                } else {
                                    pendingGithubRelease = null
                                    downloadedApkFile = null
                                    cleanupUpdateCache()
                                    _uiState.value = AppUpdateUiState.UpToDate(
                                        versionName = BuildConfig.VERSION_NAME,
                                        versionCode = BuildConfig.VERSION_CODE,
                                        checkedAtMillis = now
                                    )
                                }
                            }
                        }
                    },
                    onFailure = { err ->
                        if (!silent) {
                            _uiState.value = AppUpdateUiState.Error(
                                err.localizedMessage ?: "Unable to reach GitHub"
                            )
                        }
                    }
                )
            }
        }
    }

    /**
     * Re-checks pending installs when returning to the app (e.g. after granting "Install unknown apps").
     */
    fun onActivityResumed() {
        if (pendingInstallAfterPermission) {
            val canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                appContext.packageManager.canRequestPackageInstalls()
            if (canInstall) {
                pendingInstallAfterPermission = false
                installDownloadedApk()
                return
            }
        }

        if (isInstalledFromPlayStore()) {
            registerListenerIfNeeded()
            appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
                cachedUpdateInfo = info
                if (info.installStatus() == InstallStatus.DOWNLOADED) {
                    _bannerDismissed.value = false
                    _uiState.value = AppUpdateUiState.DownloadedReadyToInstall
                }
            }
        }
    }

    /**
     * Starts downloading/updating from GitHub Releases or Google Play.
     */
    fun startFlexibleUpdate(launcher: ActivityResultLauncher<IntentSenderRequest>): Boolean {
        val release = pendingGithubRelease
        if (release != null) {
            downloadGithubApk(release)
            return true
        }

        val info = cachedUpdateInfo ?: return false
        val updateType = if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
            AppUpdateType.FLEXIBLE
        } else if (info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
            AppUpdateType.IMMEDIATE
        } else {
            return false
        }
        return runCatching {
            appUpdateManager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.newBuilder(updateType).build()
            )
            true
        }.getOrElse { err ->
            _uiState.value = AppUpdateUiState.Error(err.localizedMessage ?: "Update launch failed")
            false
        }
    }

    private fun downloadGithubApk(release: GithubReleaseInfo) {
        if (activeDownloadJob?.isActive == true) return
        _bannerDismissed.value = false
        _uiState.value = AppUpdateUiState.Downloading(0L, release.apkSizeBytes)

        activeDownloadJob = ioScope.launch {
            val result = runCatching {
                val updatesDir = File(appContext.cacheDir, UPDATES_DIR).apply { mkdirs() }
                val finalFile = cachedApkFileFor(release.versionCode, release.assetId)
                updatesDir.listFiles { file -> file.name.endsWith(".part") }?.forEach { it.delete() }

                val request = Request.Builder()
                    .url(release.apkUrl)
                    .header("Cache-Control", "no-cache, no-store")
                    .header("User-Agent", "Ikhfa-Android/${BuildConfig.VERSION_NAME}")
                    .get()
                    .build()

                // Unique per attempt: a cancelled download may still be unwinding.
                val partFile = File.createTempFile("${finalFile.name}.", ".part", updatesDir)
                val call = httpClient.newCall(request)
                activeDownloadCall = call
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Download failed (HTTP ${response.code})")
                        }
                        val body = response.body ?: throw IllegalStateException("Empty download response")
                        val totalBytes = body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes

                        var downloaded = 0L
                        var lastReportMillis = 0L
                        val buffer = ByteArray(16 * 1024)

                        body.byteStream().use { input ->
                            FileOutputStream(partFile).use { output ->
                                while (true) {
                                    ensureActive()
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    output.write(buffer, 0, read)
                                    downloaded += read
                                    val now = System.currentTimeMillis()
                                    if (now - lastReportMillis >= 120L) {
                                        lastReportMillis = now
                                        _uiState.value = AppUpdateUiState.Downloading(downloaded, totalBytes)
                                    }
                                }
                                output.flush()
                            }
                        }

                        if (finalFile.exists()) finalFile.delete()
                        if (!partFile.renameTo(finalFile)) {
                            partFile.copyTo(finalFile, overwrite = true)
                            partFile.delete()
                        }

                        updatesDir.listFiles()?.forEach { file ->
                            if (file.name != finalFile.name) {
                                file.delete()
                            }
                        }
                        finalFile
                    }
                } finally {
                    partFile.delete()
                }
            }
            ensureActive()

            withContext(Dispatchers.Main) {
                result.fold(
                    onSuccess = { apkFile ->
                        downloadedApkFile = apkFile
                        _bannerDismissed.value = false
                        _uiState.value = AppUpdateUiState.DownloadedReadyToInstall
                        installDownloadedApk()
                    },
                    onFailure = { err ->
                        _uiState.value = AppUpdateUiState.Error(
                            err.localizedMessage ?: "APK download failed"
                        )
                    }
                )
            }
        }
    }

    /**
     * Completes a downloaded update (launches APK installer for GitHub updates, or Play restart).
     */
    fun completeDownloadedUpdate() {
        val apkFile = downloadedApkFile
        if (apkFile != null && apkFile.exists()) {
            installDownloadedApk()
        } else {
            _uiState.value = AppUpdateUiState.Installing
            appUpdateManager.completeUpdate()
        }
    }

    private fun installDownloadedApk() {
        val apkFile = downloadedApkFile ?: return
        if (!apkFile.exists()) {
            _uiState.value = AppUpdateUiState.Error("Downloaded update file missing")
            return
        }

        val expectedVersionCode = pendingGithubRelease?.versionCode
        if (!verifyApkCompatibleWithInstalled(apkFile, expectedVersionCode)) {
            downloadedApkFile = null
            runCatching { apkFile.delete() }
            _uiState.value = AppUpdateUiState.Error(
                "Update APK signing certificate or version does not match this installed build. Uninstall this build before installing a release APK."
            )
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !appContext.packageManager.canRequestPackageInstalls()
        ) {
            pendingInstallAfterPermission = true
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { appContext.startActivity(permIntent) }.onFailure { err ->
                pendingInstallAfterPermission = false
                _uiState.value = AppUpdateUiState.Error(
                    err.localizedMessage ?: "Please allow app installs from unknown sources"
                )
            }
            return
        }

        pendingInstallAfterPermission = false
        runCatching {
            val contentUri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(installIntent)
        }.onFailure { err ->
            _uiState.value = AppUpdateUiState.Error(
                err.localizedMessage ?: "Unable to launch package installer"
            )
        }
    }

    private fun verifyApkCompatibleWithInstalled(
        apkFile: File,
        expectedVersionCode: Int? = null
    ): Boolean {
        return runCatching {
            val pm = appContext.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            } ?: return@runCatching false

            if (archiveInfo.packageName != appContext.packageName) {
                return@runCatching false
            }

            val installedInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    appContext.packageName,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(appContext.packageName, flags)
            }

            val installedVersionCode = extractLongVersionCode(installedInfo)
            val archiveVersionCode = extractLongVersionCode(archiveInfo)
            if (!isArchiveVersionValid(installedVersionCode, archiveVersionCode, expectedVersionCode)) {
                return@runCatching false
            }

            val installedDigests = extractSignatureDigests(installedInfo)
            val archiveDigests = extractSignatureDigests(archiveInfo)
            haveMatchingSignatureDigests(installedDigests, archiveDigests)
        }.getOrDefault(false)
    }

    private fun extractLongVersionCode(info: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }

    private fun extractSignatureDigests(info: PackageInfo): Set<String> {
        val rawBytesList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            val certs = when {
                signingInfo == null -> emptyArray()
                signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners
                else -> signingInfo.signingCertificateHistory
            }
            certs.map { it.toByteArray() }
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.map { it.toByteArray() }.orEmpty()
        }
        val sha256 = MessageDigest.getInstance("SHA-256")
        return rawBytesList.map { bytes ->
            sha256.reset()
            sha256.digest(bytes).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    private fun cachedApkFileFor(versionCode: Int, assetId: Long = 0L): File {
        return File(File(appContext.cacheDir, UPDATES_DIR), cachedApkFileName(versionCode, assetId))
    }

    private fun cleanupUpdateCache() {
        runCatching {
            File(appContext.cacheDir, UPDATES_DIR).listFiles()?.forEach { it.delete() }
        }
    }

    fun dismissBanner() {
        _bannerDismissed.value = true
    }

    fun openPlayStoreListing(context: Context) {
        val packageName = BuildConfig.APPLICATION_ID
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun dispose() {
        activeCheckJob?.cancel()
        activeDownloadJob?.cancel()
        activeDownloadCall?.cancel()
        ioScope.cancel()
        if (listenerRegistered) {
            runCatching { appUpdateManager.unregisterListener(installStateListener) }
            listenerRegistered = false
        }
    }

    private sealed interface GithubCheckOutcome {
        data object NoReleasesYet : GithubCheckOutcome
        data class HttpError(val code: Int) : GithubCheckOutcome
        data class Found(val release: GithubReleaseInfo) : GithubCheckOutcome
    }

    companion object {
        const val GITHUB_REPO = "hystericmoon/ikhfa"
        const val GITHUB_LATEST_RELEASE_URL = "https://api.github.com/repos/$GITHUB_REPO/releases/latest"
        private const val PLAY_STORE_PACKAGE = "com.android.vending"
        private const val UPDATES_DIR = "updates"

        const val AUTO_CHECK_INTERVAL_MILLIS = 5L * 60L * 1000L // 5 minutes

        private val TAG_BUILD_REGEX = Regex("""(?i)(?:-b|\+)(\d+)$""")
        private val TITLE_BUILD_REGEX = Regex("""(?i)\bbuild\s+(\d+)\b""")

        fun isAutoCheckDue(lastCheckedMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
            if (lastCheckedMillis <= 0L) return true
            return (nowMillis - lastCheckedMillis) >= AUTO_CHECK_INTERVAL_MILLIS
        }

        /**
         * Debug / emulator builds use a debug keystore whose signing certificate never matches
         * signed GitHub Release APKs, so self-updating from GitHub Releases is disabled on debug builds.
         */
        fun isSelfUpdateEligible(isDebugBuild: Boolean): Boolean = !isDebugBuild

        fun haveMatchingSignatureDigests(
            installedDigests: Set<String>,
            archiveDigests: Set<String>
        ): Boolean {
            if (installedDigests.isEmpty() || archiveDigests.isEmpty()) return false
            return installedDigests.any { it in archiveDigests }
        }

        fun cachedApkFileName(versionCode: Int, assetId: Long = 0L): String {
            return if (assetId > 0L) {
                "ikhfa-b$versionCode-a$assetId.apk"
            } else {
                "ikhfa-b$versionCode.apk"
            }
        }

        fun isArchiveVersionValid(
            installedVersionCode: Long,
            archiveVersionCode: Long,
            expectedVersionCode: Int? = null
        ): Boolean {
            if (archiveVersionCode <= installedVersionCode) return false
            if (expectedVersionCode != null && archiveVersionCode != expectedVersionCode.toLong()) {
                return false
            }
            return true
        }

        fun parseGithubReleaseJson(jsonText: String): GithubReleaseInfo? {
            if (jsonText.isBlank()) return null
            return runCatching {
                val root = JSONObject(jsonText)
                if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) {
                    return@runCatching null
                }

                val tagName = root.optString("tag_name", "").trim()
                val releaseTitle = root.optString("name", "").trim()
                val releaseUrl = root.optString("html_url", "").trim()

                val versionCode = TAG_BUILD_REGEX.find(tagName)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: TITLE_BUILD_REGEX.find(releaseTitle)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: return@runCatching null

                if (versionCode <= 0) return@runCatching null

                val versionName = tagName
                    .removePrefix("v")
                    .removePrefix("V")
                    .replace(TAG_BUILD_REGEX, "")
                    .ifBlank { releaseTitle.ifBlank { versionCode.toString() } }

                val assets = root.optJSONArray("assets") ?: return@runCatching null
                var apkUrl: String? = null
                var apkSize = 0L
                var assetId = 0L
                var assetUpdatedAt = ""
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "").trim()
                    if (assetName.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                        apkUrl = downloadUrl
                        apkSize = asset.optLong("size", 0L)
                        assetId = asset.optLong("id", 0L)
                        assetUpdatedAt = asset.optString("updated_at", "").trim()
                        break
                    }
                }

                val finalApkUrl = apkUrl ?: return@runCatching null
                GithubReleaseInfo(
                    versionCode = versionCode,
                    versionName = versionName,
                    apkUrl = finalApkUrl,
                    apkSizeBytes = apkSize,
                    releasePageUrl = releaseUrl,
                    assetId = assetId,
                    assetUpdatedAt = assetUpdatedAt
                )
            }.getOrNull()
        }
    }
}
