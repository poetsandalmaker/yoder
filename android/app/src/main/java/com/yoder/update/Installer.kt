package com.yoder.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/**
 * The last step is not ours. Android owns the package installer, so the app hands it the APK and
 * gets out of the way — and the screen that appears is a system one, which is why nothing here
 * tries to draw a progress bar over it.
 *
 * Installing needs "install unknown apps" for this app. [canInstall] answers what the system
 * says, and a ROM is allowed to refuse, so a refusal is a state rather than a crash.
 */
object Installer {
    private const val AUTHORITY = ".updates"

    fun canInstall(context: Context): Boolean =
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    /** the system installer, showing the APK we just downloaded */
    fun install(context: Context, apk: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(context, context.packageName + AUTHORITY, apk)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /** the screen that owns the "install unknown apps" switch, when we do not have it */
    fun settings(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        )
}
