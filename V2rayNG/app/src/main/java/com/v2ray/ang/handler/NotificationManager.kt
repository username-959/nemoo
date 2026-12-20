package com.v2ray.ang.handler

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.CoreServiceManager
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.extension.delay
import com.v2ray.ang.extension.toSpeedString
import com.v2ray.ang.helper.MessageHelper
import com.v2ray.ang.helper.NotificationHelper
import com.v2ray.ang.receiver.WidgetProvider
import com.v2ray.ang.ui.main.MSG_SPEED_UPDATE
import com.v2ray.ang.ui.main.PREF_CONNECTED_SINCE
import com.v2ray.ang.ui.main.MainActivity
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.min

object NotificationManager {
    private const val NOTIFICATION_ID = 1
    private const val NOTIFICATION_PENDING_INTENT_CONTENT = 0
    private const val NOTIFICATION_PENDING_INTENT_STOP_V2RAY = 1
    private const val NOTIFICATION_PENDING_INTENT_RESTART_V2RAY = 2
    private const val NOTIFICATION_PENDING_INTENT_PREVIOUS = 3
    private const val NOTIFICATION_PENDING_INTENT_NEXT = 4
    private const val NOTIFICATION_PENDING_INTENT_CONNECT = 5
    private const val IDLE_NOTIFICATION_ID = 2

    /** Hydra teal, used to tint the small icon and the action row. */
    private const val HYDRA_NOTIFICATION_COLOR = 0xFF14B8A6.toInt()

    /** Notification buttons that switch to the previous / next config. Handled by [WidgetProvider]. */
    const val ACTION_SWITCH_NEXT = "${AppConfig.ANG_PACKAGE}.action.switch.next"
    const val ACTION_SWITCH_PREVIOUS = "${AppConfig.ANG_PACKAGE}.action.switch.previous"
    private const val NOTIFICATION_ICON_THRESHOLD = 3000
    // The service measures the speed every second for the live chart on the main screen.
    private const val QUERY_INTERVAL_MS = 1000L
    private const val MIN_QUERY_GAP_MS = 700L
    private const val NOTIFICATION_UPDATE_INTERVAL_MS = 3000L

    private var lastQueryTime = 0L
    private var lastNotificationUpdate = 0L
    private var notificationShowedZero = false
    private var mBuilder: NotificationCompat.Builder? = null
    private var speedNotificationJob: Job? = null
    private var mNotificationManager: NotificationManager? = null

