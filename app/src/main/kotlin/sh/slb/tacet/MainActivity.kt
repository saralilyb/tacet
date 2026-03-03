package sh.slb.tacet

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

	private val notificationPermissionLauncher = registerForActivityResult(
		ActivityResultContracts.RequestPermission()
	) { /* result not needed — service works regardless */ }

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		if (Build.VERSION.SDK_INT >= 33 &&
			checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
		) {
			notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
		}

		setContent {
			TacetTheme {
				Surface(
					modifier = Modifier.fillMaxSize(),
					color = MaterialTheme.colorScheme.background,
				) {
					TacetScreen()
				}
			}
		}
	}
}

@Composable
private fun TacetTheme(content: @Composable () -> Unit) {
	val context = LocalContext.current
	val colorScheme = if (Build.VERSION.SDK_INT >= 31) {
		dynamicDarkColorScheme(context)
	} else {
		darkColorScheme()
	}
	MaterialTheme(colorScheme = colorScheme, content = content)
}

@Composable
private fun TacetScreen() {
	val context = LocalContext.current
	var running by remember { mutableStateOf(SilentAudioService.isRunning) }

	val prefs = remember {
		context.getSharedPreferences("tacet", Context.MODE_PRIVATE)
	}
	var startOnBoot by remember {
		mutableStateOf(prefs.getBoolean("start_on_boot", false))
	}

	LaunchedEffect(Unit) {
		while (true) {
			delay(500)
			running = SilentAudioService.isRunning
		}
	}

	Column(
		modifier = Modifier
			.fillMaxSize()
			.padding(32.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Center,
	) {
		Text(
			text = "Tacet",
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onBackground,
		)

		Spacer(modifier = Modifier.height(8.dp))

		Text(
			text = "Keeps Bluetooth A2DP stream open\nby playing inaudible silence.",
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)

		Spacer(modifier = Modifier.height(32.dp))

		if (running) {
			Button(onClick = {
				val intent = Intent(context, SilentAudioService::class.java).apply {
					action = SilentAudioService.ACTION_STOP
				}
				context.startService(intent)
			}) {
				Text("Stop")
			}
		} else {
			OutlinedButton(onClick = {
				val intent = Intent(context, SilentAudioService::class.java)
				context.startForegroundService(intent)
			}) {
				Text("Start")
			}
		}

		Spacer(modifier = Modifier.height(8.dp))

		Text(
			text = if (running) "Running" else "Stopped",
			style = MaterialTheme.typography.bodySmall,
			color = if (running) {
				MaterialTheme.colorScheme.primary
			} else {
				MaterialTheme.colorScheme.onSurfaceVariant
			},
		)

		Spacer(modifier = Modifier.height(24.dp))

		Row(
			modifier = Modifier.fillMaxWidth(),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Checkbox(
				checked = startOnBoot,
				onCheckedChange = { checked ->
					startOnBoot = checked
					prefs.edit().putBoolean("start_on_boot", checked).apply()
				},
			)
			Text(
				text = "Start on boot",
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onBackground,
			)
		}
	}
}
