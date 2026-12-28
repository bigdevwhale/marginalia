package app.marginalia.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marginalia.data.Store
import app.marginalia.domain.Hero
import app.marginalia.domain.heroPic
import app.marginalia.domain.num
import app.marginalia.domain.tr
import app.marginalia.ui.kit.Gap
import app.marginalia.ui.kit.Ink
import app.marginalia.ui.kit.Leaf
import app.marginalia.ui.kit.Link
import app.marginalia.ui.kit.Miniature
import app.marginalia.ui.kit.Pic
import app.marginalia.ui.kit.Ribbon
import app.marginalia.ui.kit.Rubric
import app.marginalia.ui.kit.Type
import app.marginalia.ui.kit.noRipple

/** Five short steps before the road: the tale, who runs, what for, how much the person walks, and the step counter. */
private const val LAST = 4

@Composable
fun Welcome(store: Store) {
    var page by remember { mutableIntStateOf(0) }
    var usual by remember { mutableIntStateOf(8000) }
    var female by remember { mutableStateOf(store.now().settings.female) }
    var crime by remember { mutableStateOf(store.now().settings.crime) }
    Hero.female = female
    fun begin() { store.begin((usual * 0.9 / 500).toInt() * 500, female, crime); Ui.welcome = false }
    val restore = rememberRestore(store)
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { begin() }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 34.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { if (page > 0) Link(tr("назад", "back")) { page-- } }
            for (i in 0..LAST) Box(Modifier.padding(3.dp).size(7.dp).background(if (i == page) Ink.cinnabar else Ink.paperEdge, RoundedCornerShape(4.dp)))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Gap(16.dp)
            when (page) {
                0 -> {
                    Rubric(tr("Хождение по мукам", "Marginalia"))
                    Text(tr("Из ада бегут вниз", "Out of hell, you run down"), style = Type.title)
                    Gap(16.dp)
                    if (store.lost) {
                        Leaf(edge = Ink.cinnabar) {
                            Text(tr("Записи о прежнем пути повреждены, прочесть их не удалось. Если есть сохранённый файл пути, дорогу можно продолжить с него.",
                                "The record of your road is damaged and can't be read. If you saved a road file, you can walk on from it."), style = Type.small)
                        }
                        Gap(12.dp)
                    }
                    Miniature("st_h0", Modifier.fillMaxWidth())
                    Gap(16.dp)
                    Text(tr("В аду за каждый день платят веткой. И так вечно. Бегут отсюда не наверх, к воротам, а вниз, через самое дно.",
                        "Hell pays a branch a day. Forever. People run from here – not up to the gates, but down, through the very bottom."), style = Type.body)
                    Gap(10.dp)
                    Text(tr("Твои шаги ведут {беглеца|беглянку}. Если ходить по 15 000 шагов в день, путь займёт около полугода.",
                        "Your steps lead the runaway. About half a year at 15,000 steps a day."), style = Type.italic)
                    Gap(10.dp)
                    Link(tr("продолжить с сохранённого файла", "walk on from a saved file")) { restore() }
                }
                1 -> {
                    Rubric(tr("Герой", "The hero"))
                    Text(tr("Кто бежит?", "Who runs?"), style = Type.title)
                    Gap(20.dp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (f in listOf(false, true)) {
                            val on = female == f
                            Column(
                                Modifier.weight(1f).border(if (on) 2.dp else 1.dp, if (on) Ink.cinnabar else Ink.paperEdge, RoundedCornerShape(4.dp))
                                    .background(if (on) Ink.paperDeep else Color.Transparent, RoundedCornerShape(4.dp))
                                    .noRipple { female = f }.padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Pic(if (f) "heroine_0" else "hero_0", Modifier.size(96.dp, 150.dp))
                                Gap(8.dp)
                                Text(if (f) tr("Беглянка", "She") else tr("Беглец", "He"), style = Type.head.copy(color = if (on) Ink.cinnabar else Ink.ink))
                            }
                        }
                    }
                    Gap(12.dp)
                    Text(tr("Потом это можно поменять в настройках.", "You can change it later in settings."), style = Type.small)
                }
                2 -> {
                    Rubric(tr("Дело", "The case file"))
                    Text(tr("За что тебя в ад?", "What were you sent down for?"), style = Type.title)
                    Gap(10.dp)
                    Text(tr("В деле всё перепутают, но одна строка в нём будет правдой. В самом конце её прочтут вслух.",
                        "They'll muddle up the whole file. But one line in it is true, and at the very end it will be read out loud."), style = Type.small)
                    Gap(14.dp)
                    val options = store.story.crimes.drop(1).map { it.id to it.line.text.replaceFirstChar { c -> c.uppercase() } } +
                        ("" to tr("Не помню", "I don't remember"))
                    for ((id, label) in options) {
                        val on = crime == id
                        Box(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                .border(if (on) 2.dp else 1.dp, if (on) Ink.cinnabar else Ink.paperEdge, RoundedCornerShape(4.dp))
                                .background(if (on) Ink.paperDeep else Color.Transparent, RoundedCornerShape(4.dp))
                                .noRipple { crime = id }.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) { Text(label, style = Type.body.copy(fontSize = 17.sp, color = if (on) Ink.cinnabar else Ink.ink, fontStyle = if (id.isEmpty()) FontStyle.Italic else FontStyle.Normal)) }
                    }
                }
                3 -> {
                    Rubric(tr("Урок на день", "The daily lesson"))
                    Text(tr("Сколько шагов ты обычно проходишь?", "How much do you usually walk?"), style = Type.title)
                    Gap(10.dp)
                    Text(tr("За каждый выполненный урок дают ветку. Потом урок сам подстроится под тебя.",
                        "A lesson done pays a branch. Later the lesson follows you on its own."), style = Type.small)
                    Gap(16.dp)
                    val options = listOf(5000, 8000, 12000, 15000, 20000)
                    for (row in options.chunked(2)) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (n in row) {
                                val on = usual == n
                                Box(
                                    Modifier.weight(1f).border(if (on) 2.dp else 1.dp, if (on) Ink.cinnabar else Ink.paperEdge, RoundedCornerShape(4.dp))
                                        .background(if (on) Ink.paperDeep else Color.Transparent, RoundedCornerShape(4.dp))
                                        .noRipple { usual = n }.padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) { Text("≈ " + num(n), style = Type.head.copy(fontSize = 20.sp, color = if (on) Ink.cinnabar else Ink.ink)) }
                            }
                            if (row.size == 1) Box(Modifier.weight(1f))
                        }
                    }
                }
                else -> {
                    Rubric(tr("Шаги", "Steps"))
                    Text(tr("Счёт шагов", "Counting steps"), style = Type.title)
                    Gap(20.dp)
                    Pic(heroPic(0), Modifier.fillMaxWidth().size(120.dp))
                    Gap(16.dp)
                    Text(tr("Шаги считает сам телефон, даже когда приложение закрыто. Нужно разрешение на «физическую активность».",
                        "The phone counts the steps, even with the app closed. It needs the “physical activity” permission."), style = Type.body.copy(textAlign = TextAlign.Center))
                    Gap(10.dp)
                    Text(tr("Часы и браслеты можно подключить в настройках через Health Connect. Данные остаются в телефоне.",
                        "Watches and bands: in settings, via Health Connect. No data leaves the phone."), style = Type.small.copy(textAlign = TextAlign.Center))
                }
            }
        }
        Ribbon(if (page < LAST) tr("Дальше", "Next") else tr("Начать путь", "Begin the road"), Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            if (page < LAST) page++ else {
                val perms = buildList {
                    if (Build.VERSION.SDK_INT >= 29) add(Manifest.permission.ACTIVITY_RECOGNITION)
                    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (perms.isEmpty()) begin() else ask.launch(perms.toTypedArray())
            }
        }
    }
}
