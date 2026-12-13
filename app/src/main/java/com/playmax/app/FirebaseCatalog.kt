package com.playmax.app

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Reads the same Firestore collection written by PLAY-MAX-ADMIN-NEW.
 * The consumer app uses anonymous Firebase Auth so Firestore rules can allow
 * authenticated catalogue reads without exposing Admin credentials.
 */
object FirebaseCatalog {
    fun load(onResult: (List<Movie>, String?) -> Unit) {
        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()

        fun readCatalogue() {
            db.collection("content").get()
                .addOnSuccessListener { snapshot ->
                    val items = snapshot.documents.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        val title = (data["title"] as? String)
                            ?: (data["name"] as? String)
                            ?: return@mapNotNull null
                        val series = data["series"] == true ||
                            (data["type"] as? String)?.contains("series", ignoreCase = true) == true
                        val yearValue = data["year"]
                        val year = when (yearValue) {
                            is Number -> yearValue.toInt().toString()
                            is String -> yearValue
                            else -> ""
                        }
                        val genre = when (val value = data["genres"] ?: data["genre"]) {
                            is List<*> -> value.filterIsInstance<String>().joinToString(" • ")
                            is String -> value
                            else -> if (series) "Web Series" else "Movie"
                        }
                        val poster = (data["poster"] as? String)
                            ?: (data["poster_url"] as? String)
                            ?: (data["posterUrl"] as? String) ?: ""
                        val backdrop = (data["detailsBannerImage"] as? String)
                            ?: (data["homeBannerImage"] as? String)
                            ?: (data["backdrop"] as? String) ?: ""
                        val streamUrl = (data["stream_url"] as? String)
                            ?: (data["streamUrl"] as? String)
                            ?: (data["url"] as? String)
                            ?: (data["video_url"] as? String)
                            ?: (data["videoUrl"] as? String) ?: ""
                        Movie(
                            title = title,
                            year = year,
                            genre = genre,
                            poster = poster,
                            backdrop = backdrop,
                            streamUrl = streamUrl,
                            description = (data["description"] as? String)
                                ?: (data["desc"] as? String) ?: ""
                        )
                    }
                    onResult(items, null)
                }
                .addOnFailureListener { error ->
                    onResult(emptyList(), error.localizedMessage ?: "Firebase catalogue load failed")
                }
        }

        if (auth.currentUser != null) {
            readCatalogue()
        } else {
            auth.signInAnonymously()
                .addOnSuccessListener { readCatalogue() }
                .addOnFailureListener { error ->
                    onResult(emptyList(), error.localizedMessage
                        ?: "Firebase anonymous sign-in failed. Enable Anonymous sign-in in Firebase Authentication.")
                }
        }
    }
}
