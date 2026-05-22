package dev.triliumnova.android.data.remote

import dev.triliumnova.android.data.model.AppInfoDto
import dev.triliumnova.android.data.model.AttachmentDto
import dev.triliumnova.android.data.model.AttachmentResource
import dev.triliumnova.android.data.model.AuthLoginRequestDto
import dev.triliumnova.android.data.model.AuthLoginResponseDto
import dev.triliumnova.android.data.model.CreateNoteRequestDto
import dev.triliumnova.android.data.model.CreateNoteResponseDto
import dev.triliumnova.android.data.model.EtapiErrorDto
import dev.triliumnova.android.data.model.NoteDto
import dev.triliumnova.android.data.model.SearchResponseDto
import dev.triliumnova.android.data.model.TriliumSession
import dev.triliumnova.android.data.model.UpdateNoteRequestDto
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class TriliumApi(
    private val client: OkHttpClient,
    private val json: Json,
) {
    suspend fun loginWithPassword(serverUrl: String, password: String, totpToken: String? = null): AuthLoginResponseDto =
        requestWithoutSession(
            serverUrl = serverUrl,
            method = "POST",
            path = "/etapi/auth/login",
            body = json.encodeToString(
                AuthLoginRequestDto(
                    password = password,
                    totpToken = totpToken?.trim()?.takeIf { it.isNotBlank() },
                ),
            ),
        )

    suspend fun getAppInfo(session: TriliumSession): AppInfoDto =
        request(session, "GET", "/etapi/app-info")

    suspend fun getNote(session: TriliumSession, noteId: String): NoteDto =
        request(session, "GET", "/etapi/notes/$noteId")

    suspend fun getNoteContent(session: TriliumSession, noteId: String): String =
        requestText(session, "GET", "/etapi/notes/$noteId/content")

    suspend fun updateNoteContent(session: TriliumSession, noteId: String, html: String) {
        requestText(session, "PUT", "/etapi/notes/$noteId/content", html, TEXT_MEDIA_TYPE)
    }

    suspend fun updateNoteTitle(session: TriliumSession, noteId: String, title: String): NoteDto =
        request(session, "PATCH", "/etapi/notes/$noteId", json.encodeToString(UpdateNoteRequestDto(title = title)))

    suspend fun createNote(
        session: TriliumSession,
        parentNoteId: String,
        title: String,
        html: String,
    ): CreateNoteResponseDto = request(
        session,
        "POST",
        "/etapi/create-note",
        json.encodeToString(
            CreateNoteRequestDto(
                parentNoteId = parentNoteId,
                title = title,
                content = html,
            ),
        ),
    )

    suspend fun deleteNote(session: TriliumSession, noteId: String) {
        requestText(session, "DELETE", "/etapi/notes/$noteId")
    }

    suspend fun searchNotes(session: TriliumSession, query: String): SearchResponseDto =
        request(session, "GET", "/etapi/notes?search=${query.urlEncode()}")

    suspend fun getDayNote(session: TriliumSession, date: String): NoteDto =
        request(session, "GET", "/etapi/calendar/days/$date")

    suspend fun getAttachmentContent(session: TriliumSession, attachmentId: String): ByteArray =
        requestBytes(session, "GET", "/etapi/attachments/$attachmentId/content")

    suspend fun getAttachmentResource(session: TriliumSession, attachmentId: String): AttachmentResource {
        val metadata = request<AttachmentDto>(session, "GET", "/etapi/attachments/$attachmentId")
        val bytes = requestBytes(session, "GET", "/etapi/attachments/$attachmentId/content")
        return AttachmentResource(bytes, metadata.mime.ifBlank { "application/octet-stream" })
    }

    private suspend inline fun <reified T> request(
        session: TriliumSession,
        method: String,
        path: String,
        body: String? = null,
    ): T {
        val text = requestText(session, method, path, body)
        return json.decodeFromString(text)
    }

    private suspend inline fun <reified T> requestWithoutSession(
        serverUrl: String,
        method: String,
        path: String,
        body: String? = null,
    ): T {
        val text = requestTextWithoutSession(serverUrl, method, path, body)
        return json.decodeFromString(text)
    }

    suspend fun requestText(
        session: TriliumSession,
        method: String,
        path: String,
        body: String? = null,
        mediaType: okhttp3.MediaType = JSON_MEDIA_TYPE,
    ): String = withContext(Dispatchers.IO) {
        client.newCall(buildRequest(session, method, path, body, mediaType)).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw EtapiException(response.code, parseErrorMessage(responseBody, response.message))
            }
            responseBody
        }
    }

    suspend fun requestBytes(session: TriliumSession, method: String, path: String): ByteArray =
        withContext(Dispatchers.IO) {
            client.newCall(buildRequest(session, method, path)).execute().use { response ->
                if (!response.isSuccessful) {
                    val responseBody = response.body?.string().orEmpty()
                    throw EtapiException(response.code, parseErrorMessage(responseBody, response.message))
                }
                response.body?.bytes() ?: ByteArray(0)
            }
        }

    suspend fun requestTextWithoutSession(
        serverUrl: String,
        method: String,
        path: String,
        body: String? = null,
    ): String = withContext(Dispatchers.IO) {
        client.newCall(buildRequestWithoutSession(serverUrl, method, path, body)).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw EtapiException(response.code, parseErrorMessage(responseBody, response.message))
            }
            responseBody
        }
    }

    private fun buildRequest(
        session: TriliumSession,
        method: String,
        path: String,
        body: String? = null,
        mediaType: okhttp3.MediaType = JSON_MEDIA_TYPE,
    ): Request {
        val url = session.serverUrl.trimEnd('/') + path
        val requestBody = body?.toRequestBody(mediaType)
        return Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${session.token}")
            .method(method, requestBody.takeIf { method != "GET" && method != "DELETE" })
            .build()
    }

    private fun buildRequestWithoutSession(
        serverUrl: String,
        method: String,
        path: String,
        body: String? = null,
    ): Request {
        val url = serverUrl.trimEnd('/') + path
        val requestBody = body?.toRequestBody(JSON_MEDIA_TYPE)
        return Request.Builder()
            .url(url)
            .method(method, requestBody.takeIf { method != "GET" && method != "DELETE" })
            .build()
    }

    private fun parseErrorMessage(rawBody: String, fallback: String): String {
        return runCatching {
            json.decodeFromString<EtapiErrorDto>(rawBody).message.ifBlank { fallback }
        }.getOrElse {
            fallback.ifBlank { "HTTP request failed" }
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val TEXT_MEDIA_TYPE = "text/plain; charset=utf-8".toMediaType()
    }
}

class EtapiException(
    val status: Int,
    override val message: String,
) : IOException(message)

private fun String.urlEncode(): String =
    java.net.URLEncoder.encode(this, Charsets.UTF_8.name()).replace("+", "%20")
