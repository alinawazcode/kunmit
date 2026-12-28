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
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KunmitViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = KunmitRepository(KunmitDatabase.get(application))
    private val activeDay = MutableStateFlow(LocalDate.now())

    val blockedApps: StateFlow<List<BlockedAppEntity>> = repository.blockedApps.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val ledger: StateFlow<DayLedger> = activeDay.flatMapLatest(repository::observeDay).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), DayLedger(activeDay.value)
    )

    init {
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
