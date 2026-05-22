package dev.triliumnova.android.data

import dev.triliumnova.android.data.local.ExpandedNodeDao
import dev.triliumnova.android.data.local.ExpandedNodeEntity
import dev.triliumnova.android.data.local.PreferencesStore
import dev.triliumnova.android.data.local.RecentNoteDao
import dev.triliumnova.android.data.local.RecentNoteEntity
import dev.triliumnova.android.data.local.SearchHistoryDao
import dev.triliumnova.android.data.local.SearchHistoryEntity
import dev.triliumnova.android.data.model.AttachmentResource
import dev.triliumnova.android.data.model.AppInfoDto
import dev.triliumnova.android.data.model.LanguagePreference
import dev.triliumnova.android.data.model.NoteContent
import dev.triliumnova.android.data.model.NoteDto
import dev.triliumnova.android.data.model.ThemePreference
import dev.triliumnova.android.data.model.TriliumSession
import dev.triliumnova.android.data.remote.TriliumApi
import dev.triliumnova.android.ui.stringsFor
import dev.triliumnova.android.ui.resolveLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class TriliumRepository(
    private val preferencesStore: PreferencesStore,
    private val recentNoteDao: RecentNoteDao,
    private val expandedNodeDao: ExpandedNodeDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val api: TriliumApi,
) {
    val session: Flow<TriliumSession> = preferencesStore.session
    val themePreference: Flow<ThemePreference> = preferencesStore.themePreference
    val languagePreference: Flow<LanguagePreference> = preferencesStore.languagePreference
    val recentNotes: Flow<List<RecentNoteEntity>> = recentNoteDao.observeRecent()
    val expandedNoteIds: Flow<Set<String>> = expandedNodeDao.observeExpanded().map { nodes ->
        nodes.map { it.noteId }.toSet()
    }
    val searchHistory: Flow<List<SearchHistoryEntity>> = searchHistoryDao.observeHistory()

    suspend fun login(serverUrl: String, token: String): AppInfoDto {
        val normalized = normalizeServerUrl(serverUrl)
        val candidateSession = TriliumSession(serverUrl = normalized, token = token.trim())
        val appInfo = api.getAppInfo(candidateSession)
        preferencesStore.saveSession(normalized, token, appInfo.appVersion)
        return appInfo
    }

    suspend fun loginWithPassword(serverUrl: String, password: String, totpToken: String? = null): AppInfoDto {
        val normalized = normalizeServerUrl(serverUrl)
        val auth = api.loginWithPassword(normalized, password, totpToken)
        val token = auth.resolvedToken
        require(token.isNotBlank()) { currentStrings().missingToken }
        return login(normalized, token)
    }

    suspend fun logout() {
        preferencesStore.clearSession()
        recentNoteDao.clearAll()
        searchHistoryDao.clearAll()
        expandedNodeDao.collapseAll()
    }

    suspend fun setThemePreference(themePreference: ThemePreference) {
        preferencesStore.saveThemePreference(themePreference)
    }

    suspend fun setLanguagePreference(languagePreference: LanguagePreference) {
        preferencesStore.saveLanguagePreference(languagePreference)
    }

    suspend fun getRoot(): NoteDto = getNote("root")

    suspend fun getNote(noteId: String): NoteDto =
        api.getNote(currentSession(), noteId)

    suspend fun openNote(noteId: String): NoteContent {
        val session = currentSession()
        val note = api.getNote(session, noteId)
        val html = if (note.isProtected) {
            protectedMessage(note.title)
        } else {
            runCatching { api.getNoteContent(session, noteId) }
                .getOrElse { "<p>${currentStrings().cannotReadContent}${it.message.orEmpty().escapeHtml()}</p>" }
        }
        recentNoteDao.upsert(
            RecentNoteEntity(
                noteId = note.noteId,
                title = note.title,
                type = note.type,
                mime = note.mime,
                html = html,
                updatedAt = System.currentTimeMillis(),
                utcDateModified = note.utcDateModified,
            ),
        )
        return NoteContent(note, html)
    }

    suspend fun saveNote(noteId: String, title: String, html: String): NoteContent {
        val session = currentSession()
        api.updateNoteContent(session, noteId, html)
        val updatedNote = api.updateNoteTitle(session, noteId, title)
        recentNoteDao.upsert(
            RecentNoteEntity(
                noteId = noteId,
                title = title,
                type = updatedNote.type,
                mime = updatedNote.mime,
                html = html,
                updatedAt = System.currentTimeMillis(),
                utcDateModified = updatedNote.utcDateModified,
            ),
        )
        return NoteContent(updatedNote.copy(title = title), html)
    }

    suspend fun createNote(parentNoteId: String, title: String): NoteDto {
        val created = api.createNote(
            session = currentSession(),
            parentNoteId = parentNoteId,
            title = title.ifBlank { "Untitled" },
            html = "<p></p>",
        )
        return created.note ?: getNote(requireNotNull(created.noteId) { currentStrings().missingNewNoteId })
    }

    suspend fun deleteNote(noteId: String) {
        api.deleteNote(currentSession(), noteId)
        recentNoteDao.delete(noteId)
    }

    suspend fun search(query: String): List<NoteDto> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        searchHistoryDao.upsert(SearchHistoryEntity(trimmed, System.currentTimeMillis()))
        return api.searchNotes(currentSession(), trimmed).results
    }

    suspend fun getDayNote(date: String): NoteDto =
        api.getDayNote(currentSession(), date)

    suspend fun setExpanded(noteId: String, expanded: Boolean) {
        if (expanded) {
            expandedNodeDao.expand(ExpandedNodeEntity(noteId))
        } else {
            expandedNodeDao.collapse(noteId)
        }
    }

    suspend fun clearRecentCache() {
        recentNoteDao.clearAll()
    }

    suspend fun clearSearchHistory() {
        searchHistoryDao.clearAll()
    }

    suspend fun collapseAllNodes() {
        expandedNodeDao.collapseAll()
    }

    suspend fun getAttachmentResource(attachmentId: String): AttachmentResource =
        api.getAttachmentResource(currentSession(), attachmentId)

    private suspend fun currentSession(): TriliumSession {
        return session.first().also {
            require(it.isConfigured) { currentStrings().appNotConnected }
        }
    }

    private suspend fun currentStrings() =
        stringsFor(resolveLanguage(languagePreference.first()))

    private suspend fun protectedMessage(title: String): String =
        "<p><strong>${title.escapeHtml()}</strong> ${currentStrings().protectedNoteMessage}</p>"
}

private fun normalizeServerUrl(serverUrl: String): String =
    serverUrl.trim().trimEnd('/').removeSuffix("/etapi")

private fun String.escapeHtml(): String =
    replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
