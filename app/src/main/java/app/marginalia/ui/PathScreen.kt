package app.marginalia.ui

import app.marginalia.domain.Trial
import app.marginalia.ui.kit.Glyph
import app.marginalia.ui.kit.GlyphButton
import app.marginalia.ui.kit.InkBar
import app.marginalia.ui.kit.Leaf
import app.marginalia.domain.heroPic
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marginalia.data.Store
import app.marginalia.domain.Drolleries
import app.marginalia.domain.Engine
import app.marginalia.domain.Page
import app.marginalia.domain.Part
import app.marginalia.domain.Path
import app.marginalia.domain.Progress
import app.marginalia.domain.World
import app.marginalia.domain.branches
import app.marginalia.domain.daysWord
import app.marginalia.domain.num
import app.marginalia.domain.tr
import app.marginalia.ui.kit.Gap
import app.marginalia.ui.kit.Ink
import app.marginalia.ui.kit.Link
import app.marginalia.ui.kit.Miniature
import app.marginalia.ui.kit.Pic
import app.marginalia.ui.kit.Ribbon
import app.marginalia.ui.kit.Rubric
import app.marginalia.ui.kit.Rule
import app.marginalia.ui.kit.Type
import app.marginalia.ui.kit.noRipple

@Composable
fun PathScreen(store: Store, w: World, p: Progress, pages: List<Page>, today: Long) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 34.dp)) {
        Gap(12.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            val s = p.current
            Rubric(if (s == null) tr("Дорога пройдена", "The road is walked") else Path.partName(s.part) + " · " + Path.ordinal(p.stage), Modifier.weight(1f))
            GlyphButton(Glyph.MAP) { Ui.map = true }
            Box(Modifier.width(8.dp))
            GlyphButton(Glyph.GEAR) { Ui.settings = true }
        }
        if (p.done) Finished(w, p) else Stage(p)
        Gap(16.dp)
        Today(w, today)
        if (p.atGate) { Gap(12.dp); Gate(store, w, p, today) }
        val fresh = pages.size > w.seen
        if (fresh) pages.getOrNull(w.seen)?.let { Gap(12.dp); Fresh(it, w.seen, pages.size - w.seen) }
        Gap(24.dp)
    }
}

@Composable
private fun Stage(p: Progress) {
    val s = p.current ?: return
    Text(s.name, style = Type.title, modifier = Modifier.padding(bottom = 8.dp))
    Miniature("st_${s.id}", Modifier.fillMaxWidth())
    Road(p)
    Text(
        Path.leftText(p),
        style = Type.small, modifier = Modifier.fillMaxWidth().padding(top = 2.dp), textAlign = TextAlign.End,
    )
}

/** The stretch of road under the miniature: a dotted way, the runaway on it, the guardian at the end. */
@Composable
private fun Road(p: Progress) {
    val s = p.current ?: return
    val share = (p.pos / s.length.toFloat()).coerceIn(0f, 1f)
    BoxWithConstraints(Modifier.fillMaxWidth().height(78.dp)) {
        val end = if (s.hasGate) 56.dp else 8.dp
        val usable = maxWidth - end - 40.dp
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height - 8.dp.toPx()
            drawLine(Ink.inkFaint, Offset(0f, y), Offset(size.width - end.toPx() + 10.dp.toPx(), y), 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            val x = 20.dp.toPx() + usable.toPx() * share
            drawLine(Ink.cinnabar, Offset(0f, y), Offset(x, y), 3f)
        }
        val pose = when {
            p.atGate -> 2
            s.part == Part.HELL && s.id == "h10" -> 4
            s.part == Part.HEAVEN -> 7
            else -> 0
        }
        Pic(heroPic(pose), Modifier.offset(x = usable * share).size(width = 40.dp, height = 70.dp))
        if (s.hasGate && s.guardianPic >= 0) {
            Pic("g_${s.guardianPic}", Modifier.align(Alignment.BottomEnd).size(56.dp, 70.dp), alpha = if (p.atGate) 1f else 0.75f)
        }
    }
}

