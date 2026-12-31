package com.alinawazcode.kunmit.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.alinawazcode.kunmit.BuildConfig
import com.alinawazcode.kunmit.blocking.BlockingService
import com.alinawazcode.kunmit.blocking.BlockingSettings
import com.alinawazcode.kunmit.core.DayLedger
import com.alinawazcode.kunmit.data.local.BlockedAppEntity
import com.alinawazcode.kunmit.data.local.DiscoveredCommitEntity
import com.alinawazcode.kunmit.ui.theme.CommitGateMark
import com.alinawazcode.kunmit.ui.theme.Daymark
import com.alinawazcode.kunmit.ui.theme.KunmitTheme
import com.alinawazcode.kunmit.reminders.ReminderPreferences
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
            val githubState by viewModel.githubState.collectAsState()
            val commits by viewModel.commits.collectAsState()
            val reminders by viewModel.reminders.collectAsState()
            val todayCommits by viewModel.todayCommits.collectAsState()
            val rewardDays by viewModel.rewardDays.collectAsState()
            var page by rememberSaveable { mutableStateOf(0) }
            KunmitTheme {
                Scaffold(
                    containerColor = Daymark.background,
                    bottomBar = { DaymarkNavigation(page) { page = it } },
                ) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding)) {
                        when (page) {
                            0 -> TodayScreen(
                                ledger = ledger,
                                selectedCount = blocked.size,
                                monitoringEnabled = monitoringEnabled,
                                latestCommit = commits.firstOrNull(),
                                todayCommits = todayCommits,
                                streak = streakThroughToday(rewardDays, LocalDate.now()),
                                lastSyncMillis = githubState.lastSyncMillis,
                                onWork = { page = 1 },
                            )
                            1 -> WorkScreen(
                                state = githubState,
                                commits = commits,
                                configured = viewModel.githubConfigured,
                                installationUrl = viewModel.installationUrl,
                                startSignIn = viewModel::startGitHubSignIn,
                                sync = { viewModel.syncGitHub() },
                                openUrl = ::openGitHubUrl,
                            )
                            2 -> LimitsScreen(
                                installedApps = installedApps,
                                blockedApps = blocked,
                                usageGranted = usageGranted,
                                overlayGranted = overlayGranted,
                                notificationGranted = notificationGranted,
                                monitoringEnabled = monitoringEnabled,
                                toggleApp = ::toggleApp,
                                toggleMonitoring = ::toggleMonitoring,
                                onPermissions = { page = 3 },
                                githubLogin = githubState.login,
                                onAccount = { page = 3 },
                                reminders = reminders,
                                setReminder = viewModel::setReminder,
                            )
                            else -> AccountScreen(
                                usageGranted = usageGranted,
                                overlayGranted = overlayGranted,
                                notificationGranted = notificationGranted,
                                openUsageSettings = { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                                openOverlaySettings = {
                                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                                },
                                requestNotifications = ::requestNotifications,
                                addDebugCommit = viewModel::addDebugCommit,
                                githubState = githubState,
                                installationUrl = viewModel.installationUrl,
                                signOutGitHub = viewModel::signOutGitHub,
                                openUrl = ::openGitHubUrl,
                            )
                        }
                    }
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

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100) notificationGranted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
    }

    private fun loadLaunchableApps(): List<LaunchableApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(launcherIntent, 0)
            .asSequence()
            .filter { it.activityInfo.packageName != packageName }
            .map { LaunchableApp(it.loadLabel(packageManager).toString(), it.activityInfo.packageName) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
    }

    private fun openGitHubUrl(url: String) {
        val uri = Uri.parse(url)
        if (uri.scheme == "https" && uri.host == "github.com") {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    }

    private fun toggleApp(packageName: String, label: String, currentlySelected: Boolean) {
        if (currentlySelected && viewModel.blockedApps.value.size == 1 && monitoringEnabled) stopMonitoring()
        viewModel.toggleApp(packageName, label, currentlySelected)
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
private fun DaymarkNavigation(selected: Int, onSelect: (Int) -> Unit) {
    val names = listOf("Today", "Work", "Limits", "Me")
    Row(
        Modifier.fillMaxWidth().background(Daymark.background)
            .border(width = 0.5.dp, color = Daymark.line)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        names.forEachIndexed { index, name ->
            Column(
                Modifier.weight(1f).clickable { onSelect(index) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NavigationGlyph(index, index == selected)
                Spacer(Modifier.height(3.dp))
                Text(name, color = if (index == selected) Daymark.coral else Daymark.muted, fontSize = 12.sp,
                    fontWeight = if (index == selected) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun NavigationGlyph(index: Int, selected: Boolean) {
    val color = if (selected) Daymark.coral else Daymark.ink
    Canvas(Modifier.size(20.dp)) {
        val stroke = 1.8.dp.toPx()
        when (index) {
            0 -> {
                val roof = Path().apply {
                    moveTo(size.width * .12f, size.height * .45f)
                    lineTo(size.width * .5f, size.height * .13f)
                    lineTo(size.width * .88f, size.height * .45f)
                }
                drawPath(roof, color, style = Stroke(stroke, cap = StrokeCap.Round))
                drawRect(color, Offset(size.width * .22f, size.height * .44f),
                    Size(size.width * .56f, size.height * .44f), style = Stroke(stroke))
            }
            1 -> {
                drawRoundRect(color, Offset(size.width * .13f, size.height * .2f),
                    Size(size.width * .74f, size.height * .6f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()), style = Stroke(stroke))
                drawLine(color, Offset(size.width * .27f, size.height * .43f),
                    Offset(size.width * .73f, size.height * .43f), stroke)
                drawLine(color, Offset(size.width * .27f, size.height * .6f),
                    Offset(size.width * .58f, size.height * .6f), stroke)
            }
            2 -> {
                for ((y, knob) in listOf(.25f to .32f, .5f to .69f, .75f to .43f)) {
                    drawLine(color, Offset(size.width * .13f, size.height * y),
                        Offset(size.width * .87f, size.height * y), stroke)
                    drawCircle(Daymark.background, 3.5.dp.toPx(), Offset(size.width * knob, size.height * y))
                    drawCircle(color, 3.5.dp.toPx(), Offset(size.width * knob, size.height * y),
                        style = Stroke(stroke))
                }
            }
            else -> {
                drawCircle(color, size.width * .16f, Offset(size.width * .5f, size.height * .3f),
                    style = Stroke(stroke))
                drawArc(color, 190f, 160f, false,
                    Offset(size.width * .17f, size.height * .44f),
                    Size(size.width * .66f, size.height * .5f), style = Stroke(stroke))
            }
        }
    }
}

@Composable
private fun Heading() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CommitGateMark(38.dp)
        Spacer(Modifier.size(8.dp))
        Text("kunmit", style = MaterialTheme.typography.titleLarge, color = Daymark.ink)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = Daymark.coral, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
}

@Composable
private fun DaymarkCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(modifier, shape = RoundedCornerShape(20.dp), color = Daymark.blush, content = content)
}

@Composable
private fun TodayScreen(ledger: DayLedger, selectedCount: Int, monitoringEnabled: Boolean,
    latestCommit: DiscoveredCommitEntity?, todayCommits: Int, streak: Int, lastSyncMillis: Long?,
    onWork: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Heading()
        Spacer(Modifier.height(32.dp))
        Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), color = Daymark.muted)
        Text("Today", style = MaterialTheme.typography.headlineLarge)
        Text("Make room for a break.", color = Daymark.muted)
        Spacer(Modifier.height(18.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            BalanceArc(ledger)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DaymarkCard(Modifier.weight(1f)) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${ledger.earnedSeconds / 60} min", style = MaterialTheme.typography.titleMedium)
                    Text("earned", color = Daymark.muted, fontSize = 12.sp)
                }
            }
            DaymarkCard(Modifier.weight(1f)) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${ledger.usedSeconds / 60} min", style = MaterialTheme.typography.titleMedium)
                    Text("used", color = Daymark.muted, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        DaymarkCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("$todayCommits qualifying commits today  ·  $streak day streak",
                    style = MaterialTheme.typography.titleSmall)
                Text(lastSyncMillis?.let { "Last synced ${java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(it)}" }
                    ?: "GitHub has not synced yet", color = Daymark.muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        DaymarkCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                SectionLabel(if (latestCommit == null) "YOUR SETUP" else "LATEST WORK")
                Spacer(Modifier.height(5.dp))
                Text(latestCommit?.repository ?: "$selectedCount apps share this balance",
                    style = MaterialTheme.typography.titleMedium)
                Text(latestCommit?.message ?: if (monitoringEnabled) "Monitoring is on" else "Monitoring is off",
                    color = Daymark.muted, maxLines = 2)
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onWork,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Daymark.coral),
            shape = RoundedCornerShape(18.dp),
        ) { Text("Check commits", color = androidx.compose.ui.graphics.Color.White) }
        Spacer(Modifier.height(12.dp))
        if (ledger.emergencyUsed) Text("Emergency time left: ${formatSeconds(ledger.emergencyRemainingSeconds)}", color = Daymark.muted)
    }
}

@Composable
private fun BalanceArc(ledger: DayLedger) {
    val progress = if (ledger.earnedSeconds == 0) 0f else
        ((ledger.earnedSeconds - ledger.usedSeconds).coerceAtLeast(0).toFloat() / ledger.earnedSeconds).coerceIn(0f, 1f)
    Box(Modifier.size(228.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = 16.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            drawArc(Daymark.blush, startAngle = 145f, sweepAngle = 250f, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize, style = stroke)
            drawArc(Daymark.coral, startAngle = 145f, sweepAngle = 250f * progress, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(formatSeconds(ledger.remainingSeconds), fontFamily = FontFamily.Serif, fontSize = 49.sp,
                fontWeight = FontWeight.Bold, color = Daymark.ink)
            Text("remaining today", color = Daymark.muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun WorkScreen(
    state: GitHubUiState,
    commits: List<DiscoveredCommitEntity>,
    configured: Boolean,
    installationUrl: String?,
    startSignIn: () -> Unit,
    sync: () -> Unit,
    openUrl: (String) -> Unit,
) {
    val today = LocalDate.now()
    val todaysCommits = commits.filter { row ->
        row.committerTimeMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() == today } ?: false
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Heading()
        Spacer(Modifier.height(34.dp))
        Text("Today's work", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(10.dp))
        Text(if (state.login == null) "Connect GitHub to find work from your selected repositories."
            else "Connected as ${state.login}", color = Daymark.muted)
        Spacer(Modifier.height(24.dp))
        if (state.login == null) {
            DaymarkCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    SectionLabel("GITHUB CONNECTION")
                    Spacer(Modifier.height(8.dp))
                    if (state.deviceAuthorization != null) {
                        Text("Enter this code on GitHub", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        SelectionContainer {
                            Text(state.deviceAuthorization.userCode, fontFamily = FontFamily.Monospace,
                                fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("The code expires in about 15 minutes.", color = Daymark.muted)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { openUrl(state.deviceAuthorization.verificationUri) },
                            modifier = Modifier.fillMaxWidth()) { Text("Open GitHub verification") }
                    } else {
                        Text(if (configured) "Sign in with GitHub" else "GitHub App setup is pending",
                            style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(if (configured) "Kunmit requests read-only access to the repositories you choose."
                            else "The public GitHub App client ID must be configured before sign-in is available.",
                            color = Daymark.muted)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = startSignIn, enabled = configured && !state.busy,
                            modifier = Modifier.fillMaxWidth()) { Text("Connect GitHub") }
                    }
                }
            }
        } else {
            DaymarkCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    SectionLabel("SYNC STATUS")
                    Spacer(Modifier.height(6.dp))
                    Text(state.lastSyncMillis?.let { "Last checked ${java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(it)}" }
                        ?: "No sync yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = sync, enabled = !state.busy, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Daymark.coral)) {
                        Text(if (state.busy) "Checking…" else "Check for commits", color = androidx.compose.ui.graphics.Color.White)
                    }
                    if (installationUrl != null) {
                        Text("Manage repository access  →", Modifier.clickable { openUrl(installationUrl) }
                            .padding(top = 12.dp, bottom = 4.dp), color = Daymark.ink)
                    }
                }
            }
            Spacer(Modifier.height(25.dp))
            SectionLabel("TODAY  ·  ${todaysCommits.size} COMMITS")
            Spacer(Modifier.height(9.dp))
            if (todaysCommits.isEmpty()) {
                Text("No commits found today. Check that the Kunmit GitHub App is installed on your repositories.",
                    color = Daymark.muted)
            }
            todaysCommits.forEach { commit ->
                DaymarkCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Column(Modifier.padding(15.dp)) {
                        SectionLabel(commit.repository.uppercase())
                        Spacer(Modifier.height(5.dp))
                        Text(commit.message.ifBlank { "Commit ${commit.sha.take(7)}" },
                            style = MaterialTheme.typography.titleMedium)
                        Text("${commit.branch}  ·  ${commit.sha.take(7)}", color = Daymark.muted, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(commit.rewardStatus, color = Daymark.coral, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (state.message != null) {
            Spacer(Modifier.height(12.dp))
            Text(state.message, color = Daymark.muted)
        }
    }
}

@Composable
private fun LimitsScreen(
    installedApps: List<LaunchableApp>, blockedApps: List<BlockedAppEntity>,
    usageGranted: Boolean, overlayGranted: Boolean, notificationGranted: Boolean,
    monitoringEnabled: Boolean, toggleApp: (String, String, Boolean) -> Unit,
    toggleMonitoring: () -> Unit, onPermissions: () -> Unit,
    githubLogin: String?, onAccount: () -> Unit,
    reminders: ReminderPreferences, setReminder: (Boolean, Boolean, Int, Int) -> Unit,
) {
    val selected = blockedApps.map { it.packageName }.toSet()
    var search by rememberSaveable { mutableStateOf("") }
    var showAll by rememberSaveable { mutableStateOf(false) }
    val socialPackages = setOf("com.instagram.android", "com.zhiliaoapp.musically",
        "com.facebook.katana", "com.facebook.lite", "com.instagram.barcelona", "com.twitter.android")
    val ordered = installedApps.sortedWith(compareBy<LaunchableApp> {
        when {
            it.packageName in selected -> 0
            it.packageName in socialPackages -> 1
            else -> 2
        }
    }.thenBy { it.label.lowercase() })
    val featured = ordered.filter { it.packageName in selected || it.packageName in socialPackages }
        .ifEmpty { ordered.take(5) }
    val displayed = when {
        search.isNotBlank() -> ordered.filter {
            it.label.contains(search, ignoreCase = true) || it.packageName.contains(search, ignoreCase = true)
        }
        showAll -> ordered
        else -> featured
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item {
            Spacer(Modifier.height(18.dp)); Heading(); Spacer(Modifier.height(22.dp))
            Text("A day that fits.", style = MaterialTheme.typography.headlineLarge)
            Text("Choose what needs a little space.", color = Daymark.muted)
            Spacer(Modifier.height(24.dp))
            SectionLabel("MONITORING")
            Spacer(Modifier.height(9.dp))
            Button(onClick = toggleMonitoring,
                enabled = monitoringEnabled || (selected.isNotEmpty() && usageGranted && overlayGranted && notificationGranted),
                modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(17.dp)) {
                Text(if (monitoringEnabled) "Stop monitoring" else "Start monitoring")
            }
            if (!usageGranted || !overlayGranted || !notificationGranted) {
                Text("Permissions need attention", Modifier.clickable(onClick = onPermissions).padding(vertical = 10.dp), color = Daymark.coral)
            }
            Spacer(Modifier.height(12.dp))
            SectionLabel("APPS TO LIMIT  ·  ${selected.size} SELECTED")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = search, onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Find an app") }, shape = RoundedCornerShape(16.dp))
        }
        items(displayed, key = { it.packageName }) { app ->
            val checked = app.packageName in selected
            DaymarkCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().height(55.dp).padding(horizontal = 15.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(app.label, modifier = Modifier.weight(1f), maxLines = 1)
                    Switch(checked = checked, onCheckedChange = { toggleApp(app.packageName, app.label, checked) })
                }
            }
        }
        item {
            if (search.isBlank() && !showAll && featured.size < installedApps.size) {
                Text("Show all apps  →", Modifier.clickable { showAll = true }.padding(vertical = 9.dp),
                    color = Daymark.coral, fontWeight = FontWeight.SemiBold)
            }
            if (search.isBlank() && showAll) {
                Text("Show fewer apps  ↑", Modifier.clickable { showAll = false }.padding(vertical = 9.dp),
                    color = Daymark.coral, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            SectionLabel("REMINDERS")
            Spacer(Modifier.height(8.dp))
            ReminderRow("Daytime", true, reminders.dayEnabled, reminders.dayHour,
                reminders.dayMinute, setReminder)
            Spacer(Modifier.height(8.dp))
            ReminderRow("Evening", false, reminders.nightEnabled, reminders.nightHour,
                reminders.nightMinute, setReminder)
            Text("Reminders need notifications and internet. They pause after a qualifying commit today.",
                Modifier.padding(top = 8.dp), color = Daymark.muted, fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            SectionLabel("GITHUB ACCOUNT")
            Spacer(Modifier.height(8.dp))
            DaymarkCard(Modifier.fillMaxWidth().clickable(onClick = onAccount)) {
                Text(githubLogin?.let { "Connected as $it  →" } ?: "Connect your account  →",
                    Modifier.padding(17.dp), color = Daymark.ink, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ReminderRow(label: String, day: Boolean, enabled: Boolean, hour: Int, minute: Int,
    setReminder: (Boolean, Boolean, Int, Int) -> Unit) {
    val context = LocalContext.current
    DaymarkCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(label, fontWeight = FontWeight.SemiBold)
                Text(java.time.LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern("h:mm a")),
                    Modifier.clickable {
                        TimePickerDialog(context, { _, newHour, newMinute ->
                            setReminder(day, enabled, newHour, newMinute)
                        }, hour, minute, false).show()
                    }.padding(vertical = 8.dp), color = Daymark.coral)
            }
            Switch(checked = enabled,
                onCheckedChange = { setReminder(day, it, hour, minute) })
        }
    }
}

internal fun streakThroughToday(days: List<String>, today: LocalDate): Int {
    val rewarded = days.toSet()
    var date = today
    if (date.toString() !in rewarded) date = date.minusDays(1)
    var count = 0
    while (date.toString() in rewarded) {
        count++
        date = date.minusDays(1)
    }
    return count
}

@Composable
private fun AccountScreen(
    usageGranted: Boolean, overlayGranted: Boolean, notificationGranted: Boolean,
    openUsageSettings: () -> Unit, openOverlaySettings: () -> Unit,
    requestNotifications: () -> Unit, addDebugCommit: () -> Unit,
    githubState: GitHubUiState, installationUrl: String?,
    signOutGitHub: () -> Unit, openUrl: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Heading(); Spacer(Modifier.height(34.dp))
        Text("Your setup", style = MaterialTheme.typography.headlineLarge)
        Text("Kunmit runs locally on your phone.", color = Daymark.muted)
        Spacer(Modifier.height(22.dp))
        SectionLabel("PERMISSIONS")
        Spacer(Modifier.height(8.dp))
        PermissionRow("Usage Access", usageGranted, openUsageSettings)
        PermissionRow("Display over other apps", overlayGranted, openOverlaySettings)
        if (Build.VERSION.SDK_INT >= 33) PermissionRow("Notifications", notificationGranted, requestNotifications)
        Spacer(Modifier.height(22.dp))
        SectionLabel("GITHUB")
        DaymarkCard(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text(githubState.login?.let { "Connected as $it" } ?: "Not connected yet",
                    style = MaterialTheme.typography.titleMedium)
                Text(if (githubState.login == null) "Connect from the Work tab to check commits."
                    else "Kunmit can read commits from repositories you authorize.", color = Daymark.muted)
                if (githubState.login != null) {
                    installationUrl?.let { url ->
                        Text("Manage repositories  →", Modifier.clickable { openUrl(url) }.padding(top = 12.dp),
                            color = Daymark.coral)
                    }
                    Text("Sign out", Modifier.clickable(onClick = signOutGitHub).padding(top = 12.dp),
                        color = Daymark.coral)
                }
            }
        }
        if (BuildConfig.DEBUG) {
            Spacer(Modifier.height(26.dp))
            SectionLabel("TESTING")
            Text("Use a simulated commit to test the balance. This button appears only in debug builds.",
                Modifier.padding(vertical = 8.dp), color = Daymark.muted)
            Button(onClick = addDebugCommit, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Text("Add test commit  ·  +10 min")
            }
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onClick: () -> Unit) {
    DaymarkCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(label, fontWeight = FontWeight.SemiBold)
                Text(if (granted) "Ready" else "Permission needed", color = Daymark.muted, fontSize = 12.sp)
            }
            if (!granted) Text("Enable", Modifier.clickable(onClick = onClick).padding(8.dp), color = Daymark.coral,
                fontWeight = FontWeight.Bold)
        }
    }
}

internal fun formatSeconds(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)
