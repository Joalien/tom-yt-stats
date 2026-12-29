package io.github.joalien.tom.data

import io.github.joalien.tom.domain.Clip
import io.github.joalien.tom.domain.Comment
import io.github.joalien.tom.domain.ShortVideo
import io.github.joalien.tom.domain.Snapshot
import io.github.joalien.tom.domain.withShort
import org.json.JSONObject
import java.io.IOException

/**
 * The channel, from 3 public sources:
 * youtube.json (subscribers and latest comments, written each hour by the GitHub Action of this repository),
 * the RSS of the playlist Forgotten Chapters (the clips and their views), and the RSS of the channel (its Shorts).
 */
class YoutubeSource {

    /** [knownShorts] stay: the channel's RSS holds only its last 15 videos. */
    fun fetch(knownShorts: Map<String, ShortVideo>): Snapshot {
        val data = JSONObject(Http.text(DATA))
        if (!data.has("subscribers")) throw IOException("youtube.json sans abonnés")
        val comments = data.optJSONArray("comments")?.let { list ->
            (0 until list.length()).mapNotNull { comment(list.getJSONObject(it)) }
        }.orEmpty()
        val clips = entries(Http.text(CLIPS)).mapNotNull(::clip).sortedByDescending { it.published }
        // Without the Shorts the widget still works: a failure here only keeps the known ones.
        val feed = runCatching { entries(Http.text(FEED)) }.getOrDefault(emptyList())
        val shorts = feed.filter { "/shorts/" in it }.fold(knownShorts) { known, entry ->
            val id = VIDEO_ID.find(entry)?.groupValues?.get(1)
            val title = TITLE.find(entry)?.groupValues?.get(1)
            if (id != null && title != null) known.withShort(unxml(title), id) else known
        }
        return Snapshot(data.getLong("subscribers"), clips, comments, shorts)
    }

    private fun comment(json: JSONObject): Comment? {
        val url = json.optString("url")
        if (!url.startsWith(WATCH)) return null
        val videoId = WATCHED.find(url)?.groupValues?.get(1) ?: return null
        return Comment(
            id = url.substringAfter("lc=", url),
            videoId = videoId,
            text = json.optString("text").replace(SPACES, " ").trim(),
            day = json.optString("day"),
            url = url,
        )
    }

    private fun clip(entry: String): Clip? {
        val id = VIDEO_ID.find(entry)?.groupValues?.get(1) ?: return null
        return Clip(
            id = id,
            title = unxml(TITLE.find(entry)?.groupValues?.get(1).orEmpty()).replace(SPACES, " ").trim(),
            published = PUBLISHED.find(entry)?.groupValues?.get(1).orEmpty(),
            views = VIEWS.find(entry)?.groupValues?.get(1)?.toLongOrNull(),
        )
    }

    private fun entries(xml: String): List<String> = ENTRY.findAll(xml).map { it.groupValues[1] }.toList()

    private fun unxml(text: String): String = ENTITY.replace(text) { match ->
        val name = match.groupValues[1]
        when {
            name.startsWith("#x", ignoreCase = true) -> name.drop(2).toIntOrNull(16)?.let { String(Character.toChars(it)) }
            name.startsWith("#") -> name.drop(1).toIntOrNull()?.let { String(Character.toChars(it)) }
            else -> NAMED[name.lowercase()]
        } ?: match.value
    }

    companion object {
        const val WATCH = "https://www.youtube.com/watch?v="
        private const val DATA = "https://raw.githubusercontent.com/Joalien/tom-yt-stats/main/youtube.json"
        private const val CLIPS = "https://www.youtube.com/feeds/videos.xml?playlist_id=PLi0uC9orNv2VaPjZgs0uIbibeL-G6uYvx"
        private const val FEED = "https://www.youtube.com/feeds/videos.xml?channel_id=UC1bliKVFQA3UtoPsMo4zwxg"

        private val ENTRY = Regex("""<entry>([\s\S]*?)</entry>""")
        private val VIDEO_ID = Regex("""<yt:videoId>([\w-]+)<""")
        private val TITLE = Regex("""<title>([^<]*)<""")
        private val PUBLISHED = Regex("""<published>([^<]+)<""")
        private val VIEWS = Regex("""<media:statistics views="(\d+)"""")
        private val WATCHED = Regex("""[?&]v=([\w-]+)""")
        private val ENTITY = Regex("""&(#x[0-9a-fA-F]+|#\d+|[a-zA-Z]+);""")
        private val SPACES = Regex("""\s+""")
        private val NAMED = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'")
    }
}
