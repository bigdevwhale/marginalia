package app.marginalia.share

import app.marginalia.domain.wantedPic
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import app.marginalia.R
import app.marginalia.domain.Drolleries
import app.marginalia.domain.Engine
import app.marginalia.domain.Part
import app.marginalia.domain.Path
import app.marginalia.domain.Progress
import app.marginalia.domain.World
import app.marginalia.domain.branches
import app.marginalia.domain.date
import app.marginalia.domain.num
import app.marginalia.domain.stepsWord
import app.marginalia.domain.tr
import java.io.File

/**
 * Postcards, drawn straight onto a bitmap as a manuscript leaf: parchment, a double rule in cinnabar and lapis,
 * a miniature, a line in black letter and a few words, signed at the foot.
 */
object Card {
    enum class Kind { DAY, WANTED, CHARTER, MARGINS }

    private const val W = 1080
    private const val H = 1350
    private const val M = 70f

    private const val INK = 0xFF2B2118.toInt()
    private const val INK_SOFT = 0xFF5A4A38.toInt()
    private const val CINNABAR = 0xFFB0321E.toInt()
    private const val LAPIS = 0xFF24418A.toInt()
    private const val GOLD = 0xFFB8892E.toInt()

    /** The wanted poster's words: worse in the early circles, then in the purgatory a promise, in paradise a joke. */
    fun posterLine(p: Progress): String = when {
        p.done || p.part == Part.HEAVEN -> tr("За побег из ада и примерную ходьбу. {Награждён|Награждена} веткой.", "For escaping hell and exemplary walking. Rewarded with a branch.")
        p.part == Part.PURGATORY || p.part == Part.ANTE -> tr("{Беглый грешник|Беглая грешница}. {Замечен|Замечена} на горе. Ведёт себя подозрительно хорошо.", "Runaway sinner. Seen on the mountain. Behaving suspiciously well.")
        else -> when (Engine.posterLevel(p)) {
            0 -> tr("{Беглый грешник|Беглая грешница}. Особых примет нет. Награда – ${branches(3)}.", "Runaway sinner. No features known. Reward: ${branches(3)}.")
            1 -> tr("{Беглый грешник|Беглая грешница}. Ходит. Награда – ${branches(10)}.", "Runaway sinner. Walks. Reward: ${branches(10)}.")
            2 -> tr("{Беглый грешник|Беглая грешница}. Ходит быстро. Награда – ${branches(30)}.", "Runaway sinner. Walks fast. Reward: ${branches(30)}.")
            else -> tr("{Беглый грешник|Беглая грешница}. Особо {опасен|опасна}: ходит каждый день. Награда – ${branches(100)}.", "Runaway sinner. Most dangerous: walks every day. Reward: ${branches(100)}.")
        }
    }

    fun draw(ctx: Context, w: World, p: Progress, kind: Kind, today: Long): Bitmap = when (kind) {
        Kind.DAY -> day(ctx, w, p, today)
        Kind.WANTED -> wanted(ctx, p)
        Kind.CHARTER -> charter(ctx, p)
        Kind.MARGINS -> margins(ctx, w)
    }

    fun caption(w: World, p: Progress, kind: Kind, today: Long): String = when (kind) {
        Kind.DAY -> tr("Сегодня ${num(w.steps(today))} ${stepsWord(w.steps(today))}. Бегу из ада. Сейчас я тут: «${p.current?.ru ?: "рай"}».",
            "${num(w.steps(today))} ${stepsWord(w.steps(today))} today. Running from hell, now at “${p.current?.en ?: "paradise"}”.")
        Kind.WANTED -> tr("Меня разыскивают в аду.", "Hell wants me.")
        Kind.CHARTER -> tr("Ещё один страж позади.", "Another guardian behind me.")
        Kind.MARGINS -> tr("Мои дролери: ${w.found.size} из ${Drolleries.ALL.size}.", "My drolleries: ${w.found.size} of ${Drolleries.ALL.size}.")
    } + tr(" «Хождение по мукам»", " Marginalia")

    // ——— the leaves ———

