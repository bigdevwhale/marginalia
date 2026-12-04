package app.marginalia.work

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path as GPath
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.text.TextPaint
import android.text.TextUtils
import android.widget.RemoteViews
import androidx.core.content.res.ResourcesCompat
import app.marginalia.MainActivity
import app.marginalia.R
import app.marginalia.domain.Engine
import app.marginalia.domain.Path
import app.marginalia.domain.num
import app.marginalia.domain.tr
import app.marginalia.store

/**
 * The day's steps on the home screen (#1, #3): a leaf of parchment with the miniature of where the runaway is, today's
 * steps of the day's lesson, an ink line filling up and how far it is to the next guardian. It is drawn as one picture,
 * so it looks like the book and not like a system notification; a tap opens the app.
 */
class StepsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) draw(context, manager, id)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) { draw(context, manager, id) }

    companion object {
        private val PAPER = 0xFFEFE3C8.toInt(); private val PAPER_DEEP = 0xFFE4D3B0.toInt(); private val EDGE = 0xFFC9B48A.toInt()
        private val INK = 0xFF2E2117.toInt(); private val INK_SOFT = 0xFF6B5541.toInt(); private val INK_FAINT = 0xFF9C8668.toInt()
        private val CINNABAR = 0xFFA8331F.toInt(); private val GOLD = 0xFFC29A3E.toInt()

        /** Draws every widget on the home screen again; cheap, called when the day's steps change. */
        fun refresh(context: Context) = runCatching {
            val m = AppWidgetManager.getInstance(context)
            for (id in m.getAppWidgetIds(ComponentName(context, StepsWidget::class.java))) draw(context, m, id)
        }

        private fun draw(context: Context, m: AppWidgetManager, id: Int) = runCatching {
            val o = m.getAppWidgetOptions(id)
            // in portrait a widget is its minimum width by its maximum height
            val wDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: 250
            val hDp = (o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: 110).coerceAtMost(wDp)
            val rv = RemoteViews(context.packageName, R.layout.widget_steps)
            val (bmp, said) = picture(context, wDp, hDp)
            rv.setImageViewBitmap(R.id.widget_image, bmp)
            rv.setContentDescription(R.id.widget_image, said)
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            rv.setOnClickPendingIntent(R.id.widget_image, open)
            m.updateAppWidget(id, rv)
        }

        /** The widget's picture for [wDp] by [hDp], and what it says, for TalkBack. */
        fun picture(context: Context, wDp: Int, hDp: Int): Pair<Bitmap, String> {
            val k = minOf(context.resources.displayMetrics.density, 2.5f)
            val w = (wDp * k).toInt().coerceAtLeast(60); val h = (hDp * k).toInt().coerceAtLeast(40)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            fun dp(v: Float) = v * k
            val res = context.resources
            fun font(r: Int): Typeface = ResourcesCompat.getFont(context, r) ?: Typeface.SERIF

            val s = context.store
            val world = s.now()
            val today = s.today()
            val begun = world.start >= 0
            val steps = world.steps(today)
            val quota = Engine.quota(world, today)
            val p = Engine.progress(world, today)

            // the leaf: parchment with rounded corners and a gold rule round it
            val r = dp(18f)
            val leaf = RectF(0f, 0f, w.toFloat(), h.toFloat())
            val clip = GPath().apply { addRoundRect(leaf, r, r, GPath.Direction.CW) }
            c.save(); c.clipPath(clip)
            c.drawColor(PAPER)
            BitmapFactory.decodeResource(res, R.drawable.bg_page)?.let { bg ->
                // the middle of the page, cropped to the widget's shape
                val sw = bg.width; val sh = (sw.toFloat() * h / w).toInt().coerceAtMost(bg.height)
                val top = (bg.height - sh) / 2
                c.drawBitmap(bg, Rect(0, top, sw, top + sh), leaf, Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 235 })
            }
            c.restore()
            val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
            rule.color = GOLD; rule.strokeWidth = dp(2f)
            c.drawRoundRect(RectF(dp(5f), dp(5f), w - dp(5f), h - dp(5f)), r - dp(4f), r - dp(4f), rule)

            val compact = hDp < 80
            val pad = dp(if (compact) 13f else 16f)
            var left = pad
            // the miniature of the place, when there is room for it
            val stage = if (p.done) "s10" else p.current?.id
            if (begun && wDp >= 180 && hDp >= 80 && stage != null) {
                val id = res.getIdentifier("st_$stage", "drawable", context.packageName)
                if (id != 0) BitmapFactory.decodeResource(res, id)?.let { pic ->
                    val side = h - 2 * pad
                    val dst = RectF(pad, pad, pad + side, pad + side)
                    // a square from the middle of the picture
                    val sq = minOf(pic.width, pic.height); val sx = (pic.width - sq) / 2; val sy = (pic.height - sq) / 2
                    val round = GPath().apply { addRoundRect(dst, dp(10f), dp(10f), GPath.Direction.CW) }
                    c.save(); c.clipPath(round)
                    c.drawBitmap(pic, Rect(sx, sy, sx + sq, sy + sq), dst, Paint(Paint.FILTER_BITMAP_FLAG))
                    c.restore()
                    rule.color = GOLD; rule.strokeWidth = dp(2.5f)
                    c.drawRoundRect(dst, dp(10f), dp(10f), rule)
                    left = dst.right + dp(12f)
                }
            }
            val right = w - pad
            val room = right - left

            val label = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font(R.font.old_standard_bold); color = CINNABAR; textSize = dp(11.5f); letterSpacing = .12f }
            val big = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font(R.font.old_standard_bold); color = INK; textSize = dp(if (hDp >= 80) 27f else 21f) }
            val of = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font(R.font.old_standard_regular); color = INK_SOFT; textSize = dp(14f) }
            val small = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font(R.font.old_standard_italic); color = INK_SOFT; textSize = dp(12.5f) }

            if (!begun) {
                val t = tr("Откройте книгу, чтобы начать путь", "Open the book to set out")
                val y = h / 2f + small.textSize / 3
                c.drawText(TextUtils.ellipsize(t, small, room, TextUtils.TruncateAt.END).toString(), left, y, small)
                return bmp to t
            }

            val met = steps >= quota
            val head = (if (met) tr("Урок дня выполнен", "Today's lesson is done") else tr("Сегодня", "Today")).uppercase()
            val line = when {
                p.done -> tr("Дорога пройдена", "The road is walked")
                else -> Path.leftText(p).replaceFirstChar { it.uppercase() }
            }
            val bar = dp(7f)
            val showLine = hDp >= 80
            // the block in the middle of the leaf, top to bottom: label, number, bar, line
            // a low widget keeps the number and the line only, and everything shrinks a little if it still doesn't fit
            val showLabel = !compact
            var total = (if (showLabel) label.textSize + dp(6f) else 0f) + big.textSize + dp(8f) + bar + if (showLine) dp(8f) + small.textSize else 0f
            val fit = (h - 2 * pad) / total
            if (fit < 1f) { for (tp in listOf(label, big, of, small)) tp.textSize *= fit; total *= fit }
            var y = (h - total) / 2
            if (showLabel) { y += label.textSize * .85f; c.drawText(TextUtils.ellipsize(head, label, room, TextUtils.TruncateAt.END).toString(), left, y, label); y += dp(6f) }
            y += big.textSize * .85f
            val n = num(steps)
            val tail = " " + tr("из", "of") + " " + num(quota)
            // the number and «of the lesson» on one line: shrunk a little rather than cut
            val need = big.measureText(n) + of.measureText(tail)
            if (need > room) { val s = maxOf(.72f, room / need); big.textSize *= s; of.textSize *= s }
            c.drawText(n, left, y, big)
            val nx = left + big.measureText(n)
            if (nx + of.measureText(tail) <= right) c.drawText(tail, nx, y, of)
            y += dp(9f)
            // the ink line: cinnabar while walking, gold once the lesson is done
            val track = RectF(left, y, right, y + bar)
            c.drawRoundRect(track, bar / 2, bar / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER_DEEP })
            val f = if (quota <= 0) 1f else (steps.toFloat() / quota).coerceIn(0f, 1f)
            if (f > 0f) c.drawRoundRect(RectF(left, y, left + maxOf(bar, room * f), y + bar), bar / 2, bar / 2,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (met) GOLD else CINNABAR })
            c.drawRoundRect(track, bar / 2, bar / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = EDGE; strokeWidth = dp(1f) })
            y += bar
            if (showLine) {
                y += dp(8f) + small.textSize * .85f
                c.drawText(TextUtils.ellipsize(line, small, room, TextUtils.TruncateAt.END).toString(), left, y, small)
            }
            return bmp to "${tr("Сегодня", "Today")} ${num(steps)} ${tr("из", "of")} ${num(quota)}. $line"
        }
    }
}
