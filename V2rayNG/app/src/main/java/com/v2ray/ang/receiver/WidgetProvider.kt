package com.v2ray.ang.receiver

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.CoreServiceManager
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.extension.toast
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.NotificationManager

class WidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        updateWidgetBackground(context, appWidgetManager, appWidgetIds, CoreServiceManager.isRunning())
    }

    private fun updateWidgetBackground(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        isRunning: Boolean
    ) {
        val remoteViews = RemoteViews(context.packageName, R.layout.widget_switch)
        val intent = Intent(context, WidgetProvider::class.java)
        intent.action = AppConfig.BROADCAST_ACTION_WIDGET_CLICK
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            R.id.layout_switch,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        remoteViews.setOnClickPendingIntent(R.id.layout_switch, pendingIntent)

        val serverName = MmkvManager.getSelectServer()
            ?.let { MmkvManager.decodeServerConfig(it)?.remarks }
            ?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.app_name)

        remoteViews.setTextViewText(R.id.tv_widget_server, serverName)

        if (isRunning) {
            remoteViews.setInt(R.id.image_switch, "setImageResource", R.drawable.ic_stop_24dp)
            remoteViews.setInt(R.id.layout_background, "setBackgroundResource", R.drawable.bg_widget_btn_active)
            remoteViews.setInt(R.id.layout_switch, "setBackgroundResource", R.drawable.bg_widget_hydra_active)
            remoteViews.setTextViewText(R.id.tv_widget_status, context.getString(R.string.hydra_status_connected))
            remoteViews.setTextColor(R.id.tv_widget_status, 0xFF14B8A6.toInt())
        } else {
            remoteViews.setInt(R.id.image_switch, "setImageResource", R.drawable.ic_play_24dp)
            remoteViews.setInt(R.id.layout_background, "setBackgroundResource", R.drawable.bg_widget_btn_inactive)
            remoteViews.setInt(R.id.layout_switch, "setBackgroundResource", R.drawable.bg_widget_hydra_inactive)
            remoteViews.setTextViewText(R.id.tv_widget_status, context.getString(R.string.hydra_status_disconnected))
            remoteViews.setTextColor(R.id.tv_widget_status, 0xFF64748B.toInt())
        }

        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (AppConfig.BROADCAST_ACTION_WIDGET_CLICK == intent.action) {
            if (CoreServiceManager.isRunning()) {
                LauncherManager.stopService(context)
            } else {
                LauncherManager.startServiceFromToggle(context)
            }
        } else if (NotificationManager.ACTION_SWITCH_NEXT == intent.action) {
            switchServer(context, 1)
        } else if (NotificationManager.ACTION_SWITCH_PREVIOUS == intent.action) {
            switchServer(context, -1)
        } else if (AppConfig.BROADCAST_ACTION_ACTIVITY == intent.action) {
            AppWidgetManager.getInstance(context)?.let { manager ->
                when (intent.getIntExtra("key", 0)) {
                    AppConfig.MSG_STATE_RUNNING, AppConfig.MSG_STATE_START_SUCCESS -> {
                        updateWidgetBackground(
                            context, manager, manager.getAppWidgetIds(ComponentName(context, WidgetProvider::class.java)),
                            true
                        )
                    }

                    AppConfig.MSG_STATE_NOT_RUNNING, AppConfig.MSG_STATE_START_FAILURE, AppConfig.MSG_STATE_STOP_SUCCESS -> {
                        updateWidgetBackground(
                            context, manager, manager.getAppWidgetIds(ComponentName(context, WidgetProvider::class.java)),
                            false
                        )
                    }
                }
            }
        }
    }

    private fun switchServer(context: Context, step: Int) {
        val servers = MmkvManager.decodeAllServerList()
        if (servers.size < 2) {
            context.toast("Add at least two configs to switch")
            return
        }
        val current = servers.indexOf(MmkvManager.getSelectServer())
        val target = if (current < 0) {
            if (step > 0) 0 else servers.lastIndex
        } else {
            Math.floorMod(current + step, servers.size)
        }
        MmkvManager.setSelectServer(servers[target])

        if (CoreServiceManager.isRunning()) {
            LauncherManager.restartService(context)
        } else {
            NotificationManager.showIdleNotification(context)
        }
    }
}
