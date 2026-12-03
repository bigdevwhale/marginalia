package app.marginalia.ui

import app.marginalia.ui.kit.TopBar
import app.marginalia.domain.heroPic
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marginalia.domain.Path
import app.marginalia.domain.Progress
import app.marginalia.domain.num
import app.marginalia.domain.tr
import app.marginalia.ui.kit.Gap
import app.marginalia.ui.kit.Ink
import app.marginalia.ui.kit.Link
import app.marginalia.ui.kit.PageBackground
import app.marginalia.ui.kit.Pic
import app.marginalia.ui.kit.Rubric
import app.marginalia.ui.kit.Type

/**
 * The whole road as a scroll: round medallions of every stage, swinging left and right along a dotted way,
 * gold where walked, the runaway beside the one he's on, the rest pale.
 */
@Composable
fun MapScreen(p: Progress) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = (p.stage).coerceIn(0, Path.STAGES.lastIndex))
    PageBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            TopBar(tr("Карта", "Map"), { Ui.map = false }) {
                Text("${p.walked * 100 / Path.TOTAL}%", style = Type.small)
            }
            LazyColumn(Modifier.weight(1f), state = list) {
                itemsIndexed(Path.STAGES) { i, s ->
                    val first = i == 0 || Path.STAGES[i - 1].part != s.part
                    if (first) {
                        Text(Path.partName(s.part), style = Type.title.copy(textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp))
                    }
                    val walked = i < p.stage
                    val here = i == p.stage
                    val left = i % 2 == 0
                    Box(Modifier.fillMaxWidth().height(150.dp)) {
                        // the way down to the next one
                        Canvas(Modifier.fillMaxSize()) {
                            val x1 = if (left) size.width * 0.3f else size.width * 0.7f
                            val x2 = if (left) size.width * 0.7f else size.width * 0.3f
                            if (i < Path.STAGES.lastIndex) drawLine(
                                if (walked) Ink.gold else Ink.inkFaint, Offset(x1, size.height * 0.5f), Offset(x2, size.height * 1.5f),
                                if (walked) 4f else 2f, pathEffect = if (walked) null else PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                            )
                        }
                        Row(
                            Modifier.fillMaxSize().padding(horizontal = 40.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!left) Box(Modifier.weight(1f))
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.alpha(if (walked || here) 1f else 0.45f)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Pic("st_${s.id}", Modifier.size(104.dp).clip(CircleShape).border(3.dp, if (walked) Ink.gold else if (here) Ink.cinnabar else Ink.paperEdge, CircleShape), ContentScale.Crop)
                                }
                                Text(Path.ordinal(i), style = Type.rubric.copy(fontSize = 11.sp), modifier = Modifier.padding(top = 3.dp))
                                Text(s.name, style = Type.small.copy(fontSize = 13.sp, color = Ink.ink, textAlign = TextAlign.Center))
                            }
                            if (here) Pic(heroPic(0), Modifier.padding(start = if (left) 10.dp else 0.dp, end = if (left) 0.dp else 10.dp).size(40.dp, 70.dp))
                            if (left) Box(Modifier.weight(1f))
                        }
                    }
                }
                item { Gap(40.dp); Rubric(tr("Конец дороги", "The end of the road"), Modifier.fillMaxWidth().padding(bottom = 40.dp).background(Ink.paper.copy(alpha = 0f))) }
            }
        }
    }
}
