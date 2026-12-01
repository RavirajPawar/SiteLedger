package com.siteledger.app.ui.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.siteledger.app.data.model.Project
import com.siteledger.app.data.model.ProjectFinancialSummary
import com.siteledger.app.data.model.Transaction
import com.siteledger.app.data.model.TransactionType
import com.siteledger.app.data.repository.SiteLedgerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProjectDetailUiState(
    val isLoading: Boolean = true,
    val project: Project? = null,
    val transactions: List<Transaction> = emptyList(),
    val filteredTransactions: List<Transaction> = emptyList(),
    val summary: ProjectFinancialSummary = ProjectFinancialSummary(),
    val selectedTypeFilter: TransactionType? = null,
    val searchQuery: String = "",
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class ProjectDetailViewModel(
    private val repository: SiteLedgerRepository,
    val projectId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectDetailUiState())
    val uiState: StateFlow<ProjectDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeProjects()
                .catch { e ->
                    _uiState.update {
                        it.copy(errorMessage = e.localizedMessage ?: "Failed to load project details")
                    }
                }
                .collect { projects ->
                    val proj = projects.find { it.id == projectId }
                    _uiState.update { it.copy(project = proj) }
                }
        }

        viewModelScope.launch {
            repository.observeTransactions(projectId)
                .catch { e ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Failed to load transactions")
                    }
                }
                .collect { txns ->
                    val financialSummary = ProjectFinancialSummary.fromTransactions(txns)
                    _uiState.update { currentState ->
                        val filtered = applyFiltersAndSearch(txns, currentState.selectedTypeFilter, currentState.searchQuery)
                        currentState.copy(
                            isLoading = false,
                            transactions = txns,
                            filteredTransactions = filtered,
                            summary = financialSummary
                        )
                    }
                }
        }
    }

    fun setTypeFilter(type: TransactionType?) {
        _uiState.update { currentState ->
            val filtered = applyFiltersAndSearch(currentState.transactions, type, currentState.searchQuery)
            currentState.copy(
                selectedTypeFilter = type,
                filteredTransactions = filtered
            )
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { currentState ->
            val filtered = applyFiltersAndSearch(currentState.transactions, currentState.selectedTypeFilter, query)
            currentState.copy(
                searchQuery = query,
                filteredTransactions = filtered
            )
        }
    }

    private fun applyFiltersAndSearch(
        items: List<Transaction>,
        typeFilter: TransactionType?,
        query: String
    ): List<Transaction> {
        return items.filter { txn ->
            val matchesType = typeFilter == null || txn.type == typeFilter
            val trimmedQuery = query.trim().lowercase()
            val matchesQuery = trimmedQuery.isEmpty() ||
                    txn.partyName.lowercase().contains(trimmedQuery) ||
                    txn.category.lowercase().contains(trimmedQuery) ||
                    txn.note.lowercase().contains(trimmedQuery)
            matchesType && matchesQuery
        }
    }

    fun saveTransaction(transaction: Transaction) {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            val txnWithProject = transaction.copy(projectId = projectId)
            val result = repository.saveTransaction(txnWithProject)
            _uiState.update { currentState ->
                if (result.isSuccess) {
                    currentState.copy(statusMessage = "Transaction saved successfully.")
                } else {
                    currentState.copy(errorMessage = result.exceptionOrNull()?.message ?: "Failed to save transaction.")
                }
            }
        }
    }

    fun deleteTransaction(transactionId: String) {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            val result = repository.deleteTransaction(projectId, transactionId)
            _uiState.update { currentState ->
                if (result.isSuccess) {
                    currentState.copy(statusMessage = "Transaction deleted successfully.")
                } else {
                    currentState.copy(errorMessage = result.exceptionOrNull()?.message ?: "Failed to delete transaction.")
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    class Factory(
        private val repository: SiteLedgerRepository,
        private val projectId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProjectDetailViewModel::class.java)) {
                return ProjectDetailViewModel(repository, projectId) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
