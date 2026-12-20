package com.jieqi.solarterms.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.jieqi.solarterms.MainActivity
import com.jieqi.solarterms.R
import com.jieqi.solarterms.SeasonTheme
import com.jieqi.solarterms.data.TermRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

/** 负责构建小组件界面与管理刷新闹钟 */
object WidgetUpdater {

    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val ids = manager.getAppWidgetIds(
            ComponentName(appContext, JieQiWidgetProvider::class.java)
        )
        if (ids.isNotEmpty()) {
            updateWidgets(appContext, manager, ids)
        }
    }

    fun updateWidgets(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        val appContext = context.applicationContext
        val views = buildViews(appContext, System.currentTimeMillis())
        widgetIds.forEach { id -> manager.updateAppWidget(id, views) }
    }

    /** 构建一个小组件的 RemoteViews（也便于单独测试） */
    fun buildViews(context: Context, nowMillis: Long): RemoteViews {
        val calc = TermRepository.calculator(context)
        val occ = calc.current(nowMillis)
        val next = calc.next(nowMillis)
        val term = TermRepository.byCalendarIndex(context, occ.calendarIndex)
        val nextTerm = TermRepository.byCalendarIndex(context, next.calendarIndex)
        val palette = SeasonTheme.of(term.season)

        val occTime = calc.localDateTime(occ.timeMillis)
        val nextTime = calc.localDateTime(next.timeMillis)
        val days = calc.daysBetween(nowMillis, next.timeMillis)
        val houIdx = calc.houIndex(occ, nowMillis)
        val houLabel = "${term.houLabels[houIdx]} · ${term.hou[houIdx].name}"

        val subText = when {
            days >= 2L -> "距「${nextTerm.name}」还有 $days 天 · $houLabel"
            days == 1L -> "明日 ${hhmm(nextTime)} 交「${nextTerm.name}」 · $houLabel"
            else -> "今日 ${hhmm(nextTime)} 交「${nextTerm.name}」 · $houLabel"
        }

        val views = RemoteViews(context.packageName, R.layout.widget_jieqi)
        views.setImageViewResource(R.id.widget_bg, palette.widgetBackground)
        views.setTextViewText(R.id.widget_label, "廿四节气 · ${term.season}")
        views.setTextViewText(R.id.widget_date, "${occTime.monthValue}月${occTime.dayOfMonth}日 ${hhmm(occTime)} 交节")
        views.setTextViewText(R.id.widget_name, term.name)
        views.setTextViewText(R.id.widget_pinyin, term.pinyin)
        views.setTextViewText(R.id.widget_sub, subText)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
        return views
    }

    /**
     * 安排下一次刷新：取 “下一个交节时刻” 与 “次日零点” 中较早者。
     * 有精确闹钟权限时用 setExactAndAllowWhileIdle，否则用 10 分钟窗口的 setWindow。
     */
    fun scheduleNext(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val calc = TermRepository.calculator(appContext)
        val now = System.currentTimeMillis()
        val nextTerm = calc.next(now)
        val nextMidnight = LocalDate.now(calc.zone)
            .plusDays(1)
            .atStartOfDay(calc.zone)
            .toInstant()
            .toEpochMilli() + 1_000L
        val triggerAt = minOf(nextTerm.timeMillis + 1_000L, nextMidnight)
        val pendingIntent = refreshPendingIntent(appContext)

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setWindow(AlarmManager.RTC_WAKEUP, triggerAt, 10 * 60 * 1000L, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setWindow(AlarmManager.RTC_WAKEUP, triggerAt, 10 * 60 * 1000L, pendingIntent)
        }
    }

    fun cancelScheduledRefresh(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(refreshPendingIntent(appContext))
    }

    private fun refreshPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, JieQiWidgetProvider::class.java).setAction(JieQiWidgetProvider.ACTION_REFRESH)
        return PendingIntent.getBroadcast(
            context,
            JieQiWidgetProvider.ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun hhmm(t: LocalDateTime): String = String.format(Locale.CHINA, "%02d:%02d", t.hour, t.minute)
}