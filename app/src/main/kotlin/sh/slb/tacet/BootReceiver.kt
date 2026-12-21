package sh.slb.tacet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver : BroadcastReceiver() {

	override fun onReceive(context: Context, intent: Intent) {
		if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
		// Android 15 disallows media playback services from BOOT_COMPLETED.
		if (Build.VERSION.SDK_INT >= 35) return

		val prefs = context.getSharedPreferences("tacet", Context.MODE_PRIVATE)
		if (!prefs.getBoolean("start_on_boot", false)) return

		SilentAudioService.start(context)
	}
}
