package com.yoder

import android.app.Application
import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Records the crash that kills us, so the next start can show it. There is no adb on the unit,
 * so a crash that only exists in logcat is a crash we cannot see.
 */
class Yoder : Application() {

    override fun onCreate() {
        super.onCreate()
        val fallback = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { record(this, error) }
            fallback?.uncaughtException(thread, error)
        }
    }

    companion object {
        private const val FILE = "crash.txt"

        fun record(context: Context, error: Throwable) {
            val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            File(context.filesDir, FILE).writeText("$stamp\n\n$trace")
        }

        fun pending(context: Context): String? =
            File(context.filesDir, FILE).takeIf { it.exists() }?.readText()

        fun clear(context: Context) {
            File(context.filesDir, FILE).delete()
        }
    }
}
