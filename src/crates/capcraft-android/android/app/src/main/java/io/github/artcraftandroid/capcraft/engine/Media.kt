package io.github.artcraftandroid.capcraft.engine

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import io.github.artcraftandroid.capcraft.core.mediaFolder
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** Picked files copied into a project, so the project keeps working whatever happens to the originals. */
object Media {
    /** Copies [uri] into the project's media folder and returns the copy. */
    fun importUri(context: Context, projectPath: String, uri: Uri): File {
        val resolver = context.contentResolver
        val dir = File(mediaFolder(projectPath))
        val name = safeName(displayName(resolver, uri))
        val out = uniqueFile(dir, name)
        // The whole file is copied before it is read. Check space first so a
        // large video on a nearly full phone says so instead of failing with
        // "No space left on device" half way through the copy.
        val needed = fileSize(resolver, uri)
        if (needed != null) {
            dir.mkdirs()
            val free = runCatching { StatFs(dir.absolutePath).availableBytes }.getOrDefault(Long.MAX_VALUE)
            // leave room for the project file and filesystem bookkeeping
            val margin = 32L * 1024 * 1024
            if (needed > free - margin) {
                throw IllegalStateException(
                    "Not enough storage: \"$name\" needs ${sizeLabel(needed)} but only ${sizeLabel(free)} are free. Free up space and try again.",
                )
            }
        }
        try {
            resolver.openInputStream(uri)?.use { input -> FileOutputStream(out).use { input.copyTo(it, 1 shl 16) } }
                ?: throw IllegalStateException("Could not read the file.")
        } catch (error: Throwable) {
            out.delete()
            if (error is IOException && (error.message?.contains("ENOSPC") == true || error.message?.contains("No space left") == true)) {
                throw IllegalStateException("Not enough storage to import \"$name\". Free up space and try again.")
            }
            throw error
        }
        // kept so the picker can mark what is in this project already
        runCatching { File(projectPath, IMPORTED).appendText(uri.toString() + "\n") }
        return out
    }

    private fun fileSize(resolver: ContentResolver, uri: Uri): Long? = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val column = c.getColumnIndex(OpenableColumns.SIZE)
                if (column >= 0 && !c.isNull(column)) c.getLong(column) else null
            } else {
                null
            }
        }
    }.getOrNull()?.takeIf { it > 0 }

    private fun sizeLabel(bytes: Long): String =
        if (bytes >= 1024L * 1024 * 1024) "%.1f GB".format(bytes / (1024.0 * 1024 * 1024)) else "%d MB".format(bytes / (1024 * 1024))

    /** The file in a project's folder listing the phone's media brought into it, a URI a line. */
    const val IMPORTED = "imported.txt"

    /** The media brought into the project at [projectPath], by URI. */
    fun imported(projectPath: String): Set<String> =
        runCatching { File(projectPath, IMPORTED).readLines().filter { it.isNotBlank() }.toSet() }.getOrDefault(emptySet())

    /** Saves a project's cover picture (a JPEG beside its document). */
    fun saveCover(projectPath: String, bitmap: Bitmap) {
        runCatching {
            val file = File(projectPath, "cover.jpg")
            val tmp = File(projectPath, "cover.jpg.tmp")
            FileOutputStream(tmp).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            tmp.renameTo(file)
        }
    }

    fun displayName(resolver: ContentResolver, uri: Uri): String {
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0) ?: "media"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "media"
    }

    fun safeName(name: String): String =
        name.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().ifBlank { "media" }.take(80)

    fun uniqueFile(dir: File, name: String): File {
        dir.mkdirs()
        var f = File(dir, name)
        var i = 1
        val stem = name.substringBeforeLast('.')
        val ext = name.substringAfterLast('.', "")
        while (f.exists()) {
            f = File(dir, if (ext.isEmpty()) "$stem ($i)" else "$stem ($i).$ext")
            i++
        }
        return f
    }
}
