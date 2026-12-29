package app.mushin

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.mushin.ui.MushinApp

/** Where a widget button asked to go: "write", "voice", "sos"; cleared once the app has gone there. */
object Launch { var pending by mutableStateOf<String?>(null) }

class MainActivity : androidx.fragment.app.FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        app.mushin.data.I18n.init(this)
        app.mushin.data.Dx.init(this)
        app.mushin.data.LibraryFeed.load(this)
        app.mushin.ui.components.Haptics.init(this)
        Lock.init(this)
        // opening from «Recent apps» repeats the old widget intent: without this check the app
        // would open the entry screen each time after having been started from the widget once
        val again = intent != null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !again) take(intent)
        setContent { MushinApp() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        take(intent)
    }

    override fun onStart() {
        super.onStart()
        Lock.onStart()
        MushinWidget.refresh(this) // a new day may have started since the widget was drawn
    }

    override fun onStop() {
        super.onStop()
        Lock.onStop()
    }

    private fun take(i: Intent?) {
        i?.getStringExtra(MushinWidget.OPEN)?.takeIf { it.isNotEmpty() }?.let { Launch.pending = it }
        i?.removeExtra(MushinWidget.OPEN)
    }
}
