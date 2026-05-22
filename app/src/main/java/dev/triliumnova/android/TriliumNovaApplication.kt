package dev.triliumnova.android

import android.app.Application
import dev.triliumnova.android.data.TriliumRepository
import dev.triliumnova.android.data.local.PreferencesStore
import dev.triliumnova.android.data.local.TriliumDatabase
import dev.triliumnova.android.data.remote.TriliumApi
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class TriliumNovaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(application: Application) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val database = TriliumDatabase.get(application)
    private val preferencesStore = PreferencesStore(application)
    private val api = TriliumApi(httpClient, json)

    val repository = TriliumRepository(
        preferencesStore = preferencesStore,
        recentNoteDao = database.recentNoteDao(),
        expandedNodeDao = database.expandedNodeDao(),
        searchHistoryDao = database.searchHistoryDao(),
        api = api,
    )
}
