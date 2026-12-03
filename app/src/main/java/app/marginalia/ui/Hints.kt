package app.marginalia.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marginalia.data.Store
import app.marginalia.domain.World
import app.marginalia.domain.tr
import app.marginalia.ui.kit.Ink
import app.marginalia.ui.kit.Link
import app.marginalia.ui.kit.Pic
import app.marginalia.ui.kit.Rubric
import app.marginalia.ui.kit.Still
import app.marginalia.ui.kit.Type

/** One short note per screen, shown the first time it is opened and never again once dismissed. */
object Hints {
    val ALL = listOf("path", "book", "margins", "satchel", "map", "read", "settings")

    /** Which screen is in front now, as a hint id. */
    fun current(): String = when {
        Ui.reading >= 0 -> "read"
        Ui.map -> "map"
        Ui.settings -> "settings"
        else -> when (Ui.tab) {
            Tab.PATH -> "path"
            Tab.BOOK -> "book"
            Tab.MARGINS -> "margins"
            Tab.SATCHEL -> "satchel"
        }
    }

    fun text(id: String): String = when (id) {
        "path" -> tr("Твои шаги ведут {беглеца|беглянку} вперёд. Выполни урок – получишь ветку. Страж пропустит, если пройдёшь испытание или дашь взятку.",
            "Your steps lead the runaway on. Do the day's lesson to earn a branch. A guardian lets you by for a trial passed or a bribe.")
        "book" -> tr("Каждые несколько тысяч шагов открывается новая страница. Красная точка – страница ещё не прочитана.",
            "Every few thousand steps a new page of the story opens. A red dot means unread.")
        "margins" -> tr("Дролери – чудища с полей старых рукописей. Одни сидят на полях глав, другие приходят за особые прогулки. Нажми на тень – узнаешь, за какую.",
            "Drolleries are the odd beasts of manuscript margins. Some sit in the margins of chapters, others come for special walks. Tap a shadow to see which.")
        "satchel" -> tr("Ветки можно отдать стражу как взятку или потратить на индульгенцию. Индульгенция сама прощает пропущенный день, и уроки подряд не прерываются.",
            "Branches pay guardians' bribes and indulgences. An indulgence forgives a missed day by itself, so the run goes on.")
        "map" -> tr("Весь путь: ад, чистилище и рай. Красным обведено место, где ты сейчас.",
            "The whole road: hell, purgatory and paradise. Where you are now is ringed in red.")
        "read" -> tr("Листай страницы пальцем влево и вправо.", "Swipe left and right to turn the pages.")
        "settings" -> tr("Если шаги теряются, отключи для приложения экономию батареи. Часы и браслеты подключаются через Health Connect.",
            "If steps go missing, lift the app's battery limits. Watches and bands connect through Health Connect.")
        else -> ""
    }
}

/** The note for the screen in front, at the bottom, above the bookmarks on the tab screens. */
@Composable
fun HintLayer(store: Store, w: World) {
    if (Still.on || !w.settings.onboarded) return
    val id = Hints.current()
    val show = id !in w.settings.hints
    val onTab = Ui.reading < 0 && !Ui.map && !Ui.settings
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = if (onTab) 66.dp else 12.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(show, enter = fadeIn() + slideInVertically { it / 3 }, exit = fadeOut()) {
            Row(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(4.dp))
                    .background(Ink.paper, RoundedCornerShape(4.dp))
                    .border(1.dp, Ink.cinnabar.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .padding(start = 8.dp, end = 14.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Pic("it_quill", Modifier.padding(top = 2.dp, end = 8.dp).size(36.dp))
                Column(Modifier.weight(1f)) {
                    Rubric(tr("Подсказка", "A note"))
                    Text(Hints.text(id), style = Type.small.copy(color = Ink.ink, fontSize = 15.sp, lineHeight = 20.sp), modifier = Modifier.padding(top = 2.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Link(tr("Понятно", "Got it")) { store.hintSeen(id) }
                    }
                }
            }
        }
    }
}
