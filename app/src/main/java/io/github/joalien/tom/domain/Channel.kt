package io.github.joalien.tom.domain

/** A clip of the playlist Forgotten Chapters. */
data class Clip(val id: String, val title: String, val published: String, val views: Long?)

/** A viewer's comment on the video [videoId]. */
data class Comment(val id: String, val videoId: String, val text: String, val day: String, val url: String)

/** A Short of the channel: an upright excerpt of a song, sometimes filmed live. */
data class ShortVideo(val id: String, val live: Boolean)

/** The channel at a moment: what the widget shows. [shorts] are keyed by song. */
data class Snapshot(
    val subscribers: Long,
    val clips: List<Clip>,
    val comments: List<Comment>,
    val shorts: Map<String, ShortVideo>,
) {
    /** The comments on this clip, the newest first. */
    fun commentsOn(clip: Clip): List<Comment> = comments.filter { it.videoId == clip.id }

    fun shortOf(clip: Clip): ShortVideo? = shorts[Songs.of(clip.title)]
}

/** A clip and its Shorts share the name of their song, which their titles write in different ways. */
object Songs {
    private val band = Regex("""\s*[–—·-]\s*Tales of Memory\b|\bTales of Memory\s*[–—·-]\s*""", RegexOption.IGNORE_CASE)
    private val official = Regex("""\s*\(official[^)]*\)""", RegexOption.IGNORE_CASE)
    private val album = Regex("""\s*·.*$""")
    private val aside = Regex("""\s*\([^)]*\)""")
    private val live = Regex("""\(live\)""", RegexOption.IGNORE_CASE)
    private val spaces = Regex("""\s+""")

    /** "Tales of Memory – Candlelight (Official Lyric Video)" → "Candlelight". */
    fun name(title: String): String =
        title.replace(band, " ").replace(official, "").replace(spaces, " ").trim().ifEmpty { title }

    /** "Candlelight — Tales of Memory · Forgotten Chapters" → "candlelight". */
    fun of(title: String): String = name(title).replace(album, "").replace(aside, "").trim().lowercase()

    fun isLive(title: String): Boolean = live.containsMatchIn(title)
}

/** Adds a Short to those known by song: a live one never replaces one that is not. */
fun Map<String, ShortVideo>.withShort(title: String, id: String): Map<String, ShortVideo> {
    val song = Songs.of(title)
    val live = Songs.isLive(title)
    val known = this[song]
    return if (known == null || (known.live && !live)) this + (song to ShortVideo(id, live)) else this
}
