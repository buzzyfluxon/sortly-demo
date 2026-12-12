package com.sortly.app

import android.content.Context
import java.io.File
import java.util.Date

/** Saves the last uncaught crash so the app can show it on the next launch. */
object CrashLog {
    private const val FILE = "last_crash.txt"

    fun install(ctx: Context) {
        val app = ctx.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { File(app.filesDir, FILE).writeText("${Date()}\nthread: ${thread.name}\n\n${error.stackTraceToString()}") }
            previous?.uncaughtException(thread, error)
        }
    }

    fun read(ctx: Context): String? =
        runCatching { File(ctx.filesDir, FILE).takeIf { it.exists() }?.readText() }.getOrNull()

    fun clear(ctx: Context) {
        runCatching { File(ctx.filesDir, FILE).delete() }
    }
}
