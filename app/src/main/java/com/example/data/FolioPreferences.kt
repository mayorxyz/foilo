package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.FileCategory
import com.example.model.MountedRoot
import com.example.model.RecentActivity
import com.example.model.SortOption
import com.example.model.ThemeMode
import com.example.model.VaultAuthMode
import com.example.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.folioDataStore: DataStore<Preferences> by preferencesDataStore(name = "folio_prefs")

class FolioPreferences(private val context: Context) {

    private object Keys {
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SHOW_HIDDEN = booleanPreferencesKey("show_hidden")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val STARRED_IDS = stringSetPreferencesKey("starred_ids")
        val MOUNTED_SAF_JSON = stringPreferencesKey("mounted_saf_json")
        val RECENT_ACTIVITY_JSON = stringPreferencesKey("recent_activity_json")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val VAULT_PATTERN_HASH = stringPreferencesKey("vault_pattern_hash")
        val VAULT_PATTERN_SALT = stringPreferencesKey("vault_pattern_salt")
        val VAULT_AUTH_MODE = stringPreferencesKey("vault_auth_mode")
        val BIOMETRIC_VAULT_ENABLED = booleanPreferencesKey("biometric_vault_enabled")
        val CLEANUP_NOTIFICATIONS_ENABLED = booleanPreferencesKey("cleanup_notifications_enabled")
    }

    val sortOption: Flow<SortOption> = context.folioDataStore.data.map { prefs ->
        prefs[Keys.SORT_OPTION]?.let { name -> SortOption.entries.find { it.name == name } }
            ?: SortOption.NAME_ASC
    }

    val viewMode: Flow<ViewMode> = context.folioDataStore.data.map { prefs ->
        prefs[Keys.VIEW_MODE]?.let { name -> ViewMode.entries.find { it.name == name } }
            ?: ViewMode.LIST
    }

    val showHidden: Flow<Boolean> = context.folioDataStore.data.map { prefs ->
        prefs[Keys.SHOW_HIDDEN] ?: false
    }

    val themeMode: Flow<ThemeMode> = context.folioDataStore.data.map { prefs ->
        prefs[Keys.THEME_MODE]?.let { name -> ThemeMode.entries.find { it.name == name } }
            ?: ThemeMode.SYSTEM
    }

    val starredIds: Flow<Set<String>> = context.folioDataStore.data.map { prefs ->
        prefs[Keys.STARRED_IDS] ?: emptySet()
    }

    val mountedSafRoots: Flow<List<MountedRoot>> = context.folioDataStore.data.map { prefs ->
        parseMountedRoots(prefs[Keys.MOUNTED_SAF_JSON])
    }

    val recentActivities: Flow<List<RecentActivity>> = context.folioDataStore.data.map { prefs ->
        parseRecentActivities(prefs[Keys.RECENT_ACTIVITY_JSON])
    }

    val isVaultPinConfigured: Flow<Boolean> = context.folioDataStore.data.map { prefs ->
        !prefs[Keys.VAULT_PIN_HASH].isNullOrEmpty()
    }

    val isVaultPatternConfigured: Flow<Boolean> = context.folioDataStore.data.map { prefs ->
        !prefs[Keys.VAULT_PATTERN_HASH].isNullOrEmpty()
    }

    val vaultAuthMode: Flow<VaultAuthMode> = context.folioDataStore.data.map { prefs ->
        prefs[Keys.VAULT_AUTH_MODE]?.let { name -> VaultAuthMode.entries.find { it.name == name } }
            ?: VaultAuthMode.PIN
    }

    val biometricVaultEnabled: Flow<Boolean> = context.folioDataStore.data.map { prefs ->
        prefs[Keys.BIOMETRIC_VAULT_ENABLED] ?: false
    }

    val cleanupNotificationsEnabled: Flow<Boolean> = context.folioDataStore.data.map { prefs ->
        prefs[Keys.CLEANUP_NOTIFICATIONS_ENABLED] ?: false
    }

    suspend fun setSortOption(option: SortOption) {
        context.folioDataStore.edit { it[Keys.SORT_OPTION] = option.name }
    }

    suspend fun setViewMode(mode: ViewMode) {
        context.folioDataStore.edit { it[Keys.VIEW_MODE] = mode.name }
    }

    suspend fun setShowHidden(show: Boolean) {
        context.folioDataStore.edit { it[Keys.SHOW_HIDDEN] = show }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.folioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun toggleStarred(id: String): Boolean {
        var added = false
        context.folioDataStore.edit { prefs ->
            val current = prefs[Keys.STARRED_IDS]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(id)) {
                current.remove(id)
                added = false
            } else {
                current.add(id)
                added = true
            }
            prefs[Keys.STARRED_IDS] = current
        }
        return added
    }

