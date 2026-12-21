package sh.slb.tacet

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class TacetWidget : AppWidgetProvider() {
	override fun onReceive(context: Context, intent: Intent) {
		if (intent.action != ACTION_STOP) {
			super.onReceive(context, intent)
			return
		}

		// The launcher can still show "On" if Android killed the process
		// without calling onDestroy. A Stop tap must never start playback.
		if (!SilentAudioService.stop(context)) refresh(context)
	}

	override fun onUpdate(
		context: Context,
		manager: AppWidgetManager,
		ids: IntArray,
	) {
		update(context, manager, ids)
	}

	companion object {
		private const val ACTION_STOP = "sh.slb.tacet.STOP"

		fun stopAction(context: Context): PendingIntent {
			val intent = Intent(context, TacetWidget::class.java).apply {
				action = ACTION_STOP
			}
			return PendingIntent.getBroadcast(
				context, 0, intent, PendingIntent.FLAG_IMMUTABLE,
			)
		}

		fun refresh(context: Context) {
			val manager = AppWidgetManager.getInstance(context)
			val provider = ComponentName(context, TacetWidget::class.java)
			update(context, manager, manager.getAppWidgetIds(provider))
		}

		private fun update(
			context: Context,
			manager: AppWidgetManager,
			ids: IntArray,
		) {
			if (ids.isEmpty()) return

			val running = SilentAudioService.running.value
			val toggle = if (running) {
				stopAction(context)
			} else {
				PendingIntent.getForegroundService(
					context,
					0,
					Intent(context, SilentAudioService::class.java),
					PendingIntent.FLAG_IMMUTABLE,
				)
			}
			val label = if (running) R.string.widget_on else R.string.widget_off
			val color = if (running) R.color.widget_on else R.color.widget_off
			val description = if (running) R.string.widget_stop else R.string.widget_start
			val views = RemoteViews(context.packageName, R.layout.tacet_widget)
			views.setTextViewText(R.id.state, context.getString(label))
			views.setTextColor(R.id.state, context.getColor(color))
			views.setContentDescription(R.id.toggle, context.getString(description))
			views.setOnClickPendingIntent(R.id.toggle, toggle)
			manager.updateAppWidget(ids, views)
		}
	}
}
