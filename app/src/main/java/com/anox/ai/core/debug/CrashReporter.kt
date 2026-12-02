package com.anox.ai.core.debug

import android.content.Context
import android.content.Intent
import android.os.Build
import com.anox.ai.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Debug-only persistent crash reporter (M1.1).
 *
 * - Installed from [com.anox.ai.AnoxApplication] **only when
 *   [BuildConfig.DEBUG]**; release builds never install it and never show
 *   its UI.
 * - Persists exception class/message, full stack, nested causes, device +
 *   app version, and the last recorded application operations to
 *   `filesDir/crash/`, readable and shareable after a restart via the
 *   debug startup dialog.
 * - [note] records operation breadcrumbs only (static labels). Nothing
 *   here ever records API keys, message content or other user data; free
 *   text is redacted defensively with [redact].
 */
object CrashReporter {

    private const val DIR_NAME = "crash"
    private const val MAX_BREADCRUMBS = 40
    private const val MAX_REPORT_FILES = 5
    private const val MAX_MESSAGE_CHARS = 600

    private val lock = Any()
    private val breadcrumbs = ArrayDeque<String>()
    private var installed = false
    private var appContext: Context? = null
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    private val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    /** Installs the uncaught-exception hook. Debug builds only. */
    fun install(context: Context) {
        synchronized(lock) {
            if (installed) return
            installed = true
            appContext = context.applicationContext
            previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching { writeReport(thread, throwable) }
                previousHandler?.uncaughtException(thread, throwable)
                    ?: android.os.Process.killProcess(android.os.Process.myPid())
            }
        }
        note("app.install")
    }

    /**
     * Records the last application operation (static, non-sensitive label).
     * No-op in release builds where [install] was never called.
     */
    fun note(operation: String) {
        synchronized(lock) {
            if (!installed) return
            val line = "${timeFormat.format(Date())}  ${redact(operation)}"
            breadcrumbs.addLast(line)
            while (breadcrumbs.size > MAX_BREADCRUMBS) breadcrumbs.removeFirst()
            // Write-through so breadcrumbs survive non-JVM deaths too.
            runCatching {
                val dir = crashDir() ?: return
                File(dir, "breadcrumbs.log").appendText("$line\n")
            }
        }
    }

    /** Newest persisted crash report, or null. Debug UI only. */
    fun peekLatestCrashReport(): String? = runCatching {
        val dir = crashDir() ?: return null
        dir.listFiles { f -> f.isFile && f.name.startsWith("crash-") }
            ?.maxByOrNull { it.lastModified() }
            ?.readText()
    }.getOrNull()

    /** Deletes persisted reports (after the user shared or dismissed). */
    fun clearCrashReports() {
        runCatching { crashDir()?.listFiles()?.forEach { it.delete() } }
    }

    /** Builds a shareable intent for a report (debug UI only). */
    fun shareIntent(report: String): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Anox debug crash report")
            putExtra(Intent.EXTRA_TEXT, report)
        }

    // -------------------------------------------------------------------------

    private fun crashDir(): File? {
        val context = appContext ?: return null
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun writeReport(thread: Thread, throwable: Throwable) {
        val context = appContext ?: return
        val dir = crashDir() ?: return

        val sb = StringBuilder()
        sb.appendLine("=== Anox crash report (debug) ===")
        sb.appendLine("time: ${timeFormat.format(Date())}")
        sb.appendLine(
            "app: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) " +
                "debug=${BuildConfig.DEBUG}",
        )
        sb.appendLine(
            "device: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
        )
        sb.appendLine("thread: ${thread.name}")
        sb.appendLine()

        var depth = 0
        var current: Throwable? = throwable
        while (current != null && depth < 10) {
            val header = if (depth == 0) "exception" else "caused by"
            sb.appendLine("$header: ${current.javaClass.name}: ${redact(current.message ?: "")}")
            current.stackTrace.forEach { element -> sb.appendLine("    at $element") }
            current = current.cause
            depth++
        }

        sb.appendLine()
        sb.appendLine("last operations:")
        synchronized(lock) { breadcrumbs.forEach { sb.appendLine("  $it") } }

        val report = File(dir, "crash-${System.currentTimeMillis()}.txt")
        report.writeText(sb.toString())

        // Keep only the newest few reports.
        dir.listFiles { f -> f.isFile && f.name.startsWith("crash-") }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(MAX_REPORT_FILES)
            ?.forEach { it.delete() }
    }

    internal fun redact(text: String): String = text
        .replace(Regex("sk-[A-Za-z0-9_\\-]{4,}"), "sk-***")
        .replace(Regex("(?i)bearer\\s+\\S+"), "Bearer ***")
        .take(MAX_MESSAGE_CHARS)
}