    suspend fun addMountedSafRoot(uriString: String, label: String) {
        context.folioDataStore.edit { prefs ->
            val current = parseMountedRoots(prefs[Keys.MOUNTED_SAF_JSON]).toMutableList()
            current.removeAll { it.treeUriString == uriString }
            current.add(
                MountedRoot(
                    id = "saf:$uriString",
                    label = label,
                    isSaf = true,
                    treeUriString = uriString
                )
            )
            val array = JSONArray()
            current.forEach { root ->
                array.put(
                    JSONObject().apply {
                        put("id", root.id)
                        put("label", root.label)
                        put("uri", root.treeUriString ?: "")
                    }
                )
            }
            prefs[Keys.MOUNTED_SAF_JSON] = array.toString()
        }
    }

    suspend fun removeMountedSafRoot(uriString: String) {
        context.folioDataStore.edit { prefs ->
            val current = parseMountedRoots(prefs[Keys.MOUNTED_SAF_JSON])
                .filterNot { it.treeUriString == uriString }
            val array = JSONArray()
            current.forEach { root ->
                array.put(
                    JSONObject().apply {
                        put("id", root.id)
                        put("label", root.label)
                        put("uri", root.treeUriString ?: "")
                    }
                )
            }
            prefs[Keys.MOUNTED_SAF_JSON] = array.toString()
        }
    }

    suspend fun logActivity(activity: RecentActivity) {
        context.folioDataStore.edit { prefs ->
            val current = parseRecentActivities(prefs[Keys.RECENT_ACTIVITY_JSON]).toMutableList()
            current.removeAll { it.pathOrUri == activity.pathOrUri && it.action == activity.action }
            current.add(0, activity)
            val trimmed = current.take(30)
            val array = JSONArray()
            trimmed.forEach { item ->
                array.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("action", item.action)
                        put("ts", item.timestampMillis)
                        put("path", item.pathOrUri)
                        put("category", item.category.name)
                        put("saf", item.isSaf)
                    }
                )
            }
            prefs[Keys.RECENT_ACTIVITY_JSON] = array.toString()
        }
    }

    suspend fun clearRecentActivity() {
        context.folioDataStore.edit { it.remove(Keys.RECENT_ACTIVITY_JSON) }
    }

    suspend fun saveVaultPinCredentials(hash: String, salt: String) {
        context.folioDataStore.edit { prefs ->
            prefs[Keys.VAULT_PIN_HASH] = hash
            prefs[Keys.VAULT_PIN_SALT] = salt
        }
    }

    suspend fun getVaultPinCredentials(): Pair<String, String>? {
        val prefs = context.folioDataStore.data.first()
        val hash = prefs[Keys.VAULT_PIN_HASH] ?: return null
        val salt = prefs[Keys.VAULT_PIN_SALT] ?: return null
        return hash to salt
    }

    suspend fun saveVaultPatternCredentials(hash: String, salt: String) {
        context.folioDataStore.edit { prefs ->
            prefs[Keys.VAULT_PATTERN_HASH] = hash
            prefs[Keys.VAULT_PATTERN_SALT] = salt
        }
    }

    suspend fun getVaultPatternCredentials(): Pair<String, String>? {
        val prefs = context.folioDataStore.data.first()
        val hash = prefs[Keys.VAULT_PATTERN_HASH] ?: return null
        val salt = prefs[Keys.VAULT_PATTERN_SALT] ?: return null
        return hash to salt
    }

    suspend fun setVaultAuthMode(mode: VaultAuthMode) {
        context.folioDataStore.edit { it[Keys.VAULT_AUTH_MODE] = mode.name }
    }

    suspend fun setBiometricVaultEnabled(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.BIOMETRIC_VAULT_ENABLED] = enabled }
    }

    suspend fun setCleanupNotificationsEnabled(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.CLEANUP_NOTIFICATIONS_ENABLED] = enabled }
    }

    private fun parseMountedRoots(raw: String?): List<MountedRoot> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val uri = obj.optString("uri")
                    if (uri.isNotBlank()) {
                        add(
                            MountedRoot(
                                id = obj.optString("id", "saf:$uri"),
                                label = obj.optString("label", "External Folder"),
                                isSaf = true,
                                treeUriString = uri
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseRecentActivities(raw: String?): List<RecentActivity> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val categoryName = obj.optString("category", FileCategory.OTHER.name)
                    val category = FileCategory.entries.find { it.name == categoryName }
                        ?: FileCategory.OTHER
                    add(
                        RecentActivity(
                            id = obj.optString("id", "$i"),
                            title = obj.optString("title"),
                            action = obj.optString("action"),
                            timestampMillis = obj.optLong("ts"),
                            pathOrUri = obj.optString("path"),
                            category = category,
                            isSaf = obj.optBoolean("saf", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
