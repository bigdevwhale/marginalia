package app.marginalia.ui

import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import app.marginalia.ui.kit.TopBar
import app.marginalia.ui.kit.Leaf
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.marginalia.BuildConfig
import app.marginalia.app
import app.marginalia.currentLanguage
import app.marginalia.data.Store
import app.marginalia.domain.Engine
import app.marginalia.domain.World
import app.marginalia.domain.num
import app.marginalia.domain.tr
import app.marginalia.setLanguage
import app.marginalia.ui.kit.Gap
import app.marginalia.ui.kit.Ink
import app.marginalia.ui.kit.Link
import app.marginalia.ui.kit.PageBackground
import app.marginalia.ui.kit.Ribbon
import app.marginalia.ui.kit.Rubric
import app.marginalia.ui.kit.Rule
import app.marginalia.ui.kit.Type
import app.marginalia.ui.kit.noRipple
import app.marginalia.work.HealthSteps
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SettingsScreen(store: Store, w: World) {
    val ctx = LocalContext.current
    val app = ctx.app
    val scope = rememberCoroutineScope()
    val s = w.settings
    var refresh by remember { mutableIntStateOf(0) }
    var hcAllowed by remember { mutableStateOf(false) }
    LaunchedEffect(refresh) { hcAllowed = runCatching { app.health.allowed() }.getOrDefault(false) }

    val motion = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val notes = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val hc = rememberLauncherForActivityResult(HealthSteps.requestContract()) { granted ->
        if (HealthSteps.READ in granted) {
            // Health Connect counts from the start of the journey, never before it
            store.settings { it.copy(healthFrom = maxOf(w.start, LocalDate.now().minusDays(6).toEpochDay())) }
            scope.launch { runCatching { app.sync() } }
        }
        refresh++
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val ok = runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(store.export().toByteArray()) } }.isSuccess
        Toast.makeText(ctx, if (ok) tr("Путь сохранён", "The road is saved") else tr("Не получилось сохранить", "Couldn't save"), Toast.LENGTH_SHORT).show()
    }
    val load = rememberRestore(store)

    PageBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            TopBar(tr("Настройки", "Settings"), { Ui.settings = false })
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 34.dp)) {
                Section(tr("Шаги", "Steps"))
                Leaf {
                    Column {
                        val sensorOk = app.sensor.allowed.also { refresh }
                        Item(tr("Шагомер телефона", "Phone step counter"),
                            when {
                                !app.sensor.present -> tr("в телефоне его нет", "this phone has none")
                                sensorOk -> tr("считает", "counting")
                                else -> tr("нет разрешения", "no permission")
                            }) {
                            if (app.sensor.present && !sensorOk && Build.VERSION.SDK_INT >= 29) Ribbon(tr("Разрешить", "Allow")) { motion.launch(Manifest.permission.ACTIVITY_RECOGNITION) }
                        }
                        Divider()
                        val hcOn = hcAllowed && s.healthFrom >= 0
                        Item("Health Connect",
                            when {
                                hcOn -> tr("часы и браслеты подключены", "watches and bands count")
                                app.health.available -> tr("для часов и браслетов", "for watches and bands")
                                app.health.installable -> tr("нужно обновить", "needs an update")
                                else -> tr("недоступен", "not available")
                            }) {
                            when {
                                hcOn -> Ribbon(tr("Отключить", "Turn off"), color = Ink.inkSoft) { store.settings { it.copy(healthFrom = -1) } }
                                app.health.available -> Ribbon(tr("Подключить", "Connect")) { hc.launch(app.health.permissions()) }
                                app.health.installable -> Ribbon(tr("Обновить", "Update")) { runCatching { ctx.startActivity(app.health.storeIntent()) } }
                            }
                        }
                        Divider()
                        Toggle(tr("Считать в фоне", "Count in the background"), tr("тихое уведомление, пока приложение закрыто", "a quiet notification while closed"), s.background) { v ->
                            store.settings { it.copy(background = v) }
                        }
                        Divider()
                        // the daily lesson by hand (#5): it follows the week by itself unless a number is picked
                        val q = Engine.quota(w, LocalDate.now().toEpochDay())
                        Item(tr("Урок на день", "The daily lesson"),
                            if (s.fixedQuota > 0) tr("всегда ${num(s.fixedQuota)} шагов", "always ${num(s.fixedQuota)} steps")
                            else tr("подстраивается под прошлую неделю, сегодня ${num(q)}", "follows the week before, ${num(q)} today"))
                        Gap(8.dp)
                        val quotas = listOf(0, 5000, 8000, 12000, 15000)
                        Choice(quotas.map { if (it == 0) tr("Сам", "Auto") else num(it) }, quotas.indexOf(s.fixedQuota).coerceAtLeast(0)) { i -> store.setQuota(quotas[i]) }
                    }
                }
                Link(tr("шаги теряются? отключи экономию батареи", "steps lost? lift battery limits")) {
                    runCatching { ctx.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) }
                }

                Section(tr("Книга", "The book"))
                Leaf {
                    Column {
                        Text(tr("Кто бежит", "Who runs"), style = Type.body.copy(fontSize = 17.sp))
                        Gap(6.dp)
                        Choice(listOf(tr("Беглец", "He"), tr("Беглянка", "She")), if (s.female) 1 else 0) { i -> store.settings { it.copy(female = i == 1) } }
                        Gap(12.dp)
                        Text(tr("Язык", "Language"), style = Type.body.copy(fontSize = 17.sp))
                        Gap(6.dp)
                        val tags = listOf("", "ru", "en")
                        Choice(listOf(tr("Системный", "System"), "Русский", "English"), tags.indexOf(currentLanguage()).coerceAtLeast(0)) { i -> setLanguage(tags[i]) }
                        Divider()
                        Toggle(tr("Новые страницы", "New pages"), tr("уведомление о новой странице", "a note when a page opens"), s.notify) { v ->
                            store.settings { it.copy(notify = v) }
                            if (v && Build.VERSION.SDK_INT >= 33) notes.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                Section(tr("Резервная копия", "Backup"))
                Text(tr("Весь путь – один файл. Сохрани его перед сменой телефона.", "The whole road is one file. Save it before changing phones."), style = Type.small)
                Gap(8.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Ribbon(tr("Сохранить", "Save"), Modifier.weight(1f), color = Ink.lapis) { save.launch("marginalia-${LocalDate.now()}.json") }
                    Ribbon(tr("Восстановить", "Restore"), Modifier.weight(1f), color = Ink.verdigris) { load() }
                }

                Section("StillCraft")
                Leaf {
                    Column {
                        val go = { url: String -> runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }; Unit }
                        Line(tr("Сообщить об ошибке", "Report a bug")) { go(Community.BUG) }
                        Divider()
                        Line(tr("Предложить идею", "Suggest an idea")) { go(Community.IDEA) }
                        Divider()
                        Line(tr("Следить за обновлениями", "Follow updates")) { go(Community.FOLLOW) }
                        Divider()
                        Line(tr("Чат StillCraft в Telegram", "StillCraft chat on Telegram")) { go(Community.CHAT) }
                        Divider()
                        Line(tr("Поддержать «Хождение по мукам»", "Support Marginalia")) { go(Community.SUPPORT) }
                    }
                }
                Gap(14.dp)
                Text(tr("Шаги не покидают телефон. Ни рекламы, ни регистрации.", "Steps never leave the phone. No ads, no accounts."), style = Type.small)
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Link(tr("конфиденциальность", "privacy")) {
                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/bigdevwhale/marginalia/blob/main/PRIVACY.md"))) }
                    }
                    Link(tr("исходный код", "source code")) {
                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/bigdevwhale/marginalia"))) }
                    }
                }
                Text("v${BuildConfig.VERSION_NAME}", style = Type.small.copy(color = Ink.inkFaint))
                if (BuildConfig.DEBUG || BuildConfig.DEMO) {
                    Gap(10.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Ribbon("+1000", color = Ink.inkSoft) { store.addSteps(1000) }
                        Ribbon("+10000", color = Ink.inkSoft) { store.addSteps(10000) }
                    }
                }
                Gap(40.dp)
            }
        }
    }
}

