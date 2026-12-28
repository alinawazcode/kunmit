package com.alinawazcode.kunmit.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.alinawazcode.kunmit.BuildConfig
import com.alinawazcode.kunmit.blocking.BlockingService
import com.alinawazcode.kunmit.blocking.BlockingSettings
import com.alinawazcode.kunmit.core.DayLedger
import com.alinawazcode.kunmit.data.local.BlockedAppEntity

class MainActivity : ComponentActivity() {
    private val viewModel by lazy { ViewModelProvider(this)[KunmitViewModel::class.java] }
    private var installedApps by mutableStateOf<List<LaunchableApp>>(emptyList())
    private var usageGranted by mutableStateOf(false)
    private var overlayGranted by mutableStateOf(false)
    private var notificationGranted by mutableStateOf(false)
    private var monitoringEnabled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val blocked by viewModel.blockedApps.collectAsState()
            val ledger by viewModel.ledger.collectAsState()
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SetupScreen(
                        installedApps = installedApps,
                        blockedApps = blocked,
                        ledger = ledger,
                        usageGranted = usageGranted,
                        overlayGranted = overlayGranted,
                        notificationGranted = notificationGranted,
                        monitoringEnabled = monitoringEnabled,
                        openUsageSettings = {
                            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        },
                        openOverlaySettings = {
                            startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName"),
                                )
                            )
                        },
                        requestNotifications = ::requestNotifications,
                        toggleApp = ::toggleApp,
                        toggleMonitoring = ::toggleMonitoring,
                        addDebugCommit = viewModel::addDebugCommit,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDay()
        monitoringEnabled = BlockingSettings.isEnabled(this)
        usageGranted = BlockingSettings.hasUsageAccess(this)
        overlayGranted = BlockingSettings.hasOverlayAccess(this)
        notificationGranted = Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (monitoringEnabled && (!usageGranted || !overlayGranted)) {
            stopMonitoring()
        } else if (monitoringEnabled) {
            startForegroundService(Intent(this, BlockingService::class.java))
        }
        installedApps = loadLaunchableApps()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100) {
            notificationGranted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun loadLaunchableApps(): List<LaunchableApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(launcherIntent, 0)
            .asSequence()
            .filter { it.activityInfo.packageName != packageName }
            .map {
                LaunchableApp(
                    label = it.loadLabel(packageManager).toString(),
                    packageName = it.activityInfo.packageName,
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }
    }

    private fun toggleApp(app: LaunchableApp, selected: Boolean) {
        if (selected && viewModel.blockedApps.value.size == 1 && monitoringEnabled) stopMonitoring()
        viewModel.toggleApp(app.packageName, app.label, selected)
    }

    private fun toggleMonitoring() {
        if (monitoringEnabled) {
            stopMonitoring()
            return
        }
        if (viewModel.blockedApps.value.isEmpty() || !usageGranted || !overlayGranted || !notificationGranted) return
        BlockingSettings.setEnabled(this, true)
        startForegroundService(Intent(this, BlockingService::class.java))
        monitoringEnabled = true
    }

    private fun stopMonitoring() {
        BlockingSettings.setEnabled(this, false)
        stopService(Intent(this, BlockingService::class.java))
        monitoringEnabled = false
    }
}

private data class LaunchableApp(val label: String, val packageName: String)

@Composable
private fun SetupScreen(
    installedApps: List<LaunchableApp>,
    blockedApps: List<BlockedAppEntity>,
    ledger: DayLedger,
    usageGranted: Boolean,
    overlayGranted: Boolean,
    notificationGranted: Boolean,
    monitoringEnabled: Boolean,
    openUsageSettings: () -> Unit,
    openOverlaySettings: () -> Unit,
    requestNotifications: () -> Unit,
    toggleApp: (LaunchableApp, Boolean) -> Unit,
    toggleMonitoring: () -> Unit,
    addDebugCommit: () -> Unit,
) {
    val selected = blockedApps.map { it.packageName }.toSet()
    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text("Kunmit", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text("Today: ${formatSeconds(ledger.remainingSeconds)} remaining")
        Text("Earned ${ledger.earnedSeconds / 60} min · Used ${ledger.usedSeconds / 60} min")
        if (ledger.emergencyUsed) {
            Text("Emergency time left: ${formatSeconds(ledger.emergencyRemainingSeconds)}")
        }
        if (BuildConfig.DEBUG) {
            Button(onClick = addDebugCommit) { Text("Add test commit (+10 min)") }
        }
        Text("GitHub sign-in is added in Phase 3. Test commits work only in debug builds.")
        Spacer(Modifier.height(12.dp))
        Text("Usage Access detects the open app. Overlay access permits the block screen. The monitoring notification keeps Kunmit visible. You can stop monitoring here.")
        Spacer(Modifier.height(8.dp))
        PermissionRow("Usage Access", usageGranted, openUsageSettings)
        PermissionRow("Display over other apps", overlayGranted, openOverlaySettings)
        if (Build.VERSION.SDK_INT >= 33) {
            PermissionRow("Notifications", notificationGranted, requestNotifications)
        }
        Button(
            onClick = toggleMonitoring,
            enabled = monitoringEnabled ||
                (selected.isNotEmpty() && usageGranted && overlayGranted && notificationGranted),
        ) {
            Text(if (monitoringEnabled) "Stop monitoring" else "Start monitoring")
        }
        Spacer(Modifier.height(8.dp))
        Text("Choose apps to limit", style = MaterialTheme.typography.titleMedium)
        Text("${selected.size} selected · all use the same time balance")
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(installedApps, key = { it.packageName }) { app ->
                val isSelected = app.packageName in selected
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clickable { toggleApp(app, isSelected) }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(app.label)
                    if (isSelected) Text("Selected")
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("$label: ${if (granted) "On" else "Off"}")
        if (!granted) Button(onClick = onClick) { Text("Enable") }
    }
}

internal fun formatSeconds(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)
