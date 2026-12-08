package app.marginalia

import app.marginalia.work.StepsWidget
import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import app.marginalia.data.Demo
import app.marginalia.domain.Engine
import app.marginalia.domain.Lang
import app.marginalia.share.Card
import app.marginalia.ui.Root
import app.marginalia.ui.Tab
import app.marginalia.ui.Ui
import app.marginalia.ui.kit.MarginaliaTheme
import app.marginalia.ui.kit.Still
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.DEMO && BuildConfig.DEMO_LANG.isNotEmpty() && AppCompatDelegate.getApplicationLocales().toLanguageTags() != BuildConfig.DEMO_LANG) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(BuildConfig.DEMO_LANG)); return
        }
        Lang.ru = resources.configuration.locales[0].language == "ru"
        Still.on = BuildConfig.SHOTS
        if (BuildConfig.DEMO && store.now().start < 0) lifecycleScope.launch {
            val today = store.today()
            val w = withContext(Dispatchers.Default) { Demo.world(today, store.story) }
            store.replace(w)
        }
        val t = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(t, t), navigationBarStyle = SystemBarStyle.light(t, t))
        setContent { MarginaliaTheme { Root(store) } }
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        store.tick()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        // debug builds: the widget's picture to a file, for a look and for the preview (--es widgetshot 250x110)
        if (BuildConfig.DEBUG) intent?.getIntExtra("addsteps", 0)?.takeIf { it > 0 }?.let { store.addSteps(it) }
        if (BuildConfig.DEBUG) intent?.getStringExtra("widgetshot")?.split('x')?.let { (w, h) ->
            val bmp = StepsWidget.picture(this, w.toInt(), h.toInt()).first
            java.io.File(getExternalFilesDir(null), "widget_${w}x$h.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        val what = intent?.getStringExtra("open") ?: return
        intent.removeExtra("open")
        if (BuildConfig.DEMO) lifecycleScope.launch { openDemo(what) }
        else if (what == "book" && store.now().settings.onboarded) { Ui.reset(); Ui.tab = Tab.BOOK }
        else if (what.startsWith("drollery:") && store.now().settings.onboarded) { Ui.reset(); Ui.tab = Tab.MARGINS; Ui.drollery = what.substringAfter(':') }
    }

    /**
     * Demo builds only, for screenshots:
     * `--es open path|book|read|margins|satchel|map|settings|welcome|drollery|postcard:day|wanted|charter|margins`,
     * and `she:<screen>` / `he:<screen>` to switch who runs first.
     */
    private suspend fun openDemo(what: String) {
        if (!what.startsWith("she") && !what.startsWith("he") && !what.startsWith("hint")) delay(2500)
        val arg = what.substringAfter(':', "")
        Ui.reset()
        Ui.welcome = false
        when (what.substringBefore(':')) {
            "path" -> Ui.tab = Tab.PATH
            "book" -> Ui.tab = Tab.BOOK
            "read" -> { Ui.tab = Tab.BOOK; Ui.reading = (arg.toIntOrNull() ?: 0) }
            "margins" -> Ui.tab = Tab.MARGINS
            "satchel" -> Ui.tab = Tab.SATCHEL
            "map" -> Ui.map = true
            "settings" -> Ui.settings = true
            "welcome" -> Ui.welcome = true
            // a screen's first-visit note shown again: `hint:book`
            "hint" -> {
                store.settings { it.copy(hints = it.hints - arg) }
                openDemo(arg)
            }
            // who runs, then optionally a screen: `she:satchel`, `he:path`
            "she", "he" -> {
                store.settings { it.copy(female = what.startsWith("she")) }
                if (arg.isNotEmpty()) openDemo(arg)
            }
            "drollery" -> { Ui.tab = Tab.MARGINS; Ui.drollery = arg.ifEmpty { store.now().found.keys.firstOrNull() ?: "d0" } }
            "postcard" -> {
                Ui.postcard = Card.Kind.entries.firstOrNull { it.name.equals(arg, true) } ?: Card.Kind.DAY
                if (arg == "file") {
                    val w = store.now()
                    val bmp = Card.draw(this, w, Engine.progress(w, store.today()), Card.Kind.DAY, store.today())
                    java.io.File(getExternalFilesDir(null), "card.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
        }
    }
}

/** Switches the app language: "" follows the phone, "ru" or "en" pins it. */
fun setLanguage(tag: String) = AppCompatDelegate.setApplicationLocales(if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag))
fun currentLanguage(): String = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
