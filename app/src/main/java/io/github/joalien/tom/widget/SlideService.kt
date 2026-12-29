package io.github.joalien.tom.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import io.github.joalien.tom.R
import io.github.joalien.tom.data.Images
import io.github.joalien.tom.data.SnapshotStore
import java.text.NumberFormat
import java.util.Locale

/** Gives the flipper of a widget its slides, drawn for that widget's [Shape], around its arrows if it has them. */
class SlideService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = SlideFactory(
        applicationContext,
        Shape(intent.getBooleanExtra(UPRIGHT, false), intent.getBooleanExtra(COMPACT, false)),
        arrows = intent.getBooleanExtra(ARROWS, false),
    )

    companion object {
        const val UPRIGHT = "upright"
        const val COMPACT = "compact"
        const val ARROWS = "arrows"
    }
}

private class SlideFactory(
    private val context: Context,
    private val shape: Shape,
    private val arrows: Boolean,
) : RemoteViewsService.RemoteViewsFactory {
    private val store = SnapshotStore(context)
    private val images = Images(context)
    private val numbers = NumberFormat.getIntegerInstance(Locale.FRANCE)
    private var slides: List<Slide> = emptyList()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        slides = store.load()?.let(::slidesOf).orEmpty()
    }

    override fun onDestroy() = Unit

    override fun getCount() = slides.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.slide)
        val slide = slides.getOrNull(position) ?: return views
        when (slide) {
            is SubscribersSlide -> subscribers(views, slide)
            is ClipSlide -> clip(views, slide)
        }
        views.setOnClickFillInIntent(R.id.slide, Intent().setData(Uri.parse(slide.url)))
        // The words keep clear of the arrows' strips (28 dp).
        val side = px(if (arrows) 28 else 10)
        views.setViewPadding(R.id.content, side, px(10), side, px(10))
        return views
    }

    private fun subscribers(views: RemoteViews, slide: SubscribersSlide) {
        images.decode(images.logo, 400)?.let { views.setImageViewBitmap(R.id.logo, it) }
        views.setViewVisibility(R.id.logo, View.VISIBLE)
        views.setViewVisibility(R.id.picture, View.GONE)
        views.setViewVisibility(R.id.label, View.VISIBLE)
        views.setViewVisibility(R.id.hero, View.VISIBLE)
        views.setTextViewText(R.id.hero, numbers.format(slide.count))
        views.setTextViewTextSize(R.id.hero, TypedValue.COMPLEX_UNIT_SP, if (shape.compact) 28f else 40f)
        views.setViewVisibility(R.id.views, View.GONE)
        views.setViewVisibility(R.id.comment, View.GONE)
    }

    private fun clip(views: RemoteViews, slide: ClipSlide) {
        // Upright: the Short's picture if the clip has one; else, and when it is missing, the clip's thumbnail.
        val picture = slide.short?.takeIf { shape.upright }?.let { images.decode(images.upright(it), 360) }
            ?: images.decode(images.thumbnail(slide.clip), 640)
        picture?.let { views.setImageViewBitmap(R.id.picture, it) }
        views.setContentDescription(R.id.picture, "Miniature de " + slide.clip.title)
        views.setViewVisibility(R.id.picture, View.VISIBLE)
        views.setViewVisibility(R.id.logo, View.GONE)
        views.setViewVisibility(R.id.label, View.GONE)
        views.setViewVisibility(R.id.hero, View.GONE)
        val count = slide.clip.views
        views.setViewVisibility(R.id.views, if (count == null) View.GONE else View.VISIBLE)
        if (count != null) views.setTextViewText(R.id.views, numbers.format(count) + if (count < 2) " vue" else " vues")
        views.setViewVisibility(R.id.comment, View.VISIBLE)
        views.setTextViewText(R.id.comment, slide.comment?.let { "« ${it.text} »" } ?: "Aucun commentaire récent")
        views.setTextViewTextSize(R.id.comment, TypedValue.COMPLEX_UNIT_SP, if (shape.compact) 12f else 14f)
        views.setInt(R.id.comment, "setMaxLines", when {
            shape.compact && !shape.upright -> 2
            shape.compact -> 6
            else -> 5
        })
    }

    private fun px(dp: Int) = (dp * context.resources.displayMetrics.density).toInt()

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount() = 1

    override fun getItemId(position: Int) = position.toLong()

    override fun hasStableIds() = true
}
