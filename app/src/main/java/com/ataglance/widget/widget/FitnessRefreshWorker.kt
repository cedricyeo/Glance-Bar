package com.ataglance.widget.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ataglance.widget.data.Feature
import com.ataglance.widget.data.FitnessRepository
import com.ataglance.widget.data.SettingsStore

class FitnessRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = SettingsStore(applicationContext)
        val settings = store.load()
        if (!settings.isOn(Feature.FITNESS)) return Result.success()

        val saved = runCatching { FitnessRepository.refresh(applicationContext) }.getOrDefault(false)
        if (saved) WidgetRenderer.updateAllWidgets(applicationContext)
        return Result.success()
    }
}
