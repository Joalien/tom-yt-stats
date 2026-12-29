package io.github.joalien.tom.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import io.github.joalien.tom.R

/**
 * How a widget turns. The launcher opens it for 1 widget (long press, then its settings);
 * the app's screen opens it with no widget, for all of them.
 */
class ConfigActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val manager = AppWidgetManager.getInstance(this)
        val ids = if (id != AppWidgetManager.INVALID_APPWIDGET_ID) intArrayOf(id)
        else manager.getAppWidgetIds(ComponentName(this, TomWidget::class.java))
        val settings = WidgetSettings(this)
        val current = ids.firstOrNull()?.let(settings::of) ?: Turning.DEFAULT
        // Leaving without saving keeps the widget as it is.
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))

        val arrows = Switch(this).apply {
            text = getString(R.string.settings_arrows)
            isChecked = current.showsArrows
            isEnabled = current.automatic
        }
        val pace = RadioGroup(this).apply {
            Turning.CHOICES.forEach { seconds ->
                addView(RadioButton(context).apply {
                    this.id = 1000 + seconds
                    text = if (seconds == 0) getString(R.string.settings_by_hand) else getString(R.string.settings_every, seconds)
                })
            }
            check(1000 + current.seconds.takeIf { it in Turning.CHOICES }.let { it ?: Turning.DEFAULT.seconds })
            // By hand, the arrows are the only way to turn: they stay.
            setOnCheckedChangeListener { _, checked ->
                arrows.isEnabled = checked != 1000
                if (checked == 1000) arrows.isChecked = true
            }
        }
        val save = Button(this).apply {
            text = getString(R.string.settings_save)
            setOnClickListener {
                val chosen = Turning(seconds = pace.checkedRadioButtonId - 1000, arrows = arrows.isChecked)
                ids.forEach { settings.save(it, chosen) }
                TomWidget.refreshAll(context)
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                finish()
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(TextView(context).apply { text = getString(R.string.settings_title); textSize = 20f })
            addView(TextView(context).apply { text = getString(R.string.settings_pace); textSize = 16f; setPadding(0, 32, 0, 8) })
            addView(pace)
            addView(arrows)
            addView(save)
        })
    }
}
