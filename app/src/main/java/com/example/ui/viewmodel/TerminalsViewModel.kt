package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.TerminalEntity
import com.example.data.repository.TransitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal

enum class TerminalStatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    INACTIVE("Inactive")
}

data class TerminalsUiState(
    val terminals: List<TerminalEntity> = emptyList(),
    val searchQuery: String = "",
    val statusFilter: TerminalStatusFilter = TerminalStatusFilter.ALL,
    val totalCount: Int = 0,
    val message: String? = null,
    val errorMessage: String? = null
)

class TerminalsViewModel(private val repository: TransitRepository) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val statusFilter = MutableStateFlow(TerminalStatusFilter.ALL)
    private val message = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TerminalsUiState> = combine(
        repository.allTerminals,
        searchQuery,
        statusFilter,
        message,
        errorMessage
    ) { allTerminals, query, filter, msg, err ->
        val trimmed = query.trim().lowercase()
        val filtered = allTerminals.filter { terminal ->
            val matchesStatus = when (filter) {
                TerminalStatusFilter.ALL -> true
                TerminalStatusFilter.ACTIVE -> terminal.isActive
                TerminalStatusFilter.INACTIVE -> !terminal.isActive
            }
            val matchesQuery = trimmed.isEmpty() ||
                terminal.terminalName.lowercase().contains(trimmed) ||
                terminal.description.lowercase().contains(trimmed)
            matchesStatus && matchesQuery
        }
        TerminalsUiState(
            terminals = filtered,
            searchQuery = query,
            statusFilter = filter,
            totalCount = allTerminals.size,
            message = msg,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TerminalsUiState()
    )

    fun onSearchChange(query: String) {
        searchQuery.value = query
    }

    fun onStatusFilterChange(filter: TerminalStatusFilter) {
        statusFilter.value = filter
    }

    fun saveTerminal(
        editingId: Long?,
        terminalName: String,
        kmText: String,
        expressKmText: String,
        description: String,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) {
        val parsedKm = kmText.trim().toBigDecimalOrNull()
        if (parsedKm == null || parsedKm < BigDecimal.ZERO) {
            errorMessage.value = "Enter a valid non-negative kilometer distance."
            return
        }
        val parsedExpressKm: BigDecimal? = if (expressKmText.trim().isEmpty()) {
            null
        } else {
            val v = expressKmText.trim().toBigDecimalOrNull()
            if (v == null || v < BigDecimal.ZERO) {
                errorMessage.value = "Enter a valid non-negative Express kilometer or leave blank."
                return
            }
            v
        }
        viewModelScope.launch {
            repository.saveTerminal(
                editingId = editingId,
                terminalName = terminalName,
                registeredKm = parsedKm,
                expressRegisteredKm = parsedExpressKm,
                description = description,
                isActive = isActive
            ).onSuccess {
                message.value = if (editingId == null) "Terminal registered." else "Terminal updated."
                onSuccess()
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to save terminal."
            }
        }
    }

    fun toggleTerminalActive(terminal: TerminalEntity) {
        viewModelScope.launch {
            repository.saveTerminal(
                editingId = terminal.terminalId,
                terminalName = terminal.terminalName,
                registeredKm = terminal.registeredKm,
                expressRegisteredKm = terminal.expressRegisteredKm,
                description = terminal.description,
                isActive = !terminal.isActive
            ).onSuccess {
                message.value = "${terminal.terminalName} marked ${if (!terminal.isActive) "Active" else "Inactive"}."
            }.onFailure { ex ->
                errorMessage.value = ex.message ?: "Failed to update terminal status."
            }
        }
    }

    fun deleteTerminal(terminal: TerminalEntity) {
        viewModelScope.launch {
            repository.deleteTerminal(terminal.terminalId)
                .onSuccess {
                    message.value = "Deleted \"${terminal.terminalName}\"."
                }
                .onFailure { ex ->
                    errorMessage.value = ex.message ?: "Unable to delete terminal."
                }
        }
    }

    fun clearFeedback() {
        message.value = null
        errorMessage.value = null
    }
}