    private fun day(ctx: Context, w: World, p: Progress, today: Long): Bitmap = leaf(ctx) { cv ->
        val s = p.current ?: Path.STAGES.last()
        var y = M + 70
        y = text(cv, Path.partName(s.part).uppercase(), font(ctx, R.font.old_standard_bold), 30f, CINNABAR, y, spacing = 0.18f)
        y = text(cv, s.name, font(ctx, R.font.ruslan_display), 66f, INK, y + 8)
        y = picture(ctx, cv, "st_${s.id}", y + 26, 620f, frame = true)
        val steps = w.steps(today)
        y = text(cv, num(steps), font(ctx, R.font.ruslan_display), 120f, if (Engine.met(w, today)) CINNABAR else INK, y + 26)
        y = text(cv, tr("шагов за ${date(today)} · урок ${num(Engine.quota(w, today))}", "steps on ${date(today)} · lesson ${num(Engine.quota(w, today))}"),
            font(ctx, R.font.old_standard_italic), 34f, INK_SOFT, y)
        text(cv, tr("Пройдено ${num(p.walked)} из ${num(Path.TOTAL)}", "${num(p.walked)} of ${num(Path.TOTAL)} walked"),
            font(ctx, R.font.old_standard_regular), 32f, INK_SOFT, y + 16)
    }

    private fun wanted(ctx: Context, p: Progress): Bitmap = leaf(ctx) { cv ->
        val heaven = p.done || p.part == Part.HEAVEN
        var y = M + 60
        y = text(cv, if (heaven) tr("{Лучший работник|Лучшая работница} месяца", "Employee of the Month") else tr("Разыскивается", "Wanted"),
            font(ctx, R.font.ruslan_display), 86f, CINNABAR, y)
        y = picture(ctx, cv, wantedPic(Engine.posterLevel(p)), y + 30, 760f)
        text(cv, posterLine(p), font(ctx, R.font.old_standard_italic), 40f, INK, y + 30)
    }

    private fun charter(ctx: Context, p: Progress): Bitmap = leaf(ctx) { cv ->
        val (i, pass) = p.passed.entries.maxByOrNull { it.value.day }?.toPair() ?: return@leaf
        val s = Path.STAGES[i]
        var y = M + 60
        y = text(cv, tr("Грамота", "Charter"), font(ctx, R.font.ruslan_display), 86f, CINNABAR, y)
        y = text(cv, tr("выдана ${date(pass.day)}", "given on ${date(pass.day)}"), font(ctx, R.font.old_standard_italic), 34f, INK_SOFT, y + 4)
        if (s.guardianPic >= 0) y = picture(ctx, cv, "g_${s.guardianPic}", y + 30, 600f)
        // the guardian is named as a heading, so the line never has to agree with «Злохвосты» or «Фурии»
        y = text(cv, s.guardian, font(ctx, R.font.ruslan_display), 48f, INK, y + 24)
        val line = if (pass.bribed) tr("Взятку ветками приняли. «${s.ru}» позади, {беглеца|беглянку} пропустили дальше.",
            "A bribe of branches accepted. The runaway is let on past “${s.en}”.")
        else tr("Испытание пройдено честно. «${s.ru}» позади, {беглеца|беглянку} пропустили дальше.",
            "The trial at “${s.en}” passed fairly. The runaway is let on.")
        y = text(cv, line, font(ctx, R.font.old_standard_regular), 40f, INK, y + 18)
        picture(ctx, cv, "it_seal", y + 20, 150f)
    }

