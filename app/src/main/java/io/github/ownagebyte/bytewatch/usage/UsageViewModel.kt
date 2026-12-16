package io.github.ownagebyte.bytewatch.usage

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    /** Re-reads today's usage. Called whenever the screen comes back into view. */
    fun refresh() {
        if (!UsageAccess.isGranted(getApplication())) {
            _state.value = UsageUiState.NoAccess
            return
        }
        // Keep showing the old list while refreshing, so it doesn't flicker.
        if (_state.value !is UsageUiState.Loaded) _state.value = UsageUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                UsageUiState.Loaded(withContext(Dispatchers.IO) { repository.loadToday() })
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
