package sh.slb.tacet

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.edit

class HeadphoneReceiver : BroadcastReceiver() {
	override fun onReceive(context: Context, intent: Intent) {
		if (intent.action != BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED) return
		if (!enabled(context)) return
		val device = IntentCompat.getParcelableExtra(
			intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java,
		) ?: return

		when (intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)) {
			BluetoothProfile.STATE_CONNECTED -> onConnected(context, device)
			BluetoothProfile.STATE_DISCONNECTED -> {
				val previous = intent.getIntExtra(
					BluetoothProfile.EXTRA_PREVIOUS_STATE, -1,
				)
				if (headphones.onDisconnected(device, device.audioClass(), previous)) {
					clearConnections(context)
					SilentAudioService.stop(context)
				}
			}
		}
	}

	companion object {
		private const val KEY = "follow_headphones"

		private val headphones = HeadphoneConnections<BluetoothDevice>()
		private var radioReceiver: BroadcastReceiver? = null

		fun hasPermission(context: Context): Boolean =
			Build.VERSION.SDK_INT < 31 || context.checkSelfPermission(
				Manifest.permission.BLUETOOTH_CONNECT,
			) == PackageManager.PERMISSION_GRANTED

		fun enabled(context: Context): Boolean =
			context.getSharedPreferences("tacet", Context.MODE_PRIVATE)
				.getBoolean(KEY, false) && hasPermission(context)

		fun setEnabled(context: Context, enabled: Boolean) {
			context.getSharedPreferences("tacet", Context.MODE_PRIVATE)
				.edit { putBoolean(KEY, enabled) }
			clearConnections(context)
			if (enabled) checkConnected(context.applicationContext)
		}

		private fun onConnected(context: Context, device: BluetoothDevice) {
			if (headphones.onConnected(device, device.audioClass())) {
				watchRadio(context.applicationContext)
				SilentAudioService.start(context)
			}
		}

		// Android can shut down A2DP without sending a final disconnect.
		// Watch the adapter only while we have a headphone connection.
		private fun watchRadio(context: Context) {
			if (radioReceiver != null) return
			val receiver = object : BroadcastReceiver() {
				override fun onReceive(context: Context, intent: Intent) {
					if (intent.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
					val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1)
					if (state != BluetoothAdapter.STATE_OFF) return
					clearConnections(context)
					if (enabled(context)) SilentAudioService.stop(context)
				}
			}
			ContextCompat.registerReceiver(
				context, receiver,
				IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
				ContextCompat.RECEIVER_EXPORTED,
			)
			radioReceiver = receiver
		}

		private fun clearConnections(context: Context) {
			headphones.clear()
			radioReceiver?.let { context.applicationContext.unregisterReceiver(it) }
			radioReceiver = null
		}

		@SuppressLint("MissingPermission")
		private fun BluetoothDevice.audioClass(): Int? = try {
			bluetoothClass?.deviceClass
		} catch (_: SecurityException) {
			// Permission was revoked between the check and the call.
			null
		}

		// Enabling the option with headphones already connected shouldn't
		// require the user to disconnect them first.
		@SuppressLint("MissingPermission")
		private fun checkConnected(context: Context) {
			if (!hasPermission(context)) return
			val manager = context.getSystemService(BluetoothManager::class.java)
			val adapter = manager?.adapter ?: return
			val listener = object : BluetoothProfile.ServiceListener {
				override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
					try {
						if (!enabled(context)) return
						for (device in proxy.connectedDevices) {
							onConnected(context, device)
						}
					} catch (_: SecurityException) {
						// Permission was revoked while binding.
					} finally {
						adapter.closeProfileProxy(profile, proxy)
					}
				}

				override fun onServiceDisconnected(profile: Int) = Unit
			}
			try {
				if (adapter.isEnabled) {
					adapter.getProfileProxy(context, listener, BluetoothProfile.A2DP)
				}
			} catch (_: SecurityException) {
				// Access changed while opening the profile.
			}
		}
	}
}
