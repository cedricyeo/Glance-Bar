package com.ataglance.widget.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ataglance.widget.data.CommuteRepository
import com.ataglance.widget.data.ConnectedDevicesRepository
import com.ataglance.widget.data.Feature
import com.ataglance.widget.data.SettingsStore

/** Refreshes connected Bluetooth devices and the commute route time. */
class ExtrasRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = SettingsStore(applicationContext)
        val settings = store.load()
        val now = System.currentTimeMillis()
        store.markExtrasAttempt(now)

        var changed = false
        if (settings.isOn(Feature.CONNECTED_DEVICES)) {
            changed = runCatching {
                ConnectedDevicesRepository.refresh(applicationContext, now)
            }.getOrDefault(false) || changed
        }
        if (settings.isOn(Feature.COMMUTE) || settings.isOn(Feature.HOME_WORK)) {
            changed = runCatching {
                CommuteRepository.refresh(applicationContext, now)
            }.getOrDefault(false) || changed
        }
        if (changed) WidgetRenderer.updateAllWidgets(applicationContext)
        return Result.success()
    }
}
