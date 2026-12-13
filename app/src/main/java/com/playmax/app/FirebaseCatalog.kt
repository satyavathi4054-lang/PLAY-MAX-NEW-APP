package com.playmax.app

import com.google.firebase.firestore.FirebaseFirestore

/**
 * Consumer-side reader for the PLAY MAX shared catalogue.
 * Admin is the only app that writes content and enriches it with TMDb metadata.
 * The consumer app reads published catalogue documents and never contains a TMDb key.
 */
object FirebaseCatalog {
    fun load(onResult: (List<Movie>, String?) -> Unit) {
        FirebaseFirestore.getInstance().collection("content").get()
            .addOnSuccessListener { snapshot ->
                val items = snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val title = (data["title"] as? String)
                        ?: (data["name"] as? String)
                        ?: return@mapNotNull null
                    val status = (data["status"] as? String)?.lowercase()
                    if (status != null && status != "published") return@mapNotNull null
                    val series = data["series"] == true ||
                        (data["type"] as? String)?.contains("series", ignoreCase = true) == true
                    fun text(vararg keys: String): String =
                        keys.firstNotNullOfOrNull { data[it] as? String } ?: ""
                    fun stringList(vararg keys: String): List<String> {
                        val raw = keys.firstNotNullOfOrNull { data[it] }
                        return when (raw) {
                            is List<*> -> raw.filterIsInstance<String>().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                            is String -> raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                            else -> emptyList()
                        }
                    }
                    fun stringMap(key: String): Map<String, String> =
                        (data[key] as? Map<*, *>)?.entries?.mapNotNull { (k, v) ->
                            if (k is String && v is String && v.isNotBlank()) k to v else null
                        }?.toMap() ?: emptyMap()
                    val year = when (val y = data["year"]) {
                        is Number -> y.toInt().toString()
                        is String -> y
                        else -> ""
                    }
                    val genre = when (val g = data["genres"] ?: data["genre"]) {
                        is List<*> -> g.filterIsInstance<String>().joinToString(" • ")
                        is String -> g
                        else -> if (series) "Web Series" else "Movie"
                    }
                    val poster = text("poster", "poster_url", "posterUrl")
                    val backdrop = text("detailsBannerImage", "homeBannerImage", "backdrop", "playerBannerImage")
                    val director = when (val d = data["director"]) {
                        is Map<*, *> -> d["name"] as? String ?: ""
                        is String -> d
                        else -> ""
                    }
                    val cast = when (val people = data["cast"]) {
                        is List<*> -> people.mapNotNull { person ->
                            when (person) {
                                is String -> person
                                is Map<*, *> -> person["name"] as? String
                                else -> null
                            }
                        }.filter { it.isNotBlank() }
                        is String -> people.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        else -> emptyList()
                    }
                    val streamQualities = stringMap("streamQualityUrls")
                    val streamUrl = text("stream_url", "streamUrl", "url", "video_url", "videoUrl")
                        .ifBlank { streamQualities.values.firstOrNull().orEmpty() }
                    Movie(
                        title = title, year = year, genre = genre, poster = poster, backdrop = backdrop,
                        streamUrl = streamUrl, description = text("description", "desc"),
                        tmdbId = text("tmdbId", "tmdb_id"),
                        rating = text("tmdbRating", "tmdb_rating", "vote_average"),
                        certification = text("certification", "ageRating", "age_rating"),
                        runtime = text("runtime", "duration"), director = director, cast = cast,
                        audioLanguages = stringList("audioLanguages", "languages"),
                        subtitleLanguages = stringList("subtitleLanguages"),
                        streamQualityUrls = streamQualities,
                        downloadQualityUrls = stringMap("downloadQualityUrls"),
                        trailerUrl = text("trailerUrl", "trailer_url"), isSeries = series
                    )
                }
                onResult(items, null)
            }
            .addOnFailureListener { error ->
                onResult(emptyList(), error.localizedMessage ?: "Firebase catalogue load failed")
            }
    }
}
