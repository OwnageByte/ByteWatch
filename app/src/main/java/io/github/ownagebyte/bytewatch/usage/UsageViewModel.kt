package io.github.ownagebyte.bytewatch.usage

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

sealed interface UsageUiState {
    data object Loading : UsageUiState
    data object NoAccess : UsageUiState
    data object Error : UsageUiState
    data class Loaded(val summary: UsageSummary) : UsageUiState
}

class UsageViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = UsageRepository(application)

    private val _state = MutableStateFlow<UsageUiState>(UsageUiState.Loading)
    val state: StateFlow<UsageUiState> = _state.asStateFlow()

    private val _period = MutableStateFlow(UsagePeriod(PeriodType.DAY, LocalDate.now()))
    /** The day, month or year being shown. Starts at today. */
    val period: StateFlow<UsagePeriod> = _period.asStateFlow()

    private val _earliestDataDate = MutableStateFlow<LocalDate?>(null)
    /** The oldest day Android still has data for, or null until known. */
    val earliestDataDate: StateFlow<LocalDate?> = _earliestDataDate.asStateFlow()

    private val _sort = MutableStateFlow(UsageSort.TOTAL)
    /** What the app list is ordered by. Total until the user picks Wi-Fi or Mobile. */
    val sort: StateFlow<UsageSort> = _sort.asStateFlow()

    private var loadJob: Job? = null

    fun selectSort(sort: UsageSort) {
        _sort.value = sort
    }

    /** Re-reads usage for the current period. Called whenever the screen comes back into view. */
    fun refresh() {
        if (!UsageAccess.isGranted(getApplication())) {
            _state.value = UsageUiState.NoAccess
            return
        }
        // Keep showing the old list while refreshing, so it doesn't flicker.
        load(showLoading = _state.value !is UsageUiState.Loaded)
        viewModelScope.launch {
            _earliestDataDate.value = try {
                withContext(Dispatchers.IO) { repository.earliestDataDate() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
    }

    fun selectType(type: PeriodType) = show(_period.value.withType(type))

    fun showPrevious() {
        if (_period.value.hasPrevious(_earliestDataDate.value)) show(_period.value.previous())
    }

    fun showNext() {
        val today = LocalDate.now()
        if (_period.value.hasNext(today)) show(_period.value.next(today))
    }

    private fun show(period: UsagePeriod) {
        if (period == _period.value) return
        _period.value = period
        if (_state.value != UsageUiState.NoAccess) load(showLoading = true)
    }

    private fun load(showLoading: Boolean) {
        val period = _period.value
        if (showLoading) _state.value = UsageUiState.Loading
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.value = try {
                UsageUiState.Loaded(withContext(Dispatchers.IO) { repository.load(period) })
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                UsageUiState.NoAccess
            } catch (e: Exception) {
                UsageUiState.Error
            }
        }
    }
}
