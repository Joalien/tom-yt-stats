package io.github.joalien.tom.widget

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Opens the address of the tapped slide in YouTube or the browser, and closes at once: it shows nothing. */
class OpenActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent.data?.let { startActivity(Intent(Intent.ACTION_VIEW, it).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        finish()
    }
}
