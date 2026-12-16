package io.github.saddexrnx.radardz.data

import android.Manifest
import android.annotation.SuppressLint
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
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.saddexrnx.radardz.MainActivity
import io.github.saddexrnx.radardz.R
import io.github.saddexrnx.radardz.core.Alert
import io.github.saddexrnx.radardz.core.Alerts
import io.github.saddexrnx.radardz.ui.Strings
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/** Looks every hour, also when the app is closed, for news in the user's wilaya. */
class AlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val settings = Settings(applicationContext)
        if (!settings.alerts) return Result.success()
        val ground = Ground.load(applicationContext)
        val home = ground.places.wilayas.find { it.code == settings.home } ?: return Result.success()
        val feed = LiveFeed(applicationContext, ground)
        val fresh = runCatching { feed.load() }.getOrNull() ?: return Result.success()

        val reports = fresh.confirmed.filter { ground.places.nearest(it.at)?.commune?.wilaya?.code == home.code && it.id !in settings.mine }

        val now = System.currentTimeMillis()
        val alerts = Alerts.pick(
            home, ground.place(fresh.detections), ground.placeQuakes(fresh.quakes.orEmpty()), fresh.weather.orEmpty(), now, reports,
        )
        val known = settings.alerted.toSet()
        val news = alerts.filter { it.key !in known }
        if (news.isNotEmpty()) {
            val s = Strings.of(settings.language)
            val notices = news.groupBy { if (it is Alert.Sky && it.tomorrow) "tomorrow" else it::class }.values.map { notice(it, s, now) }
            settings.alerted = settings.alerted + news.map { it.key }
            settings.notices = notices + settings.notices
            notices.forEach { show(it, s) }
        }
        return Result.success()
    }

    /** Many fires at once make one notification, not ten. */
    private fun notice(alerts: List<Alert>, s: Strings, now: Long): Notice = when (val first = alerts.first()) {
        is Alert.Fire -> Notice(
            "🔥", s.possibleFires(alerts.size),
            alerts.filterIsInstance<Alert.Fire>().take(4).joinToString("\n") { s.place(it.spot.near) } + "\n" + s.unconfirmed, now,
        )
        is Alert.Tremor -> alerts.filterIsInstance<Alert.Tremor>().maxBy { it.quake.quake.magnitude }.quake.let {
            Notice("🌍", s.quake(it.quake.magnitude), "${s.place(it.near)}, ${s.ago(it.quake.time, now)}", now)
        }
        is Alert.People -> alerts.filterIsInstance<Alert.People>().map { it.report }.let { list ->
            val r = list.first()
            Notice(r.kind.icon, list.map { s.report(it.kind) }.distinct().joinToString(", "), s.confirmed(r.yes) + if (r.text.isEmpty()) "" else "\n" + r.text, now)
        }
        is Alert.Cold -> Notice(
            COLD_ICON, s.t("Cold night: check your heater", "Nuit froide : vérifiez le chauffage", "ليلة باردة: تفقّد المدفأة"),
            s.t(
                "${first.min.roundToInt()}° tonight. Keep the air vents open. Headache or dizzy? Open the windows, get everybody out and call 1021.",
                "${first.min.roundToInt()}° cette nuit. Gardez les aérations ouvertes. Mal de tête ou vertiges ? Ouvrez les fenêtres, faites sortir tout le monde et appelez le 1021.",
                "${first.min.roundToInt()}° هذه الليلة. اترك فتحات التهوية مفتوحة. صداع أو دوخة؟ افتح النوافذ وأخرج الجميع واتصل بـ 1021.",
            ), now,
        )
        is Alert.Sky -> alerts.filterIsInstance<Alert.Sky>().let { list ->
            Notice(first.warning.danger.icon, list.joinToString(", ") { s.danger(it.warning.danger) }, s.forecastFor(s.wilaya(first.weather.wilaya), first.tomorrow), now)
        }
    }

    @SuppressLint("MissingPermission")
    private fun show(notice: Notice, s: Strings) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        if (Build.VERSION.SDK_INT >= 26) {
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel(CHANNEL, s.alerts, NotificationManager.IMPORTANCE_HIGH))
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        NotificationManagerCompat.from(context).notify(
            notice.icon.hashCode(),
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_alert)
                .setContentTitle("${notice.icon} ${notice.title}")
                .setContentText(notice.text.lineSequence().first())
                .setStyle(NotificationCompat.BigTextStyle().bigText(notice.text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(open).setAutoCancel(true).build(),
        )
    }

    companion object {
        const val COLD_ICON = "🏠"
        private const val CHANNEL = "alerts"
        private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun start(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "alerts", ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<AlertWorker>(1, TimeUnit.HOURS).setConstraints(online).build(),
            )
        }

        /** One look right now, so the user sees that alerts work. */
        fun lookNow(context: Context) {
            WorkManager.getInstance(context)
                .enqueue(OneTimeWorkRequestBuilder<AlertWorker>().setConstraints(online).build())
        }

        fun stop(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork("alerts")
        }
    }
}
