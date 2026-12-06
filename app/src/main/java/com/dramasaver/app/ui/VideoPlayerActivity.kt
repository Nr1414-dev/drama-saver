package com.dramasaver.app.ui

import android.net.Uri
import android.os.Bundle
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.dramasaver.app.data.DramaBearApi

/**
 * Pemutar video sederhana (VideoView + MediaController).
 *
 * - Streaming (isRemote = true): memutar URL .m3u8 langsung dari server
 *   DramaBear dengan header Referer + User-Agent. Ini cara nonton yang
 *   benar-benar jalan untuk episode DramaBear, karena URL-nya HLS.
 * - File tersimpan (isRemote = false): memutar file lokal. File .mp4
 *   diputar offline seperti biasa. File .m3u8 lokal umumnya TIDAK bisa
 *   diputar offline karena playlist-nya hanya berisi daftar segmen yang
 *   merujuk ke server — kalau gagal, tampil pesan error yang jelas
 *   (bukan layar hitam).
 */
class VideoPlayerActivity : ComponentActivity() {

    companion object {
        const val EXTRA_VIDEO_URI = "video_uri"
        const val EXTRA_TITLE = "title"
        const val EXTRA_REFERER = "referer"
        const val EXTRA_IS_REMOTE = "is_remote"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.getStringExtra(EXTRA_VIDEO_URI).orEmpty()
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val referer = intent.getStringExtra(EXTRA_REFERER).orEmpty()
        val isRemote = intent.getBooleanExtra(EXTRA_IS_REMOTE, false)
        setContent {
            MaterialTheme {
                VideoPlayerScreen(
                    title = title,
                    uriString = uri,
                    isRemote = isRemote,
                    referer = referer,
                    onClose = { finish() },
                )
            }
        }
    }
}

@Composable
private fun VideoPlayerScreen(
    title: String,
    uriString: String,
    isRemote: Boolean,
    referer: String,
    onClose: () -> Unit,
) {
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var videoView by remember { mutableStateOf<VideoView?>(null) }

    DisposableEffect(Unit) {
        onDispose { videoView?.stopPlayback() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0F)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (title.isBlank()) "Putar Video" else title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onClose) { Text("Tutup") }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            AndroidView(
                factory = { context ->
                    VideoView(context).apply {
                        val controller = MediaController(context)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setOnPreparedListener {
                            isLoading = false
                            start()
                        }
                        setOnErrorListener { _, _, _ ->
                            isLoading = false
                            errorMessage = if (isRemote) {
                                "Tidak bisa memutar video ini. Periksa internet, lalu coba lagi."
                            } else {
                                "File ini tidak bisa diputar offline. File .m3u8 hanya berisi " +
                                    "daftar segmen video — putar streaming dari tab Cari Episode."
                            }
                            true
                        }
                        if (isRemote) {
                            val headers = mapOf(
                                "Referer" to referer.ifBlank { DramaBearApi.SITE_BASE },
                                "User-Agent" to DramaBearApi.USER_AGENT,
                            )
                            setVideoURI(Uri.parse(uriString), headers)
                        } else {
                            setVideoPath(uriString)
                        }
                        videoView = this
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            if (isLoading && errorMessage == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            if (errorMessage != null) {
                Text(
                    text = errorMessage ?: "",
                    color = Color(0xFFFF8A80),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )
            }
        }
        Text(
            text = if (isRemote) {
                "Streaming .m3u8 — butuh internet."
            } else {
                "File tersimpan — diputar dari HP."
            },
            color = Color(0xFF9E9E9E),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
        )
    }
}
