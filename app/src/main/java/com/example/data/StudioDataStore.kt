package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.RecentPdfEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pastel_studio_preferences",
)

class StudioDataStore(private val context: Context) {

    val statusTreeUrisFlow: Flow<Set<String>> = context.studioDataStore.data.map { prefs ->
        prefs[KEY_STATUS_TREE_URIS] ?: emptySet()
    }

    val savedStatusIdsFlow: Flow<Set<String>> = context.studioDataStore.data.map { prefs ->
        prefs[KEY_SAVED_STATUS_IDS] ?: emptySet()
    }

    val favoriteStatusIdsFlow: Flow<Set<String>> = context.studioDataStore.data.map { prefs ->
        prefs[KEY_FAVORITE_STATUS_IDS] ?: setOf("status_puppy")
    }

    val bookmarkedPagesFlow: Flow<Set<Int>> = context.studioDataStore.data.map { prefs ->
        val raw = prefs[KEY_PDF_BOOKMARKS] ?: "[3]"
        parseIntSet(raw, default = setOf(3))
    }

    val recentPdfsFlow: Flow<List<RecentPdfEntry>> = context.studioDataStore.data.map { prefs ->
        val raw = prefs[KEY_RECENT_PDFS] ?: "[]"
        parseRecentPdfs(raw)
    }

    suspend fun getStatusTreeUris(): Set<String> = statusTreeUrisFlow.first()
    suspend fun getSavedStatusIds(): Set<String> = savedStatusIdsFlow.first()
    suspend fun getFavoriteStatusIds(): Set<String> = favoriteStatusIdsFlow.first()
    suspend fun getBookmarkedPages(): Set<Int> = bookmarkedPagesFlow.first()
    suspend fun getRecentPdfs(): List<RecentPdfEntry> = recentPdfsFlow.first()

    suspend fun addStatusTreeUri(uriString: String) {
        context.studioDataStore.edit { prefs ->
            val current = prefs[KEY_STATUS_TREE_URIS] ?: emptySet()
            prefs[KEY_STATUS_TREE_URIS] = current + uriString
        }
    }

    suspend fun removeStatusTreeUri(uriString: String) {
        context.studioDataStore.edit { prefs ->
            val current = prefs[KEY_STATUS_TREE_URIS] ?: emptySet()
            prefs[KEY_STATUS_TREE_URIS] = current - uriString
        }
    }

    suspend fun setSavedStatusIds(ids: Set<String>) {
        context.studioDataStore.edit { prefs ->
            prefs[KEY_SAVED_STATUS_IDS] = ids
        }
    }

    suspend fun setFavoriteStatusIds(ids: Set<String>) {
        context.studioDataStore.edit { prefs ->
            prefs[KEY_FAVORITE_STATUS_IDS] = ids
        }
    }

    suspend fun setBookmarkedPages(pages: Set<Int>) {
        val arr = JSONArray()
        pages.sorted().forEach { arr.put(it) }
        context.studioDataStore.edit { prefs ->
            prefs[KEY_PDF_BOOKMARKS] = arr.toString()
        }
    }

    suspend fun recordRecentPdf(entry: RecentPdfEntry) {
        context.studioDataStore.edit { prefs ->
            val existing = parseRecentPdfs(prefs[KEY_RECENT_PDFS] ?: "[]")
            val updated = (listOf(entry) + existing.filterNot { it.uriString == entry.uriString }).take(10)
            val arr = JSONArray()
            updated.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("uri", item.uriString)
                        put("name", item.fileName)
                        put("ts", item.lastOpenedMs)
                    },
                )
            }
            prefs[KEY_RECENT_PDFS] = arr.toString()
        }
    }

    private fun parseIntSet(raw: String, default: Set<Int>): Set<Int> = runCatching {
        val arr = JSONArray(raw)
        buildSet {
            for (i in 0 until arr.length()) add(arr.getInt(i))
        }
    }.getOrDefault(default)

    private fun parseRecentPdfs(raw: String): List<RecentPdfEntry> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    RecentPdfEntry(
                        uriString = obj.getString("uri"),
                        fileName = obj.getString("name"),
                        lastOpenedMs = obj.optLong("ts", 0L),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())

    companion object {
        private val KEY_STATUS_TREE_URIS = stringSetPreferencesKey("status_tree_uris")
        private val KEY_SAVED_STATUS_IDS = stringSetPreferencesKey("saved_status_ids")
        private val KEY_FAVORITE_STATUS_IDS = stringSetPreferencesKey("favorite_status_ids")
        private val KEY_PDF_BOOKMARKS = stringPreferencesKey("pdf_bookmarks_json")
        private val KEY_RECENT_PDFS = stringPreferencesKey("recent_pdfs_json")
    }
}
