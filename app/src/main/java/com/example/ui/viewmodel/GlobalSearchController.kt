package com.example.ui.viewmodel

import com.example.data.model.VortixSettings
import com.example.data.repository.GlobalSearchResults
import com.example.data.repository.VortixRepository
import com.example.data.util.ExperienceMetrics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class GlobalSearchController(
    private val scope: CoroutineScope,
    private val repository: VortixRepository,
    private val isKidsModeActive: StateFlow<Boolean>,
    private val settings: StateFlow<VortixSettings>
) {
    private val _globalSearchQuery = MutableStateFlow("")
    val globalSearchQuery: StateFlow<String> = _globalSearchQuery.asStateFlow()

    private val _globalSearchResults = MutableStateFlow(GlobalSearchResults())
    val globalSearchResults: StateFlow<GlobalSearchResults> = _globalSearchResults.asStateFlow()
    private var globalSearchJob: Job? = null
    private var remoteGlobalSearchJob: Job? = null

    fun updateQuery(query: String) {
        _globalSearchQuery.value = query
        globalSearchJob?.cancel()
        remoteGlobalSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _globalSearchResults.value = GlobalSearchResults(query = trimmed)
            return
        }
        _globalSearchResults.value = _globalSearchResults.value.copy(query = trimmed, isSearching = true, remoteStatus = "")
        globalSearchJob = scope.launch {
            val started = android.os.SystemClock.elapsedRealtime()
            delay(120L)
            val res = repository.searchLocalCatalog(
                rawQuery = trimmed,
                kidsMode = isKidsModeActive.value,
                epgOffsetMinutes = settings.value.epgOffsetMinutes
            )
            _globalSearchResults.value = res
            ExperienceMetrics.finish(ExperienceMetrics.Action.LOCAL_SEARCH, started)
        }
    }

    fun searchRemote() {
        val q = _globalSearchQuery.value.trim()
        if (q.length < 2) return
        remoteGlobalSearchJob?.cancel()
        remoteGlobalSearchJob = scope.launch {
            _globalSearchResults.value = _globalSearchResults.value.copy(
                isSearchingRemote = true,
                remoteStatus = "Scanning remote Xtream / Stalker categories…"
            )
            val hydrated = repository.hydrateRemoteSearchCandidates(q, maxCategories = 4)
            val refreshed = repository.searchLocalCatalog(
                rawQuery = q,
                kidsMode = isKidsModeActive.value,
                epgOffsetMinutes = settings.value.epgOffsetMinutes
            )
            _globalSearchResults.value = refreshed.copy(
                isSearchingRemote = false,
                remoteStatus = if (hydrated > 0) "Hydrated $hydrated remote categories" else "All matching categories already indexed"
            )
        }
    }
}
