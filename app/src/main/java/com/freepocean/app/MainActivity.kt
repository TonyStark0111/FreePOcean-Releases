package com.freepocean.app

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freepocean.app.data.AppDatabase
import com.freepocean.app.data.CatalogueImport
import com.freepocean.app.data.FavoriteEntity
import com.freepocean.app.data.HistoryEntity
import com.freepocean.app.data.SearchHistoryEntity
import com.freepocean.app.data.SettingEntity
import com.freepocean.app.data.VideoEntity
import com.freepocean.app.ui.AddVideoScreen
import com.freepocean.app.ui.EmptyState
import com.freepocean.app.ui.HomeScreen
import com.freepocean.app.ui.ImportScreen
import com.freepocean.app.ui.LibraryScreen
import com.freepocean.app.ui.Purple
import com.freepocean.app.ui.PurpleLight
import com.freepocean.app.ui.SearchScreen
import com.freepocean.app.ui.SourcesScreen
import com.freepocean.app.ui.VideoGrid
import com.freepocean.app.ui.WatchScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = AppDatabase.get(this).dao()
        setContent {
            FreePOceanTheme {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF050505)) {
                    FreePOceanApp(dao)
                }
            }
        }
    }
}

@Composable
private fun FreePOceanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            onPrimary = Color.White,
            secondary = PurpleLight,
            background = Color(0xFF050505),
            onBackground = Color.White,
            surface = Color(0xFF14101C),
            onSurface = Color.White,
            surfaceVariant = Color(0xFF1E1830),
            onSurfaceVariant = Color(0xFFD8D2E6)
        ),
        content = content
    )
}

private enum class Tab { Home, Sources, Search, Library }

