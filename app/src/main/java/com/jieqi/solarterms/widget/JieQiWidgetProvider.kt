package com.jieqi.solarterms.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

/**
 * 桌面小组件：显示当前节气、交节日期、当前物候，以及下一个节气的倒计时。
 *
 * 刷新时机由 [WidgetUpdater.scheduleNext] 通过 AlarmManager 精确安排：
 * 下一个交节时刻 或 次日零点（两者取近者）。
 */
class JieQiWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds)
        WidgetUpdater.scheduleNext(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdater.updateAll(context)
        WidgetUpdater.scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        WidgetUpdater.cancelScheduledRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                WidgetUpdater.updateAll(context)
                WidgetUpdater.scheduleNext(context)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.jieqi.solarterms.action.REFRESH_WIDGET"
        const val ALARM_REQUEST_CODE = 20261
    }
}