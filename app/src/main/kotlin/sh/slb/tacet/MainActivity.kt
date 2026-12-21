package sh.slb.tacet

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {

	private val notificationPermissionLauncher = registerForActivityResult(
		ActivityResultContracts.RequestPermission()
	) { /* result not needed — service works regardless */ }

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		TacetWidget.refresh(this)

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
	val running by SilentAudioService.running.collectAsStateWithLifecycle()

	val prefs = remember {
		context.getSharedPreferences("tacet", Context.MODE_PRIVATE)
	}
	var startOnBoot by remember {
		mutableStateOf(prefs.getBoolean("start_on_boot", false))
	}

	Column(
		modifier = Modifier
			.fillMaxSize()
			.safeDrawingPadding()
			.verticalScroll(rememberScrollState())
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
			Button(onClick = { SilentAudioService.stop(context) }) {
				Text(stringResource(R.string.action_stop))
			}
		} else {
			OutlinedButton(onClick = { SilentAudioService.start(context) }) {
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

		if (Build.VERSION.SDK_INT < 35) {
			Option(
				label = "Start on boot",
				checked = startOnBoot,
			) { checked ->
				startOnBoot = checked
				prefs.edit { putBoolean("start_on_boot", checked) }
			}
		}
		HeadphoneOption()
	}
}

@Composable
private fun HeadphoneOption() {
	val context = LocalContext.current
	var enabled by remember { mutableStateOf(HeadphoneReceiver.enabled(context)) }
	var denied by remember { mutableStateOf(false) }
	LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
		enabled = HeadphoneReceiver.enabled(context)
		if (HeadphoneReceiver.hasPermission(context)) denied = false
	}

	val permission = rememberLauncherForActivityResult(
		ActivityResultContracts.RequestPermission(),
	) { granted ->
		denied = !granted
		enabled = granted
		HeadphoneReceiver.setEnabled(context, granted)
	}

	Option(
		label = stringResource(R.string.follow_headphones),
		checked = enabled,
		detail = stringResource(
			if (denied) R.string.headphone_permission else R.string.headphone_detail,
		),
	) { checked ->
		if (checked && Build.VERSION.SDK_INT >= 31 &&
			!HeadphoneReceiver.hasPermission(context)
		) {
			permission.launch(Manifest.permission.BLUETOOTH_CONNECT)
		} else {
			denied = false
			enabled = checked
			HeadphoneReceiver.setEnabled(context, checked)
		}
	}
}

@Composable
private fun Option(
	label: String,
	checked: Boolean,
	detail: String? = null,
	onChange: (Boolean) -> Unit,
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.toggleable(checked, role = Role.Checkbox, onValueChange = onChange)
			.padding(12.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Checkbox(checked = checked, onCheckedChange = null)
		Column(modifier = Modifier.padding(start = 12.dp)) {
			Text(text = label, style = MaterialTheme.typography.bodyMedium)
			if (detail != null) {
				Text(
					text = detail,
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}
}
