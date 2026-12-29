package io.github.joalien.tom.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import io.github.joalien.tom.BuildConfig
import io.github.joalien.tom.data.Http
import org.json.JSONObject

/**
 * Updates the app from the latest release of the repository on GitHub, which the CI publishes with a version.json:
 * {"versionCode": 12, "apk": "https://github.com/…/tales-of-memory.apk"}.
 */
class Updater(private val context: Context) {

    /** Installs the latest release if it is newer than this app. True if it started an install. */
    fun run(): Boolean {
        val latest = JSONObject(Http.text(VERSION))
        if (latest.getInt("versionCode") <= BuildConfig.VERSION_CODE) return false
        install(Http.bytes(latest.getString("apk")))
        return true
    }

    /**
     * Android asks the person to confirm, unless it lets this app update itself silently
     * (Android 12 and later, once this app installed its own previous version). [InstallReceiver] hears the outcome.
     */
    private fun install(apk: ByteArray) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("tales-of-memory.apk", 0, apk.size.toLong()).use { out ->
                out.write(apk)
                session.fsync(out)
            }
            val outcome = PendingIntent.getBroadcast(
                context, id, Intent(context, InstallReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(outcome.intentSender)
        }
    }

    private companion object {
        const val VERSION = "https://github.com/Joalien/tom-yt-stats/releases/latest/download/version.json"
    }
}
