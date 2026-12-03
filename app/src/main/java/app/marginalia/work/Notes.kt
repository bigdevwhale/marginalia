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
import app.marginalia.domain.Engine
import app.marginalia.domain.Page
import app.marginalia.domain.tr
import app.marginalia.store

/** One gentle note when a new page of the road opens (a scene, a guardian, the way on); never more than one at a time. */
object Notes {
    private const val CHANNEL = "pages"

    fun allowed(context: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun check(context: Context) {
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

    private fun show(context: Context, title: String, text: String) {
        val m = context.getSystemService(NotificationManager::class.java)
        if (m.getNotificationChannel(CHANNEL) == null) {
            m.createNotificationChannel(NotificationChannel(CHANNEL, tr("Новые страницы", "New pages"), NotificationManager.IMPORTANCE_DEFAULT))
        }
        val open = PendingIntent.getActivity(context, 1, Intent(context, MainActivity::class.java).putExtra("open", "book").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_note)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(context).notify(2, n)
    }
}
