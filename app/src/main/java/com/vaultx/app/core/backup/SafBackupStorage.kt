package com.vaultx.app.core.backup

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.vaultx.app.data.local.BackupCodec
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StoredBackupEntry(
    val uriString: String,
    val fileName: String,
    val lastModifiedMillis: Long,
    val sizeBytes: Long,
)

/**
 * Pure retention policy logic (spec 16.3):
 * - Keep at least [keepCount] newest automatic backups (never fewer than 1).
 * - Never delete the newly written file or the last remaining valid backup.
 * - Never touch manual backups.
 */
object RetentionPlanner {
    fun selectAutomaticToDelete(
        automaticFiles: List<StoredBackupEntry>,
        keepCount: Int,
        justWrittenName: String? = null,
    ): List<StoredBackupEntry> {
        val safeKeep = maxOf(1, keepCount)
        if (automaticFiles.size <= safeKeep) return emptyList()
        val sortedNewestFirst = automaticFiles.sortedWith(
            compareByDescending<StoredBackupEntry> { it.lastModifiedMillis }
                .thenByDescending { it.fileName },
        )
        val toKeep = sortedNewestFirst.take(safeKeep).toMutableSet()
        if (justWrittenName != null && toKeep.none { it.fileName == justWrittenName }) {
            val newest = sortedNewestFirst.firstOrNull { it.fileName == justWrittenName }
            if (newest != null) {
                toKeep.add(newest)
            }
        }
        val candidates = sortedNewestFirst.filterNot { it in toKeep }
        // Guarantee at least one valid backup always stays
        val maxDeletable = maxOf(0, sortedNewestFirst.size - 1)
        return candidates.take(maxDeletable)
    }
}

sealed interface SafWriteOutcome {
    data class Success(val fileName: String, val sizeBytes: Long, val usedFallbackLayout: Boolean) : SafWriteOutcome
    data object PermissionRevoked : SafWriteOutcome
    data object WriteOrVerifyFailed : SafWriteOutcome
}

/**
 * Organizes backups via Android Storage Access Framework (spec 16, Appendix B):
 *
 * SelectedFolder/
 *   VaultX/
 *     Backups/
 *       Automatic/
 *       Manual/
 *       Backup_Index.vxi   (non-secret metadata only)
 *     README.txt           (non-secret explanation)
 *
 * Falls back safely to writing directly under the selected tree URI if a provider restricts nested creation.
 */
object SafBackupStorage {
    private const val MIME_DIR = DocumentsContract.Document.MIME_TYPE_DIR
    private const val MIME_BIN = "application/octet-stream"
    private const val MIME_TEXT = "text/plain"
    private const val INDEX_FILE = "Backup_Index.vxi"
    private const val README_FILE = "README.txt"

    fun hasValidMagicAndSize(bytes: ByteArray): Boolean = BackupCodec.isValidHeader(bytes)

    private fun uniqueFileName(resolver: ContentResolver, parentUri: Uri, desired: String): String {
        if (findChildByName(resolver, parentUri, desired) == null) return desired
        val dot = desired.lastIndexOf('.')
        val stem = if (dot > 0) desired.substring(0, dot) else desired
        val ext = if (dot > 0) desired.substring(dot) else ""
        for (i in 2..99) {
            val candidate = "${stem}_$i$ext"
            if (findChildByName(resolver, parentUri, candidate) == null) return candidate
        }
        return "${stem}_${System.currentTimeMillis()}$ext"
    }

