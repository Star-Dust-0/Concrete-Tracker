package com.stardust.mixtracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stardust.mixtracker.data.AppDatabase
import com.stardust.mixtracker.data.AppPreferences
import com.stardust.mixtracker.data.ConcreteBatch
import com.stardust.mixtracker.data.ConcreteBatchRepository
import com.stardust.mixtracker.notification.NotificationScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class BatchFilter {
    ALL, TODAY, UPCOMING, COMPLETED
}

data class MainUiState(
    val batches: List<ConcreteBatch> = emptyList(),
    val totalCount: Int = 0,
    val dueSoonCount: Int = 0,
    val enable56Day: Boolean = false,
    val filter: BatchFilter = BatchFilter.ALL,
    val searchQuery: String = "",
    val currentDate: LocalDate = LocalDate.now()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ConcreteBatchRepository
    val preferences = AppPreferences(application)

    private val _searchQuery = MutableStateFlow("")
    private val _filter = MutableStateFlow(BatchFilter.ALL)
    // Part of the combine so a date change re-evaluates the TODAY/UPCOMING filters even when no
    // other upstream flow emits (the app sitting open across midnight).
    private val _currentDate = MutableStateFlow(LocalDate.now())

    init {
        val dao = AppDatabase.getDatabase(application).concreteBatchDao()
        repository = ConcreteBatchRepository(dao)
    }

    val uiState: StateFlow<MainUiState> = combine(
        repository.allBatches,
        preferences.enable56DayFlow,
        _filter,
        _searchQuery,
        _currentDate
    ) { allBatches, enable56, filter, query, today ->
        val stages = if (enable56) listOf(7L, 28L, 56L) else listOf(7L, 28L)

        val dueSoonCount = allBatches.count { batch ->
            val pour = LocalDate.ofEpochDay(batch.castingDateEpochDay)
            stages.any { stage ->
                val diff = ChronoUnit.DAYS.between(today, pour.plusDays(stage))
                diff == 0L || diff == 1L
            }
        }

        val trimmed = query.trim()
        val filtered = allBatches.filter { batch ->
            val matchesQuery = trimmed.isEmpty() ||
                batch.elementName.contains(trimmed, ignoreCase = true) ||
                batch.projectName.contains(trimmed, ignoreCase = true) ||
                batch.concreteGrade.contains(trimmed, ignoreCase = true) ||
                batch.notes.contains(trimmed, ignoreCase = true)

            if (!matchesQuery) return@filter false

            val pour = LocalDate.ofEpochDay(batch.castingDateEpochDay)
            val maxStage = if (enable56) 56L else 28L
            val lastCrushing = pour.plusDays(maxStage)

            when (filter) {
                BatchFilter.ALL -> true
                BatchFilter.TODAY -> stages.any { stage ->
                    pour.plusDays(stage).isEqual(today)
                }
                BatchFilter.UPCOMING -> !lastCrushing.isBefore(today)
                BatchFilter.COMPLETED -> lastCrushing.isBefore(today)
            }
        }

        MainUiState(
            batches = filtered,
            totalCount = allBatches.size,
            dueSoonCount = dueSoonCount,
            enable56Day = enable56,
            filter = filter,
            searchQuery = query,
            currentDate = today
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(enable56Day = preferences.is56DayEnabled)
    )

    fun refreshDate() {
        val today = LocalDate.now()
        if (_currentDate.value != today) {
            _currentDate.value = today
        }
    }

    fun setFilter(filter: BatchFilter) {
        _filter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun saveBatch(batch: ConcreteBatch, onSaved: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val isEdit = batch.id != 0L
            val savedBatch = if (isEdit) {
                repository.update(batch)
                batch
            } else {
                val insertedId = repository.insert(batch)
                batch.copy(id = insertedId)
            }
            NotificationScheduler.scheduleForBatch(getApplication(), savedBatch)
            onSaved(isEdit)
        }
    }

    fun deleteBatch(batch: ConcreteBatch) {
        viewModelScope.launch {
            repository.delete(batch)
            NotificationScheduler.cancelForBatch(getApplication(), batch.id)
        }
    }
}
