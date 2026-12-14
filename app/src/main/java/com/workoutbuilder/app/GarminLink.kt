package com.workoutbuilder.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.garmin.android.connectiq.ConnectIQ
import com.garmin.android.connectiq.IQApp
import com.garmin.android.connectiq.IQDevice
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Talks to the watch app through Garmin Connect, using Garmin's Connect IQ Mobile SDK.
 *
 * Messages (see watch/source/Sync.mc for the other side):
 *   watch -> phone  {"t": "sync"}               -> we answer with the workouts
 *   watch -> phone  {"t": "done", "id": id}     -> workout finished on the watch
 *   phone -> watch  {"t": "workouts", "w": [...]}
 */
class GarminLink(
    private val context: Context,
    private val onSyncRequested: () -> Unit,
    private val onWorkoutDone: (String) -> Unit,
) {
    companion object {
        /** Must match the id in watch/manifest.xml. */
        const val WATCH_APP_ID = "76932ae87f1048929b5605a5701cb424"
        private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    }

    var status by mutableStateOf("Connecting to Garmin Connect…")
        private set

    private val main = Handler(Looper.getMainLooper())
    private val app = IQApp(WATCH_APP_ID)
    private var ciq: ConnectIQ? = null
    private var ready = false
    private val registered = mutableSetOf<Long>()

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else main.post(block)
    }

    fun start() {
        try {
            val c = ConnectIQ.getInstance(context, ConnectIQ.IQConnectType.WIRELESS)
            ciq = c
            c.initialize(context, false, object : ConnectIQ.ConnectIQListener {
                override fun onSdkReady() = onMain {
                    ready = true
                    registerDevices()
                    // Opening the phone app pushes the latest workouts if the watch app is open.
                    onSyncRequested()
                }

                override fun onInitializeError(errStatus: ConnectIQ.IQSdkErrorStatus?) = onMain {
                    ready = false
                    status = when (errStatus) {
                        ConnectIQ.IQSdkErrorStatus.GCM_NOT_INSTALLED -> "Garmin Connect isn't installed"
                        ConnectIQ.IQSdkErrorStatus.GCM_UPGRADE_NEEDED -> "Garmin Connect needs an update"
                        else -> "Couldn't reach Garmin Connect ($errStatus)"
                    }
                }

                override fun onSdkShutDown() = onMain { ready = false }
            })
        } catch (e: Exception) {
            status = "Couldn't start the Garmin link"
        }
    }

    fun stop() {
        try {
            ciq?.unregisterAllForEvents()
            ciq?.shutdown(context)
        } catch (_: Exception) {
        }
        ready = false
    }

    private fun registerDevices() {
        val c = ciq ?: return
        val devices: List<IQDevice> = try {
            c.knownDevices.orEmpty()
        } catch (e: Exception) {
            emptyList()
        }
        if (devices.isEmpty()) {
            status = "No Garmin watch paired in Garmin Connect"
            return
        }
        devices.forEach { device ->
            if (device.deviceIdentifier in registered) return@forEach
            try {
                c.registerForDeviceEvents(device) { _, _ -> onMain { refreshStatus() } }
                c.registerForAppEvents(device, app) { _, _, messages, _ -> onMain { handle(messages) } }
                registered += device.deviceIdentifier
            } catch (_: Exception) {
            }
        }
        refreshStatus()
    }

    private fun connectedDevices(): List<IQDevice> = try {
        ciq?.connectedDevices.orEmpty()
    } catch (e: Exception) {
        emptyList()
    }

    private fun refreshStatus() {
        if (!status.startsWith("Synced")) {
            status = if (connectedDevices().isEmpty()) "Watch not connected" else "Watch connected"
        }
    }

    private fun handle(messages: List<Any?>?) {
        messages.orEmpty().forEach { m ->
            val map = m as? Map<*, *> ?: return@forEach
            when (map["t"]) {
                "sync" -> onSyncRequested()
                "done" -> (map["id"] as? String)?.let(onWorkoutDone)
            }
        }
    }

    /** Sends [payload] to the watch app on every connected watch. */
    fun send(payload: Any) {
        val c = ciq ?: return
        if (!ready) return
        val devices = connectedDevices()
        if (devices.isEmpty()) {
            status = "Watch not connected"
            return
        }
        devices.forEach { device ->
            try {
                c.sendMessage(device, app, payload) { _, _, result ->
                    onMain {
                        status = if (result == ConnectIQ.IQMessageStatus.SUCCESS) {
                            "Synced " + LocalTime.now().format(timeFormat)
                        } else {
                            "Sync didn't go through (${result.toString().lowercase().replace('_', ' ')})"
                        }
                    }
                }
            } catch (e: Exception) {
                status = "Sync didn't go through"
            }
        }
    }
}
