package com.lateinlabs.andora.data.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lateinlabs.andora.data.model.BugNote
import com.lateinlabs.andora.data.model.MonitoredHost
import com.lateinlabs.andora.data.model.NetworkSnapshot
import com.lateinlabs.andora.data.model.UserSettings
import com.lateinlabs.andora.data.model.WolTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.andoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "andora_prefs")

class PreferencesStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val SETTINGS = stringPreferencesKey("settings_json")
        val ALIASES = stringPreferencesKey("aliases_json")
        val WOL_TARGETS = stringPreferencesKey("wol_targets_json")
        val MONITORED_HOSTS = stringPreferencesKey("monitored_hosts_json")
        val SNAPSHOTS = stringPreferencesKey("snapshots_json")
        val BUG_NOTES = stringPreferencesKey("bug_notes_json")
        val IGNORED_IPS = stringPreferencesKey("ignored_ips_json")
        val GITHUB_PAT = stringPreferencesKey("github_pat_local")
    }

    val settingsFlow: Flow<UserSettings> = context.andoraDataStore.data.map { prefs ->
        prefs[Keys.SETTINGS]?.let { runCatching { json.decodeFromString<UserSettings>(it) }.getOrNull() }
            ?: UserSettings()
    }

    val aliasesFlow: Flow<Map<String, String>> = context.andoraDataStore.data.map { prefs ->
        prefs[Keys.ALIASES]?.let { runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull() }
            ?: emptyMap()
    }

    val wolTargetsFlow: Flow<List<WolTarget>> = context.andoraDataStore.data.map { prefs ->
        prefs[Keys.WOL_TARGETS]?.let { runCatching { json.decodeFromString<List<WolTarget>>(it) }.getOrNull() }
            ?: emptyList()
    }

    val monitoredHostsFlow: Flow<List<MonitoredHost>> = context.andoraDataStore.data.map { prefs ->
        prefs[Keys.MONITORED_HOSTS]?.let { runCatching { json.decodeFromString<List<MonitoredHost>>(it) }.getOrNull() }
            ?: emptyList()
    }

    val snapshotsFlow: Flow<List<NetworkSnapshot>> = context.andoraDataStore.data.map { prefs ->
        prefs[Keys.SNAPSHOTS]?.let { runCatching { json.decodeFromString<List<NetworkSnapshot>>(it) }.getOrNull() }
            ?: emptyList()
    }

    val bugNotesFlow: Flow<List<BugNote>> = context.andoraDataStore.data.map { prefs ->
        prefs[Keys.BUG_NOTES]?.let { runCatching { json.decodeFromString<List<BugNote>>(it) }.getOrNull() }
            ?: emptyList()
    }

    val ignoredIpsFlow: Flow<Set<String>> = context.andoraDataStore.data.map { prefs ->
        prefs[Keys.IGNORED_IPS]?.let { runCatching { json.decodeFromString<Set<String>>(it) }.getOrNull() }
            ?: emptySet()
    }

    val githubPatFlow: Flow<String> = context.andoraDataStore.data.map { prefs ->
        prefs[Keys.GITHUB_PAT].orEmpty()
    }

    suspend fun saveSettings(settings: UserSettings) {
        context.andoraDataStore.edit { it[Keys.SETTINGS] = json.encodeToString(settings) }
    }

    suspend fun saveAliases(aliases: Map<String, String>) {
        context.andoraDataStore.edit { it[Keys.ALIASES] = json.encodeToString(aliases) }
    }

    suspend fun saveWolTargets(targets: List<WolTarget>) {
        context.andoraDataStore.edit { it[Keys.WOL_TARGETS] = json.encodeToString(targets) }
    }

    suspend fun saveMonitoredHosts(hosts: List<MonitoredHost>) {
        context.andoraDataStore.edit { it[Keys.MONITORED_HOSTS] = json.encodeToString(hosts) }
    }

    suspend fun saveSnapshots(snapshots: List<NetworkSnapshot>) {
        context.andoraDataStore.edit { it[Keys.SNAPSHOTS] = json.encodeToString(snapshots) }
    }

    suspend fun saveBugNotes(notes: List<BugNote>) {
        context.andoraDataStore.edit { it[Keys.BUG_NOTES] = json.encodeToString(notes) }
    }

    suspend fun saveIgnoredIps(ips: Set<String>) {
        context.andoraDataStore.edit { it[Keys.IGNORED_IPS] = json.encodeToString(ips) }
    }

    suspend fun saveGithubPat(token: String) {
        context.andoraDataStore.edit {
            if (token.isBlank()) it.remove(Keys.GITHUB_PAT)
            else it[Keys.GITHUB_PAT] = token
        }
    }
}
