package app.simple.inure.util

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import java.io.File

object StoragePathUtils {
    fun treeUriToFile(context: Context, uri: Uri): File? {
        if (uri.authority != "com.android.externalstorage.documents" || !DocumentsContract.isTreeUri(uri)) return null
        val documentId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull() ?: return null
        val (volumeId, relativePath) = documentId.split(":", limit = 2).takeIf { it.size == 2 } ?: return null
        if (relativePath.isBlank()) return null
        val root = when {
            volumeId.equals("primary", ignoreCase = true) -> Environment.getExternalStorageDirectory()
            volumeId.equals("home", ignoreCase = true) -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            else -> volumeRoots(context).firstOrNull { it.name.equals(volumeId, ignoreCase = true) }
        } ?: return null
        return scanFolderOrNull(context, File(root, relativePath))
    }

    // Reject volume roots even if an older preference or restored backup contains one.
    fun scanFolderOrNull(context: Context, folder: File): File? {
        val canonical = runCatching { folder.canonicalFile }.getOrNull() ?: return null
        if (!canonical.isDirectory || !canonical.canRead()) return null
        return canonical.takeIf { path ->
            volumeRoots(context).any { root -> path.path.startsWith(root.path + File.separator) }
        }
    }

    private fun volumeRoots(context: Context): Set<File> {
        val candidates = context.getExternalFilesDirs(null).filterNotNull()
            .map { File(it.absolutePath.substringBefore("/Android/")) } + Environment.getExternalStorageDirectory()
        return candidates.mapNotNull { runCatching { it.canonicalFile }.getOrNull() }.toSet()
    }
}
