package sh.slb.tacet

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SilentAudioService : Service() {

	companion object {
		private const val CHANNEL_ID = "silent_audio"
		private const val NOTIFICATION_ID = 1

		private val playing = MutableStateFlow(false)
		val running = playing.asStateFlow()

		fun start(context: Context) {
			try {
				context.startForegroundService(Intent(context, SilentAudioService::class.java))
			} catch (e: IllegalStateException) {
				if (Build.VERSION.SDK_INT < 31 || e !is ForegroundServiceStartNotAllowedException) {
					throw e
				}
				Log.w("Tacet", "Android blocked background playback")
			}
		}

		fun stop(context: Context): Boolean =
			context.stopService(Intent(context, SilentAudioService::class.java))
	}

	private val serviceScope = CoroutineScope(Dispatchers.IO + Job())

	override fun onBind(intent: Intent?): IBinder? = null

	override fun onCreate() {
		super.onCreate()
		createNotificationChannel()
	}

	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
		if (running.value) return START_NOT_STICKY
		startForeground(NOTIFICATION_ID, buildNotification())
		playing.value = true
		TacetWidget.refresh(this)
		startSilentPlayback()

		return START_NOT_STICKY
	}

	override fun onDestroy() {
		serviceScope.cancel()
		playing.value = false
		TacetWidget.refresh(this)
		super.onDestroy()
	}

	private fun startSilentPlayback() {
		serviceScope.launch {
			val sampleRate = 44100
			val bufferSize = AudioTrack.getMinBufferSize(
				sampleRate,
				AudioFormat.CHANNEL_OUT_MONO,
				AudioFormat.ENCODING_PCM_16BIT,
			)

			val track = AudioTrack.Builder()
				.setAudioAttributes(
					AudioAttributes.Builder()
						.setUsage(AudioAttributes.USAGE_MEDIA)
						.setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
						.build()
				)
				.setAudioFormat(
					AudioFormat.Builder()
						.setSampleRate(sampleRate)
						.setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
						.setEncoding(AudioFormat.ENCODING_PCM_16BIT)
						.build()
				)
				.setBufferSizeInBytes(bufferSize)
				.setTransferMode(AudioTrack.MODE_STREAM)
				.build()

			try {
				track.play()
				val silence = ByteArray(bufferSize)
				while (isActive) {
					if (track.write(silence, 0, silence.size) < 0) {
						stopSelf()
						break
					}
				}
			} finally {
				track.release()
			}
		}
	}

	private fun createNotificationChannel() {
		val channel = NotificationChannel(
			CHANNEL_ID,
			getString(R.string.channel_name),
			NotificationManager.IMPORTANCE_LOW,
		)
		channel.setShowBadge(false)
		getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
	}

	private fun buildNotification(): Notification {
		return Notification.Builder(this, CHANNEL_ID)
			.setContentTitle(getString(R.string.notification_title))
			.setContentText(getString(R.string.notification_text))
			.setSmallIcon(R.drawable.ic_notification)
			.setOngoing(true)
			.addAction(
				Notification.Action.Builder(
					null,
					getString(R.string.action_stop),
					TacetWidget.stopAction(this),
				).build()
			)
			.build()
	}
}
