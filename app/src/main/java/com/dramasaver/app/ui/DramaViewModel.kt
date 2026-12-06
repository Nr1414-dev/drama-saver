package com.dramasaver.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dramasaver.app.data.DownloadHelper
import com.dramasaver.app.data.DramaBearApi
import com.dramasaver.app.data.HomeRepository
import com.dramasaver.app.data.SavedRepository
import com.dramasaver.app.model.DramaItem
import com.dramasaver.app.model.Episode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class DownloadState(val downloadId: Long, val progress: DownloadHelper.Progress?)

class DramaViewModel(application: Application) : AndroidViewModel(application) {

    var input by mutableStateOf("")
        private set
    var isLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var dramaId by mutableStateOf("")
        private set
    /** Judul drama yang episodenya sedang ditampilkan (dari Beranda). */
    var dramaTitle by mutableStateOf("")
        private set
    var referer by mutableStateOf("")
        private set
    var host by mutableStateOf("")
        private set
    var episodes by mutableStateOf<List<Episode>>(emptyList())
        private set
    var downloads by mutableStateOf<Map<Int, DownloadState>>(emptyMap())
        private set
    var savedFiles by mutableStateOf<List<File>>(emptyList())
        private set
    /** Tab: 0 = Beranda, 1 = Cari Episode, 2 = Tersimpan. */
    var selectedTab by mutableStateOf(0)
        private set

    // --- Beranda ---
    var homeItems by mutableStateOf<List<DramaItem>>(emptyList())
        private set
    var homeLoading by mutableStateOf(false)
        private set
    var homeError by mutableStateOf<String?>(null)
        private set
    var homeQuery by mutableStateOf("")
        private set

    private var pollingActive = false

    init {
        // Beranda langsung dimuat saat app dibuka — Hadi: "pas buka itu
        // langsung muncul dramanya".
        loadHome()
    }

    fun updateInput(value: String) {
        input = value
    }

    fun updateHomeQuery(value: String) {
        homeQuery = value
    }

    fun selectTab(tab: Int) {
        selectedTab = tab
        if (tab == 2) refreshSaved()
    }

    fun clearError() {
        errorMessage = null
    }

    /** Muat daftar Beranda (dipanggil otomatis saat app dibuka + tombol Refresh). */
    fun loadHome() {
        if (homeLoading) return
        homeLoading = true
        homeError = null
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { HomeRepository.fetchHome() }
            homeLoading = false
            result
                .onSuccess { homeItems = it }
                .onFailure { e -> homeError = e.message ?: "Gagal memuat daftar drama." }
        }
    }

    /** Ketuk drama di Beranda -> langsung ke daftar episode-nya. */
    fun openDrama(item: DramaItem) {
        input = "https://dramabear.app/drama/${item.slug}"
        loadEpisodes(
            DramaBearApi.ParsedInput(item.id, "https://dramabear.app/drama/${item.slug}"),
            title = item.title,
        )
        selectTab(1)
    }

    /** Cari episode dari input (link / ID / URL poster). */
    fun search() {
        val parsed = DramaBearApi.parseInput(input)
        if (parsed == null) {
            errorMessage = "Tidak bisa membaca ID drama dari input. " +
                "Tempel link DramaBear, URL poster, atau angka ID saja (contoh: 10547)."
            return
        }
        loadEpisodes(parsed, title = null)
    }

    private fun loadEpisodes(parsed: DramaBearApi.ParsedInput, title: String?) {
        dramaId = parsed.dramaId
        dramaTitle = title.orEmpty()
        referer = parsed.referer
        isLoading = true
        errorMessage = null
        episodes = emptyList()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                DramaBearApi.fetchEpisodes(parsed.dramaId)
            }
            isLoading = false
            result
                .onSuccess { res ->
                    host = res.host
                    episodes = res.urls.mapIndexed { index, url ->
                        Episode(
                            dramaId = parsed.dramaId,
                            number = index + 1,
                            url = url,
                            isM3u8 = ".m3u8" in url.substringBefore("?"),
                        )
                    }
                }
                .onFailure { e ->
                    errorMessage = e.message ?: "Gagal memuat episode."
                }
        }
    }

    /** Mulai download satu episode lewat DownloadManager. */
    fun download(episode: Episode) {
        val id = DownloadHelper.enqueue(
            getApplication(),
            episode.dramaId,
            episode.number,
            episode.url,
            referer.ifBlank { DramaBearApi.SITE_BASE },
        )
        downloads = downloads + (episode.number to DownloadState(id, null))
        startPolling()
    }

    private fun startPolling() {
        if (pollingActive) return
        pollingActive = true
        viewModelScope.launch {
            while (true) {
                delay(2000)
                var anyRunning = false
                var anyFinished = false
                val updated = downloads.mapValues { (_, state) ->
                    val progress = DownloadHelper.query(getApplication(), state.downloadId)
                    if (progress != null) {
                        if (progress.isRunning) anyRunning = true
                        if (progress.isDone) anyFinished = true
                    }
                    state.copy(progress = progress)
                }
                downloads = updated
                if (anyFinished) refreshSaved()
                if (!anyRunning) {
                    pollingActive = false
                    return@launch
                }
            }
        }
    }

    fun refreshSaved() {
        savedFiles = SavedRepository.listSaved()
    }

    fun deleteSaved(file: File) {
        SavedRepository.delete(file)
        refreshSaved()
    }
}
