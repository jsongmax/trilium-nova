package dev.triliumnova.android.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AppInfoDto(
    val appVersion: String = "",
    val dbVersion: Int = 0,
    val syncVersion: Int = 0,
    val buildDate: String = "",
    val utcDateTime: String = "",
)

@Serializable
data class AuthLoginRequestDto(
    val password: String,
    val totpToken: String? = null,
)

@Serializable
data class AuthLoginResponseDto(
    val authToken: String = "",
    val token: String = "",
) {
    val resolvedToken: String
        get() = authToken.ifBlank { token }
}

@Serializable
data class AttributeDto(
    val attributeId: String = "",
    val noteId: String = "",
    val type: String = "",
    val name: String = "",
    val value: String = "",
    val position: Int = 0,
    val isInheritable: Boolean = false,
    val utcDateModified: String = "",
)

@Serializable
data class NoteDto(
    val noteId: String,
    val isProtected: Boolean = false,
    val title: String = "",
    val type: String = "",
    val mime: String = "",
    val blobId: String = "",
    val dateCreated: String = "",
    val dateModified: String = "",
    val utcDateCreated: String = "",
    val utcDateModified: String = "",
    val parentNoteIds: List<String> = emptyList(),
    val childNoteIds: List<String> = emptyList(),
    val parentBranchIds: List<String> = emptyList(),
    val childBranchIds: List<String> = emptyList(),
    val attributes: List<AttributeDto> = emptyList(),
)

@Serializable
data class SearchResponseDto(
    val results: List<NoteDto> = emptyList(),
)

@Serializable
data class CreateNoteRequestDto(
    val parentNoteId: String,
    val title: String,
    val type: String = "text",
    val mime: String = "text/html",
    val content: String = "",
)

@Serializable
data class CreateNoteResponseDto(
    val note: NoteDto? = null,
    val branch: BranchDto? = null,
    val noteId: String? = null,
    val branchId: String? = null,
)

@Serializable
data class BranchDto(
    val branchId: String = "",
    val noteId: String = "",
    val parentNoteId: String = "",
    val prefix: String? = null,
    val notePosition: Int = 0,
    val isExpanded: Boolean = false,
    val utcDateModified: String = "",
)

@Serializable
data class AttachmentDto(
    val attachmentId: String = "",
    val ownerId: String = "",
    val role: String = "",
    val mime: String = "application/octet-stream",
    val title: String = "",
    val position: Int = 0,
    val blobId: String = "",
    val dateModified: String = "",
    val utcDateModified: String = "",
)

data class AttachmentResource(
    val bytes: ByteArray,
    val mime: String,
)

@Serializable
data class UpdateNoteRequestDto(
    val title: String? = null,
    val type: String? = null,
    val mime: String? = null,
)

@Serializable
data class EtapiErrorDto(
    val status: Int = 0,
    val code: String = "",
    val message: String = "",
)

@Serializable
data class TriliumSession(
    val serverUrl: String = "",
    val token: String = "",
    val appVersion: String = "",
) {
    val isConfigured: Boolean
        get() = serverUrl.isNotBlank() && token.isNotBlank()
}

data class NoteContent(
    val note: NoteDto,
    val html: String,
)

enum class ThemePreference {
    System,
    Light,
    Dark,
}

enum class LanguagePreference {
    System,
    ZhHans,
    English,
}

enum class NoteAction {
    None,
    Deleted,
    Saved,
    Created,
}