    /**
     * Starts the speed notification.
     * @param currentConfig The current profile configuration.
     */
    fun startSpeedNotification() {
        if (speedNotificationJob != null || CoreServiceManager.isRunning() == false) return

        var lastZeroSpeed = false

        speedNotificationJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                lastZeroSpeed = updateSpeedNotificationOnce(lastZeroSpeed)
                delay(QUERY_INTERVAL_MS)
            }
        }
    }

    /**
     * Shows the notification.
     * @param currentConfig The current profile configuration.
     */
    fun showNotification(currentConfig: ProfileItem?) {
        val service = getService() ?: return

        // Remember when this connection started, so the main screen can show a running timer.
        if (mBuilder == null) {
            MmkvManager.encodeSettings(PREF_CONNECTED_SINCE, System.currentTimeMillis().toString())
        }

        // Start time of this connection, shown by the system as a running timer in the notification header.
        val connectedSince = MmkvManager.decodeSettingsString(PREF_CONNECTED_SINCE, "0")
            ?.toLongOrNull()?.takeIf { it > 0L } ?: System.currentTimeMillis()

        // Reset last query time to avoid querying stats too soon after showing the notification
        lastQueryTime = System.currentTimeMillis()

        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        val startMainIntent = Intent(service, MainActivity::class.java)
        val contentPendingIntent = PendingIntent.getActivity(service, NOTIFICATION_PENDING_INTENT_CONTENT, startMainIntent, flags)

        val stopV2RayIntent = Intent(AppConfig.BROADCAST_ACTION_SERVICE)
        stopV2RayIntent.`package` = AppConfig.ANG_PACKAGE
        stopV2RayIntent.putExtra("key", AppConfig.MSG_STATE_STOP)
        val stopV2RayPendingIntent = PendingIntent.getBroadcast(service, NOTIFICATION_PENDING_INTENT_STOP_V2RAY, stopV2RayIntent, flags)

        val restartV2RayIntent = Intent(AppConfig.BROADCAST_ACTION_SERVICE)
        restartV2RayIntent.`package` = AppConfig.ANG_PACKAGE
        restartV2RayIntent.putExtra("key", AppConfig.MSG_STATE_RESTART)
        val restartV2RayPendingIntent = PendingIntent.getBroadcast(service, NOTIFICATION_PENDING_INTENT_RESTART_V2RAY, restartV2RayIntent, flags)

        val previousPendingIntent = switchPendingIntent(service, ACTION_SWITCH_PREVIOUS, NOTIFICATION_PENDING_INTENT_PREVIOUS)
        val nextPendingIntent = switchPendingIntent(service, ACTION_SWITCH_NEXT, NOTIFICATION_PENDING_INTENT_NEXT)

        val channelId =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                createNotificationChannel()
            } else {
                // If earlier version channel ID is not used
                // https://developer.android.com/reference/android/support/v4/app/NotificationCompat.Builder.html#NotificationCompat.Builder(android.content.Context)
                ""
            }

        mBuilder = NotificationCompat.Builder(service, channelId)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setContentTitle(currentConfig?.remarks ?: service.getString(R.string.app_name))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setWhen(connectedSince)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setColor(HYDRA_NOTIFICATION_COLOR)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_arrow_back_24dp,
                "Previous",
                previousPendingIntent
            )
            .addAction(
                R.drawable.ic_delete_24dp,
                service.getString(R.string.notification_action_stop_v2ray),
                stopV2RayPendingIntent
            )
            .addAction(
                R.drawable.ic_arrow_forward_24dp,
                "Next",
                nextPendingIntent
            )

        //mBuilder?.setDefaults(NotificationCompat.FLAG_ONLY_ALERT_ONCE)

        // The "disconnected" notification is replaced by this one.
        (service.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(IDLE_NOTIFICATION_ID)
        service.startForeground(NOTIFICATION_ID, mBuilder?.build())
    }

    /**
     * Fulfills or refreshes the foreground-service contract before a start command can
     * return early. A duplicate startForegroundService call still requires the service
     * to enter foreground state promptly, even when the core is already running.
     */
    fun ensureForeground() {
        val service = getService() ?: return
        val notification = mBuilder?.build()
        if (notification == null) showNotification(null) else service.startForeground(NOTIFICATION_ID, notification)
    }

    /**
     * Cancels the notification.
     */
    fun cancelNotification() {
        val service = getService() ?: return
        service.stopForeground(Service.STOP_FOREGROUND_REMOVE)
        showIdleNotification(service)

        mBuilder = null
        speedNotificationJob?.cancel()
        speedNotificationJob = null
        mNotificationManager = null
    }

    /**
     * Stops the speed notification.
     */
    fun stopSpeedNotification() {
        speedNotificationJob?.let {
            it.cancel()
            speedNotificationJob = null
            updateNotification("", 0, 0)
        }
    }

    private fun switchPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, WidgetProvider::class.java)
        intent.action = action
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    /**
     * Shows (or refreshes) the notification that stays after disconnecting: the selected config's
     * name with Previous / Connect / Next buttons. It can be swiped away, and it is replaced by the
     * normal notification as soon as the VPN connects.
     */
    fun showIdleNotification(context: Context) {
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val contentPendingIntent = PendingIntent.getActivity(
            context, NOTIFICATION_PENDING_INTENT_CONTENT, Intent(context, MainActivity::class.java), flags
        )

        val connectIntent = Intent(context, WidgetProvider::class.java)
        // The widget receiver starts the service when it is stopped, so the button reuses it.
        connectIntent.action = AppConfig.BROADCAST_ACTION_WIDGET_CLICK
        val connectPendingIntent = PendingIntent.getBroadcast(
            context, NOTIFICATION_PENDING_INTENT_CONNECT, connectIntent, flags
        )

        val selectedName = MmkvManager.getSelectServer()
            ?.let { MmkvManager.decodeServerConfig(it)?.remarks }

        val channelId = AppConfig.RAY_NG_CHANNEL_ID
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationHelper.ensureNotificationChannel(
                context = context,
                channelId = channelId,
                channelNameRes = R.string.notification_channel_service,
                importance = NotificationManager.IMPORTANCE_LOW,
            ) {
                lightColor = Color.DKGRAY
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setContentTitle(selectedName ?: context.getString(R.string.app_name))
            .setContentText("Disconnected")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(false)
            .setColor(HYDRA_NOTIFICATION_COLOR)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_arrow_back_24dp,
                "Previous",
                switchPendingIntent(context, ACTION_SWITCH_PREVIOUS, NOTIFICATION_PENDING_INTENT_PREVIOUS)
            )
            .addAction(R.drawable.ic_play_24dp, "Connect", connectPendingIntent)
            .addAction(
                R.drawable.ic_arrow_forward_24dp,
                "Next",
                switchPendingIntent(context, ACTION_SWITCH_NEXT, NOTIFICATION_PENDING_INTENT_NEXT)
            )
            .build()

        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(IDLE_NOTIFICATION_ID, notification)
    }

    /**
     * Creates a notification channel for Android O and above.
     * @return The channel ID.
     */
    @RequiresApi(Build.VERSION_CODES.O)
    private fun createNotificationChannel(): String {
        val channelId = AppConfig.RAY_NG_CHANNEL_ID
        val service = getService() ?: return channelId
        NotificationHelper.ensureNotificationChannel(
            context = service,
            channelId = channelId,
            channelNameRes = R.string.notification_channel_service,
            // Foreground-service notifications must remain visible; LOW is silent but valid.
            importance = NotificationManager.IMPORTANCE_LOW,
        ) {
            lightColor = Color.DKGRAY
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        return channelId
    }

    /**
     * Updates the notification with the given content text and traffic data.
     * @param contentText The content text.
     * @param proxyTraffic The proxy traffic.
     * @param directTraffic The direct traffic.
     */
    private fun updateNotification(contentText: String?, proxyTraffic: Long, directTraffic: Long) {
        if (mBuilder != null) {
            if (proxyTraffic < NOTIFICATION_ICON_THRESHOLD && directTraffic < NOTIFICATION_ICON_THRESHOLD) {
                mBuilder?.setSmallIcon(R.drawable.ic_stat_name)
            } else if (proxyTraffic > directTraffic) {
                mBuilder?.setSmallIcon(R.drawable.ic_stat_proxy)
            } else {
                mBuilder?.setSmallIcon(R.drawable.ic_stat_direct)
            }
            mBuilder?.setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            mBuilder?.setContentText(contentText)
            getNotificationManager()?.notify(NOTIFICATION_ID, mBuilder?.build())
        }
    }

    /**
     * Gets the notification manager.
     * @return The notification manager.
     */
    private fun getNotificationManager(): NotificationManager? {
        if (mNotificationManager == null) {
            val service = getService() ?: return null
            mNotificationManager = service.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        }
        return mNotificationManager
    }

    /**
     * Appends the speed string to the given text.
     * @param text The text to append to.
     * @param name The name of the tag.
     * @param up The uplink speed.
     * @param down The downlink speed.
     */
    private fun appendSpeedString(text: StringBuilder, name: String?, up: Double, down: Double) {
        var n = name ?: "no tag"
        n = n.take(min(n.length, 6))
        text.append(n)
        for (i in n.length..6 step 2) {
            text.append("\t")
        }
        text.append("•  ${up.toLong().toSpeedString()}↑  ${down.toLong().toSpeedString()}↓\n")
    }

    /**
     * Updates the speed notification once.
     * Queries traffic stats, separates proxy and direct, and updates the notification.
     * @param lastZeroSpeed The previous zero speed state.
     * @return The current zero speed state.
     */
    private fun updateSpeedNotificationOnce(lastZeroSpeed: Boolean): Boolean {
        val queryTime = System.currentTimeMillis()
        val sinceLastQueryIn = (queryTime - lastQueryTime)

        // If the query interval is too short, skip this round to avoid excessive CPU usage
        if (sinceLastQueryIn < MIN_QUERY_GAP_MS) {
            LogUtil.w(AppConfig.TAG, "Query interval too short: ${sinceLastQueryIn}ms, skipping")
            lastQueryTime = queryTime
            return lastZeroSpeed
        }
        val sinceLastQueryInSeconds = sinceLastQueryIn / 1000.0

        var proxyUplink = 0L
        var proxyDownlink = 0L
        var directUplink = 0L
        var directDownlink = 0L

        CoreServiceManager.queryAllOutboundTrafficStats().forEach { stat ->
            when {
                stat.tag == AppConfig.TAG_DIRECT -> {
                    when (stat.direction) {
                        AppConfig.UPLINK -> directUplink += stat.value
                        AppConfig.DOWNLINK -> directDownlink += stat.value
                    }
                }

                // Accumulate stats for all proxy outbounds (including custom subscription tags)
                stat.tag != AppConfig.TAG_BLOCKED -> {
                    when (stat.direction) {
                        AppConfig.UPLINK -> proxyUplink += stat.value
                        AppConfig.DOWNLINK -> proxyDownlink += stat.value
                    }
                }
            }
        }

        val proxyTotal = proxyUplink + proxyDownlink
        val directTotal = directUplink + directDownlink
        val zeroSpeed = proxyTotal + directTotal == 0L

        // Live speed for the main screen, in bytes per second:
        // proxy up, proxy down, direct up, direct down.
        getService()?.let { service ->
            val speeds = "${(proxyUplink / sinceLastQueryInSeconds).toLong()}," +
                    "${(proxyDownlink / sinceLastQueryInSeconds).toLong()}," +
                    "${(directUplink / sinceLastQueryInSeconds).toLong()}," +
                    "${(directDownlink / sinceLastQueryInSeconds).toLong()}"
            MessageHelper.sendMsg2UI(service, MSG_SPEED_UPDATE, speeds)
        }

        // The notification text still follows the "speed in notification" setting, every 3 seconds.
        val notificationEnabled = MmkvManager.decodeSettingsBool(AppConfig.PREF_SPEED_ENABLED) == true
        if (notificationEnabled &&
            queryTime - lastNotificationUpdate >= NOTIFICATION_UPDATE_INTERVAL_MS &&
            (!zeroSpeed || !notificationShowedZero)
        ) {
            lastNotificationUpdate = queryTime
            notificationShowedZero = zeroSpeed
            val text = StringBuilder()
            appendSpeedString(
                text, AppConfig.TAG_PROXY,
                proxyUplink / sinceLastQueryInSeconds,
                proxyDownlink / sinceLastQueryInSeconds
            )

            appendSpeedString(
                text, AppConfig.TAG_DIRECT,
                directUplink / sinceLastQueryInSeconds,
                directDownlink / sinceLastQueryInSeconds
            )
            updateNotification(text.toString(), proxyTotal, directTotal)
        }
        lastQueryTime = queryTime
        return zeroSpeed
    }

    /**
     * Gets the service instance.
     * @return The service instance.
     */
    private fun getService(): Service? {
        return CoreServiceManager.serviceControl?.get()?.getService()
    }
}