@Composable
private fun FreePOceanApp(dao: com.freepocean.app.data.AppDao) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val videos by dao.videos().collectAsState(initial = emptyList())
    val favorites by dao.favorites().collectAsState(initial = emptyList())
    val history by dao.history().collectAsState(initial = emptyList())
    val searchHistory by dao.searchHistory().collectAsState(initial = emptyList())
    val settings by dao.settings().collectAsState(initial = null)
    val favoriteIds = favorites.map { it.videoId }.toSet()

    var tab by remember { mutableStateOf(Tab.Home) }
    var selectedVideoId by remember { mutableStateOf<String?>(null) }
    var filterTitle by remember { mutableStateOf<String?>(null) }
    var filterPredicate by remember { mutableStateOf<((VideoEntity) -> Boolean)?>(null) }
    var addSource by remember { mutableStateOf<String?>(null) }
    var showImport by remember { mutableStateOf(false) }
    var importMessage by remember { mutableStateOf("") }

    fun openVideo(video: VideoEntity) {
        selectedVideoId = video.id
        scope.launch {
            dao.incrementViews(video.id)
            dao.upsertHistory(HistoryEntity(video.id))
        }
    }

    val ageConfirmed = settings?.any { it.key == "age_confirmed" && it.value == "yes" } == true
    if (settings == null) {
        Box(Modifier.fillMaxSize().background(Color(0xFF050505)))
        return
    }
    if (!ageConfirmed) {
        AgeGate(
            onConfirm = { scope.launch { dao.putSetting(SettingEntity("age_confirmed", "yes")) } },
            onExit = { (context as? Activity)?.finish() }
        )
        return
    }

    val selectedVideo = videos.firstOrNull { it.id == selectedVideoId }
    val inSubScreen = selectedVideo != null || addSource != null || showImport

    BackHandler(enabled = inSubScreen || filterTitle != null) {
        when {
            selectedVideo != null -> selectedVideoId = null
            addSource != null -> addSource = null
            showImport -> showImport = false
            else -> {
                filterTitle = null
                filterPredicate = null
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFF050505),
        topBar = {
            if (!inSubScreen) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF050505))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "FreePOcean",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text("AD-FREE", color = PurpleLight, fontWeight = FontWeight.Bold)
                }
            }
        },
        bottomBar = {
            if (!inSubScreen) {
                NavigationBar(containerColor = Color(0xFF0B0B10)) {
                    val colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        selectedTextColor = PurpleLight,
                        indicatorColor = Purple,
                        unselectedIconColor = Color(0xFFB9AECF),
                        unselectedTextColor = Color(0xFFB9AECF)
                    )
                    NavigationBarItem(
                        selected = tab == Tab.Home,
                        onClick = { tab = Tab.Home; filterTitle = null; filterPredicate = null },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Home") },
                        colors = colors
                    )
                    NavigationBarItem(
                        selected = tab == Tab.Sources,
                        onClick = { tab = Tab.Sources; filterTitle = null; filterPredicate = null },
                        icon = { Icon(Icons.Default.List, contentDescription = null) },
                        label = { Text("Sources") },
                        colors = colors
                    )
                    NavigationBarItem(
                        selected = tab == Tab.Search,
                        onClick = { tab = Tab.Search; filterTitle = null; filterPredicate = null },
                        icon = { Icon(Icons.Default.Search, contentDescription = null) },
                        label = { Text("Search") },
                        colors = colors
                    )
                    NavigationBarItem(
                        selected = tab == Tab.Library,
                        onClick = { tab = Tab.Library; filterTitle = null; filterPredicate = null },
                        icon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                        label = { Text("Library") },
                        colors = colors
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                selectedVideo != null -> {
                    val related = videos.filter {
                        it.id != selectedVideo.id &&
                            (it.category == selectedVideo.category ||
                                it.source == selectedVideo.source ||
                                (selectedVideo.channel.isNotBlank() && it.channel == selectedVideo.channel))
                    }
                    WatchScreen(
                        video = selectedVideo,
                        related = related,
                        favoriteIds = favoriteIds,
                        isFavorite = selectedVideo.id in favoriteIds,
                        onBack = { selectedVideoId = null },
                        onToggleFavorite = {
                            scope.launch {
                                if (selectedVideo.id in favoriteIds) dao.removeFavorite(selectedVideo.id)
                                else dao.addFavorite(FavoriteEntity(selectedVideo.id))
                            }
                        },
                        onDelete = {
                            scope.launch {
                                dao.deleteVideo(selectedVideo.id)
                                dao.removeFavorite(selectedVideo.id)
                                selectedVideoId = null
                            }
                        },
                        onOpen = ::openVideo
                    )
                }

                addSource != null -> AddVideoScreen(
                    initialSource = addSource.orEmpty(),
                    onBack = { addSource = null },
                    onSave = { video ->
                        scope.launch {
                            dao.upsertVideo(video)
                            addSource = null
                            tab = Tab.Home
                        }
                    }
                )

                showImport -> ImportScreen(
                    message = importMessage,
                    onBack = { showImport = false },
                    onImportPaste = { json ->
                        scope.launch {
                            importMessage = try {
                                val parsed = CatalogueImport.parse(json)
                                if (parsed.isEmpty()) "No valid videos found. Check the JSON format and https embed URLs."
                                else {
                                    dao.upsertVideos(parsed)
                                    "Imported ${parsed.size} embeds. Go to Home to browse them."
                                }
                            } catch (e: Exception) {
                                "Import failed: ${e.message ?: "invalid JSON"}"
                            }
                        }
                    },
                    onImportUrl = { url ->
                        if (!url.startsWith("https://")) {
                            importMessage = "Catalogue URL must start with https://"
                        } else {
                            importMessage = "Importing…"
                            scope.launch {
                                importMessage = try {
                                    val json = withContext(Dispatchers.IO) { CatalogueImport.fetch(url) }
                                    val parsed = CatalogueImport.parse(json)
                                    if (parsed.isEmpty()) "No valid videos found at that URL."
                                    else {
                                        dao.upsertVideos(parsed)
                                        dao.putSetting(SettingEntity("catalogue_url", url))
                                        "Imported ${parsed.size} embeds. Go to Home to browse them."
                                    }
                                } catch (e: Exception) {
                                    "Import failed: ${e.message ?: "could not load URL"}"
                                }
                            }
                        }
                    }
                )

                filterTitle != null -> {
                    val shown = videos.filter { filterPredicate?.invoke(it) == true }
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { filterTitle = null; filterPredicate = null }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                            Text(
                                filterTitle.orEmpty(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        if (shown.isEmpty()) {
                            EmptyState(
                                "Nothing here yet",
                                "Add an official embed for this collection, or import your catalogue JSON.",
                                "Add official embed"
                            ) { addSource = filterTitle.orEmpty() }
                        } else {
                            VideoGrid(shown, favoriteIds, ::openVideo)
                        }
                    }
                }

                else -> when (tab) {
                    Tab.Home -> HomeScreen(videos, favoriteIds, ::openVideo) { addSource = "Other" }
                    Tab.Sources -> SourcesScreen(
                        videos = videos,
                        onSource = { source ->
                            filterTitle = source
                            filterPredicate = { it.source == source }
                        },
                        onChannel = { channel ->
                            filterTitle = channel
                            filterPredicate = { it.channel == channel }
                        },
                        onAdd = { source -> addSource = source }
                    )
                    Tab.Search -> SearchScreen(
                        videos = videos,
                        searchHistory = searchHistory.map { it.query },
                        favoriteIds = favoriteIds,
                        onOpen = ::openVideo,
                        onSearchSubmitted = { query ->
                            scope.launch { dao.addSearch(SearchHistoryEntity(query)) }
                        }
                    )
                    Tab.Library -> LibraryScreen(
                        videos = videos,
                        favorites = favorites,
                        history = history,
                        favoriteIds = favoriteIds,
                        onOpen = ::openVideo,
                        onAdd = { addSource = "Other" },
                        onImport = { importMessage = ""; showImport = true },
                        onClearHistory = { scope.launch { dao.clearHistory() } },
                        onClearSearchHistory = { scope.launch { dao.clearSearchHistory() } }
                    )
                }
            }
        }
    }
}

@Composable
private fun AgeGate(onConfirm: () -> Unit, onExit: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF050505))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "FreePOcean",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(Modifier.height(12.dp))
        Text("18+", color = PurpleLight, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(12.dp))
        Text(
            "This app is for adults only. Confirm you are 18 or older to continue.",
            color = Color(0xFFD8D2E6)
        )
        Spacer(Modifier.height(28.dp))
        Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth()) {
            Text("I am 18 or older — Enter")
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) {
            Text("Exit")
        }
    }
}
