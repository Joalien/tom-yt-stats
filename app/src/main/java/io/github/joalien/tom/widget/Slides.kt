package io.github.joalien.tom.widget

import android.appwidget.AppWidgetManager
import android.os.Bundle
import io.github.joalien.tom.data.YoutubeSource
import io.github.joalien.tom.domain.Clip
import io.github.joalien.tom.domain.Comment
import io.github.joalien.tom.domain.ShortVideo
import io.github.joalien.tom.domain.Snapshot

/** One view of the carousel. A tap opens [url]. */
sealed interface Slide {
    val url: String
}

data class SubscribersSlide(val count: Long) : Slide {
    override val url = "https://www.youtube.com/channel/UC1bliKVFQA3UtoPsMo4zwxg"
}

/** A clip with its newest comment, which a tap opens with the clip. */
data class ClipSlide(val clip: Clip, val comment: Comment?, val short: ShortVideo?) : Slide {
    override val url = comment?.url ?: (YoutubeSource.WATCH + clip.id)
}

/** The subscribers first, then each clip from the newest. */
fun slidesOf(snapshot: Snapshot): List<Slide> =
    listOf(SubscribersSlide(snapshot.subscribers)) +
        snapshot.clips.map { ClipSlide(it, snapshot.commentsOn(it).firstOrNull(), snapshot.shortOf(it)) }

/**
 * The form of a widget on the Home screen, from the room that the launcher gives it, in dp.
 * [upright]: at least 1.5 times as high as wide, where a Short's picture fits. [compact]: a side of 1 cell.
 */
data class Shape(val upright: Boolean, val compact: Boolean) {
    companion object {
        fun of(options: Bundle): Shape {
            // Upright phone: the width is the least one, the height the most.
            val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            return Shape(upright = height >= 1.5 * width, compact = minOf(width, height) in 1..109)
        }
    }
}
