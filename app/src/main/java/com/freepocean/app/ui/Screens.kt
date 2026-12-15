package com.freepocean.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freepocean.app.data.FavoriteEntity
import com.freepocean.app.data.HistoryEntity
import com.freepocean.app.data.PRESET_SOURCES
import com.freepocean.app.data.VideoEntity
import java.util.UUID

@Composable
fun HomeScreen(
    videos: List<VideoEntity>,
    favoriteIds: Set<String>,
    onOpen: (VideoEntity) -> Unit,
    onAdd: () -> Unit
) {
    var sort by remember { mutableStateOf("Latest") }
    var category by remember { mutableStateOf("All") }
    val categories = listOf("All") + videos.map { it.category }.distinct().sorted()
    val shown = videos
        .filter { category == "All" || it.category == category }
        .let { list ->
            when (sort) {
                "A–Z" -> list.sortedBy { it.title.lowercase() }
                "Most watched" -> list.sortedByDescending { it.viewCount }
                else -> list.sortedByDescending { it.createdAt }
            }
        }

    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(10.dp))
        PillRow(listOf("Latest", "A–Z", "Most watched"), sort, { sort = it })
        Spacer(Modifier.height(8.dp))
        PillRow(categories, category, { category = it })
        if (shown.isEmpty()) {
            EmptyState(
                title = "No videos yet",
                message = "This embeds version starts with an empty catalogue. Add an official embed yourself, or import your catalogue JSON from Library.",
                actionLabel = "Add official embed",
                onAction = onAdd
            )
        } else {
            VideoGrid(shown, favoriteIds, onOpen)
        }
    }
}

@Composable
fun SourcesScreen(
    videos: List<VideoEntity>,
    onSource: (String) -> Unit,
    onChannel: (String) -> Unit,
    onAdd: (String) -> Unit
) {
    val channels = videos.map { it.channel }.filter { it.isNotBlank() }.distinct().sorted()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Sources", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            "Collections you added with official embeds. Nothing is scraped automatically.",
            color = Color(0xFFB9AECF)
        )
        Spacer(Modifier.height(16.dp))
        PRESET_SOURCES.forEach { source ->
            val count = videos.count { it.source == source }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clickable { onSource(source) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark)
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(source, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("$count videos", color = Color(0xFFB9AECF))
                    }
                    OutlinedButton(onClick = { onAdd(source) }) { Text("Add") }
                }
            }
        }

        if (channels.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Channels / Studios", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            channels.forEach { channel ->
                val count = videos.count { it.channel == channel }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clickable { onChannel(channel) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(channel, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("$count videos", color = Color(0xFFB9AECF))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    videos: List<VideoEntity>,
    searchHistory: List<String>,
    favoriteIds: Set<String>,
    onOpen: (VideoEntity) -> Unit,
    onSearchSubmitted: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val results = if (query.isBlank()) emptyList() else videos.filter {
        listOf(it.title, it.source, it.category, it.channel, it.description)
            .any { field -> field.contains(query, ignoreCase = true) }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search videos") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { if (query.isNotBlank()) onSearchSubmitted(query.trim()) }) {
                Text("Search")
            }
        }
        if (query.isBlank() && searchHistory.isNotEmpty()) {
            SectionTitle("Recent searches")
            FlowRow(
                Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                searchHistory.forEach { item ->
                    FilterChip(
                        selected = false,
                        onClick = { query = item },
                        label = { Text(item) }
                    )
                }
            }
        }
        when {
            query.isBlank() -> EmptyState("Search your catalogue", "Search by title, source, category or channel/studio.")
            results.isEmpty() -> EmptyState("No results", "No added embeds match “$query”.")
            else -> VideoGrid(results, favoriteIds, onOpen)
        }
    }
}

