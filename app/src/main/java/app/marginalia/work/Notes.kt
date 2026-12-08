package app.marginalia.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.marginalia.MainActivity
import app.marginalia.R
import app.marginalia.domain.Drolleries
import app.marginalia.domain.Engine
import app.marginalia.domain.Page
import app.marginalia.domain.tr
import app.marginalia.store

/**
 * One gentle note when a new page of the road opens (a scene, a guardian, the way on); never more than one at a time.
 * Another when a drollery for a special walk turns up in the margins (#4); those of the chapters come with their pages.
 */
object Notes {
    private const val CHANNEL = "pages"

    fun allowed(context: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun check(context: Context) {
        runCatching { drolleries(context) }
        val s = context.store
        val w = s.now()
        if (w.start < 0) return
        val pages = s.story.pages(Engine.progress(w, s.today()), w.start)
        if (pages.size <= maxOf(w.told, w.seen)) return
        s.told(pages.size)
        if (!w.settings.notify || !allowed(context)) return
        val last = pages.last()
        val title = when (last.kind) {
            Page.Kind.GATE -> tr("Страж: ", "Guardian: ") + last.title
            Page.Kind.PASS -> tr("Путь открыт", "The way is open")
            Page.Kind.SCENE -> tr("Новая страница: ", "A new page: ") + last.title
        }
        show(context, title, last.text.take(140).substringBeforeLast(' ') + "…")
    }

    private fun drolleries(context: Context) {
        val s = context.store
        val w = s.now()
        if (w.start < 0) return
        val told = w.toldFound
        if (told == null) { s.toldFound(w.found.keys); return }
        val fresh = Drolleries.ALL.filter { it.id in w.found && it.id !in told && !it.story }
        if (fresh.isEmpty()) return
        s.toldFound(told + w.found.keys)
        if (!w.settings.notify || !allowed(context)) return
        val title = if (fresh.size == 1) tr("На полях: ", "In the margins: ") + fresh[0].name
            else tr("На полях новые дролери: ${fresh.size}", "New drolleries in the margins: ${fresh.size}")
        show(context, title, fresh.joinToString("\n") { if (fresh.size == 1) it.hint else "${it.name} – ${it.hint.replaceFirstChar { c -> c.lowercase() }}" },
            open = "drollery:${fresh[0].id}", id = 3)
    }

    private fun show(context: Context, title: String, text: String, open: String = "book", id: Int = 2) {
        val m = context.getSystemService(NotificationManager::class.java)
        if (m.getNotificationChannel(CHANNEL) == null) {
            m.createNotificationChannel(NotificationChannel(CHANNEL, tr("Новые страницы", "New pages"), NotificationManager.IMPORTANCE_DEFAULT))
        }
        val tap = PendingIntent.getActivity(context, id, Intent(context, MainActivity::class.java).putExtra("open", open).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_note)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(context).notify(id, n)
    }
}
