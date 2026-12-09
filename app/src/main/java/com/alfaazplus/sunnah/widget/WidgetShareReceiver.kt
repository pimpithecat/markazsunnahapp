package com.alfaazplus.sunnah.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alfaazplus.sunnah.R

/** Receives the widget share tap and opens the system share sheet from an app context. */
class WidgetShareReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_SHARE = "com.alfaazplus.sunnah.widget.SHARE"
        const val EXTRA_TEXT = "extra_text"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_SHARE) return
        val text = intent.getStringExtra(EXTRA_TEXT)?.takeIf { it.isNotBlank() } ?: return

        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(
            Intent.createChooser(share, context.getString(R.string.widget_share))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
