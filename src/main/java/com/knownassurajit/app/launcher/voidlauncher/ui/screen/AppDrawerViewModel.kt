package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager
import com.knownassurajit.app.launcher.voidlauncher.helper.PrivateSpaceHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.ScreenTimeResult
import com.knownassurajit.app.launcher.voidlauncher.helper.ScreenTimeSource
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeColor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Immutable
data class AppDrawerPrefsState(
    val showAlphabetCategories: Boolean = true,
    val privateSpaceIconColor: HomeColor = HomeColor.Default,
    val appDrawerTextSizeScale: Float = 1.0f,
    val privateSpaceEnabled: Boolean = true,
    val autoShowKeyboard: Boolean = false,
)

@Immutable
internal data class IndexedAppEntry(
    val app: AppModel,
    val lowercaseLabel: String,
)

/**
 * Holds what the app library shows besides the app list: today's foreground time per app,
 * drawer preferences, and pre-indexed, sorted-grouped app lists computed off the main thread.
 */
class AppDrawerViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val prefs = Prefs.get(appContext)
    private val source = ScreenTimeSource(appContext)

    private val _usage = MutableStateFlow<ImmutableMap<String, Long>>(persistentMapOf())

    /**
     * Foreground milliseconds today per package. Empty until read, and whenever [refreshUsage] is
     * told the figures are off or cannot be read.
     */
    val usage: StateFlow<ImmutableMap<String, Long>> = _usage.asStateFlow()

    private val _drawerPrefs = MutableStateFlow(readDrawerPrefs())
    val drawerPrefs: StateFlow<AppDrawerPrefsState> = _drawerPrefs.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val indexedApps =
        AppCacheManager.appCacheFlow
            .map { apps -> buildAppEntries(apps) }
            .flowOn(Dispatchers.Default)

    val groupedApps: StateFlow<ImmutableMap<String, ImmutableList<AppModel>>> =
        combine(indexedApps, _searchQuery) { entries, query ->
            filterAndGroupApps(entries, query)
        }.flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = filterAndGroupApps(buildAppEntries(AppCacheManager.appCacheFlow.value), ""),
            )

    private var refreshJob: Job? = null
    private var lastRefreshAt = UsageRefreshPolicy.NEVER
    private var lastEnabled: Boolean? = null

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun refreshPrefs() {
        val updated = readDrawerPrefs()
        if (updated != _drawerPrefs.value) {
            _drawerPrefs.value = updated
        }
    }

    private fun readDrawerPrefs(): AppDrawerPrefsState =
        AppDrawerPrefsState(
            showAlphabetCategories = prefs.showAlphabetCategories,
            privateSpaceIconColor = HomeColor.parse(prefs.privateSpaceIconColor),
            appDrawerTextSizeScale = prefs.appDrawerTextSizeScale,
            privateSpaceEnabled = prefs.privateSpaceEnabled,
            autoShowKeyboard = prefs.autoShowKeyboard,
        )

    /**
     * Reads the usage again. [enabled] is whether the library shows usage at all (Screen time on, the
     * library switch on): when it is not, the figures are cleared and nothing is queried. Calls that
     * repeat the same request within a couple of seconds are ignored, because the drawer asks when it
     * opens and again when its lifecycle resumes, which is the same moment from the user's side.
     */
    fun refreshUsage(enabled: Boolean) {
        val now = SystemClock.elapsedRealtime()
        if (UsageRefreshPolicy.shouldSkip(enabled, lastEnabled, lastRefreshAt, now)) return
        lastEnabled = enabled
        lastRefreshAt = now
        refreshJob?.cancel()
        if (!enabled) {
            _usage.value = persistentMapOf()
            return
        }
        refreshJob =
            viewModelScope.launch {
                val result = withContext(Dispatchers.IO) { source.loadToday() }
                _usage.value = (result as? ScreenTimeResult.Usage)?.millisByPackage?.toImmutableMap() ?: persistentMapOf()
            }
    }
}

internal fun buildAppEntries(
    apps: List<AppModel>,
    locale: Locale = Locale.getDefault(),
): ImmutableList<IndexedAppEntry> {
    if (apps.isEmpty()) return persistentListOf()
    return buildList(apps.size) {
        for (app in apps) {
            if (!PrivateSpaceHelper.isAddEntry(app)) {
                add(IndexedAppEntry(app = app, lowercaseLabel = app.appLabel.lowercase(locale)))
            }
        }
    }.toImmutableList()
}

