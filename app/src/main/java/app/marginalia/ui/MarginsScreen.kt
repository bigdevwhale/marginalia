package app.marginalia.ui

import app.marginalia.ui.kit.Glyph
import app.marginalia.ui.kit.GlyphButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marginalia.domain.Drolleries
import app.marginalia.domain.World
import app.marginalia.domain.date
import app.marginalia.domain.tr
import app.marginalia.ui.kit.Faded
import app.marginalia.ui.kit.Gap
import app.marginalia.ui.kit.Ink
import app.marginalia.ui.kit.Link
import app.marginalia.ui.kit.Pic
import app.marginalia.ui.kit.Ribbon
import app.marginalia.ui.kit.Rubric
import app.marginalia.ui.kit.Rule
import app.marginalia.ui.kit.Type
import app.marginalia.ui.kit.noRipple
import app.marginalia.share.Card

/**
 * The margins of the book: the drolleries met on the way. The ones still out there are pale shapes,
 * with the kind of walk that calls them out.
 */
@Composable
fun MarginsScreen(w: World) {
    val road = Drolleries.ALL.filter { it.story }
    val walks = Drolleries.ALL.filter { !it.story }
    LazyVerticalGrid(GridCells.Fixed(4), Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 30.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item(span = { GridItemSpan(4) }) {
            Column(Modifier.padding(horizontal = 6.dp)) {
                Gap(18.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Rubric(tr("Поля · ${w.found.size} из ${Drolleries.ALL.size}", "Margins · ${w.found.size} of ${Drolleries.ALL.size}"))
                        Text(tr("Дролери", "Drolleries"), style = Type.title)
                    }
                    GlyphButton(Glyph.SHARE) { Ui.postcard = Card.Kind.MARGINS }
                }
                Gap(10.dp)
                Rubric(tr("По дороге", "Along the road"))
            }
        }
        items(road, key = { it.id }) { Cell(w, it.id) }
        item(span = { GridItemSpan(4) }) {
            Column(Modifier.padding(horizontal = 6.dp)) {
                Gap(14.dp)
                Rubric(tr("За особые прогулки", "For special walks"))
            }
        }
        items(walks, key = { it.id }) { Cell(w, it.id) }
        item(span = { GridItemSpan(4) }) { Gap(30.dp) }
    }
}

@Composable
private fun Cell(w: World, id: String) {
    val d = Drolleries.of(id)
    val got = id in w.found
    Box(Modifier.aspectRatio(0.9f).noRipple { Ui.drollery = id }, contentAlignment = Alignment.Center) {
        Pic(d.pic, Modifier.fillMaxSize().padding(4.dp), filter = if (got) null else Faded)
    }
}

@Composable
fun DrollerySheet(w: World, id: String) {
    val d = Drolleries.of(id)
    val day = w.found[id]
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).noRipple { Ui.drollery = null }, contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().background(Ink.paper, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                .border(1.dp, Ink.paperEdge, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).noRipple { }
                .navigationBarsPadding().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Pic(d.pic, Modifier.size(200.dp), filter = if (day != null) null else Faded)
            Gap(8.dp)
            Text(if (day != null) d.name else "???", style = Type.title.copy(fontSize = 26.sp, textAlign = TextAlign.Center))
            Gap(6.dp)
            Text(d.hint, style = Type.body.copy(textAlign = TextAlign.Center))
            Text(if (day != null) tr("Найдено ${date(day)}.", "Found on ${date(day)}.") else tr("Пока не попадалось.", "Not met yet."),
                style = Type.small, modifier = Modifier.padding(top = 4.dp))
            Gap(14.dp)
            Ribbon(tr("Закрыть", "Close"), color = Ink.lapis) { Ui.drollery = null }
        }
    }
}
