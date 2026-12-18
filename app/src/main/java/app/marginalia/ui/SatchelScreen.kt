package app.marginalia.ui

import app.marginalia.domain.Drolleries
import app.marginalia.domain.Path
import app.marginalia.domain.plural
import app.marginalia.domain.Lang
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import app.marginalia.ui.kit.noRipple
import app.marginalia.ui.kit.Glyph
import app.marginalia.ui.kit.GlyphButton
import app.marginalia.ui.kit.Stat
import app.marginalia.ui.kit.Leaf
import app.marginalia.domain.wantedPic
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marginalia.data.Store
import app.marginalia.domain.Chronicle
import app.marginalia.domain.Engine
import app.marginalia.domain.Part
import app.marginalia.domain.Progress
import app.marginalia.domain.World
import app.marginalia.domain.branches
import app.marginalia.domain.num
import app.marginalia.domain.tr
import app.marginalia.share.Card
import app.marginalia.ui.kit.Gap
import app.marginalia.ui.kit.Ink
import app.marginalia.ui.kit.Ledger
import app.marginalia.ui.kit.Link
import app.marginalia.ui.kit.Pic
import app.marginalia.ui.kit.Ribbon
import app.marginalia.ui.kit.Rubric
import app.marginalia.ui.kit.Rule
import app.marginalia.ui.kit.Type

/** What the runaway carries: three counts, the indulgence, the wanted poster, the P on the brow, postcards and the chronicle. */
@Composable
fun SatchelScreen(store: Store, w: World, p: Progress, today: Long) {
    var all by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 34.dp)) {
        Gap(18.dp)
        Rubric(tr("Котомка", "The Satchel"))
        Text(tr("Что с собой", "What {he|she} carries"), style = Type.title)
        Gap(14.dp)

        val purse = Engine.purse(w, today)
        val streak = Engine.streak(w, today)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat("it_branch", num(purse), if (Lang.ru) plural(purse, "ветка", "ветки", "веток") else "branches", Modifier.weight(1f))
            Stat("it_leaf", num(streak), tr(plural(streak, "урок", "урока", "уроков") + " подряд", "in a row"), Modifier.weight(1f))
            Stat("it_indulgence", "${w.indulgences}/${Engine.MAX_INDULGENCES}", tr("индульгенции", "indulgences"), Modifier.weight(1f))
        }
        if (w.indulgences < Engine.MAX_INDULGENCES) {
            Gap(10.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Индульгенция прощает пропущенный день.", "An indulgence forgives a missed day."), style = Type.small, modifier = Modifier.weight(1f).padding(end = 10.dp))
                Ribbon(tr("Купить · ${Engine.INDULGENCE}", "Buy · ${Engine.INDULGENCE}"), enabled = purse >= Engine.INDULGENCE) { store.buyIndulgence() }
            }
        }

        Gap(20.dp)
        val heaven = p.part == Part.HEAVEN || p.done
        val level = Engine.posterLevel(p)
        Leaf {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Rubric(if (heaven) tr("{Лучший работник|Лучшая работница} месяца", "Employee of the Month") else tr("Разыскивается", "Wanted"), Modifier.weight(1f))
                    GlyphButton(Glyph.SHARE) { Ui.postcard = Card.Kind.WANTED }
                }
                Pic(wantedPic(level), Modifier.size(width = 170.dp, height = 190.dp))
                Gap(6.dp)
                Text(Card.posterLine(p), style = Type.small.copy(color = Ink.ink, textAlign = TextAlign.Center))
                Text(
                    when (level) {
                        0 -> tr("Художник {беглеца|беглянку} не видел.", "The artist never saw {him|her}.")
                        1 -> tr("Уже что-то похожее.", "Something like {him|her} already.")
                        2 -> tr("Почти {он|она}.", "Almost {him|her}.")
                        else -> tr("{Он|Она}, один в один.", "{Him|Her}, to the life.")
                    },
                    style = Type.italic.copy(fontSize = 14.sp, textAlign = TextAlign.Center), modifier = Modifier.padding(top = 2.dp),
                )
                // when the next, better portrait comes: after the 3rd, 6th and 9th circle (#6)
                if (!heaven && level < 3) Text(
                    tr("Портрет станет похожее после ${listOf(3, 6, 9)[level]}-го круга.", "The portrait gets better after circle ${listOf(3, 6, 9)[level]}."),
                    style = Type.small.copy(color = Ink.inkSoft, textAlign = TextAlign.Center), modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        val left = Engine.pLeft(p)
        if (left >= 0) {
            Gap(20.dp)
            Rubric(tr("Семь P на лбу", "Seven P on {his|her} brow"))
            Gap(6.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until 7) {
                    Text("P", style = Type.title.copy(fontSize = 24.sp, color = if (i < left) Ink.cinnabar else Ink.paperEdge))
                }
                Text(if (left == 0) tr("лоб чист", "brow clean") else tr("каждый уступ стирает одну", "a terrace erases one"), style = Type.small, modifier = Modifier.padding(start = 8.dp))
            }
        }

        Gap(20.dp)
        Rubric(tr("Открытки", "Postcards"))
        Gap(8.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Postcard("st_${(p.current ?: Path.STAGES.last()).id}", tr("день", "day"), Modifier.weight(1f)) { Ui.postcard = Card.Kind.DAY }
            Postcard(wantedPic(level), tr("розыск", "wanted"), Modifier.weight(1f)) { Ui.postcard = Card.Kind.WANTED }
            if (p.passed.any { Path.STAGES[it.key].hasGate }) Postcard("it_seal", tr("грамота", "charter"), Modifier.weight(1f)) { Ui.postcard = Card.Kind.CHARTER }
            Postcard(w.found.maxByOrNull { it.value }?.key?.let { Drolleries.of(it).pic } ?: "dr_0", tr("поля", "margins"), Modifier.weight(1f)) { Ui.postcard = Card.Kind.MARGINS }
        }

        Gap(20.dp)
        Rubric(tr("Летопись", "Chronicle"))
        Gap(4.dp)
        val lines = Chronicle.lines(w, p, today)
        for (line in if (all) lines else lines.take(5)) {
            Row(Modifier.padding(vertical = 4.dp)) {
                Box(Modifier.padding(top = 8.dp, end = 10.dp).size(5.dp).background(Ink.cinnabar, RoundedCornerShape(3.dp)))
                Text(line, style = Type.small.copy(color = Ink.ink))
            }
        }
        if (lines.size > 5) Link(if (all) tr("свернуть", "less") else tr("вся летопись", "the whole chronicle")) { all = !all }
        Gap(30.dp)
    }
}

/** A postcard to make: its picture on a small leaf and a word under it. */
@Composable
private fun Postcard(pic: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.noRipple(onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.8f).background(Ink.paperDeep.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                .border(1.dp, Ink.paperEdge, RoundedCornerShape(3.dp)).padding(6.dp),
            contentAlignment = Alignment.Center,
        ) { Pic(pic, Modifier.fillMaxSize(), ContentScale.Fit) }
        Text(label, style = Type.small.copy(fontSize = 13.sp), modifier = Modifier.padding(top = 3.dp))
    }
}
