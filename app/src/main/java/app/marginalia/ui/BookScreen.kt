package app.marginalia.ui

import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import app.marginalia.ui.kit.TopBar
import app.marginalia.ui.kit.Leaf
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marginalia.data.Store
import app.marginalia.domain.Page
import app.marginalia.domain.Path
import app.marginalia.domain.Progress
import app.marginalia.domain.World
import app.marginalia.domain.tr
import app.marginalia.ui.kit.Gap
import app.marginalia.ui.kit.Initialled
import app.marginalia.ui.kit.Ink
import app.marginalia.ui.kit.Link
import app.marginalia.ui.kit.Miniature
import app.marginalia.ui.kit.PageBackground
import app.marginalia.ui.kit.Pic
import app.marginalia.ui.kit.Rubric
import app.marginalia.ui.kit.Rule
import app.marginalia.ui.kit.Type
import app.marginalia.ui.kit.noRipple

/**
 * The book of the journey: a card per chapter (stage), newest first. The current chapter and any with unread pages
 * are open; the rest fold to a line and open on a tap. Pages are listed by title only.
 */
@Composable
fun BookScreen(w: World, p: Progress, pages: List<Page>) {
    val chapters = pages.withIndex().groupBy { it.value.stage }.entries.sortedByDescending { it.key }
    val open = remember { mutableStateMapOf<Int, Boolean>() }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 34.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Gap(18.dp)
            Rubric(tr("Книга", "The Book"))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(tr("Книга пути", "The Road Book"), style = Type.title, modifier = Modifier.weight(1f))
                Text(tr("${pages.size} стр.", "${pages.size} pp."), style = Type.small, modifier = Modifier.padding(bottom = 4.dp))
            }
            Gap(4.dp)
        }
        for ((stage, list) in chapters) {
            item(key = "s$stage") {
                val s = Path.STAGES[stage]
                val unread = list.count { it.index >= w.seen }
                val expanded = open[stage] ?: (stage == p.stage || unread > 0)
                Leaf(Modifier.noRipple { open[stage] = !expanded }) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Pic("st_${s.id}", Modifier.size(width = 60.dp, height = 40.dp).clip(RoundedCornerShape(2.dp)), ContentScale.Crop)
                            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                                Rubric(Path.ordinal(stage))
                                Text(s.name, style = Type.head.copy(fontSize = 18.sp))
                            }
                            if (unread > 0) Box(Modifier.size(22.dp).background(Ink.cinnabar, CircleShape), contentAlignment = Alignment.Center) {
                                Text("$unread", style = Type.small.copy(fontSize = 12.sp, lineHeight = 12.sp, color = Ink.paper))
                            } else Text(if (expanded) "–" else "+", style = Type.head.copy(color = Ink.inkSoft))
                        }
                        if (expanded) {
                            Gap(6.dp)
                            for ((i, page) in list.sortedBy { it.index }) {
                                val fresh = i >= w.seen
                                Row(Modifier.fillMaxWidth().noRipple { Ui.reading = i }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        when (page.kind) { Page.Kind.GATE -> "☩"; Page.Kind.PASS -> "→"; else -> "·" },
                                        style = Type.body.copy(color = Ink.cinnabar), modifier = Modifier.width(22.dp),
                                    )
                                    Text(page.title, style = Type.body.copy(fontSize = 17.sp, color = if (fresh) Ink.ink else Ink.inkSoft), modifier = Modifier.weight(1f))
                                    if (fresh) Box(Modifier.size(7.dp).background(Ink.cinnabar, CircleShape))
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            if (p.stage < Path.STAGES.size) Text(
                tr("Следующие страницы откроются в пути.", "Feet write the pages further on."),
                style = Type.italic, modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 30.dp), textAlign = TextAlign.Center,
            )
        }
    }
}

/** One page at a time, turned sideways; every page looked at counts as read. */
@Composable
fun Reader(store: Store, pages: List<Page>) {
    val start = Ui.reading.coerceIn(0, pages.lastIndex)
    val state = rememberPagerState(initialPage = start) { pages.size }
    LaunchedEffect(state) { snapshotFlow { state.currentPage }.collect { store.seen(it + 1) } }
    PageBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            TopBar(Path.ordinal(pages[state.currentPage].stage), { Ui.reading = -1 }) {
                Text("${state.currentPage + 1} / ${pages.size}", style = Type.small)
            }
            HorizontalPager(state, Modifier.weight(1f), beyondViewportPageCount = 1) { i ->
                val page = pages[i]
                val s = Path.STAGES[page.stage]
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 34.dp)) {
                    Gap(4.dp)
                    when (page.kind) {
                        Page.Kind.SCENE -> if (page.n == 0) Miniature("st_${s.id}", Modifier.fillMaxWidth())
                        Page.Kind.GATE -> if (s.guardianPic >= 0) Pic("g_${s.guardianPic}", Modifier.fillMaxWidth().padding(vertical = 6.dp).size(170.dp))
                        Page.Kind.PASS -> Unit
                    }
                    Gap(12.dp)
                    Text(page.title, style = Type.title.copy(fontSize = 26.sp, lineHeight = 30.sp))
                    Gap(12.dp)
                    Initialled(page.text, style = Type.body.copy(fontSize = 19.sp, lineHeight = 28.sp))
                    Gap(24.dp)
                    if (i == pages.lastIndex) {
                        Text(tr("Продолжение следует.", "To be continued on the road."), style = Type.italic.copy(textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())
                    }
                    Gap(30.dp)
                }
            }
            // the page's place in its chapter, as a row of dots
            val here = pages[state.currentPage].stage
            val inChapter = pages.indices.filter { pages[it].stage == here }
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center) {
                for (k in inChapter) Box(Modifier.padding(3.dp).size(6.dp).background(if (k == state.currentPage) Ink.cinnabar else Ink.paperEdge, CircleShape))
            }
        }
    }
}
