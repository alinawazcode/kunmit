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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alinawazcode.kunmit.blocking.BlockingService
import com.alinawazcode.kunmit.blocking.BlockingSettings

class MainActivity : ComponentActivity() {
    private var installedApps by mutableStateOf<List<LaunchableApp>>(emptyList())
    private var selectedPackage by mutableStateOf<String?>(null)
    private var usageGranted by mutableStateOf(false)
    private var overlayGranted by mutableStateOf(false)
    private var notificationGranted by mutableStateOf(false)
    private var monitoringEnabled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SetupScreen(
                        installedApps = installedApps,
                        selectedPackage = selectedPackage,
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
                        selectApp = ::selectApp,
                        toggleMonitoring = ::toggleMonitoring,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        selectedPackage = BlockingSettings.selectedPackage(this)
        monitoringEnabled = BlockingSettings.isEnabled(this)
        usageGranted = BlockingSettings.hasUsageAccess(this)
        overlayGranted = BlockingSettings.hasOverlayAccess(this)
        notificationGranted = Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (monitoringEnabled && (!usageGranted || !overlayGranted)) {
            BlockingSettings.setEnabled(this, false)
            stopService(Intent(this, BlockingService::class.java))
            monitoringEnabled = false
        }
        installedApps = loadLaunchableApps()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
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

    private fun selectApp(app: LaunchableApp) {
        BlockingSettings.setSelectedPackage(this, app.packageName)
        selectedPackage = app.packageName
    }

    private fun toggleMonitoring() {
        if (monitoringEnabled) {
            BlockingSettings.setEnabled(this, false)
            stopService(Intent(this, BlockingService::class.java))
            monitoringEnabled = false
            return
        }
        if (selectedPackage == null || !usageGranted || !overlayGranted || !notificationGranted) return
        BlockingSettings.setEnabled(this, true)
        startForegroundService(Intent(this, BlockingService::class.java))
        monitoringEnabled = true
    }
}

private data class LaunchableApp(val label: String, val packageName: String)

@Composable
private fun SetupScreen(
    installedApps: List<LaunchableApp>,
    selectedPackage: String?,
    usageGranted: Boolean,
    overlayGranted: Boolean,
    notificationGranted: Boolean,
    monitoringEnabled: Boolean,
    openUsageSettings: () -> Unit,
    openOverlaySettings: () -> Unit,
    requestNotifications: () -> Unit,
    selectApp: (LaunchableApp) -> Unit,
    toggleMonitoring: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text("Kunmit", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text("Phase 1: test blocking one app on your phone.")
        Spacer(Modifier.height(16.dp))
        Text("Usage Access lets Kunmit detect which app is open. Overlay access lets it show the block screen. A visible monitoring notification keeps the service running. You can stop monitoring here at any time.")
        Spacer(Modifier.height(12.dp))
        PermissionRow("Usage Access", usageGranted, openUsageSettings)
        PermissionRow("Display over other apps", overlayGranted, openOverlaySettings)
        if (Build.VERSION.SDK_INT >= 33) {
            PermissionRow("Notifications", notificationGranted, requestNotifications)
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = toggleMonitoring,
            enabled = monitoringEnabled ||
                (selectedPackage != null && usageGranted && overlayGranted && notificationGranted),
        ) {
            Text(if (monitoringEnabled) "Stop monitoring" else "Start monitoring")
        }
        Spacer(Modifier.height(8.dp))
        Text("Choose one app", style = MaterialTheme.typography.titleMedium)
        Text("Selected: ${selectedPackage ?: "None"}")
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(installedApps, key = { it.packageName }) { app ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clickable { selectApp(app) }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(app.label)
                    if (selectedPackage == app.packageName) Text("Selected")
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