/** Today: the steps, the lesson, the branch it pays; the purse and the run under it, both leading to the satchel. */
@Composable
private fun Today(w: World, today: Long) {
    val q = Engine.quota(w, today)
    val steps = w.steps(today)
    val done = steps >= q
    val leaf = steps >= 2 * q
    Leaf {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Rubric(tr("Сегодня", "Today"))
                    Text(num(steps), style = Type.big)
                    Text(tr("урок: ${num(q)}", "lesson: ${num(q)}"), style = Type.small)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Pic(if (leaf) "it_leaf" else "it_branch", Modifier.size(60.dp), alpha = if (done) 1f else 0.3f)
                    Text(
                        when {
                            leaf -> tr("с листочком", "in leaf")
                            done -> tr("ветка твоя", "branch earned")
                            else -> tr("осталось ${num(q - steps)}", "${num(q - steps)} to go")
                        },
                        style = Type.small.copy(fontSize = 13.sp, textAlign = TextAlign.Center),
                    )
                }
            }
            Gap(10.dp)
            InkBar(steps / (2f * q), color = if (leaf) Ink.verdigris else Ink.cinnabar, mark = 0.5f)
            Gap(10.dp)
            val streak = Engine.streak(w, today)
            Row(Modifier.fillMaxWidth().noRipple { Ui.tab = Tab.SATCHEL }, verticalAlignment = Alignment.CenterVertically) {
                Text(branches(Engine.purse(w, today)), style = Type.small.copy(color = Ink.ink), modifier = Modifier.weight(1f))
                if (streak >= 2) Text(tr("$streak ${daysWord(streak)} подряд", "$streak days in a row"), style = Type.small)
            }
        }
    }
}

/** The guardian on the way: who, what the trial asks, how far today is towards it, and the bribe. */
@Composable
private fun Gate(store: Store, w: World, p: Progress, today: Long) {
    val s = p.current ?: return
    Leaf(edge = Ink.cinnabar.copy(alpha = 0.6f)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (s.guardianPic >= 0) Pic("g_${s.guardianPic}", Modifier.size(64.dp))
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Rubric(tr("Страж не пускает", "The guardian bars the way"))
                    Text(s.guardian, style = Type.head)
                }
            }
            Gap(10.dp)
            Text(Path.trialText(s.trial, Engine.quota(w, today)), style = Type.body.copy(fontSize = 16.sp, lineHeight = 22.sp))
            Gap(8.dp)
            val (done, of) = Engine.trialState(w, s.trial, today)
            InkBar(if (of > 0) done / of.toFloat() else 0f)
            Text(
                if (s.trial is Trial.Streak) tr("$done из $of", "$done of $of") else "${num(done)} / ${num(of)}",
                style = Type.small.copy(fontSize = 13.sp), modifier = Modifier.fillMaxWidth().padding(top = 2.dp), textAlign = TextAlign.End,
            )
            if (s.bribe > 0) {
                Gap(8.dp)
                val purse = Engine.purse(w, today)
                Ribbon(tr("Дать взятку · ${branches(s.bribe)}", "Bribe · ${branches(s.bribe)}"), Modifier.fillMaxWidth(), enabled = purse >= s.bribe) { store.bribe(s.id) }
            }
        }
    }
}

/** The first unread page, one line and a tap away. */
@Composable
private fun Fresh(page: Page, index: Int, unread: Int) {
    Leaf(Modifier.noRipple { Ui.reading = index }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(Ink.cinnabar, RoundedCornerShape(4.dp)))
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Rubric(if (unread > 1) tr("Новых страниц: $unread", "$unread new pages") else tr("Новая страница", "A new page"))
                Text(page.title, style = Type.head.copy(fontSize = 18.sp))
            }
            Text("›", style = Type.title.copy(color = Ink.inkSoft))
        }
    }
}

@Composable
private fun Finished(w: World, p: Progress) {
    Text(tr("Золотая ветка", "The Golden Branch"), style = Type.title, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
    Miniature("st_s10", Modifier.fillMaxWidth())
    Gap(12.dp)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Pic("it_gold", Modifier.size(80.dp))
        Text(
            tr("{Беглец дошёл|Беглянка дошла}. Весь путь: ${num(p.walked)} шагов" + (p.finished?.let { ", ${(it - w.start + 1)} ${daysWord((it - w.start + 1).toInt())}" } ?: "") + ".",
                "The runaway made it. The whole road: ${num(p.walked)} steps" + (p.finished?.let { ", ${(it - w.start + 1)} days" } ?: "") + "."),
            style = Type.body, modifier = Modifier.padding(start = 12.dp),
        )
    }
}
