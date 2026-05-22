package dev.triliumnova.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.triliumnova.android.data.TriliumRepository
import dev.triliumnova.android.data.local.RecentNoteEntity
import dev.triliumnova.android.data.local.SearchHistoryEntity
import dev.triliumnova.android.data.model.AttachmentResource
import dev.triliumnova.android.data.model.LanguagePreference
import dev.triliumnova.android.data.model.NoteContent
import dev.triliumnova.android.data.model.NoteDto
import dev.triliumnova.android.data.model.ThemePreference
import dev.triliumnova.android.data.model.TriliumSession
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NovaUiState(
    val session: TriliumSession = TriliumSession(),
    val themePreference: ThemePreference = ThemePreference.System,
    val languagePreference: LanguagePreference = LanguagePreference.System,
    val isBusy: Boolean = false,
    val message: String? = null,
    val root: NoteDto? = null,
    val treeNodes: Map<String, NoteDto> = emptyMap(),
    val expandedNodeIds: Set<String> = emptySet(),
    val selectedNote: NoteContent? = null,
    val searchQuery: String = "",
    val searchResults: List<NoteDto> = emptyList(),
    val recentNotes: List<RecentNoteEntity> = emptyList(),
    val searchHistory: List<SearchHistoryEntity> = emptyList(),
    val dayNote: NoteDto? = null,
) {
    val isLoggedIn: Boolean = session.isConfigured
    val strings: NovaStrings
        get() = stringsFor(resolveLanguage(languagePreference))
}

