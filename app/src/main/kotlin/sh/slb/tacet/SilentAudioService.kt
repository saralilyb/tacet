package sh.slb.tacet

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SilentAudioService : Service() {

	companion object {
		const val ACTION_STOP = "sh.slb.tacet.STOP"
		const val CHANNEL_ID = "silent_audio"
		const val NOTIFICATION_ID = 1

		@Volatile
		var isRunning = false
			private set
	}

	private val serviceScope = CoroutineScope(Dispatchers.IO + Job())
	private var audioTrack: AudioTrack? = null

	override fun onBind(intent: Intent?): IBinder? = null

	override fun onCreate() {
		super.onCreate()
		createNotificationChannel()
	}

	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
		if (intent?.action == ACTION_STOP) {
			stopSelf()
			return START_NOT_STICKY
		}

		startForeground(NOTIFICATION_ID, buildNotification())
		isRunning = true
		startSilentPlayback()

		return START_NOT_STICKY
	}

	override fun onDestroy() {
		isRunning = false
		serviceScope.cancel()
		audioTrack?.let {
			it.stop()
			it.release()
		}
		audioTrack = null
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

			audioTrack = track
			track.play()

			val silence = ByteArray(bufferSize)
			while (isRunning) {
				track.write(silence, 0, silence.size)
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
		val stopIntent = Intent(this, SilentAudioService::class.java).apply {
			action = ACTION_STOP
		}
		val stopPending = PendingIntent.getService(
			this,
			0,
			stopIntent,
			PendingIntent.FLAG_IMMUTABLE,
		)

		return Notification.Builder(this, CHANNEL_ID)
			.setContentTitle(getString(R.string.notification_title))
			.setContentText(getString(R.string.notification_text))
			.setSmallIcon(R.drawable.ic_notification)
			.setOngoing(true)
			.addAction(
				Notification.Action.Builder(
					null,
					getString(R.string.action_stop),
					stopPending,
				).build()
			)
			.build()
	}
}