    fun backupFileName(nowMillis: Long = System.currentTimeMillis()): String =
        "VaultX_Backup_" + SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date(nowMillis)) + ".vxb"

    fun takePersistablePermission(context: Context, treeUri: Uri): Boolean {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        return try {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun hasValidPermission(context: Context, treeUriString: String?): Boolean {
        if (treeUriString.isNullOrBlank()) return false
        val target = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return false
        val perms = context.contentResolver.persistedUriPermissions
        val match = perms.firstOrNull { it.uri == target && it.isReadPermission && it.isWritePermission } ?: return false
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(match.uri) }.getOrNull() ?: return false
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(match.uri, rootDocId)
        return queryDisplayName(context.contentResolver, rootDocUri) != null
    }

    fun folderDisplayName(context: Context, treeUri: Uri): String {
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return "VaultX"
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        return queryDisplayName(context.contentResolver, docUri) ?: treeUri.lastPathSegment ?: "VaultX"
    }

    fun writeVerifiedBackup(
        context: Context,
        treeUri: Uri,
        fileName: String,
        bytes: ByteArray,
        isAutomatic: Boolean,
        retentionCount: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ): SafWriteOutcome {
        if (!hasValidPermission(context, treeUri.toString())) return SafWriteOutcome.PermissionRevoked
        val resolver = context.contentResolver
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return SafWriteOutcome.PermissionRevoked
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)

        val layout = resolveTargetDirectories(resolver, treeUri, rootDocUri)
        val targetDirUri = if (isAutomatic) layout.automaticDirUri else layout.manualDirUri

        // Validate structural integrity before writing anything to the provider.
        if (!hasValidMagicAndSize(bytes)) return SafWriteOutcome.WriteOrVerifyFailed

        // Never overwrite an existing backup in place; choose a unique collision-safe name.
        val resolvedName = uniqueFileName(resolver, targetDirUri, fileName)
        val targetUri = createFile(resolver, targetDirUri, MIME_BIN, resolvedName)
            ?: return SafWriteOutcome.WriteOrVerifyFailed

        var revoked = false
        val verified = try {
            resolver.openOutputStream(targetUri, "wt")?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: throw IOException("cannot open output stream")
            val readBack = readBounded(resolver, targetUri)
            readBack != null && readBack.contentEquals(bytes)
        } catch (_: SecurityException) {
            revoked = true
            false
        } catch (_: Exception) {
            false
        }

        if (!verified) {
            runCatching { DocumentsContract.deleteDocument(resolver, targetUri) }
            return if (revoked) SafWriteOutcome.PermissionRevoked else SafWriteOutcome.WriteOrVerifyFailed
        }

        // Write non-secret README.txt and Backup_Index.vxi (best effort, never fail verified backup)
        runCatching { ensureReadme(resolver, layout.vaultXDirUri) }
        runCatching { updateIndex(resolver, layout.backupsDirUri, resolvedName, bytes.size.toLong(), isAutomatic, nowMillis) }

        // Only prune automatic backups AFTER the new backup was written and verified
        if (isAutomatic) {
            runCatching {
                val autoFiles = listVxbFiles(resolver, treeUri, layout.automaticDirUri)
                val deletions = RetentionPlanner.selectAutomaticToDelete(autoFiles, retentionCount, resolvedName)
                deletions.forEach { entry ->
                    DocumentsContract.deleteDocument(resolver, Uri.parse(entry.uriString))
                }
            }
        }

        return SafWriteOutcome.Success(resolvedName, bytes.size.toLong(), layout.usedFallback)
    }

    fun readBounded(resolver: ContentResolver, uri: Uri): ByteArray? {
        val input = resolver.openInputStream(uri) ?: return null
        return input.use { ins ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val n = ins.read(buf)
                if (n < 0) break
                total += n
                if (total > BackupCodec.MAX_FILE_BYTES) return null
                out.write(buf, 0, n)
            }
            out.toByteArray()
        }
    }

    private data class LayoutUris(
        val vaultXDirUri: Uri,
        val backupsDirUri: Uri,
        val automaticDirUri: Uri,
        val manualDirUri: Uri,
        val usedFallback: Boolean,
    )

    private fun resolveTargetDirectories(resolver: ContentResolver, treeUri: Uri, rootDocUri: Uri): LayoutUris {
        val vaultX = getOrCreateDir(resolver, treeUri, rootDocUri, "VaultX")
        val backups = vaultX?.let { getOrCreateDir(resolver, treeUri, it, "Backups") }
        val auto = backups?.let { getOrCreateDir(resolver, treeUri, it, "Automatic") }
        val manual = backups?.let { getOrCreateDir(resolver, treeUri, it, "Manual") }
        return if (vaultX != null && backups != null && auto != null && manual != null) {
            LayoutUris(vaultX, backups, auto, manual, usedFallback = false)
        } else {
            // Safe fallback when provider does not allow nested folder creation (Appendix B)
            LayoutUris(rootDocUri, rootDocUri, rootDocUri, rootDocUri, usedFallback = true)
        }
    }

    private fun getOrCreateDir(resolver: ContentResolver, treeUri: Uri, parentUri: Uri, name: String): Uri? {
        findChildByName(resolver, parentUri, name)?.let { if (it.isDirectory) return it.uri }
        return createFile(resolver, parentUri, MIME_DIR, name)
    }

    private fun createFile(resolver: ContentResolver, parentUri: Uri, mime: String, name: String): Uri? =
        runCatching { DocumentsContract.createDocument(resolver, parentUri, mime, name) }.getOrNull()

    private fun ensureReadme(resolver: ContentResolver, vaultXDirUri: Uri) {
        if (findChildByName(resolver, vaultXDirUri, README_FILE) != null) return
        val doc = createFile(resolver, vaultXDirUri, MIME_TEXT, README_FILE) ?: return
        val text = """
            VaultX Encrypted Backups
            ========================
            Files ending in .vxb are encrypted locally with Argon2id + AES-256-GCM.
            They cannot be opened without the Backup Password you chose when creating them.
            Do not delete Backup_Index.vxi manually unless you want VaultX to rebuild metadata.
            No passwords or credentials are stored in plaintext in this folder.
        """.trimIndent()
        resolver.openOutputStream(doc, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    private fun updateIndex(
        resolver: ContentResolver,
        backupsDirUri: Uri,
        fileName: String,
        sizeBytes: Long,
        isAutomatic: Boolean,
        createdAt: Long,
    ) {
        val existing = findChildByName(resolver, backupsDirUri, INDEX_FILE)
        val existingJson = existing?.let { doc ->
            runCatching {
                resolver.openInputStream(doc.uri)?.use { String(it.readBytes(), Charsets.UTF_8) }
            }.getOrNull()
        }
        val root = runCatching { if (existingJson != null) JSONObject(existingJson) else JSONObject() }.getOrElse { JSONObject() }
        root.put("indexVersion", 1)
        val arr = root.optJSONArray("files") ?: JSONArray()
        arr.put(
            JSONObject()
                .put("fileName", fileName)
                .put("type", if (isAutomatic) "automatic" else "manual")
                .put("sizeBytes", sizeBytes)
                .put("createdAt", createdAt),
        )
        root.put("files", arr)
        val docUri = existing?.uri ?: createFile(resolver, backupsDirUri, MIME_BIN, INDEX_FILE) ?: return
        resolver.openOutputStream(docUri, "wt")?.use {
            it.write(root.toString(2).toByteArray(Charsets.UTF_8))
            it.flush()
        }
    }

    private data class DocChild(val uri: Uri, val name: String, val isDirectory: Boolean, val lastModified: Long, val size: Long)

    private fun findChildByName(resolver: ContentResolver, parentUri: Uri, targetName: String): DocChild? {
        val parentId = DocumentsContract.getDocumentId(parentUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(parentUri, parentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        return runCatching {
            resolver.query(childrenUri, projection, null, null, null)?.use { c ->
                val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val modIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                val sizeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                while (c.moveToNext()) {
                    val name = if (nameIdx >= 0) c.getString(nameIdx) else null
                    if (name == targetName) {
                        val docId = c.getString(idIdx)
                        val mime = if (mimeIdx >= 0) c.getString(mimeIdx) else ""
                        val mod = if (modIdx >= 0) c.getLong(modIdx) else 0L
                        val size = if (sizeIdx >= 0) c.getLong(sizeIdx) else 0L
                        return@use DocChild(
                            DocumentsContract.buildDocumentUriUsingTree(parentUri, docId),
                            name,
                            mime == MIME_DIR,
                            mod,
                            size,
                        )
                    }
                }
                null
            }
        }.getOrNull()
    }

    private fun listVxbFiles(resolver: ContentResolver, treeUri: Uri, dirUri: Uri): List<StoredBackupEntry> {
        val parentId = DocumentsContract.getDocumentId(dirUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        val out = ArrayList<StoredBackupEntry>()
        runCatching {
            resolver.query(childrenUri, projection, null, null, null)?.use { c ->
                val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val modIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                val sizeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                while (c.moveToNext()) {
                    val name = if (nameIdx >= 0) c.getString(nameIdx) else continue
                    val mime = if (mimeIdx >= 0) c.getString(mimeIdx) else ""
                    if (mime != MIME_DIR && name.endsWith(".vxb")) {
                        val docId = c.getString(idIdx)
                        val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        out += StoredBackupEntry(
                            uriString = uri.toString(),
                            fileName = name,
                            lastModifiedMillis = if (modIdx >= 0) c.getLong(modIdx) else 0L,
                            sizeBytes = if (sizeIdx >= 0) c.getLong(sizeIdx) else 0L,
                        )
                    }
                }
            }
        }
        return out
    }

    private fun queryDisplayName(resolver: ContentResolver, docUri: Uri): String? =
        runCatching {
            resolver.query(docUri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
}