@Composable
fun LibraryScreen(
    videos: List<VideoEntity>,
    favorites: List<FavoriteEntity>,
    history: List<HistoryEntity>,
    favoriteIds: Set<String>,
    onOpen: (VideoEntity) -> Unit,
    onAdd: () -> Unit,
    onImport: () -> Unit,
    onClearHistory: () -> Unit,
    onClearSearchHistory: () -> Unit
) {
    var section by remember { mutableStateOf("Favourites") }
    val byId = videos.associateBy { it.id }
    val favoriteVideos = favorites.mapNotNull { byId[it.videoId] }
    val historyVideos = history.mapNotNull { byId[it.videoId] }

    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(10.dp))
        PillRow(listOf("Favourites", "History", "Manage"), section, { section = it })
        when (section) {
            "Favourites" -> if (favoriteVideos.isEmpty()) {
                EmptyState("No favourites yet", "Tap the heart on a watch page to save a video here.")
            } else VideoGrid(favoriteVideos, favoriteIds, onOpen)

            "History" -> if (historyVideos.isEmpty()) {
                EmptyState("No watch history", "Videos you open will appear here.")
            } else VideoGrid(historyVideos, favoriteIds, onOpen)

            else -> Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Catalogue", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${videos.size} embeds added. Playback uses each source's official embed player. There are no downloads in this version.",
                    color = Color(0xFFB9AECF)
                )
                Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add official embed") }
                OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) { Text("Import catalogue JSON") }
                Spacer(Modifier.height(8.dp))
                Text("Privacy", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = onClearHistory, modifier = Modifier.fillMaxWidth()) { Text("Clear watch history") }
                OutlinedButton(onClick = onClearSearchHistory, modifier = Modifier.fillMaxWidth()) { Text("Clear search history") }
                Spacer(Modifier.height(8.dp))
                Text(
                    "FreePOcean 1.0.0 · Kotlin + Jetpack Compose · Black/Purple · Ad-free · No login",
                    color = Color(0xFF8F84A8),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun AddVideoScreen(
    initialSource: String,
    onBack: () -> Unit,
    onSave: (VideoEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var embedUrl by remember { mutableStateOf("") }
    var thumbnailUrl by remember { mutableStateOf("") }
    var source by remember { mutableStateOf(initialSource.ifBlank { "Other" }) }
    var category by remember { mutableStateOf("General") }
    var channel by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Add official embed", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "Paste the embed URL provided by the source site. Do not paste a direct MP4/stream link.",
            color = Color(0xFFB9AECF)
        )
        OutlinedTextField(title, { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(embedUrl, { embedUrl = it }, label = { Text("Official embed URL (https://…)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(thumbnailUrl, { thumbnailUrl = it }, label = { Text("Thumbnail URL (optional)") }, modifier = Modifier.fillMaxWidth())
        Text("Source", color = Color.White, fontWeight = FontWeight.SemiBold)
        PillRow(PRESET_SOURCES, source, { source = it })
        OutlinedTextField(category, { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(channel, { channel = it }, label = { Text("Channel / Studio (optional)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(duration, { duration = it }, label = { Text("Duration, e.g. 12:34 (optional)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(description, { description = it }, label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
        if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A80))
        Button(
            onClick = {
                when {
                    title.isBlank() -> error = "Enter a title."
                    !embedUrl.trim().startsWith("https://") -> error = "Embed URL must start with https://"
                    else -> onSave(
                        VideoEntity(
                            id = UUID.randomUUID().toString(),
                            title = title.trim(),
                            embedUrl = embedUrl.trim(),
                            thumbnailUrl = thumbnailUrl.trim(),
                            source = source,
                            category = category.trim().ifBlank { "General" },
                            channel = channel.trim(),
                            duration = duration.trim(),
                            description = description.trim()
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save embed") }
    }
}

@Composable
fun ImportScreen(
    message: String,
    onBack: () -> Unit,
    onImportPaste: (String) -> Unit,
    onImportUrl: (String) -> Unit
) {
    var url by remember { mutableStateOf("") }
    var json by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Import catalogue", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "Import a JSON catalogue you created, containing official embed URLs. Format: {\"videos\":[{\"title\":\"…\",\"embedUrl\":\"https://…/embed/…\",\"source\":\"xHamster\",\"category\":\"General\",\"channel\":\"Studio\",\"thumbnailUrl\":\"https://…\",\"duration\":\"12:34\"}]}",
            color = Color(0xFFB9AECF)
        )
        OutlinedTextField(url, { url = it }, label = { Text("Catalogue JSON URL (https://…)") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = { if (url.isNotBlank()) onImportUrl(url.trim()) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Import from URL") }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            json, { json = it },
            label = { Text("Or paste catalogue JSON") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 8
        )
        OutlinedButton(
            onClick = { if (json.isNotBlank()) onImportPaste(json) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Import pasted JSON") }
        if (message.isNotBlank()) {
            Text(message, color = PurpleLight)
        }
    }
}
