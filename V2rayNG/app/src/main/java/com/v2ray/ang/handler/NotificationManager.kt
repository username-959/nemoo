package com.v2ray.ang.handler

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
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
import com.v2ray.ang.ui.main.MainActivity
import com.v2ray.ang.ui.main.PREF_CONNECTED_SINCE
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object NotificationManager {
    private const val NOTIFICATION_ID = 1
    private const val NOTIFICATION_PENDING_INTENT_CONTENT = 0
    private const val NOTIFICATION_PENDING_INTENT_STOP_V2RAY = 1
    private const val NOTIFICATION_PENDING_INTENT_RESTART_V2RAY = 2
    private const val NOTIFICATION_PENDING_INTENT_PREVIOUS = 3
    private const val NOTIFICATION_PENDING_INTENT_NEXT = 4
    private const val NOTIFICATION_PENDING_INTENT_CONNECT = 5
    private const val IDLE_NOTIFICATION_ID = 2

    private const val HYDRA_NOTIFICATION_COLOR = 0xFF14B8A6.toInt()

    const val ACTION_SWITCH_NEXT = "${AppConfig.ANG_PACKAGE}.action.switch.next"
    const val ACTION_SWITCH_PREVIOUS = "${AppConfig.ANG_PACKAGE}.action.switch.previous"
    private const val NOTIFICATION_ICON_THRESHOLD = 3000
    private const val QUERY_INTERVAL_MS = 1000L
    private const val MIN_QUERY_GAP_MS = 700L
    private const val NOTIFICATION_UPDATE_INTERVAL_MS = 3000L

    private var lastQueryTime = 0L
    private var lastNotificationUpdate = 0L
    private var notificationShowedZero = false
    private var mBuilder: NotificationCompat.Builder? = null
    private var speedNotificationJob: Job? = null
    private var mNotificationManager: NotificationManager? = null

    private var currentServerTitle: String = ""
    private var currentConnectedSince: Long = 0L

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

    fun showNotification(currentConfig: ProfileItem?) {
        val service = getService() ?: return

        if (mBuilder == null) {
            MmkvManager.encodeSettings(PREF_CONNECTED_SINCE, System.currentTimeMillis().toString())
        }

        currentConnectedSince = MmkvManager.decodeSettingsString(PREF_CONNECTED_SINCE, "0")
            ?.toLongOrNull()?.takeIf { it > 0L } ?: System.currentTimeMillis()
        currentServerTitle = currentConfig?.remarks ?: service.getString(R.string.app_name)

        lastQueryTime = System.currentTimeMillis()

        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val startMainIntent = Intent(service, MainActivity::class.java)
        val contentPendingIntent = PendingIntent.getActivity(
            service, NOTIFICATION_PENDING_INTENT_CONTENT, startMainIntent, flags
        )

        val channelId =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                createNotificationChannel()
            } else {
                ""
            }

        val collapsedViews = buildCollapsedRemoteViews(
            context = service,
            serverTitle = currentServerTitle,
            connected = true,
            connectedSince = currentConnectedSince
        )
        val expandedViews = buildExpandedRemoteViews(
            context = service,
            serverTitle = currentServerTitle,
            connected = true,
            connectedSince = currentConnectedSince,
            proxyLine = "0 B/s ↑   0 B/s ↓",
            directLine = "0 B/s ↑   0 B/s ↓"
        )

        mBuilder = NotificationCompat.Builder(service, channelId)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setContentTitle(currentServerTitle)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setColor(HYDRA_NOTIFICATION_COLOR)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)

        (service.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(IDLE_NOTIFICATION_ID)
        service.startForeground(NOTIFICATION_ID, mBuilder?.build())
    }

    fun ensureForeground() {
        val service = getService() ?: return
        val notification = mBuilder?.build()
        if (notification == null) showNotification(null) else service.startForeground(NOTIFICATION_ID, notification)
    }

    fun cancelNotification() {
        val service = getService() ?: return
        service.stopForeground(Service.STOP_FOREGROUND_REMOVE)
        showIdleNotification(service)

        mBuilder = null
        speedNotificationJob?.cancel()
        speedNotificationJob = null
        mNotificationManager = null
    }

    fun stopSpeedNotification() {
        speedNotificationJob?.let {
            it.cancel()
            speedNotificationJob = null
            updateNotification("0 B/s ↑   0 B/s ↓", "0 B/s ↑   0 B/s ↓", 0, 0)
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

    private fun stopPendingIntent(context: Context): PendingIntent {
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val stopV2RayIntent = Intent(AppConfig.BROADCAST_ACTION_SERVICE)
        stopV2RayIntent.`package` = AppConfig.ANG_PACKAGE
        stopV2RayIntent.putExtra("key", AppConfig.MSG_STATE_STOP)
        return PendingIntent.getBroadcast(
            context, NOTIFICATION_PENDING_INTENT_STOP_V2RAY, stopV2RayIntent, flags
        )
    }

    private fun connectPendingIntent(context: Context): PendingIntent {
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val connectIntent = Intent(context, WidgetProvider::class.java)
        connectIntent.action = AppConfig.BROADCAST_ACTION_WIDGET_CLICK
        return PendingIntent.getBroadcast(
            context, NOTIFICATION_PENDING_INTENT_CONNECT, connectIntent, flags
        )
    }

    private fun buildCollapsedRemoteViews(
        context: Context,
        serverTitle: String,
        connected: Boolean,
        connectedSince: Long
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.notification_hydra_collapsed)
        views.setTextViewText(R.id.tv_app_name, context.getString(R.string.app_name).uppercase())
        views.setTextViewText(R.id.tv_server_name, serverTitle)

        if (connected) {
            val badgeText = ContextCompat.getColor(context, R.color.notif_hydra_badge_connected_text)
            views.setInt(R.id.badge_status, "setBackgroundResource", R.drawable.bg_notif_badge_connected)
            views.setTextViewText(R.id.tv_status_label, "• Connected • ")
            views.setTextColor(R.id.tv_status_label, badgeText)
            views.setTextColor(R.id.chronometer_timer, badgeText)
            val elapsed = (System.currentTimeMillis() - connectedSince).coerceAtLeast(0L)
            views.setViewVisibility(R.id.chronometer_timer, View.VISIBLE)
            views.setChronometer(R.id.chronometer_timer, SystemClock.elapsedRealtime() - elapsed, null, true)
        } else {
            val badgeText = ContextCompat.getColor(context, R.color.notif_hydra_badge_disconnected_text)
            views.setInt(R.id.badge_status, "setBackgroundResource", R.drawable.bg_notif_badge_disconnected)
            views.setTextViewText(R.id.tv_status_label, "• Disconnected")
            views.setTextColor(R.id.tv_status_label, badgeText)
            views.setViewVisibility(R.id.chronometer_timer, View.GONE)
        }
        return views
    }

    private fun buildExpandedRemoteViews(
        context: Context,
        serverTitle: String,
        connected: Boolean,
        connectedSince: Long,
        proxyLine: String,
        directLine: String
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.notification_hydra_expanded)
        views.setTextViewText(R.id.tv_app_name, context.getString(R.string.app_name).uppercase())
        views.setTextViewText(R.id.tv_server_name, serverTitle)

        if (connected) {
            val badgeText = ContextCompat.getColor(context, R.color.notif_hydra_badge_connected_text)
            views.setInt(R.id.badge_status, "setBackgroundResource", R.drawable.bg_notif_badge_connected)
            views.setTextViewText(R.id.tv_status_label, "• Connected • ")
            views.setTextColor(R.id.tv_status_label, badgeText)
            views.setTextColor(R.id.chronometer_timer, badgeText)
            val elapsed = (System.currentTimeMillis() - connectedSince).coerceAtLeast(0L)
            views.setViewVisibility(R.id.chronometer_timer, View.VISIBLE)
            views.setChronometer(R.id.chronometer_timer, SystemClock.elapsedRealtime() - elapsed, null, true)

            views.setViewVisibility(R.id.layout_speeds, View.VISIBLE)
            views.setTextViewText(R.id.tv_proxy_speed, proxyLine)
            views.setTextViewText(R.id.tv_direct_speed, directLine)

            views.setInt(R.id.btn_primary_action, "setBackgroundResource", R.drawable.bg_notif_btn_stop)
            views.setTextViewText(R.id.btn_primary_action, "■ Stop Connection")
            views.setOnClickPendingIntent(R.id.btn_primary_action, stopPendingIntent(context))
        } else {
            val badgeText = ContextCompat.getColor(context, R.color.notif_hydra_badge_disconnected_text)
            views.setInt(R.id.badge_status, "setBackgroundResource", R.drawable.bg_notif_badge_disconnected)
            views.setTextViewText(R.id.tv_status_label, "• Disconnected")
            views.setTextColor(R.id.tv_status_label, badgeText)
            views.setViewVisibility(R.id.chronometer_timer, View.GONE)

            views.setViewVisibility(R.id.layout_speeds, View.GONE)

            views.setInt(R.id.btn_primary_action, "setBackgroundResource", R.drawable.bg_notif_btn_connect)
            views.setTextViewText(R.id.btn_primary_action, "▶ Connect")
            views.setOnClickPendingIntent(R.id.btn_primary_action, connectPendingIntent(context))
        }

        views.setOnClickPendingIntent(
            R.id.btn_previous,
            switchPendingIntent(context, ACTION_SWITCH_PREVIOUS, NOTIFICATION_PENDING_INTENT_PREVIOUS)
        )
        views.setOnClickPendingIntent(
            R.id.btn_next,
            switchPendingIntent(context, ACTION_SWITCH_NEXT, NOTIFICATION_PENDING_INTENT_NEXT)
        )
        return views
    }

    fun showIdleNotification(context: Context) {
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val contentPendingIntent = PendingIntent.getActivity(
            context, NOTIFICATION_PENDING_INTENT_CONTENT, Intent(context, MainActivity::class.java), flags
        )

        val selectedName = MmkvManager.getSelectServer()
            ?.let { MmkvManager.decodeServerConfig(it)?.remarks }
            ?: context.getString(R.string.app_name)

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

        val collapsedViews = buildCollapsedRemoteViews(
            context = context,
            serverTitle = selectedName,
            connected = false,
            connectedSince = 0L
        )
        val expandedViews = buildExpandedRemoteViews(
            context = context,
            serverTitle = selectedName,
            connected = false,
            connectedSince = 0L,
            proxyLine = "",
            directLine = ""
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setContentTitle(selectedName)
            .setContentText("Disconnected")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(false)
            .setColor(HYDRA_NOTIFICATION_COLOR)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)
            .build()

        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(IDLE_NOTIFICATION_ID, notification)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun createNotificationChannel(): String {
        val channelId = AppConfig.RAY_NG_CHANNEL_ID
        val service = getService() ?: return channelId
        NotificationHelper.ensureNotificationChannel(
            context = service,
            channelId = channelId,
            channelNameRes = R.string.notification_channel_service,
            importance = NotificationManager.IMPORTANCE_LOW,
        ) {
            lightColor = Color.DKGRAY
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        return channelId
    }

    private fun updateNotification(
        proxyLine: String,
        directLine: String,
        proxyTraffic: Long,
        directTraffic: Long
    ) {
        val service = getService() ?: return
        val builder = mBuilder ?: return

        if (proxyTraffic < NOTIFICATION_ICON_THRESHOLD && directTraffic < NOTIFICATION_ICON_THRESHOLD) {
            builder.setSmallIcon(R.drawable.ic_stat_name)
        } else if (proxyTraffic > directTraffic) {
            builder.setSmallIcon(R.drawable.ic_stat_proxy)
        } else {
            builder.setSmallIcon(R.drawable.ic_stat_direct)
        }

        val expandedViews = buildExpandedRemoteViews(
            context = service,
            serverTitle = currentServerTitle,
            connected = true,
            connectedSince = currentConnectedSince,
            proxyLine = proxyLine,
            directLine = directLine
        )
        builder.setCustomBigContentView(expandedViews)
        getNotificationManager()?.notify(NOTIFICATION_ID, builder.build())
    }

    private fun getNotificationManager(): NotificationManager? {
        if (mNotificationManager == null) {
            val service = getService() ?: return null
            mNotificationManager = service.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        }
        return mNotificationManager
    }

    private fun updateSpeedNotificationOnce(lastZeroSpeed: Boolean): Boolean {
        val queryTime = System.currentTimeMillis()
        val sinceLastQueryIn = (queryTime - lastQueryTime)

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

        getService()?.let { service ->
            val speeds = "${(proxyUplink / sinceLastQueryInSeconds).toLong()}," +
                    "${(proxyDownlink / sinceLastQueryInSeconds).toLong()}," +
                    "${(directUplink / sinceLastQueryInSeconds).toLong()}," +
                    "${(directDownlink / sinceLastQueryInSeconds).toLong()}"
            MessageHelper.sendMsg2UI(service, MSG_SPEED_UPDATE, speeds)
        }

        val notificationEnabled = MmkvManager.decodeSettingsBool(AppConfig.PREF_SPEED_ENABLED) == true
        if (notificationEnabled &&
            queryTime - lastNotificationUpdate >= NOTIFICATION_UPDATE_INTERVAL_MS &&
            (!zeroSpeed || !notificationShowedZero)
        ) {
            lastNotificationUpdate = queryTime
            notificationShowedZero = zeroSpeed
            val proxyUpStr = (proxyUplink / sinceLastQueryInSeconds).toLong().toSpeedString()
            val proxyDownStr = (proxyDownlink / sinceLastQueryInSeconds).toLong().toSpeedString()
            val directUpStr = (directUplink / sinceLastQueryInSeconds).toLong().toSpeedString()
            val directDownStr = (directDownlink / sinceLastQueryInSeconds).toLong().toSpeedString()

            val proxyLine = "$proxyUpStr ↑   $proxyDownStr ↓"
            val directLine = "$directUpStr ↑   $directDownStr ↓"
            updateNotification(proxyLine, directLine, proxyTotal, directTotal)
        }
        lastQueryTime = queryTime
        return zeroSpeed
    }

    private fun getService(): Service? {
        return CoreServiceManager.serviceControl?.get()?.getService()
    }
}
