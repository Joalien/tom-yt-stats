package io.github.joalien.tom.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import io.github.joalien.tom.BuildConfig
import io.github.joalien.tom.data.SnapshotStore
import io.github.joalien.tom.update.UpdateWorker
import io.github.joalien.tom.widget.ConfigActivity
import io.github.joalien.tom.work.RefreshWorker
import java.text.DateFormat
import java.util.Date

/** The app's only screen: where the data stands, and what the person allows. The widget is the point. */
class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RefreshWorker.schedule(this)
        UpdateWorker.schedule(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)

        status = TextView(this).apply { textSize = 16f }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(TextView(context).apply {
                text = "Ajoute le widget depuis l'écran d'accueil : appui long, Widgets, Tales of Memory."
                textSize = 16f
            })
            addView(status)
            addView(button("Site de Tales of Memory") { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SITE))) })
            addView(button("Actualiser maintenant") { RefreshWorker.now(context) })
            addView(button("Défilement des widgets") { startActivity(Intent(context, ConfigActivity::class.java)) })
            addView(button("Chercher une mise à jour") { UpdateWorker.now(context) })
            addView(button("Autoriser les mises à jour de l'app") {
                startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            })
        }
        setContentView(column)
    }

    override fun onResume() {
        super.onResume()
        val store = SnapshotStore(this)
        val data = store.savedAt()?.let { at ->
            val subscribers = store.load()?.subscribers
            "Données du " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(at)) +
                (subscribers?.let { " : $it abonnés" } ?: "")
        } ?: "Pas encore de données."
        status.text = "\nVersion ${BuildConfig.VERSION_NAME}\n$data\n"
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { onClick() }
    }

    private companion object {
        const val SITE = "https://www.talesofmemory.com"
    }
}
