package app.marginalia

import android.app.Application
import android.content.Context
import android.os.SystemClock
import app.marginalia.data.Store
import app.marginalia.domain.Lang
import app.marginalia.work.HealthSteps
import app.marginalia.work.StepSensor
import app.marginalia.work.StepWorker
import app.marginalia.work.StepsWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class App : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var store: Store
        private set
    val sensor by lazy { StepSensor(this) }
    val health by lazy { HealthSteps(this) }

    override fun onCreate() {
        super.onCreate()
        Lang.ru = resources.configuration.locales[0].language == "ru"
        store = Store(this, scope)
        if (!BuildConfig.DEMO) StepWorker.schedule(this)
        // the home-screen widget follows the day's steps (#1), at most every few seconds
        scope.launch {
            store.world.map { w -> Triple(w.start, w.steps(store.today()), w.bribes.size) }.distinctUntilChanged().collect {
                withContext(Dispatchers.Default) { StepsWidget.refresh(this@App) }
                delay(5_000)
            }
        }
    }

    /** A reading of the phone's counter into the days. */
    fun reading(value: Long) = store.reading(value, System.currentTimeMillis(), System.currentTimeMillis() - SystemClock.elapsedRealtime())

    /**
     * Both sources, every time: the phone's counter and, if it was turned on, Health Connect for the last week
     * (watches and bands hand a day over only when they next sync). The day keeps the larger of the two.
     */
    suspend fun sync() {
        if (BuildConfig.DEMO || store.now().start < 0) return
        sensor.read(4_000)?.let { reading(it) }
        val from = store.now().settings.healthFrom
        if (from >= 0 && health.allowed()) {
            val today = LocalDate.now()
            val start = maxOf(LocalDate.ofEpochDay(maxOf(from, store.now().start)), today.minusDays(6))
            health.days(start, today)?.let { store.health(it) }
        }
        store.tick()
    }
}

val Context.app: App get() = applicationContext as App
val Context.store: Store get() = app.store