class NovaViewModel(
    private val repository: TriliumRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(NovaUiState())
    private val busyOperations = AtomicInteger(0)

    val uiState: StateFlow<NovaUiState> = mutableState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NovaUiState())

    init {
        viewModelScope.launch {
            repository.session.collect { session ->
                mutableState.update { it.copy(session = session) }
            }
        }
        viewModelScope.launch {
            repository.themePreference.collect { themePreference ->
                mutableState.update { it.copy(themePreference = themePreference) }
            }
        }
        viewModelScope.launch {
            repository.languagePreference.collect { languagePreference ->
                mutableState.update { it.copy(languagePreference = languagePreference) }
            }
        }
        viewModelScope.launch {
            repository.recentNotes.collect { recentNotes ->
                mutableState.update { it.copy(recentNotes = recentNotes) }
            }
        }
        viewModelScope.launch {
            repository.expandedNoteIds.collect { expandedIds ->
                mutableState.update { it.copy(expandedNodeIds = expandedIds) }
            }
        }
        viewModelScope.launch {
            repository.searchHistory.collect { searchHistory ->
                mutableState.update { it.copy(searchHistory = searchHistory) }
            }
        }
    }

    fun login(serverUrl: String, token: String) {
        val strings = uiState.value.strings
        runBusy(strings.connectingTrilium) {
            val appInfo = repository.login(serverUrl, token)
            mutableState.update { it.copy(message = "${strings.connectedTrilium} ${appInfo.appVersion}") }
            refreshRootInternal(clearMessage = false)
        }
    }

    fun loginWithPassword(serverUrl: String, password: String, totpToken: String? = null) {
        val strings = uiState.value.strings
        runBusy(strings.signingInTrilium) {
            val appInfo = repository.loginWithPassword(serverUrl, password, totpToken)
            mutableState.update { it.copy(message = "${strings.connectedTrilium} ${appInfo.appVersion}") }
            refreshRootInternal(clearMessage = false)
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            mutableState.value = NovaUiState(
                languagePreference = uiState.value.languagePreference,
                themePreference = uiState.value.themePreference,
                message = uiState.value.strings.signedOut,
            )
        }
    }

    fun refreshRoot() {
        runBusy {
            refreshRootInternal()
        }
    }

    fun toggleNode(noteId: String) {
        val willExpand = noteId !in uiState.value.expandedNodeIds
        runBusy {
            repository.setExpanded(noteId, willExpand)
            if (willExpand) {
                loadChildrenInternal(noteId)
            }
        }
    }

    fun loadChildren(noteId: String) {
        runBusy {
            loadChildrenInternal(noteId)
        }
    }

    fun openNote(noteId: String) {
        runBusy {
            openNoteInternal(noteId)
        }
    }

    fun closeNote() {
        mutableState.update { it.copy(selectedNote = null) }
    }

    fun saveSelectedNote(title: String, html: String) {
        val current = uiState.value.selectedNote ?: return
        if (current.note.isProtected || current.note.type !in editableTypes) {
            mutableState.update { it.copy(message = it.strings.unsupportedEdit) }
            return
        }
        val strings = uiState.value.strings
        runBusy(strings.saving) {
            val saved = repository.saveNote(current.note.noteId, title, html)
            mutableState.update {
                it.copy(
                    selectedNote = saved,
                    treeNodes = it.treeNodes + (saved.note.noteId to saved.note),
                    message = it.strings.saved,
                )
            }
        }
    }

    fun createChild(parentNoteId: String, title: String) {
        val strings = uiState.value.strings
        runBusy(strings.creatingNote) {
            val note = repository.createNote(parentNoteId, title)
            repository.setExpanded(parentNoteId, true)
            loadChildrenInternal(parentNoteId)
            val content = repository.openNote(note.noteId)
            mutableState.update {
                it.copy(
                    selectedNote = content,
                    treeNodes = it.treeNodes + (note.noteId to note),
                    message = "${it.strings.created} ${note.title}",
                )
            }
        }
    }

    fun deleteSelectedNote() {
        val current = uiState.value.selectedNote ?: return
        if (current.note.noteId == "root") {
            mutableState.update { it.copy(message = it.strings.cannotDeleteRoot) }
            return
        }
        val strings = uiState.value.strings
        runBusy(strings.deleting) {
            repository.deleteNote(current.note.noteId)
            mutableState.update {
                it.copy(
                    selectedNote = null,
                    treeNodes = it.treeNodes - current.note.noteId,
                    message = it.strings.deleted,
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        mutableState.update { it.copy(searchQuery = query) }
    }

    fun search() {
        val query = uiState.value.searchQuery
        runBusy {
            val results = repository.search(query)
            mutableState.update { it.copy(searchResults = results) }
        }
    }

    fun openToday() {
        runBusy {
            val today = repository.getDayNote(LocalDate.now().toString())
            val content = repository.openNote(today.noteId)
            mutableState.update { it.copy(dayNote = today, selectedNote = content, message = null) }
        }
    }

    fun setTheme(themePreference: ThemePreference) {
        viewModelScope.launch {
            repository.setThemePreference(themePreference)
        }
    }

    fun setLanguage(languagePreference: LanguagePreference) {
        viewModelScope.launch {
            repository.setLanguagePreference(languagePreference)
        }
    }

    fun clearRecentCache() {
        viewModelScope.launch {
            repository.clearRecentCache()
            mutableState.update { it.copy(message = it.strings.clearedRecentCache) }
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
            mutableState.update { it.copy(message = it.strings.clearedSearchHistory) }
        }
    }

    fun collapseAllNodes() {
        viewModelScope.launch {
            repository.collapseAllNodes()
            mutableState.update { it.copy(message = it.strings.collapsedTree) }
        }
    }

    suspend fun repositoryAttachmentResource(attachmentId: String): AttachmentResource =
        repository.getAttachmentResource(attachmentId)

    fun clearMessage() {
        mutableState.update { it.copy(message = null) }
    }

    private fun runBusy(initialMessage: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            busyOperations.incrementAndGet()
            mutableState.update { it.copy(isBusy = true, message = initialMessage ?: it.message) }
            try {
                block()
            } catch (error: Throwable) {
                mutableState.update {
                    it.copy(message = error.message?.takeIf(String::isNotBlank) ?: it.strings.operationFailed)
                }
            } finally {
                if (busyOperations.decrementAndGet() == 0) {
                    mutableState.update { it.copy(isBusy = false) }
                }
            }
        }
    }

    private suspend fun refreshRootInternal(clearMessage: Boolean = true) {
        val root = repository.getRoot()
        val childNodes = root.childNoteIds.mapNotNull { childId ->
            runCatching { repository.getNote(childId) }.getOrNull()
        }
        mutableState.update {
            it.copy(
                root = root,
                treeNodes = it.treeNodes + (root.noteId to root) + childNodes.associateBy { note -> note.noteId },
                message = if (clearMessage) null else it.message,
            )
        }
    }

    private suspend fun loadChildrenInternal(noteId: String) {
        val parent = repository.getNote(noteId)
        val children = parent.childNoteIds.mapNotNull { childId ->
            runCatching { repository.getNote(childId) }.getOrNull()
        }
        mutableState.update {
            it.copy(
                treeNodes = it.treeNodes + (parent.noteId to parent) + children.associateBy { note -> note.noteId },
            )
        }
    }

    private suspend fun openNoteInternal(noteId: String) {
        val content = repository.openNote(noteId)
        mutableState.update { it.copy(selectedNote = content, message = null) }
    }

    companion object {
        private val editableTypes = setOf("text")
    }
}

class NovaViewModelFactory(
    private val repository: TriliumRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return NovaViewModel(repository) as T
    }
}
