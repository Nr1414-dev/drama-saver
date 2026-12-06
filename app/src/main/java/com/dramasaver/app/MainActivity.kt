package com.dramasaver.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.dramasaver.app.model.Episode
import com.dramasaver.app.ui.DramaViewModel
import com.dramasaver.app.ui.VideoPlayerActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Drama Saver MVP — simpan video drama dari DramaBear.
 *
 * Tab 1 "Cari Episode": tempel link / ID / URL poster DramaBear, tampilkan
 * daftar episode dari API, putar streaming atau download per episode.
 * Tab 2 "Tersimpan": daftar file di Download/DramaSaver/, putar atau hapus.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: DramaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                DramaSaverScreen(viewModel)
            }
        }
    }
}

private fun formatSize(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
        else -> "$bytes B"
    }
}

private fun formatDate(timeMillis: Long): String {
    val fmt = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id"))
    return fmt.format(Date(timeMillis))
}

@Composable
private fun DramaSaverScreen(viewModel: DramaViewModel) {
    val context = LocalContext.current
    val storagePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, storagePermission) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        if (granted) viewModel.refreshSaved()
    }
    LaunchedEffect(Unit) {
        if (!permissionGranted) permissionLauncher.launch(storagePermission)
    }

    fun playRemote(episode: Episode) {
        val intent = Intent(context, VideoPlayerActivity::class.java).apply {
            putExtra(VideoPlayerActivity.EXTRA_VIDEO_URI, episode.url)
            putExtra(VideoPlayerActivity.EXTRA_TITLE, "Drama ${episode.dramaId} — Ep ${episode.number}")
            putExtra(VideoPlayerActivity.EXTRA_REFERER, viewModel.referer)
            putExtra(VideoPlayerActivity.EXTRA_IS_REMOTE, true)
        }
        context.startActivity(intent)
    }

    fun playSaved(file: File) {
        val intent = Intent(context, VideoPlayerActivity::class.java).apply {
            putExtra(VideoPlayerActivity.EXTRA_VIDEO_URI, file.absolutePath)
            putExtra(VideoPlayerActivity.EXTRA_TITLE, file.name)
            putExtra(VideoPlayerActivity.EXTRA_IS_REMOTE, false)
        }
        context.startActivity(intent)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0F))
            .padding(16.dp),
    ) {
        Text(
            text = "Drama Saver",
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "Simpan video drama dari DramaBear",
            color = Color(0xFF9E9E9E),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.height(12.dp))

        TabRow(selectedTabIndex = viewModel.selectedTab) {
            Tab(
                selected = viewModel.selectedTab == 0,
                onClick = { viewModel.selectTab(0) },
                text = { Text("Cari Episode") },
            )
            Tab(
                selected = viewModel.selectedTab == 1,
                onClick = { viewModel.selectTab(1) },
                text = { Text("Tersimpan (${viewModel.savedFiles.size})") },
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (viewModel.selectedTab == 0) {
            SearchTab(
                viewModel = viewModel,
                onPlay = ::playRemote,
            )
        } else {
            SavedTab(
                viewModel = viewModel,
                permissionGranted = permissionGranted,
                onPlaySaved = ::playSaved,
            )
        }
    }
}

@Composable
private fun ColumnScope.SearchTab(
    viewModel: DramaViewModel,
    onPlay: (Episode) -> Unit,
) {
    OutlinedTextField(
        value = viewModel.input,
        onValueChange = { viewModel.updateInput(it) },
        label = { Text("Link / ID DramaBear") },
        placeholder = { Text("Contoh: 10547") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "Terima: link drama (dramabear.app/drama/...), URL poster (/c/<id>.webp), " +
            "atau angka ID saja.",
        color = Color(0xFF9E9E9E),
        style = MaterialTheme.typography.bodySmall,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Button(
        onClick = { viewModel.search() },
        enabled = !viewModel.isLoading && viewModel.input.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(if (viewModel.isLoading) "Mencari..." else "Cari Episode")
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "Catatan: DramaBear memakai format .m3u8 — tombol Download menyimpan " +
            "file playlist-nya apa adanya ke Download/DramaSaver/. Tombol Putar " +
            "memutar episode langsung secara streaming.",
        color = Color(0xFF9E9E9E),
        style = MaterialTheme.typography.bodySmall,
    )

    if (viewModel.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    }

    viewModel.errorMessage?.let { message ->
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            color = Color(0xFFFF8A80),
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = { viewModel.clearError() }) {
            Text("Tutup pesan ini")
        }
    }

    if (viewModel.episodes.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Drama ${viewModel.dramaId} — ${viewModel.episodes.size} episode" +
                if (viewModel.host.isNotBlank()) " (${viewModel.host})" else "",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(viewModel.episodes) { episode ->
                EpisodeRow(
                    episode = episode,
                    downloadState = viewModel.downloads[episode.number],
                    onPlay = { onPlay(episode) },
                    onDownload = { viewModel.download(episode) },
                )
            }
        }
    }
}

@Composable
private fun EpisodeRow(
    episode: Episode,
    downloadState: com.dramasaver.app.ui.DownloadState?,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A22)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Episode ${episode.number}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (episode.isM3u8) ".m3u8" else "video",
                    color = Color(0xFF9E9E9E),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row {
                OutlinedButton(onClick = onPlay) {
                    Text("Putar")
                }
                Spacer(modifier = Modifier.width(8.dp))
                val progress = downloadState?.progress
                if (progress == null) {
                    Button(onClick = onDownload) {
                        Text("Download")
                    }
                } else if (progress.isDone) {
                    Text(
                        text = "Selesai ✓",
                        color = Color(0xFF81C784),
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                } else if (progress.isFailed) {
                    Button(onClick = onDownload) {
                        Text("Gagal — Coba lagi")
                    }
                } else {
                    Text(
                        text = "Mengunduh ${progress.percent}% " +
                            "(${formatSize(progress.downloadedBytes)} / " +
                            formatSize(progress.totalBytes) + ")",
                        color = Color(0xFF9E9E9E),
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.SavedTab(
    viewModel: DramaViewModel,
    permissionGranted: Boolean,
    onPlaySaved: (File) -> Unit,
) {
    var fileToDelete by remember { mutableStateOf<File?>(null) }

    if (!permissionGranted) {
        Text(
            text = "Izin membaca penyimpanan belum diberikan, jadi daftar Tersimpan " +
                "mungkin kosong. Izinkan akses video di pengaturan aplikasi.",
            color = Color(0xFFFF8A80),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Folder: Download/DramaSaver/",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = { viewModel.refreshSaved() }) {
            Text("Refresh")
        }
    }
    Spacer(modifier = Modifier.height(8.dp))

    if (viewModel.savedFiles.isEmpty()) {
        Text(
            text = "Belum ada video tersimpan. Download dulu dari tab Cari Episode.",
            color = Color(0xFF9E9E9E),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(viewModel.savedFiles) { file ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A22)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = file.name,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "${formatSize(file.length())} • ${formatDate(file.lastModified())}",
                            color = Color(0xFF9E9E9E),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row {
                            OutlinedButton(onClick = { onPlaySaved(file) }) {
                                Text("Putar")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = { fileToDelete = file }) {
                                Text("Hapus")
                            }
                        }
                    }
                }
            }
        }
    }

    fileToDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            title = { Text("Hapus video?") },
            text = { Text("Hapus ${file.name} dari HP?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSaved(file)
                    fileToDelete = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) { Text("Batal") }
            },
        )
    }
}
