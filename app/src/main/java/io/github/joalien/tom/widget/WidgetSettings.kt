package io.github.joalien.tom.widget

import android.content.Context

/** How a widget turns: by itself every [seconds] (0: only by hand), and whether arrows let the person turn it. */
data class Turning(val seconds: Int, val arrows: Boolean) {
    val automatic: Boolean get() = seconds > 0

    /** By hand only, the arrows are the only way: they show whatever was chosen. */
    val showsArrows: Boolean get() = arrows || !automatic

    companion object {
        val DEFAULT = Turning(seconds = 3, arrows = true)
        val CHOICES = listOf(3, 5, 10, 30, 0)
    }
}

/** What the person chose for each widget, by its id. */
class WidgetSettings(context: Context) {
    private val prefs = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    fun of(id: Int) = Turning(
        seconds = prefs.getInt("seconds-$id", Turning.DEFAULT.seconds),
        arrows = prefs.getBoolean("arrows-$id", Turning.DEFAULT.arrows),
    )

    fun save(id: Int, turning: Turning) {
        prefs.edit().putInt("seconds-$id", turning.seconds).putBoolean("arrows-$id", turning.arrows).apply()
    }

    fun forget(id: Int) {
        prefs.edit().remove("seconds-$id").remove("arrows-$id").apply()
    }
}
