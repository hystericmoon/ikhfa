package com.example.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
        val stalenessDays: Int?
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
     * Never fakes updates; informs the user accurately while allowing content updates & Play Store link.
     */
    data class StoreUnavailable(
        val versionName: String,
        val versionCode: Int,
        val checkedAtMillis: Long
    ) : AppUpdateUiState

    data class Error(val message: String) : AppUpdateUiState
}

/**
 * Policy-compliant built-in Auto-Update controller powered by Google Play In-App Updates
 * (`com.google.android.play:app-update-ktx`). Never downloads or executes external APKs/DEX.
 */
class AppUpdateController(
    private val appContext: Context,
    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(appContext)
) {
    private val _uiState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    private val _bannerDismissed = MutableStateFlow(false)
    val bannerDismissed: StateFlow<Boolean> = _bannerDismissed.asStateFlow()

    private var cachedUpdateInfo: AppUpdateInfo? = null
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
        registerListenerIfNeeded()
    }

    private fun registerListenerIfNeeded() {
        if (!listenerRegistered) {
            runCatching {
                appUpdateManager.registerListener(installStateListener)
                listenerRegistered = true
            }
        }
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
     * Checks Google Play for an available app update.
     *
     * @param silent If true (auto-check on launch), respects [wifiOnly] and keeps UI calm when up-to-date
     *   or when running sideloaded outside Play Store.
     */
    fun checkForUpdate(
        silent: Boolean,
        wifiOnly: Boolean,
        onChecked: (Long) -> Unit = {}
    ) {
        if (silent && wifiOnly && !isOnUnmeteredWifi()) {
            return
        }
        if (!silent) {
            _uiState.value = AppUpdateUiState.Checking
            _bannerDismissed.value = false
        }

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
                onChecked(now)
                val installCode = (error as? InstallException)?.errorCode
                val isStoreMissingOrSideloaded = installCode == InstallErrorCode.ERROR_APP_NOT_OWNED ||
                    installCode == InstallErrorCode.ERROR_PLAY_STORE_NOT_FOUND ||
                    installCode == InstallErrorCode.ERROR_API_NOT_AVAILABLE ||
                    installCode == InstallErrorCode.ERROR_INSTALL_UNAVAILABLE

                if (isStoreMissingOrSideloaded) {
                    if (!silent) {
                        _uiState.value = AppUpdateUiState.StoreUnavailable(
                            versionName = BuildConfig.VERSION_NAME,
                            versionCode = BuildConfig.VERSION_CODE,
                            checkedAtMillis = now
                        )
                    }
                } else if (!silent) {
                    _uiState.value = AppUpdateUiState.Error(
                        error.localizedMessage ?: "Unable to reach Google Play"
                    )
                }
            }
    }

    /**
     * Re-checks whether a Flexible update finished downloading while the app was backgrounded.
     */
    fun onActivityResumed() {
        registerListenerIfNeeded()
        appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            cachedUpdateInfo = info
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                _bannerDismissed.value = false
                _uiState.value = AppUpdateUiState.DownloadedReadyToInstall
            }
        }
    }

    /**
     * Starts Google Play's built-in Flexible in-app update flow inside the app.
     */
    fun startFlexibleUpdate(launcher: ActivityResultLauncher<IntentSenderRequest>): Boolean {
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

    /**
     * Completes a downloaded Flexible update and restarts the app cleanly.
     */
    fun completeDownloadedUpdate() {
        _uiState.value = AppUpdateUiState.Installing
        appUpdateManager.completeUpdate()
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
        if (listenerRegistered) {
            runCatching { appUpdateManager.unregisterListener(installStateListener) }
            listenerRegistered = false
        }
    }

    companion object {
        const val AUTO_CHECK_INTERVAL_MILLIS = 12L * 60L * 60L * 1000L // 12 hours

        fun isAutoCheckDue(lastCheckedMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
            if (lastCheckedMillis <= 0L) return true
            return (nowMillis - lastCheckedMillis) >= AUTO_CHECK_INTERVAL_MILLIS
        }
    }
}
