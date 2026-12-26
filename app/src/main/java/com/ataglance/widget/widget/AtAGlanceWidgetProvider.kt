package com.ataglance.widget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.ataglance.widget.data.CalendarRepository
import com.ataglance.widget.data.Feature
import com.ataglance.widget.data.FitnessRepository
import com.ataglance.widget.data.SettingsStore

class AtAGlanceWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        WidgetUpdateScheduler.scheduleNextMinute(context)
        WidgetUpdateScheduler.refreshWeatherIfStale(context)
        WidgetUpdateScheduler.refreshFitnessIfStale(context)
        WidgetUpdateScheduler.refreshExtrasIfStale(context)
        WidgetRenderer.updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val store = SettingsStore(context)
        val settings = store.load()
        val weather = store.loadWeather()
        val now = System.currentTimeMillis()
        val calendarState = CalendarRepository.readState(
            context = context,
            enabled = settings.isOn(Feature.CALENDAR),
            now = now,
            showAllDay = settings.calendarShowAllDay,
            leadTime = settings.eventLeadTime,
            showAllEvents = settings.calendarShowAllEvents
        )
        val fitnessText = if (settings.isOn(Feature.FITNESS)) {
            FitnessRepository.widgetText(store.loadSteps(), now)
        } else {
            null
        }
        val views = WidgetRenderer.buildRemoteViews(
            context = context,
            settings = settings,
            weather = weather,
            calendarState = calendarState,
            now = now,
            options = newOptions,
            fitnessText = fitnessText
        )
        appWidgetManager.updateAppWidget(appWidgetId, views)
        WidgetUpdateScheduler.scheduleNextMinute(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.scheduleNextMinute(context)
        WidgetUpdateScheduler.schedulePeriodicWeather(context)
        WidgetUpdateScheduler.schedulePeriodicFitness(context)
        WidgetUpdateScheduler.refreshFitnessIfStale(context)
        WidgetUpdateScheduler.schedulePeriodicExtras(context)
        WidgetUpdateScheduler.refreshExtrasIfStale(context)
    }

    override fun onDisabled(context: Context) {
        WidgetUpdateScheduler.cancelMinuteTick(context)
        WidgetUpdateScheduler.cancelWeatherWork(context)
        WidgetUpdateScheduler.cancelFitnessWork(context)
        WidgetUpdateScheduler.cancelExtrasWork(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetUpdateScheduler.ACTION_MINUTE_TICK -> {
                WidgetRenderer.updateAllWidgets(context)
                WidgetUpdateScheduler.scheduleNextMinute(context)
                WidgetUpdateScheduler.refreshFitnessIfStale(context)
                WidgetUpdateScheduler.refreshExtrasIfStale(context)
            }

            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                WidgetRenderer.updateAllWidgets(context)
                WidgetUpdateScheduler.scheduleNextMinute(context)
                WidgetUpdateScheduler.refreshWeatherIfStale(context)
                WidgetUpdateScheduler.refreshFitnessIfStale(context)
                WidgetUpdateScheduler.refreshExtrasIfStale(context)
            }
        }
    }
}
