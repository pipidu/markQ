package com.markq.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.markq.core.MarkHomeList
import com.markq.core.MarkListFilter
import com.markq.core.MarkListQuery
import com.markq.core.MarkScope
import com.markq.core.MarkScopeLists
import com.markq.data.MarkRepository
import com.markq.data.local.EntryWithAttachments
import com.markq.data.remote.SyncUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repo: MarkRepository,
) : ViewModel() {
    private val _listFilter = MutableStateFlow<MarkListFilter>(MarkListFilter.All)
    val listFilter: StateFlow<MarkListFilter> = _listFilter.asStateFlow()
    private val _scopeFilter = MutableStateFlow(MarkScope.SHARED)
    val scopeFilter: StateFlow<String> = _scopeFilter.asStateFlow()
    private val _keptVisible = MutableStateFlow<Set<String>>(emptySet())
    private val _justCompletedNonce = MutableStateFlow(0)
    val justCompletedNonce: StateFlow<Int> = _justCompletedNonce.asStateFlow()
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    private val _searchOpen = MutableStateFlow(false)
    val searchOpen: StateFlow<Boolean> = _searchOpen.asStateFlow()
    private val _pulling = MutableStateFlow(false)
    val pulling: StateFlow<Boolean> = _pulling.asStateFlow()
    private val _saveHint = MutableStateFlow<String?>(null)
    val saveHint: StateFlow<String?> = _saveHint.asStateFlow()
    private val _listsReady = MutableStateFlow(false)
    val listsReady: StateFlow<Boolean> = _listsReady.asStateFlow()

    val availableTags: StateFlow<List<String>> = combine(
        repo.incompleteTagScopes,
        _scopeFilter,
    ) { rows, scope ->
        MarkScopeLists.tagsForScope(rows.map { it.tags to it.scope }, scope)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val entries: StateFlow<List<EntryWithAttachments>> = combine(
        _listFilter,
        _searchQuery,
        _keptVisible,
        _scopeFilter,
    ) { filter, query, kept, scope ->
        HomeListQuery(filter, query, kept, scope)
    }.flatMapLatest { q ->
        val source = when (val query = MarkListQuery.forFilter(q.filter, q.kept)) {
            MarkListQuery.Completed -> repo.observeCompletedEntries()
            MarkListQuery.RecentlyDeleted -> repo.observeRecentlyDeleted()
            MarkListQuery.Incomplete -> repo.observeIncompleteEntries()
            is MarkListQuery.IncompleteOrIds -> repo.observeIncompleteOrIds(query.ids)
        }
        source.map { rows ->
            rows.filter { row ->
                MarkScope.normalize(row.entry.scope) == q.scope &&
                    (
                        q.filter is MarkListFilter.RecentlyDeleted ||
                            MarkHomeList.matches(
                                completed = row.entry.completed,
                                storedTags = row.entry.tags,
                                text = row.entry.text,
                                createdBy = row.entry.createdBy,
                                completedBy = row.entry.completedBy,
                                filter = q.filter,
                                stayVisible = row.entry.id in q.kept,
                                query = q.query,
                            )
                        ) &&
                    (
                        q.query.isBlank() ||
                            q.filter !is MarkListFilter.RecentlyDeleted ||
                            com.markq.core.MarkSearch.matches(
                                q.query,
                                row.entry.text,
                                com.markq.core.MarkTags.decode(row.entry.tags),
                                row.entry.createdBy,
                                row.entry.completedBy,
                            )
                        )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hasAnyMarks: StateFlow<Boolean> = combine(repo.activeScopes, _scopeFilter) { scopes, scope ->
        MarkScopeLists.hasScope(scopes, scope)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val hasCompleted: StateFlow<Boolean> = combine(repo.completedScopes, _scopeFilter) { scopes, scope ->
        MarkScopeLists.hasScope(scopes, scope)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val syncState: StateFlow<SyncUiState> = repo.syncState
    val pendingCount: StateFlow<Int> = repo.pendingUploadCount.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        0,
    )
    val lastSyncEpochMs: StateFlow<Long> = repo.settingsFlow.map { it.lastSyncEpochMs }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        0L,
    )

    init {
        viewModelScope.launch { repo.sync() }
        viewModelScope.launch {
            repo.saveHints.collect { _saveHint.value = it }
        }
        viewModelScope.launch {
            combine(availableTags, _listFilter) { tags, selected -> selected to tags }
                .collect { (selected, tags) ->
                    if (selected is MarkListFilter.Tag &&
                        tags.none { it.equals(selected.name, ignoreCase = true) }
                    ) {
                        _listFilter.value = MarkListFilter.All
                    }
                }
        }
        viewModelScope.launch {
            combine(repo.entries, repo.activeScopes, repo.completedScopes) { _, _, _ -> true }
                .collect { _listsReady.value = true }
        }
    }

    fun setListFilter(filter: MarkListFilter) {
        _listFilter.value = filter
        _keptVisible.value = emptySet()
    }

    fun setScopeFilter(scope: String) {
        val next = MarkScope.normalize(scope)
        if (_scopeFilter.value == next) return
        _scopeFilter.value = next
        _keptVisible.value = emptySet()
        _listFilter.value = MarkListFilter.All
        _searchQuery.value = ""
        _searchOpen.value = false
    }

    fun showCompleted() {
        setListFilter(MarkListFilter.Completed)
    }

    fun setSearchQuery(value: String) {
        _searchQuery.value = value
    }

    fun openSearch() {
        _searchOpen.value = true
    }

    fun closeSearch() {
        _searchOpen.value = false
        _searchQuery.value = ""
    }

    fun consumeSaveHint() {
        _saveHint.value = null
    }

    fun refresh(fromPull: Boolean = false) {
        _keptVisible.value = emptySet()
        viewModelScope.launch {
            if (fromPull) _pulling.value = true
            try {
                repo.sync()
            } finally {
                if (fromPull) _pulling.value = false
            }
        }
    }

    fun complete(id: String) {
        viewModelScope.launch {
            val wasCompleted = repo.getEntry(id)?.entry?.completed == true
            val hidesCompleted = _listFilter.value !is MarkListFilter.Completed
            if (!wasCompleted && hidesCompleted) {
                _keptVisible.value = _keptVisible.value + id
                _justCompletedNonce.value = _justCompletedNonce.value + 1
            }
            repo.complete(id)
            if (wasCompleted) {
                _keptVisible.value = _keptVisible.value - id
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { repo.delete(id) }
    }

    fun restore(id: String) {
        viewModelScope.launch { repo.restore(id) }
    }
}

private data class HomeListQuery(
    val filter: MarkListFilter,
    val query: String,
    val kept: Set<String>,
    val scope: String,
)