/** The StillCraft bot: deep links file a bug or an idea for this app, or follow its releases. */
object Community {
    private const val BOT = "https://t.me/ArcaneWhisperBot?start="
    const val SLUG = "marginalia"
    const val BUG = "${BOT}bug_$SLUG"
    const val IDEA = "${BOT}wish_$SLUG"
    const val FOLLOW = "${BOT}f_$SLUG"
    const val CHAT = "https://t.me/+Q4gFEDk8O842OGVi"
    const val SUPPORT = "https://bigdevwhale.github.io/stillcraft/support/"
}

/** A tappable line that opens a link. */
@Composable
private fun Line(title: String, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().noRipple(open).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = Type.body.copy(fontSize = 17.sp), modifier = Modifier.weight(1f))
        Text("›", style = Type.body.copy(fontSize = 20.sp, color = Ink.inkSoft))
    }
}

@Composable
private fun Section(title: String) {
    Gap(20.dp)
    Rubric(title)
    Gap(8.dp)
}

@Composable
private fun Divider() = Box(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(1.dp).background(Ink.paperEdge))

/** A line of settings: a name, its state under it, and an action at the end. */
@Composable
private fun Item(title: String, sub: String, action: @Composable () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = Type.body.copy(fontSize = 17.sp))
            Text(sub, style = Type.small.copy(fontSize = 14.sp))
        }
        action()
    }
}

/** A setting turned on or off: a small switch in cinnabar. */
@Composable
private fun Toggle(title: String, sub: String, on: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().noRipple { set(!on) }, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = Type.body.copy(fontSize = 17.sp))
            Text(sub, style = Type.small.copy(fontSize = 14.sp))
        }
        Box(
            Modifier.size(width = 46.dp, height = 26.dp).background(if (on) Ink.cinnabar else Ink.paperEdge, RoundedCornerShape(13.dp)).padding(3.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.size(20.dp).background(Ink.paper, CircleShape)) }
    }
}

/** A row of mutually exclusive options, the chosen one inked in. */
@Composable
private fun Choice(options: List<String>, selected: Int, pick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().border(1.dp, Ink.paperEdge, RoundedCornerShape(4.dp))) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.weight(1f).background(if (on) Ink.cinnabar else Color.Transparent, RoundedCornerShape(3.dp)).noRipple { pick(i) }.padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = Type.small.copy(fontSize = 14.sp, color = if (on) Ink.paper else Ink.ink)) }
        }
    }
}

/** Picks a saved road file and walks on from it; from the settings, and from the welcome on a new phone. */
@Composable
fun rememberRestore(store: Store): () -> Unit {
    val ctx = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val text = runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull()
        val ok = text != null && store.import(text)
        Toast.makeText(ctx, if (ok) tr("Путь восстановлен", "The road is restored") else tr("Это не файл пути", "That's not a road file"), Toast.LENGTH_SHORT).show()
    }
    return { pick.launch(arrayOf("application/json", "text/plain", "*/*")) }
}
