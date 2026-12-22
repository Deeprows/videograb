package com.example.videograb

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkSheet(
    state: LinkState,
    onDismiss: () -> Unit,
    onPick: (MediaInfo, QualityOption) -> Unit,
    onRetry: (url: String, title: String) -> Unit,
    onAnyway: (url: String, title: String) -> Unit,
    onSignIn: (url: String) -> Unit,
    showPreview: Boolean = true,
) {
    if (state is LinkState.Idle) return
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 28.dp)
        ) {
            when (state) {
                is LinkState.Loading -> LoadingBody(state)
                is LinkState.Ready -> ReadyBody(state.info, showPreview, onPick)
                is LinkState.Error -> ErrorBody(state, onRetry, onAnyway, onSignIn, onPick)
                else -> {}
            }
        }
    }
}

@Composable
private fun LoadingBody(s: LinkState.Loading) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (s.thumb.isNotBlank()) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentAlignment = Alignment.Center) {
                Thumb(s.thumb, s.platform, Modifier.fillMaxWidth().aspectRatio(16f / 9f), 18.dp)
                CircularProgressIndicator()
            }
            if (s.title.isNotBlank()) {
                Text(s.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Getting video options\u2026",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            PlatformBadge(s.platform, 52.dp)
            CircularProgressIndicator()
            Text("Reading ${s.platform.label} link\u2026", style = MaterialTheme.typography.titleMedium)
            Text(
                s.url, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReadyBody(info: MediaInfo, showPreview: Boolean, onPick: (MediaInfo, QualityOption) -> Unit) {
    // start on the best video up to 720p, the usual choice on a phone
    var sel by remember(info) {
        mutableIntStateOf(info.options.indexOfFirst { it.quality in 1..720 }.coerceAtLeast(0))
    }
    var preview by remember(info) { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Thumb(info.thumb, info.platform, Modifier.width(112.dp).aspectRatio(16f / 9f), 10.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                info.title.ifBlank { "${info.platform.label} video" },
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall
            )
            val sub = listOf(info.uploader, if (info.durationSec > 0) fmtDuration(info.durationSec) else "")
                .filter { it.isNotBlank() }.joinToString(" \u00B7 ")
            if (sub.isNotBlank()) {
                Text(
                    sub, maxLines = 1, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    if (showPreview && info.options[sel].previewUrl.isNotBlank()) {
        TextButton(onClick = { preview = !preview }) { Text(if (preview) "Hide preview" else "Preview") }
        if (preview) SheetPreview(info, info.options[sel], autoStart = true)
    }
    if (info.count > 1) {
        Text(
            "This post has ${info.count} videos. All of them will be saved.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
    }

    val audio = info.options.indices.filter { info.options[it].quality == -1 || info.options[it].quality == -2 }
    val video = info.options.indices.filter { it !in audio }
    listOf("Music" to audio, "Video" to video).forEach { (heading, ids) ->
        Spacer(Modifier.height(14.dp))
        Text(heading, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ids.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { i ->
                        val o = info.options[i]
                        val shape = RoundedCornerShape(12.dp)
                        Column(
                            Modifier.weight(1f).clip(shape)
                                .border(
                                    if (i == sel) 2.dp else 1.dp,
                                    if (i == sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape
                                )
                                .clickable { sel = i }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(o.label, maxLines = 1, style = MaterialTheme.typography.titleSmall)
                            Text(
                                fmtSize(o.bytes).let { if (it.isEmpty()) "Size unknown" else "~$it" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    GradientButton("Download", onClick = { onPick(info, info.options[sel]) }, icon = DownloadIcon)
}

@Composable
private fun ErrorBody(
    s: LinkState.Error,
    onRetry: (String, String) -> Unit,
    onAnyway: (String, String) -> Unit,
    onSignIn: (String) -> Unit,
    onPick: (MediaInfo, QualityOption) -> Unit,
) {
    val platform = platformOf(s.url)
    val needsSignIn = platform.cookieSites.isNotEmpty() &&
        (s.message.contains("sign in", ignoreCase = true) || s.message.contains("login", ignoreCase = true))
    Column(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Rounded.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.width(40.dp).height(40.dp))
        Text("Couldn\u2019t read this link", style = MaterialTheme.typography.titleMedium)
        Text(
            s.message, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (platform == Platform.YOUTUBE) {
            val options = remember(s.url) {
                listOf(
                    QualityOption("MP4 · Best", 0, 0L),
                    QualityOption("MP4 · 1080p", 1080, 0L),
                    QualityOption("MP4 · 720p", 720, 0L),
                    QualityOption("MP4 · 480p", 480, 0L),
                    QualityOption("M4A audio", -2, 0L),
                    QualityOption("MP3 audio", -1, 0L),
                )
            }
            var selected by remember(s.url) { mutableIntStateOf(0) }
            val fallbackInfo = remember(s.url, s.title) {
                MediaInfo(s.url, platform, s.title, "", "", 0L, options, 1)
            }
            Text("Choose a format", style = MaterialTheme.typography.titleSmall)
            options.chunked(2).forEachIndexed { rowIndex, pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEachIndexed { colIndex, option ->
                        val index = rowIndex * 2 + colIndex
                        val shape = RoundedCornerShape(12.dp)
                        Column(
                            Modifier.weight(1f).clip(shape)
                                .border(
                                    if (selected == index) 2.dp else 1.dp,
                                    if (selected == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape
                                )
                                .clickable { selected = index }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Text(option.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (option.quality < 0) "Audio" else "Video",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            GradientButton(
                "Download " + options[selected].label,
                onClick = { onPick(fallbackInfo, options[selected]) },
                icon = DownloadIcon
            )
        }
        Spacer(Modifier.height(4.dp))
        if (needsSignIn) {
            GradientButton("Sign in to ${platform.label}", onClick = { onSignIn(s.url) })
            OutlinedButton(onClick = { onRetry(s.url, s.title) }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Text("Try again")
            }
        } else {
            GradientButton("Try again", onClick = { onRetry(s.url, s.title) })
        }
        OutlinedButton(onClick = { onAnyway(s.url, s.title) }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("Download anyway (best quality)")
        }
    }
}

// Box scope helper kept local so the thumbnail fills the 16:9 container.
private fun Modifier.matchParentSize(): Modifier = this.then(Modifier.fillMaxWidth().aspectRatio(16f / 9f))
