package com.vaultx.app.data.local

import com.vaultx.app.core.security.VaultFormatException
import com.vaultx.app.domain.model.Categories
import com.vaultx.app.domain.model.CustomCategory
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.Profile
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.domain.model.VaultPayload
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Serializes the decrypted payload. The output exists only in memory and is encrypted before disk.
 * Supports decoding schema v1 (migrated explicitly to v2) and schema v2.
 */
enum class PayloadValidationIssue {
    DUPLICATE_ENTRY_ID,
    DUPLICATE_NOTE_ID,
    DUPLICATE_CATEGORY_ID,
    BLANK_ID,
    NEGATIVE_TIMESTAMP,
}

object VaultPayloadCodec {
    private const val MAX_ENTRIES = 50_000
    private const val MAX_NOTES = 20_000
    private const val MAX_CATEGORIES = 200
    private const val MAX_TAGS = 20

    /**
     * Strict preflight validation executed before applying a restored backup to the live vault.
     * Checks ID uniqueness, non-blank IDs, and non-negative timestamps without mutating data.
     */
    fun validateForRestore(payload: VaultPayload): List<PayloadValidationIssue> {
        val issues = mutableSetOf<PayloadValidationIssue>()
        val entryIds = HashSet<String>(payload.entries.size)
        for (e in payload.entries) {
            if (e.id.isBlank()) issues += PayloadValidationIssue.BLANK_ID
            else if (!entryIds.add(e.id)) issues += PayloadValidationIssue.DUPLICATE_ENTRY_ID
            if (e.createdAt < 0L || e.updatedAt < 0L || (e.lastUsedAt != null && e.lastUsedAt < 0L) || (e.deletedAt != null && e.deletedAt < 0L)) {
                issues += PayloadValidationIssue.NEGATIVE_TIMESTAMP
            }
        }
        val noteIds = HashSet<String>(payload.notes.size)
        for (n in payload.notes) {
            if (n.id.isBlank()) issues += PayloadValidationIssue.BLANK_ID
            else if (!noteIds.add(n.id)) issues += PayloadValidationIssue.DUPLICATE_NOTE_ID
            if (n.createdAt < 0L || n.updatedAt < 0L || (n.deletedAt != null && n.deletedAt < 0L)) {
                issues += PayloadValidationIssue.NEGATIVE_TIMESTAMP
            }
        }
        val catIds = HashSet<String>(payload.customCategories.size)
        for (c in payload.customCategories) {
            if (c.id.isBlank()) issues += PayloadValidationIssue.BLANK_ID
            else if (!catIds.add(c.id)) issues += PayloadValidationIssue.DUPLICATE_CATEGORY_ID
        }
        return issues.toList()
    }

    fun encode(p: VaultPayload): ByteArray {
        val root = JSONObject().put("schema", VaultPayload.CURRENT_SCHEMA)
        p.profile?.let {
            root.put(
                "profile",
                JSONObject()
                    .put("first", it.firstName)
                    .put("surname", it.surname)
                    .put("avatar", it.avatarKey),
            )
        }
        val arr = JSONArray()
        p.entries.forEach { e ->
            arr.put(
                JSONObject().put("id", e.id).put("title", e.title).put("service", e.serviceName)
                    .put("user", e.username).put("email", e.email).put("pw", e.password).put("url", e.websiteUrl)
                    .put("cat", e.categoryId).put("notes", e.notes).put("fav", e.isFavorite)
                    .put("created", e.createdAt).put("updated", e.updatedAt)
                    .put("icon", e.iconKey)
                    .put("tags", JSONArray(e.tags))
                    .also { o -> e.lastUsedAt?.let { o.put("used", it) } }
                    .also { o -> e.deletedAt?.let { o.put("deletedAt", it) } },
            )
        }
        root.put("entries", arr)

        val catArr = JSONArray()
        p.customCategories.forEach { c ->
            catArr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("name", c.name)
                    .put("icon", c.iconKey)
                    .put("order", c.sortOrder),
            )
        }
        root.put("categories", catArr)

        val noteArr = JSONArray()
        p.notes.forEach { n ->
            noteArr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("title", n.title)
                    .put("content", n.content)
                    .put("cat", n.categoryId)
                    .put("fav", n.isFavorite)
                    .put("created", n.createdAt)
                    .put("updated", n.updatedAt)
                    .also { o -> n.deletedAt?.let { o.put("deletedAt", it) } },
            )
        }
        root.put("notes", noteArr)

        return root.toString().toByteArray(Charsets.UTF_8)
    }

    fun decode(bytes: ByteArray): VaultPayload {
        try {
            val root = JSONObject(String(bytes, Charsets.UTF_8))
            val schema = root.getInt("schema")
            if (schema !in 1..VaultPayload.CURRENT_SCHEMA) {
                throw VaultFormatException(VaultFormatException.Kind.UNSUPPORTED)
            }
            val profile = root.optJSONObject("profile")?.let {
                Profile(
                    firstName = it.getString("first"),
                    surname = it.getString("surname"),
                    avatarKey = it.optString("avatar", "initials").ifEmpty { "initials" },
                )
            }
            val arr = root.getJSONArray("entries")
            if (arr.length() > MAX_ENTRIES) throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
            val entries = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val tagsJson = o.optJSONArray("tags")
                val tags = if (tagsJson != null) {
                    if (tagsJson.length() > MAX_TAGS) throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
                    List(tagsJson.length()) { ti -> tagsJson.getString(ti) }
                } else emptyList()
                LoginEntry(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    serviceName = o.optString("service", ""),
                    username = o.optString("user", ""),
                    email = o.optString("email", ""),
                    password = o.optString("pw", ""),
                    websiteUrl = o.optString("url", ""),
                    categoryId = o.optString("cat", Categories.OTHER).ifEmpty { Categories.OTHER },
                    notes = o.optString("notes", ""),
                    isFavorite = o.optBoolean("fav", false),
                    createdAt = o.getLong("created"),
                    updatedAt = o.getLong("updated"),
                    lastUsedAt = if (o.has("used")) o.getLong("used") else null,
                    tags = tags,
                    iconKey = o.optString("icon", ""),
                    deletedAt = if (o.has("deletedAt")) o.getLong("deletedAt") else null,
                )
            }

            val catArr = root.optJSONArray("categories")
            val customCategories = if (catArr != null) {
                if (catArr.length() > MAX_CATEGORIES) throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
                List(catArr.length()) { i ->
                    val o = catArr.getJSONObject(i)
                    CustomCategory(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        iconKey = o.optString("icon", "folder").ifEmpty { "folder" },
                        sortOrder = o.optInt("order", i),
                    )
                }
            } else emptyList()

            val noteArr = root.optJSONArray("notes")
            val notes = if (noteArr != null) {
                if (noteArr.length() > MAX_NOTES) throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
                List(noteArr.length()) { i ->
                    val o = noteArr.getJSONObject(i)
                    SecureNote(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        content = o.optString("content", ""),
                        categoryId = o.optString("cat", Categories.OTHER).ifEmpty { Categories.OTHER },
                        isFavorite = o.optBoolean("fav", false),
                        createdAt = o.getLong("created"),
                        updatedAt = o.getLong("updated"),
                        deletedAt = if (o.has("deletedAt")) o.getLong("deletedAt") else null,
                    )
                }
            } else emptyList()

            return VaultPayload(
                schemaVersion = VaultPayload.CURRENT_SCHEMA,
                profile = profile,
                entries = entries,
                customCategories = customCategories,
                notes = notes,
            )
        } catch (e: JSONException) {
            throw VaultFormatException(VaultFormatException.Kind.CORRUPT)
        }
    }
}
