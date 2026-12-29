package io.github.joalien.tom.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import io.github.joalien.tom.R
import io.github.joalien.tom.work.RefreshWorker

/**
 * The widget: an AdapterViewFlipper that the launcher itself turns at the pace chosen in [ConfigActivity],
 * fed by [SlideService]. Arrows on its sides turn it by hand. Its form follows the room that it gets on the Home screen.
 */
class TomWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(context, manager, it) }
        RefreshWorker.schedule(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        render(context, manager, id)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val settings = WidgetSettings(context)
        ids.forEach(settings::forget)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        when (intent.action) {
            PREVIOUS -> step(context, id) { showPrevious(R.id.flipper) }
            NEXT -> step(context, id) { showNext(R.id.flipper) }
            else -> super.onReceive(context, intent)
        }
    }

    companion object {
        private const val PREVIOUS = "io.github.joalien.tom.PREVIOUS"
        private const val NEXT = "io.github.joalien.tom.NEXT"

        /** Redraws every widget with the snapshot on file and its settings. */
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TomWidget::class.java))
            ids.forEach { render(context, manager, it) }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.flipper)
        }

        /** A widget may not set a flipper's pace by code: each pace has its layout (see styles.xml). */
        private fun layoutOf(turning: Turning) = when (turning.seconds) {
            3 -> R.layout.widget_3
            5 -> R.layout.widget_5
            10 -> R.layout.widget_10
            30 -> R.layout.widget_30
            else -> R.layout.widget_by_hand
        }

        private fun render(context: Context, manager: AppWidgetManager, id: Int) {
            val shape = Shape.of(manager.getAppWidgetOptions(id))
            val turning = WidgetSettings(context).of(id)
            val slides = Intent(context, SlideService::class.java)
                .putExtra(SlideService.UPRIGHT, shape.upright)
                .putExtra(SlideService.COMPACT, shape.compact)
                .putExtra(SlideService.ARROWS, turning.showsArrows)
            // A distinct address for each widget and form, so that each gets its own slides.
            slides.data = Uri.parse("tom://widget/$id/${shape.upright}/${shape.compact}/${turning.showsArrows}")
            // Each slide fills in its address; Android wants a mutable template to name its target.
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, OpenActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            val arrows = if (turning.showsArrows) View.VISIBLE else View.GONE
            val views = RemoteViews(context.packageName, layoutOf(turning)).apply {
                @Suppress("DEPRECATION")
                setRemoteAdapter(R.id.flipper, slides)
                setEmptyView(R.id.flipper, R.id.empty)
                setPendingIntentTemplate(R.id.flipper, open)
                setViewVisibility(R.id.previous, arrows)
                setViewVisibility(R.id.next, arrows)
                setOnClickPendingIntent(R.id.previous, stepIntent(context, id, PREVIOUS))
                setOnClickPendingIntent(R.id.next, stepIntent(context, id, NEXT))
            }
            manager.updateAppWidget(id, views)
        }

        private fun stepIntent(context: Context, id: Int, action: String): PendingIntent = PendingIntent.getBroadcast(
            context, id * 2 + if (action == NEXT) 1 else 0,
            Intent(context, TomWidget::class.java).setAction(action).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        /** Turns 1 widget by 1 slide, with a partial update that keeps the rest as it is. */
        private fun step(context: Context, id: Int, turn: RemoteViews.() -> Unit) {
            if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
            val views = RemoteViews(context.packageName, layoutOf(WidgetSettings(context).of(id))).apply(turn)
            AppWidgetManager.getInstance(context).partiallyUpdateAppWidget(id, views)
        }
    }
}
