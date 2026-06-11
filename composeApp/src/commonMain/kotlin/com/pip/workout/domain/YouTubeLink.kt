package com.pip.workout.domain

/**
 * YouTube link parsing/validation (T029, data-model Exercise validation):
 * extracts the canonical 11-character video ID from the common URL shapes, or
 * accepts a bare ID. Returns null for anything unrecognizable (FR-015: saves
 * are rejected with a friendly message, never stored malformed).
 */
object YouTubeLink {

    private val idPattern = Regex("^[A-Za-z0-9_-]{11}$")

    fun parseVideoId(input: String): String? {
        val text = input.trim()
        if (text.isEmpty()) return null
        if (idPattern.matches(text)) return text

        val withScheme = if (text.startsWith("http://") || text.startsWith("https://")) text else "https://$text"

        // watch?v=ID — query param on any youtube host
        Regex("[?&]v=([A-Za-z0-9_-]{11})").find(withScheme)?.let { return it.groupValues[1] }

        // youtu.be/ID, /shorts/ID, /embed/ID, /live/ID
        Regex("(?:youtu\\.be/|/shorts/|/embed/|/live/)([A-Za-z0-9_-]{11})")
            .find(withScheme)?.let { return it.groupValues[1] }

        return null
    }

    fun embedUrl(videoId: String): String = "https://www.youtube.com/embed/$videoId"

    fun watchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"
}
