package sh.slb.tacet

import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothProfile

// Only live connections are kept in memory. Device IDs never go to disk.
internal class HeadphoneConnections<T> {
	private val connected = mutableSetOf<T>()

	fun clear() = connected.clear()

	// A duplicate notification must not undo a manual Stop.
	fun onConnected(device: T, type: Int?): Boolean =
		isHeadset(type) && connected.add(device)

	fun onDisconnected(device: T, type: Int?, previous: Int): Boolean {
		if (previous != BluetoothProfile.STATE_CONNECTED &&
			previous != BluetoothProfile.STATE_DISCONNECTING
		) return false

		// The class can go missing when Bluetooth powers down. Conversely,
		// the process may have been recreated since the connection.
		val headset = connected.remove(device) || isHeadset(type)
		return headset && connected.isEmpty()
	}

	private fun isHeadset(type: Int?): Boolean = when (type) {
		BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
		BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
		BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE -> true
		else -> false
	}
}
