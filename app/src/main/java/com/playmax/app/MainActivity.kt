package com.playmax.app

import android.os.Bundle
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

private val AppBg = Color(0xFF080808)
private val Panel = Color(0xFF171717)
private val Accent = Color(0xFFE50914)
private val Muted = Color(0xFFAAAAAA)

data class Movie(
    val title: String, val year: String, val genre: String, val poster: String, val backdrop: String,
    val streamUrl: String = "", val description: String = "",
    val tmdbId: String = "", val rating: String = "", val certification: String = "",
    val runtime: String = "", val director: String = "", val cast: List<String> = emptyList(),
    val audioLanguages: List<String> = emptyList(), val subtitleLanguages: List<String> = emptyList(),
    val streamQualityUrls: Map<String, String> = emptyMap(),
    val downloadQualityUrls: Map<String, String> = emptyMap(), val trailerUrl: String = "",
    val isSeries: Boolean = false
)

private val featured = Movie(
    "THE LAST FRONTIER", "2026", "Action • Thriller",
    "https://image.tmdb.org/t/p/w500/8Gxv8gSFCU0XGDykEGv7zR1n2ua.jpg",
    "https://image.tmdb.org/t/p/w1280/8b8R8l4ji3A6e9c6p9p9p9p9p9p.jpg"
)
private val movies = listOf(
    Movie("The Silent Code", "2026", "Thriller", "https://image.tmdb.org/t/p/w500/8Gxv8gSFCU0XGDykEGv7zR1n2ua.jpg", ""),
    Movie("Kingdom of Fire", "2025", "Action", "https://image.tmdb.org/t/p/w500/q6y0Go1tsGEsmtFryDOJo3dEmqu.jpg", ""),
    Movie("Beyond the Stars", "2025", "Sci-Fi", "https://image.tmdb.org/t/p/w500/5qGIxdEO9XECaryUDK7XoU8z1iV.jpg", ""),
    Movie("The Hidden Truth", "2024", "Mystery", "https://image.tmdb.org/t/p/w500/1g0dhYtq4irTY1GPXvft6k4YLjm.jpg", ""),
    Movie("Red Horizon", "2025", "Drama", "https://image.tmdb.org/t/p/w500/8Gxv8gSFCU0XGDykEGv7zR1n2ua.jpg", "")
)

class MainActivity : ComponentActivity() {
    // Compose-observable state lets the Firebase callback safely update the catalogue.
    private var remoteMovies by mutableStateOf<List<Movie>>(emptyList())
    private var catalogueError by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        FirebaseCatalog.load { items, error ->
            remoteMovies = items
            catalogueError = error
        }
        setContent { PlayMaxApp(remoteMovies, catalogueError) }
    }
}

