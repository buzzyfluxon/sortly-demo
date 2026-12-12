package com.sortly.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Scratch files the system MMS service reads (send) or writes (download) through our FileProvider. */
object MmsFiles {
    private val SYSTEM_PACKAGES = listOf("com.android.phone", "com.android.mms.service")

    fun dir(ctx: Context): File = File(ctx.cacheDir, "mms").apply { mkdirs() }

    fun authority(ctx: Context) = "${ctx.packageName}.mmsfiles"

    fun uriFor(ctx: Context, file: File, write: Boolean): Uri {
        val uri = FileProvider.getUriForFile(ctx, authority(ctx), file)
        var flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        if (write) flags = flags or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        for (pkg in SYSTEM_PACKAGES) runCatching { ctx.grantUriPermission(pkg, uri, flags) }
        return uri
    }

    fun clean(ctx: Context) {
        val cutoff = System.currentTimeMillis() - 24 * 3600 * 1000L
        dir(ctx).listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
    }
}
