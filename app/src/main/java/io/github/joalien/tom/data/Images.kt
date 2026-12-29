package io.github.joalien.tom.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.joalien.tom.domain.Clip
import io.github.joalien.tom.domain.ShortVideo
import io.github.joalien.tom.domain.Snapshot
import java.io.File

/** The pictures behind the slides, downloaded once into the app's files. */
class Images(context: Context) {
    private val dir = File(context.filesDir, "images").apply { mkdirs() }

    val logo: File get() = File(dir, "logo.jpg")

    fun thumbnail(clip: Clip) = File(dir, "clip-${clip.id}.jpg")

    fun upright(short: ShortVideo) = File(dir, "short-${short.id}.jpg")

    /** Downloads the pictures that are not there yet. A missing one leaves the slide on its dark ground. */
    fun fetchMissing(snapshot: Snapshot) {
        download(logo, LOGO)
        snapshot.clips.forEach { download(thumbnail(it), "$YTIMG/${it.id}/hq720.jpg", "$YTIMG/${it.id}/mqdefault.jpg") }
        snapshot.shorts.values.forEach { download(upright(it), "$YTIMG/${it.id}/oar2.jpg") }
    }

    /** The picture, about [width] px wide: a widget may not hold large bitmaps. */
    fun decode(file: File, width: Int): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= width) sample *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun download(file: File, vararg urls: String) {
        if (file.exists()) return
        for (url in urls) {
            val bytes = runCatching { Http.bytes(url) }.getOrNull() ?: continue
            val next = File(file.path + ".tmp")
            next.writeBytes(bytes)
            next.renameTo(file)
            return
        }
    }

    private companion object {
        const val YTIMG = "https://i.ytimg.com/vi"
        // The channel's picture: the band's gold logo on black.
        const val LOGO = "https://yt3.googleusercontent.com/xY8GELjiUKBYfSb7RpNG2e4lNR_BHr74QeST9GXEhGhyMqDafFLnlAhmsHir-yso58FQrSchttQ=s400-c-k-c0x00ffffff-no-rj"
    }
}