/**
 * Filters [entries] by [query] and groups them preserving the existing sorted order in a
 * [LinkedHashMap], avoiding redundant per-keystroke sorting.
 */
internal fun filterAndGroupApps(
    entries: List<IndexedAppEntry>,
    query: String,
    locale: Locale = Locale.getDefault(),
): ImmutableMap<String, ImmutableList<AppModel>> {
    if (entries.isEmpty()) return persistentMapOf()
    val grouped =
        filterAndGroupSorted(
            items = entries,
            labelOf = { it.app.appLabel },
            lowercaseOf = { it.lowercaseLabel },
            query = query,
            locale = locale,
        )
    if (grouped.isEmpty()) return persistentMapOf()
    val result = LinkedHashMap<String, ImmutableList<AppModel>>(grouped.size)
    for ((letter, bucket) in grouped) {
        result[letter] = bucket.map { it.app }.toImmutableList()
    }
    return result.toImmutableMap()
}

internal fun <T> filterAndGroupSorted(
    items: List<T>,
    labelOf: (T) -> String,
    lowercaseOf: (T) -> String,
    query: String,
    locale: Locale = Locale.getDefault(),
): ImmutableMap<String, ImmutableList<T>> {
    if (items.isEmpty()) return persistentMapOf()
    val needle = query.trim().lowercase(locale)
    val grouped = LinkedHashMap<String, MutableList<T>>()
    for (item in items) {
        if (needle.isNotEmpty() && !lowercaseOf(item).contains(needle)) continue
        val letter = firstBucketLetter(labelOf(item), locale)
        grouped.getOrPut(letter) { mutableListOf() }.add(item)
    }
    if (grouped.isEmpty()) return persistentMapOf()
    val result = LinkedHashMap<String, ImmutableList<T>>(grouped.size)
    for ((letter, bucket) in grouped) {
        result[letter] = bucket.toImmutableList()
    }
    return result.toImmutableMap()
}

internal fun firstBucketLetter(
    label: String,
    locale: Locale = Locale.getDefault(),
): String {
    if (label.isEmpty()) return "#"
    val firstCp = label.codePointAt(0)
    return String(Character.toChars(firstCp)).uppercase(locale)
}

internal fun filterPrivateApps(
    privateApps: List<AppModel>,
    query: String,
    locale: Locale = Locale.getDefault(),
): ImmutableList<AppModel> {
    if (privateApps.isEmpty()) return persistentListOf()
    val needle = query.trim().lowercase(locale)
    return buildList(privateApps.size) {
        for (app in privateApps) {
            if (PrivateSpaceHelper.isAddEntry(app)) continue
            if (needle.isEmpty() || app.appLabel.lowercase(locale).contains(needle)) {
                add(app)
            }
        }
    }.toImmutableList()
}

internal fun disambiguateAppKeys(
    apps: List<AppModel>,
    prefix: String,
): ImmutableList<String> = disambiguateKeys(apps.map { it.id }, prefix)

internal fun disambiguateKeys(
    rawIds: List<String>,
    prefix: String,
): ImmutableList<String> {
    if (rawIds.isEmpty()) return persistentListOf()
    val used = HashSet<String>(rawIds.size)
    return buildList(rawIds.size) {
        for (rawId in rawIds) {
            val base = "${prefix}_$rawId"
            var candidate = base
            if (!used.add(candidate)) {
                var suffix = 1
                while (!used.add("$base#$suffix")) {
                    suffix++
                }
                candidate = "$base#$suffix"
            }
            add(candidate)
        }
    }.toImmutableList()
}

/** When [AppDrawerViewModel.refreshUsage] may ignore a request. Pure, so the rule is JVM-testable. */
internal object UsageRefreshPolicy {
    const val MIN_REFRESH_INTERVAL_MS = 2_000L
    const val NEVER = Long.MIN_VALUE

    /**
     * A repeat of the previous request ([enabled] equals [lastEnabled]) that came less than
     * [MIN_REFRESH_INTERVAL_MS] after it. A change of the setting is never held back.
     */
    fun shouldSkip(
        enabled: Boolean,
        lastEnabled: Boolean?,
        lastRefreshAt: Long,
        now: Long,
    ): Boolean = lastEnabled == enabled && lastRefreshAt != NEVER && now - lastRefreshAt < MIN_REFRESH_INTERVAL_MS
}
