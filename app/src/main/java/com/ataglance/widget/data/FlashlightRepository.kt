package com.ataglance.widget.data

import android.content.Context
import android.provider.Settings

/**
 * Reads the flashlight state that Android SystemUI keeps in system settings.
 * Returns null on phones that do not publish the value.
 */
object FlashlightRepository {

    fun isTorchOn(context: Context): Boolean? = runCatching {
        Settings.System.getInt(context.contentResolver, "flashlight_enabled") != 0
    }.getOrNull()
}
