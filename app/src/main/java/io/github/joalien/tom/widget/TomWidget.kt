package io.github.joalien.tom.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.RemoteViews
import io.github.joalien.tom.R
import io.github.joalien.tom.work.RefreshWorker

/**
 * The widget: an AdapterViewFlipper that the launcher itself turns every 3 seconds,
 * fed by [SlideService]. Its form follows the room that it gets on the Home screen.
 */
class TomWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(context, manager, it) }
        RefreshWorker.schedule(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        render(context, manager, id)
    }

    companion object {
        /** Redraws every widget with the snapshot on file. */
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TomWidget::class.java))
            ids.forEach { render(context, manager, it) }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.flipper)
        }

        private fun render(context: Context, manager: AppWidgetManager, id: Int) {
            val shape = Shape.of(manager.getAppWidgetOptions(id))
            val slides = Intent(context, SlideService::class.java)
                .putExtra(SlideService.UPRIGHT, shape.upright)
                .putExtra(SlideService.COMPACT, shape.compact)
            // A distinct address for each widget and form, so that each gets its own slides.
            slides.data = Uri.parse("tom://widget/$id/${shape.upright}/${shape.compact}")
            // Each slide fills in its address; Android wants a mutable template to name its target.
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, OpenActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            val views = RemoteViews(context.packageName, R.layout.widget).apply {
                @Suppress("DEPRECATION")
                setRemoteAdapter(R.id.flipper, slides)
                setEmptyView(R.id.flipper, R.id.empty)
                setPendingIntentTemplate(R.id.flipper, open)
            }
            manager.updateAppWidget(id, views)
        }
    }
}
