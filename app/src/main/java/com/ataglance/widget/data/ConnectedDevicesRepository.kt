package com.ataglance.widget.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

object ConnectedDevicesRepository {

    /** How long the "device connected" alert stays on the widget. */
    const val ALERT_DURATION_MS = 2L * 60L * 1000L

    fun connectedAlert(name: String): String = "$name connected"

    /** Returns the alert text only while its short display window is open. */
    fun alertText(text: String?, until: Long, now: Long): String? =
        text?.takeIf { it.isNotBlank() && now < until }

    fun requiredPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Manifest.permission.BLUETOOTH_CONNECT
        } else {
            Manifest.permission.BLUETOOTH
        }

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, requiredPermission()) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun connectedAudioName(context: Context): String? {
        if (!hasPermission(context)) return null
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return null
        if (!adapter.isEnabled) return null
        val a2dp = profileDeviceName(context, adapter, BluetoothProfile.A2DP)
        if (!a2dp.isNullOrBlank()) return a2dp
        return profileDeviceName(context, adapter, BluetoothProfile.HEADSET)
    }

    @SuppressLint("MissingPermission")
    private suspend fun profileDeviceName(
        context: Context,
        adapter: BluetoothAdapter,
        profile: Int
    ): String? = withTimeoutOrNull(2000L) {
        suspendCancellableCoroutine { cont ->
            val listener = object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profileType: Int, proxy: BluetoothProfile) {
                    val name = runCatching { proxy.connectedDevices.firstOrNull()?.name }
                        .getOrNull()?.takeIf { it.isNotBlank() }
                    runCatching { adapter.closeProfileProxy(profileType, proxy) }
                    if (cont.isActive) cont.resume(name)
                }

                override fun onServiceDisconnected(profileType: Int) {
                    if (cont.isActive) cont.resume(null)
                }
            }
            val started = runCatching { adapter.getProfileProxy(context, listener, profile) }
                .getOrDefault(false)
            if (!started && cont.isActive) cont.resume(null)
        }
    }

    /**
     * Saves the connected audio device name. A new connection also starts a
     * short alert, which is cleared when it ends or the device disconnects.
     */
    suspend fun refresh(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        val store = SettingsStore(context)
        if (!store.load().isOn(Feature.CONNECTED_DEVICES)) return false
        val name = connectedAudioName(context)
        val oldName = store.loadDeviceText()
        val oldAlert = store.loadDeviceAlert()
        val oldUntil = store.loadDeviceAlertUntil()
        val alertActive = alertText(oldAlert, oldUntil, now) != null
        val alert: String?
        val until: Long
        when {
            name == null -> {
                alert = null
                until = 0L
            }
            name != oldName -> {
                alert = connectedAlert(name)
                until = now + ALERT_DURATION_MS
            }
            alertActive -> {
                // Same device: keep the alert until it runs out, do not extend it.
                alert = oldAlert
                until = oldUntil
            }
            else -> {
                alert = null
                until = oldUntil
            }
        }
        if (name == oldName && alert == oldAlert && until == oldUntil) return false
        store.saveDevice(name, alert, until, now)
        return true
    }
}
