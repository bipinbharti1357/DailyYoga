package com.example.dailyyoga.domain.model

/** Helpers for YouTube tutorial links. Pure Kotlin so they can be unit-tested on the JVM. */
object YouTube {
    private val ID = Regex("^[A-Za-z0-9_-]{11}$")
    private val PATTERNS = listOf(
        Regex("""^https?://(?:www\.|m\.)?youtube\.com/watch\?(?:.*&)?v=([A-Za-z0-9_-]{11})(?:[&#].*)?$"""),
        Regex("""^https?://youtu\.be/([A-Za-z0-9_-]{11})(?:[?#].*)?$"""),
        Regex("""^https?://(?:www\.|m\.)?youtube\.com/(?:shorts|embed)/([A-Za-z0-9_-]{11})(?:[?#].*)?$"""),
    )

    /** Extracts the 11-character video id, or returns null when [url] is not a YouTube video link. */
    fun videoId(url: String): String? =
        PATTERNS.firstNotNullOfOrNull { it.matchEntire(url.trim())?.groupValues?.get(1) }

    fun isValidVideoId(id: String): Boolean = ID.matches(id)

    fun watchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"

    /** YouTube's standard 480x360 thumbnail for a video. */
    fun thumbnailUrl(videoId: String): String = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
}

/**
 * Bundled illustrations are stored as `android.resource://<package>/drawable/<name>` URIs, so the
 * image column can hold either a bundled image or a remote URL without a schema change.
 */
object BundledImage {
    private const val AUTHORITY = "com.example.dailyyoga"
    private val PATTERN = Regex("""^android\.resource://[^/]+/drawable/([a-z0-9_]+)$""")

    fun uri(drawableName: String): String = "android.resource://$AUTHORITY/drawable/$drawableName"

    /** Returns the drawable name for a bundled image URI, or null for any other URL. */
    fun drawableName(uri: String): String? = PATTERN.matchEntire(uri)?.groupValues?.get(1)
}
