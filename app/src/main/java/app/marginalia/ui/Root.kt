package app.marginalia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import app.marginalia.BuildConfig
import app.marginalia.app
import app.marginalia.data.Store
import app.marginalia.domain.Engine
import app.marginalia.domain.tr
import app.marginalia.share.Card
import app.marginalia.share.PostcardSheet
import app.marginalia.ui.kit.Ink
import app.marginalia.ui.kit.PageBackground
import app.marginalia.ui.kit.Type
import app.marginalia.ui.kit.noRipple
import app.marginalia.work.WalkService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch

enum class Tab { PATH, BOOK, MARGINS, SATCHEL }

/** What is on screen, outside the stored world. */
object Ui {
    var tab by mutableStateOf(Tab.PATH)
    /** The page open in the reader (index into the opened pages), -1 none. */
    var reading by mutableIntStateOf(-1)
    var drollery by mutableStateOf<String?>(null)
    var map by mutableStateOf(false)
    var settings by mutableStateOf(false)
    var postcard by mutableStateOf<Card.Kind?>(null)
    /** The welcome shown again (demo screenshots). */
    var welcome by mutableStateOf(false)

    fun reset() { reading = -1; drollery = null; map = false; settings = false; postcard = null }
}

@Composable
fun Root(store: Store) {
    val w by store.world.collectAsState()
    val ctx = LocalContext.current
    val app = ctx.app
    val owner = LocalLifecycleOwner.current

    // Counting: live while the app is open, through the quiet service while it is hidden.
    DisposableEffect(owner) {
        var job: kotlinx.coroutines.Job? = null
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> {
                    WalkService.stop(ctx)
                    app.scope.launch { runCatching { app.sync() } }
                    if (!BuildConfig.DEMO) job = app.scope.launch {
                        app.sensor.live().conflate().collect { v -> if (store.now().start >= 0) app.reading(v); delay(1500) }
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    job?.cancel(); job = null
                    if (!BuildConfig.DEMO) WalkService.start(ctx)
                }
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs); job?.cancel() }
    }

    // the day turns over at midnight while the app is open
    LaunchedEffect(Unit) { while (true) { delay(60_000); store.tick() } }

    PageBackground {
        if (Ui.welcome || !w.settings.onboarded || w.start < 0) {
            Welcome(store)
            return@PageBackground
        }
        val today = store.today()
        val p = remember(w, today) { Engine.progress(w, today) }
        val pages = remember(w, today, app.store.story) { store.story.pages(p, w.start) }

        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (Ui.tab) {
                    Tab.PATH -> PathScreen(store, w, p, pages, today)
                    Tab.BOOK -> BookScreen(w, p, pages)
                    Tab.MARGINS -> MarginsScreen(w)
                    Tab.SATCHEL -> SatchelScreen(store, w, p, today)
                }
            }
            Ribbons(unread = (pages.size - w.seen).coerceAtLeast(0))
        }

        AnimatedVisibility(Ui.map, enter = fadeIn(), exit = fadeOut()) { MapScreen(p) }
        AnimatedVisibility(Ui.reading >= 0, enter = fadeIn(), exit = fadeOut()) { if (pages.isNotEmpty()) Reader(store, pages) }
        AnimatedVisibility(Ui.settings, enter = fadeIn(), exit = fadeOut()) { SettingsScreen(store, w) }
        Ui.drollery?.let { DrollerySheet(w, it) }
        Ui.postcard?.let { PostcardSheet(store, w, p, it) }
        if (Ui.postcard == null && Ui.drollery == null) HintLayer(store, w)
    }

    BackHandler(Ui.reading >= 0 || Ui.map || Ui.settings || Ui.drollery != null || Ui.postcard != null || Ui.tab != Tab.PATH) {
        when {
            Ui.postcard != null -> Ui.postcard = null
            Ui.drollery != null -> Ui.drollery = null
            Ui.reading >= 0 -> Ui.reading = -1
            Ui.settings -> Ui.settings = false
            Ui.map -> Ui.map = false
            else -> Ui.tab = Tab.PATH
        }
    }
}

/**
 * The bookmarks: four silk ribbons hanging from the bottom of the book. The open one hangs lower.
 */
@Composable
private fun Ribbons(unread: Int) {
    val tabs = listOf(
        Triple(Tab.PATH, tr("Путь", "Road"), Ink.cinnabar),
        Triple(Tab.BOOK, tr("Книга", "Book"), Ink.lapis),
        Triple(Tab.MARGINS, tr("Поля", "Margins"), Ink.verdigris),
        Triple(Tab.SATCHEL, tr("Котомка", "Satchel"), Color(0xFF8A6A2E)),
    )
    Column(Modifier.fillMaxWidth().background(Ink.paperDeep.copy(alpha = 0.92f)).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ink.paperEdge))
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            for ((tab, label, color) in tabs) {
                val on = Ui.tab == tab
                Box(Modifier.weight(1f).noRipple { Ui.reset(); Ui.tab = tab }, contentAlignment = Alignment.TopCenter) {
                    Box(
                        Modifier.padding(horizontal = 6.dp).fillMaxWidth().height(if (on) 58.dp else 46.dp)
                            .background(if (on) color else color.copy(alpha = 0.55f), RibbonShape)
                            .border(0.5.dp, Ink.ink.copy(alpha = 0.3f), RibbonShape),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Text(label, Modifier.padding(top = 9.dp), style = Type.small.copy(color = Ink.paper, fontSize = 14.sp, textAlign = TextAlign.Center))
                    }
                    if (tab == Tab.BOOK && unread > 0) {
                        Box(Modifier.padding(top = 30.dp).size(18.dp).background(Ink.goldLight, CircleShape).border(1.dp, Ink.gold, CircleShape), contentAlignment = Alignment.Center) {
                            Text(if (unread > 9) "9+" else unread.toString(), style = Type.small.copy(fontSize = 10.sp, color = Ink.ink, lineHeight = 10.sp))
                        }
                    }
                }
            }
        }
    }
}

/** A ribbon with a forked (swallow-tail) end. */
private val RibbonShape = GenericShape { size, _ ->
    val notch = size.height * 0.16f
    moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height)
    lineTo(size.width / 2, size.height - notch); lineTo(0f, size.height); close()
}
