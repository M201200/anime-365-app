package io.github.m201200.anime365.shared.updates

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInstaller
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.updates.AppUpdate
import io.github.m201200.anime365.core.updates.NoSpaceException
import io.github.m201200.anime365.core.updates.Releases
import io.github.m201200.anime365.core.updates.isNewerVersion
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.Settings
import io.github.m201200.anime365.shared.errorText
import java.io.File
import java.io.IOException
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val checkInterval = 1.days.inWholeMilliseconds

sealed interface UpdateStage {
    data object Offer : UpdateStage

    data object Downloading : UpdateStage

    data object Installing : UpdateStage

    data class Confirming(val intent: Intent) : UpdateStage

    data class Failed(@StringRes val error: Int) : UpdateStage
}

class Updates(
    context: Context,
    private val fileName: String,
    private val settings: Settings,
    private val scope: CoroutineScope,
) {
    private val releases = Releases()
    private val installer = UpdateInstaller(context)
    private val folder = File(context.cacheDir, "updates")
    private val isDebug = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    private var checking: Job? = null
    private var installing: Job? = null

    val version: String = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    var available by mutableStateOf(settings.foundUpdate?.takeIf { isNewerVersion(it.version, version) })
        private set
    var stage: UpdateStage by mutableStateOf(UpdateStage.Offer)
        private set
    var downloadedBytes by mutableLongStateOf(0)
        private set
    var isOpen by mutableStateOf(false)
        private set

    @get:StringRes
    var checkText by mutableIntStateOf(if (isDebug) R.string.update_debug else R.string.update_check)
        private set

    init {
        val current = available?.let(::apkFile)
        scope.launch(Dispatchers.IO) {
            folder.listFiles()?.filter { it != current }?.forEach { it.delete() }
        }
    }

    fun checkDaily() {
        val isRecent = System.currentTimeMillis() - settings.updateCheckedAt in 0 until checkInterval
        if (isDebug || isRecent || checking?.isActive == true || installing?.isActive == true) return
        checking = scope.launch {
            try {
                find()
            } catch (_: ApiException) {
                return@launch
            }
        }
    }

    fun openOrCheck() {
        if (available != null) {
            open()
            return
        }
        if (isDebug || checkText == R.string.update_checking) return
        checkText = R.string.update_checking
        checking = scope.launch {
            checkText = try {
                find()
                if (available == null) R.string.update_latest else R.string.update_check
            } catch (error: ApiException) {
                errorText(error)
            }
            if (available != null) open()
        }
    }

    fun open() {
        isOpen = true
    }

    fun close() {
        installing?.cancel()
        installer.abandonSessions()
        stage = UpdateStage.Offer
        isOpen = false
    }

    fun install() {
        val update = available ?: return
        if (installing?.isActive == true) return
        downloadedBytes = 0
        stage = UpdateStage.Downloading
        installing = scope.launch {
            val result = try {
                val apk = apkFile(update)
                withContext(Dispatchers.IO) { folder.mkdirs() }
                releases.download(update, apk) { downloadedBytes = it }
                stage = UpdateStage.Installing
                finished(installer.install(apk) { stage = UpdateStage.Confirming(it) }, apk)
            } catch (error: ApiException) {
                UpdateStage.Failed(errorText(error))
            } catch (_: NoSpaceException) {
                UpdateStage.Failed(R.string.download_error_space)
            } catch (_: IOException) {
                UpdateStage.Failed(R.string.download_error_space)
            } catch (error: CancellationException) {
                throw error
            } catch (_: RuntimeException) {
                UpdateStage.Failed(R.string.update_failed)
            }
            ensureActive()
            stage = result
        }
    }

    fun confirm(activity: Context, intent: Intent) {
        stage = UpdateStage.Installing
        try {
            activity.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            failConfirmation()
        } catch (_: SecurityException) {
            failConfirmation()
        }
    }

    private fun failConfirmation() {
        installing?.cancel()
        stage = UpdateStage.Failed(R.string.update_failed)
    }

    private suspend fun find() {
        val latest = try {
            releases.latest(fileName)
        } catch (error: ApiException) {
            if (error.kind != ApiErrorKind.NETWORK) settings.updateCheckedAt = System.currentTimeMillis()
            throw error
        }
        settings.updateCheckedAt = System.currentTimeMillis()
        available = latest?.takeIf { isNewerVersion(it.version, version) }
        settings.foundUpdate = available
    }

    private suspend fun finished(status: Int, apk: File): UpdateStage = when (status) {
        PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> UpdateStage.Offer

        PackageInstaller.STATUS_FAILURE_STORAGE -> UpdateStage.Failed(R.string.download_error_space)

        else -> {
            withContext(Dispatchers.IO) { apk.delete() }
            UpdateStage.Failed(R.string.update_failed)
        }
    }

    private fun apkFile(update: AppUpdate) = File(folder, "${update.version}.apk")
}
