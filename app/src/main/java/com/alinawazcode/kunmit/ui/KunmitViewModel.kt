package com.alinawazcode.kunmit.ui

import android.app.Application
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alinawazcode.kunmit.BuildConfig
import com.alinawazcode.kunmit.blocking.BlockingSettings
import com.alinawazcode.kunmit.core.DayLedger
import com.alinawazcode.kunmit.data.local.BlockedAppEntity
import com.alinawazcode.kunmit.data.local.KunmitDatabase
import com.alinawazcode.kunmit.data.local.KunmitRepository
import com.alinawazcode.kunmit.data.github.DeviceAuthorization
import com.alinawazcode.kunmit.data.github.DevicePollResult
import com.alinawazcode.kunmit.data.github.GitHubApiException
import com.alinawazcode.kunmit.data.github.GitHubManager
import com.alinawazcode.kunmit.data.github.SignInRequired
import com.alinawazcode.kunmit.reminders.ReminderPreferences
import com.alinawazcode.kunmit.reminders.ReminderScheduler
import com.alinawazcode.kunmit.reminders.ReminderSettings
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GitHubUiState(
    val login: String? = null,
    val deviceAuthorization: DeviceAuthorization? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val lastSyncMillis: Long? = null,
)

class KunmitViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = KunmitRepository(KunmitDatabase.get(application))
    private val dao = KunmitDatabase.get(application).dao()
    private val reminderSettings = ReminderSettings(application)
    private val github = GitHubManager(application)
    private val activeDay = MutableStateFlow(LocalDate.now())
    private val _githubState = MutableStateFlow(GitHubUiState())
    val githubState: StateFlow<GitHubUiState> = _githubState
    val githubConfigured: Boolean get() = github.configured
    val installationUrl: String? get() = github.installationUrl
    val commits = github.discoveredCommits.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val reminders = reminderSettings.preferences.stateIn(viewModelScope,
        SharingStarted.WhileSubscribed(5_000), ReminderPreferences())
    val todayCommits = activeDay.flatMapLatest { dao.observeRealRewards(it.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val rewardDays = dao.observeRewardDays().stateIn(viewModelScope,
        SharingStarted.WhileSubscribed(5_000), emptyList())
    private var signInJob: Job? = null

    val blockedApps: StateFlow<List<BlockedAppEntity>> = repository.blockedApps.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val ledger: StateFlow<DayLedger> = activeDay.flatMapLatest(repository::observeDay).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), DayLedger(activeDay.value)
    )

    init {
        refreshGitHubState()
        viewModelScope.launch {
            val legacy = BlockingSettings.selectedPackage(application)
            if (!legacy.isNullOrBlank()) {
                val label = try {
                    val info = application.packageManager.getApplicationInfo(legacy, 0)
                    application.packageManager.getApplicationLabel(info).toString()
                } catch (_: PackageManager.NameNotFoundException) {
                    legacy
                }
                repository.addBlockedApp(legacy, label)
                BlockingSettings.clearSelectedPackage(application)
            }
        }
    }

    fun refreshDay() {
        activeDay.value = LocalDate.now()
        refreshGitHubState()
        viewModelScope.launch { ReminderScheduler.scheduleAll(getApplication()) }
    }

    fun setReminder(day: Boolean, enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            reminderSettings.set(day, enabled, hour, minute)
            ReminderScheduler.scheduleAll(getApplication())
        }
    }

    private fun refreshGitHubState() {
        viewModelScope.launch {
            _githubState.update { it.copy(login = github.currentLogin(), lastSyncMillis = github.lastSyncMillis) }
        }
    }

    fun startGitHubSignIn() {
        if (signInJob?.isActive == true) return
        signInJob = viewModelScope.launch {
            if (!github.configured) {
                _githubState.update { it.copy(message = "GitHub App setup is not configured yet.") }
                return@launch
            }
            _githubState.update { it.copy(busy = true, message = null) }
            try {
                val code = github.startSignIn()
                _githubState.update { it.copy(deviceAuthorization = code, busy = false) }
                var interval = code.intervalSeconds
                while (isActive && System.currentTimeMillis() < code.expiresAtMillis) {
                    delay(interval * 1_000)
                    when (val result = github.pollSignIn(code)) {
                        DevicePollResult.Pending -> Unit
                        is DevicePollResult.SlowDown -> interval = result.intervalSeconds
                        is DevicePollResult.Authorized -> {
                            val login = github.completeSignIn(result.tokens)
                            _githubState.update { it.copy(login = login, deviceAuthorization = null,
                                message = "Connected to GitHub as $login") }
                            syncGitHub()
                            return@launch
                        }
                        is DevicePollResult.Failed -> {
                            _githubState.update { it.copy(deviceAuthorization = null,
                                message = "GitHub authorization failed: ${result.reason}") }
                            return@launch
                        }
                    }
                }
                _githubState.update { it.copy(deviceAuthorization = null,
                    message = "The GitHub code expired. Start sign-in again.") }
            } catch (_: IOException) {
                _githubState.update { it.copy(deviceAuthorization = null, message = "No internet connection. Try again online.") }
            } catch (_: Exception) {
                _githubState.update { it.copy(deviceAuthorization = null, message = "Could not connect to GitHub.") }
            } finally {
                _githubState.update { it.copy(busy = false) }
            }
        }
    }

    fun syncGitHub(onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _githubState.update { it.copy(busy = true, message = null) }
            val earned = try {
                val report = github.sync()
                _githubState.update { it.copy(message =
                    "Found ${report.commitCount} commits across ${report.repositoryCount} repositories; ${report.rewardedCount} new rewards.",
                    lastSyncMillis = github.lastSyncMillis) }
                report.rewardedCount > 0
            } catch (_: SignInRequired) {
                _githubState.update { it.copy(login = null, message = "Sign in to GitHub to check for commits.") }
                false
            } catch (error: GitHubApiException) {
                val message = when (error.status) {
                    401 -> "GitHub authorization expired. Sign in again."
                    403, 429 -> "GitHub is limiting requests or access. Try again later."
                    else -> "GitHub could not complete the sync. Try again later."
                }
                _githubState.update { it.copy(message = message) }
                false
            } catch (_: IOException) {
                _githubState.update { it.copy(message = "No internet connection. Earned time still works.") }
                false
            } catch (_: Exception) {
                _githubState.update { it.copy(message = "Could not check GitHub right now.") }
                false
            } finally {
                _githubState.update { it.copy(busy = false) }
            }
            onComplete(earned)
        }
    }

    fun signOutGitHub() {
        signInJob?.cancel()
        viewModelScope.launch {
            github.signOut()
            _githubState.value = GitHubUiState(message = "Signed out of GitHub.")
        }
    }

    fun toggleApp(packageName: String, label: String, selected: Boolean) {
        viewModelScope.launch {
            if (selected) repository.removeBlockedApp(packageName)
            else repository.addBlockedApp(packageName, label)
        }
    }

    fun addDebugCommit() {
        if (BuildConfig.DEBUG) viewModelScope.launch { repository.awardDebugCommit() }
    }

    fun useEmergency(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.useEmergency()
            onComplete()
        }
    }
}
