package sh.slb.tacet

import android.bluetooth.BluetoothClass.Device
import android.bluetooth.BluetoothProfile
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HeadphoneConnectionsTest {
	private val headphones = HeadphoneConnections<String>()
	private val buds = Device.AUDIO_VIDEO_HEADPHONES

	@Test
	fun startsForHeadphonesAndHeadsets() {
		assertTrue(headphones.onConnected("a", buds))
		assertTrue(headphones.onConnected("b", Device.AUDIO_VIDEO_WEARABLE_HEADSET))
		assertTrue(headphones.onConnected("c", Device.AUDIO_VIDEO_HANDSFREE))
	}

	@Test
	fun ignoresOtherDevicesInBothDirections() {
		for (type in listOf(
			Device.AUDIO_VIDEO_LOUDSPEAKER,
			Device.AUDIO_VIDEO_CAR_AUDIO,
			Device.PERIPHERAL_KEYBOARD,
			null,
		)) {
			assertFalse(headphones.onConnected("a", type))
			assertFalse(headphones.onDisconnected("a", type, BluetoothProfile.STATE_CONNECTED))
		}
	}

	@Test
	fun aManualStopLastsUntilTheNextConnection() {
		assertTrue(headphones.onConnected("a", buds))
		assertFalse(headphones.onConnected("a", buds))
		assertTrue(headphones.onDisconnected("a", buds, BluetoothProfile.STATE_CONNECTED))
		assertTrue(headphones.onConnected("a", buds))
	}

	@Test
	fun stopsOnlyAfterTheLastPairDisconnectsEvenDuringRadioShutdown() {
		headphones.onConnected("a", buds)
		headphones.onConnected("b", buds)
		assertFalse(headphones.onDisconnected("a", buds, BluetoothProfile.STATE_CONNECTED))
		assertTrue(headphones.onDisconnected("b", null, BluetoothProfile.STATE_DISCONNECTING))
	}

	@Test
	fun aFailedConnectionDoesNotStopManualPlayback() {
		assertFalse(headphones.onDisconnected("a", buds, BluetoothProfile.STATE_CONNECTING))
		assertFalse(headphones.onDisconnected("a", buds, -1))
	}

	@Test
	fun aRestartedProcessRecognizesAnExistingConnection() {
		assertTrue(headphones.onDisconnected("a", buds, BluetoothProfile.STATE_CONNECTED))
	}

	@Test
	fun turningAutomationOffForgetsLiveConnections() {
		headphones.onConnected("a", buds)
		headphones.clear()
		assertTrue(headphones.onConnected("a", buds))
	}
}
