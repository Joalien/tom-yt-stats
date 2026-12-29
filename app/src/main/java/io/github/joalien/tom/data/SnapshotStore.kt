package io.github.joalien.tom.data

import android.content.Context
import io.github.joalien.tom.domain.Clip
import io.github.joalien.tom.domain.Comment
import io.github.joalien.tom.domain.ShortVideo
import io.github.joalien.tom.domain.Snapshot
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** The last snapshot that a refresh got, kept in a file so that the widget shows it offline too. */
class SnapshotStore(context: Context) {
    private val file = File(context.filesDir, "snapshot.json")

    /** When the kept snapshot was saved, in ms since 1970, or null if there is none. */
    fun savedAt(): Long? = file.takeIf { it.exists() }?.lastModified()

    fun load(): Snapshot? = runCatching { decode(JSONObject(file.readText())) }.getOrNull()

    fun save(snapshot: Snapshot) {
        val next = File(file.path + ".tmp")
        next.writeText(encode(snapshot).toString())
        next.renameTo(file)
    }

    private fun encode(s: Snapshot) = JSONObject()
        .put("subscribers", s.subscribers)
        .put("clips", JSONArray(s.clips.map {
            JSONObject().put("id", it.id).put("title", it.title).put("published", it.published).put("views", it.views ?: JSONObject.NULL)
        }))
        .put("comments", JSONArray(s.comments.map {
            JSONObject().put("id", it.id).put("videoId", it.videoId).put("text", it.text).put("day", it.day).put("url", it.url)
        }))
        .put("shorts", JSONObject().apply {
            s.shorts.forEach { (song, short) -> put(song, JSONObject().put("id", short.id).put("live", short.live)) }
        })

    private fun decode(json: JSONObject): Snapshot {
        val clips = json.getJSONArray("clips").objects().map {
            Clip(it.getString("id"), it.getString("title"), it.getString("published"), if (it.isNull("views")) null else it.getLong("views"))
        }
        val comments = json.getJSONArray("comments").objects().map {
            Comment(it.getString("id"), it.getString("videoId"), it.getString("text"), it.getString("day"), it.getString("url"))
        }
        val shorts = json.getJSONObject("shorts").let { all ->
            all.keys().asSequence().associateWith { song -> all.getJSONObject(song).let { ShortVideo(it.getString("id"), it.getBoolean("live")) } }
        }
        return Snapshot(json.getLong("subscribers"), clips, comments, shorts)
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
}