    private fun margins(ctx: Context, w: World): Bitmap = leaf(ctx) { cv ->
        var y = M + 60
        y = text(cv, tr("Мои поля", "My margins"), font(ctx, R.font.ruslan_display), 80f, CINNABAR, y)
        y = text(cv, tr("Найдено ${w.found.size} дролери из ${Drolleries.ALL.size}", "${w.found.size} of ${Drolleries.ALL.size} drolleries found"),
            font(ctx, R.font.old_standard_italic), 36f, INK_SOFT, y + 6)
        val got = Drolleries.ALL.filter { it.id in w.found }.sortedByDescending { w.found[it.id] }.take(12)
        val cols = 4
        val cell = (W - 2 * (M + 40)) / cols
        got.forEachIndexed { k, d ->
            val x = M + 40 + (k % cols) * cell
            val top = y + 40 + (k / cols) * (cell + 10)
            bmp(ctx, d.pic)?.let { b -> fit(cv, b, RectF(x + 8, top + 8, x + cell - 8, top + cell - 8)) }
        }
        if (got.isEmpty()) text(cv, tr("Поля пока пусты.", "The margins are empty so far."), font(ctx, R.font.old_standard_italic), 38f, INK_SOFT, y + 80)
    }

    // ——— drawing ———

    /** Parchment, a double rule, the work, and the title at the foot. */
    private fun leaf(ctx: Context, body: (Canvas) -> Unit): Bitmap {
        val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        cv.drawColor(0xFFEFE3C8.toInt())
        bmp(ctx, "bg_page")?.let { cv.drawBitmap(it, null, Rect(0, 0, W, H), Paint(Paint.FILTER_BITMAP_FLAG)) }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        line.color = CINNABAR; line.strokeWidth = 4f
        cv.drawRect(RectF(M - 20, M - 20, W - M + 20, H - M + 20), line)
        line.color = LAPIS; line.strokeWidth = 2f
        cv.drawRect(RectF(M - 8, M - 8, W - M + 8, H - M + 8), line)
        body(cv)
        val sign = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font(ctx, R.font.old_standard_italic); textSize = 30f; color = GOLD; textAlign = Paint.Align.CENTER
        }
        cv.drawText(tr("«Хождение по мукам»", "Marginalia"), W / 2f, H - M - 24f, sign)
        return out
    }

    /** A picture centred, [box] wide at most, from [top]; returns the bottom. */
    private fun picture(ctx: Context, cv: Canvas, name: String, top: Float, box: Float, frame: Boolean = false): Float {
        val b = bmp(ctx, name) ?: return top
        val k = minOf(box / b.width, box / b.height)
        val pw = b.width * k; val ph = b.height * k
        val r = RectF((W - pw) / 2, top, (W + pw) / 2, top + ph)
        cv.drawBitmap(b, null, r, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        if (frame) cv.drawRect(r, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = INK_SOFT })
        return top + ph
    }

    private fun fit(cv: Canvas, b: Bitmap, r: RectF) {
        val k = minOf(r.width() / b.width, r.height() / b.height)
        val pw = b.width * k; val ph = b.height * k
        cv.drawBitmap(b, null, RectF(r.centerX() - pw / 2, r.centerY() - ph / 2, r.centerX() + pw / 2, r.centerY() + ph / 2), Paint(Paint.FILTER_BITMAP_FLAG))
    }

    /** Centred, wrapped text from [top]; returns the bottom. */
    private fun text(cv: Canvas, s: String, tf: Typeface, size: Float, color: Int, top: Float, spacing: Float = 0f): Float {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = size; this.color = color; letterSpacing = spacing }
        val width = (W - 2 * (M + 50)).toInt()
        val l = StaticLayout.Builder.obtain(s, 0, s.length, p, width).setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(4).build()
        cv.save(); cv.translate(M + 50, top); l.draw(cv); cv.restore()
        return top + l.height
    }

    private fun font(ctx: Context, id: Int) = ResourcesCompat.getFont(ctx, id) ?: Typeface.SERIF

    @Suppress("DiscouragedApi")
    private fun bmp(ctx: Context, name: String): Bitmap? = ctx.resources.getIdentifier(name, "drawable", ctx.packageName).takeIf { it != 0 }
        ?.let { BitmapFactory.decodeResource(ctx.resources, it, BitmapFactory.Options().apply { inScaled = false }) }

    /** Saves the card to the cache and opens the system share sheet. */
    fun share(ctx: Context, bmp: Bitmap, text: String) {
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "marginalia.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        val send = Intent(Intent.ACTION_SEND).setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_TEXT, text)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        ctx.startActivity(Intent.createChooser(send, tr("Поделиться", "Share")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
