package com.sortly.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.text.format.DateUtils
import com.sortly.app.core.BackupCodec
import com.sortly.app.core.BackupData
import com.sortly.app.core.Category
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class BackupManager(private val ctx: Context, private val repo: SmsRepository) {
    private val prefs = ctx.getSharedPreferences("backup", Context.MODE_PRIVATE)
    private val overrides = CategoryOverrides(ctx)

    fun folderLabel(): String? = prefs.getString(FOLDER, null)?.let { Uri.parse(it).lastPathSegment }

    fun lastBackupLabel(): String? {
        val at = prefs.getLong(LAST_AT, 0L)
        if (at == 0L) return null
        val whenText = DateUtils.formatDateTime(ctx, at, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)
        return "$whenText \u00B7 ${prefs.getInt(LAST_COUNT, 0)} messages"
    }

    fun setFolder(tree: Uri) {
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(
                tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
        prefs.edit().putString(FOLDER, tree.toString()).apply()
    }

    fun backUp(): Result<Int> = runCatching {
        val tree = prefs.getString(FOLDER, null)?.let(Uri::parse) ?: error("Choose a backup folder first")
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val messages = repo.allForBackup()
        val overridesByAddress = overrides.all().mapValues { it.value.name }
        val text = BackupCodec.encode(BackupData(messages, overridesByAddress))
        val name = "Sortly-backup-${LocalDateTime.now().format(FILE_STAMP)}.sortly"
        val file = DocumentsContract.createDocument(ctx.contentResolver, parent, "application/octet-stream", name)
            ?: error("Could not create the backup file")
        val stream = ctx.contentResolver.openOutputStream(file, "w") ?: error("Could not write the backup file")
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        prefs.edit().putLong(LAST_AT, System.currentTimeMillis()).putInt(LAST_COUNT, messages.size).apply()
        messages.size
    }

    fun restore(file: Uri): Result<Int> = runCatching {
        val stream = ctx.contentResolver.openInputStream(file) ?: error("Could not open that file")
        val text = stream.use { it.readBytes().toString(Charsets.UTF_8) }
        val data = BackupCodec.decode(text) ?: error("That file is not a Sortly backup")
        val added = repo.restore(data.messages)
        for ((address, name) in data.overrides) {
            Category.entries.firstOrNull { it.name == name }?.let { overrides.set(address, it) }
        }
        ItemIndexer(ctx).also { it.resetIndexing(); it.indexExistingOnce(repo) }
        added
    }

    private companion object {
        const val FOLDER = "folder"
        const val LAST_AT = "last_at"
        const val LAST_COUNT = "last_count"
        val FILE_STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")
    }
}