@Composable
fun PlayMaxApp(remoteMovies: List<Movie> = emptyList(), catalogueError: String? = null) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val host = context as? MainActivity
    var selectedTab by remember { mutableStateOf("Home") }
    var selectedMovie by remember { mutableStateOf<Movie?>(null) }
    val displayMovies = if (remoteMovies.isNotEmpty()) remoteMovies else movies

    MaterialTheme(colorScheme = darkColorScheme(
        background = AppBg, surface = Panel, primary = Accent,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Surface(Modifier.fillMaxSize(), color = AppBg) {
            if (selectedMovie != null) {
                MovieDetails(selectedMovie!!, onBack = { selectedMovie = null }, onPlay = { movie ->
                    if (movie.streamUrl.isBlank()) Toast.makeText(context, "ఈ మూవీకి Direct Video URL ఇంకా జోడించలేదు", Toast.LENGTH_LONG).show()
                    else host?.startActivity(Intent(context, PlayerActivity::class.java).putExtra(PlayerActivity.EXTRA_URL, movie.streamUrl).putExtra(PlayerActivity.EXTRA_TITLE, movie.title))
                })
            } else {
                Box(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize()) {
                        TopBar()
                        when (selectedTab) {
                            "Home" -> HomeScreen(displayMovies, catalogueError, onMovie = { selectedMovie = it })
                            "Search" -> SearchScreen(displayMovies, onMovie = { selectedMovie = it })
                            "My List" -> SimpleScreen("My List", "Your saved movies will appear here.")
                            else -> SimpleScreen("Profile", "Manage your PLAY MAX profile and settings.")
                        }
                    }
                    NavigationBar(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        containerColor = Color(0xFF101010),
                        contentColor = Color.White
                    ) {
                        listOf("Home", "Search", "My List", "Profile").forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        when (tab) {
                                            "Home" -> Icons.Default.Home
                                            "Search" -> Icons.Default.Search
                                            "My List" -> Icons.Default.Bookmark
                                            else -> Icons.Default.Person
                                        }, contentDescription = tab
                                    )
                                },
                                label = { Text(tab, fontSize = 10.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Accent, selectedTextColor = Color.White,
                                    indicatorColor = Color(0xFF2A1517),
                                    unselectedIconColor = Muted, unselectedTextColor = Muted
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar() {
    Row(
        Modifier.fillMaxWidth().background(AppBg).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("PLAY", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Text(" MAX", color = Accent, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Cast, null, tint = Color.White)
            Icon(Icons.Default.NotificationsNone, null, tint = Color.White)
            Box(Modifier.size(29.dp).clip(RoundedCornerShape(8.dp)).background(Accent), contentAlignment = Alignment.Center) {
                Text("P", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HomeScreen(catalogue: List<Movie>, catalogueError: String?, onMovie: (Movie) -> Unit) {
    Column(Modifier.fillMaxSize().padding(bottom = 78.dp).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(440.dp)) {
            AsyncImage(
                model = featured.poster, contentDescription = featured.title,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to Color(0x22000000), 0.42f to Color(0x55000000), 1f to AppBg
            )))
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("PLAY MAX ORIGINAL", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(featured.title, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("${featured.year}  •  ${featured.genre}", color = Color.LightGray, fontSize = 12.sp)
                Text("An unforgettable story. A journey beyond the limits.", color = Color.White, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { onMovie(featured) }, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black), shape = RoundedCornerShape(5.dp)) {
                        Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(5.dp)); Text("Play", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = { onMovie(featured) }, border = androidx.compose.foundation.BorderStroke(1.dp, Color.Gray), shape = RoundedCornerShape(5.dp)) {
                        Icon(Icons.Default.Info, null); Spacer(Modifier.width(5.dp)); Text("More Info", color = Color.White)
                    }
                }
            }
        }
        CategoryChips()
        if (catalogue.isEmpty()) {
            Text(catalogueError ?: "Firebase catalogue is not available yet.", Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = Muted, fontSize = 12.sp)
        }
        MovieRow("Trending Now", catalogue, onMovie)
        MovieRow("Popular on PLAY MAX", catalogue.reversed(), onMovie)
        MovieRow("New Releases", catalogue, onMovie)
        MovieRow("Continue Watching", catalogue.take(3), onMovie)
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun CategoryChips() {
    val genres = listOf("For You", "Telugu", "Tamil", "Hindi", "Malayalam", "Kannada")
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(genres) { genre ->
            Surface(color = if (genre == "For You") Accent else Panel, shape = RoundedCornerShape(18.dp)) {
                Text(genre, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = Color.White, fontSize = 12.sp)
            }
        }
    }
    Spacer(Modifier.height(18.dp))
}

@Composable
private fun MovieRow(title: String, list: List<Movie>, onMovie: (Movie) -> Unit) {
    Column(Modifier.padding(bottom = 20.dp)) {
        Text(title, Modifier.padding(start = 16.dp, bottom = 10.dp), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list) { movie ->
                Column(Modifier.width(116.dp).clickable { onMovie(movie) }) {
                    AsyncImage(
                        model = movie.poster, contentDescription = movie.title,
                        modifier = Modifier.fillMaxWidth().height(164.dp).clip(RoundedCornerShape(7.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Text(movie.title, Modifier.padding(top = 6.dp), color = Color.White, fontSize = 12.sp, maxLines = 1)
                    Text(movie.year + " • " + movie.genre, color = Muted, fontSize = 10.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MovieDetails(movie: Movie, onBack: () -> Unit, onPlay: (Movie) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).background(AppBg)) {
        Box(Modifier.fillMaxWidth().height(330.dp)) {
            AsyncImage(movie.poster, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, AppBg))))
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(10.dp)) {
                Icon(Icons.Default.ArrowBack, null, tint = Color.White)
            }
            Text(movie.title, Modifier.align(Alignment.BottomStart).padding(20.dp), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${movie.year}  •  ${movie.genre}  •  U/A", color = Muted, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onPlay(movie) }, colors = ButtonDefaults.buttonColors(containerColor = Accent), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.PlayArrow, null); Text("Play")
                }
                OutlinedButton(onClick = { }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, null); Text("My List")
                }
            }
            Text("Overview", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(movie.description.ifBlank { "A gripping cinematic experience filled with suspense, emotion and unforgettable moments." }, color = Color.LightGray, fontSize = 14.sp, lineHeight = 21.sp)
            if (movie.director.isNotBlank()) {
                Text("Director", color = Color.White, fontWeight = FontWeight.Bold)
                Text(movie.director, color = Muted, fontSize = 13.sp)
            }
            if (movie.cast.isNotEmpty()) {
                Text("Cast", color = Color.White, fontWeight = FontWeight.Bold)
                Text(movie.cast.joinToString("  •  "), color = Muted, fontSize = 13.sp)
            }
            Text("Audio Languages", color = Color.White, fontWeight = FontWeight.Bold)
            Text(movie.audioLanguages.ifEmpty { listOf("Not added") }.joinToString("  •  "), color = Muted, fontSize = 13.sp)
            if (movie.subtitleLanguages.isNotEmpty()) {
                Text("Subtitles", color = Color.White, fontWeight = FontWeight.Bold)
                Text(movie.subtitleLanguages.joinToString("  •  "), color = Muted, fontSize = 13.sp)
            }
            if (movie.streamQualityUrls.isNotEmpty()) {
                Text("Streaming Quality", color = Color.White, fontWeight = FontWeight.Bold)
                Text(movie.streamQualityUrls.keys.joinToString("  •  "), color = Muted, fontSize = 13.sp)
            }
            if (movie.downloadQualityUrls.isNotEmpty()) {
                Text("Download Quality", color = Color.White, fontWeight = FontWeight.Bold)
                Text(movie.downloadQualityUrls.keys.joinToString("  •  "), color = Muted, fontSize = 13.sp)
            }
            if (movie.trailerUrl.isNotBlank()) {
                Text("Trailer available", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SearchScreen(catalogue: List<Movie>, onMovie: (Movie) -> Unit) {
    var query by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(bottom = 80.dp)) {
        OutlinedTextField(
            value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search movies, series, languages...") },
            leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Accent, unfocusedBorderColor = Color.DarkGray,
                focusedTextColor = Color.White, unfocusedTextColor = Color.White
            )
        )
        Spacer(Modifier.height(18.dp))
        Text("Discover Movies", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(catalogue.filter { query.isBlank() || it.title.contains(query, true) }) { movie ->
                Column(Modifier.width(116.dp).clickable { onMovie(movie) }) {
                    AsyncImage(movie.poster, null, Modifier.fillMaxWidth().height(164.dp).clip(RoundedCornerShape(7.dp)), contentScale = ContentScale.Crop)
                    Text(movie.title, color = Color.White, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SimpleScreen(title: String, subtitle: String) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = Muted, fontSize = 14.sp)
    }
}
