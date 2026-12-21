package com.example.ui.reminder

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.example.data.user.RangeEntity
import com.example.data.user.UserRepository
import com.example.worker.QuranReminderWorker
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ReminderViewModel(application: Application) : AndroidViewModel(application) {
    private val userRepo = UserRepository(application)

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _reminderEnabled = MutableStateFlow(false)
    val reminderEnabled: StateFlow<Boolean> = _reminderEnabled.asStateFlow()

    private val _reminderType = MutableStateFlow("daily") // "daily" or "interval"
    val reminderType: StateFlow<String> = _reminderType.asStateFlow()

    private val _dailyHour = MutableStateFlow(6)
    val dailyHour: StateFlow<Int> = _dailyHour.asStateFlow()

    private val _dailyMinute = MutableStateFlow(0)
    val dailyMinute: StateFlow<Int> = _dailyMinute.asStateFlow()

    private val _intervalHours = MutableStateFlow(4)
    val intervalHours: StateFlow<Int> = _intervalHours.asStateFlow()

    private val _currentRange = MutableStateFlow<RangeEntity?>(null)
    val currentRange: StateFlow<RangeEntity?> = _currentRange.asStateFlow()

    init {
        viewModelScope.launch {
            userRepo.currentRangeFlow.collect { range ->
                _currentRange.value = range
            }
        }
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            _reminderEnabled.value = userRepo.getSetting("reminder_enabled", "false").toBoolean()
            _reminderType.value = userRepo.getSetting("reminder_type", "daily")
            _dailyHour.value = userRepo.getSetting("reminder_daily_hour", "6").toIntOrNull() ?: 6
            _dailyMinute.value = userRepo.getSetting("reminder_daily_minute", "0").toIntOrNull() ?: 0
            _intervalHours.value = userRepo.getSetting("reminder_interval", "4").toIntOrNull() ?: 4
            if (_currentRange.value == null) {
                _currentRange.value = userRepo.getCurrentRange()
            }
            _isLoaded.value = true
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        _reminderEnabled.value = enabled
        viewModelScope.launch {
            userRepo.saveSetting("reminder_enabled", enabled.toString())
            if (enabled) {
                scheduleWork()
            } else {
                WorkManager.getInstance(getApplication()).cancelUniqueWork("ratil_reminder_work")
            }
        }
    }

    fun setReminderType(type: String) {
        _reminderType.value = type
        viewModelScope.launch {
            userRepo.saveSetting("reminder_type", type)
            if (_reminderEnabled.value) scheduleWork()
        }
    }

    fun setDailyTime(hour: Int, minute: Int) {
        _dailyHour.value = hour
        _dailyMinute.value = minute
        viewModelScope.launch {
            userRepo.saveSetting("reminder_daily_hour", hour.toString())
            userRepo.saveSetting("reminder_daily_minute", minute.toString())
            if (_reminderEnabled.value) scheduleWork()
        }
    }

    fun setIntervalHours(hours: Int) {
        _intervalHours.value = hours
        viewModelScope.launch {
            userRepo.saveSetting("reminder_interval", hours.toString())
            if (_reminderEnabled.value) scheduleWork()
        }
    }

    private fun scheduleWork() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build()

        val hours = if (_reminderType.value == "interval") _intervalHours.value.toLong() else 24L
        val builder = PeriodicWorkRequestBuilder<QuranReminderWorker>(hours, TimeUnit.HOURS)
            .setConstraints(constraints)

        if (_reminderType.value == "daily") {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, _dailyHour.value)
                set(Calendar.MINUTE, _dailyMinute.value)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (!after(now)) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            val delayMillis = (target.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
            builder.setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
        }

        WorkManager.getInstance(getApplication()).enqueueUniquePeriodicWork(
            "ratil_reminder_work",
            ExistingPeriodicWorkPolicy.UPDATE,
            builder.build()
        )
    }

    fun testNotificationNow() {
        val workRequest = OneTimeWorkRequestBuilder<QuranReminderWorker>().build()
        WorkManager.getInstance(getApplication()).enqueue(workRequest)
    }
}
