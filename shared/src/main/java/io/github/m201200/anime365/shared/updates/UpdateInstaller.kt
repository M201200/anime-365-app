package io.github.m201200.anime365.shared.updates

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext

private const val APK_NAME = "base.apk"

internal class UpdateInstaller(private val context: Context) {
    private val installer = context.packageManager.packageInstaller
    private val statusAction = "${context.packageName}.UPDATE_STATUS"

    suspend fun install(apk: File, onConfirmation: (Intent) -> Unit): Int {
        abandonSessions()
        val id = installer.createSession(sessionParams())
        val statuses = Channel<Intent>(Channel.UNLIMITED)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, 0) == id) statuses.trySend(intent)
            }
        }
        installer.openSession(id).use { session ->
            withContext(Dispatchers.IO) { copy(apk, session) }
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(statusAction),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            try {
                session.commit(statusSender(id))
                while (true) {
                    val result = statuses.receive()
                    val status = result.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
                    if (status != PackageInstaller.STATUS_PENDING_USER_ACTION) return status
                    IntentCompat.getParcelableExtra(result, Intent.EXTRA_INTENT, Intent::class.java)
                        ?.let(onConfirmation)
                }
            } finally {
                context.unregisterReceiver(receiver)
            }
        }
    }

    fun abandonSessions() = installer.mySessions.forEach {
        try {
            installer.abandonSession(it.sessionId)
        } catch (_: SecurityException) {
            return@forEach
        }
    }

    private fun sessionParams() =
        PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }

    private fun copy(apk: File, session: PackageInstaller.Session) =
        session.openWrite(APK_NAME, 0, apk.length()).use { output ->
            apk.inputStream().use { it.copyTo(output) }
            session.fsync(output)
        }

    private fun statusSender(sessionId: Int) = PendingIntent.getBroadcast(
        context,
        sessionId,
        Intent(statusAction).setPackage(context.packageName),
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0,
    ).intentSender
}
