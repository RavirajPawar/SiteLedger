package com.siteledger.app.ui.projects

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.siteledger.app.data.model.Project
import com.siteledger.app.data.model.ProjectFinancialSummary
import com.siteledger.app.data.model.ProjectStatus
import com.siteledger.app.data.repository.SiteLedgerRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProjectWithSummary(
    val project: Project,
    val summary: ProjectFinancialSummary
)

data class ProjectsUiState(
    val isLoading: Boolean = true,
    val allProjects: List<ProjectWithSummary> = emptyList(),
    val filteredProjects: List<ProjectWithSummary> = emptyList(),
    val selectedStatusFilter: ProjectStatus? = null,
    val searchQuery: String = "",
    val lastBackupTimestamp: Long? = null,
    val backupFileSizeBytes: Long = 0L,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class ProjectsViewModel(
    private val repository: SiteLedgerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectsUiState())
    val uiState: StateFlow<ProjectsUiState> = _uiState.asStateFlow()

    private var summaryJobs = mutableMapOf<String, Job>()
    private var projectSummaries = mutableMapOf<String, ProjectFinancialSummary>()

    init {
        viewModelScope.launch {
            repository.lastBackupTimestamp.collect { timestamp ->
                _uiState.update { currentState ->
                    currentState.copy(
                        lastBackupTimestamp = timestamp,
                        backupFileSizeBytes = repository.getBackupFileSizeBytes()
                    )
                }
            }
        }

        viewModelScope.launch {
            repository.observeProjects()
                .catch { e ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Error loading projects")
                    }
                }
                .collect { projects ->
                    updateProjectsAndSummaries(projects)
                }
        }
    }

    private fun updateProjectsAndSummaries(projects: List<Project>) {
        val currentProjectIds = projects.map { it.id }.toSet()
        val oldProjectIds = summaryJobs.keys.toList()
        for (oldId in oldProjectIds) {
            if (oldId !in currentProjectIds) {
                summaryJobs[oldId]?.cancel()
                summaryJobs.remove(oldId)
                projectSummaries.remove(oldId)
            }
        }

        for (project in projects) {
            if (project.id !in summaryJobs) {
                summaryJobs[project.id] = viewModelScope.launch {
                    repository.observeProjectSummary(project.id).collect { summary ->
                        projectSummaries[project.id] = summary
                        rebuildProjectList(projects)
                    }
                }
            }
        }

        rebuildProjectList(projects)
    }

    private fun rebuildProjectList(projects: List<Project>) {
        val items = projects.map { project ->
            ProjectWithSummary(
                project = project,
                summary = projectSummaries[project.id] ?: ProjectFinancialSummary()
            )
        }
        _uiState.update { currentState ->
            val filtered = applyFiltersAndSearch(items, currentState.selectedStatusFilter, currentState.searchQuery)
            currentState.copy(
                isLoading = false,
                allProjects = items,
                filteredProjects = filtered
            )
        }
    }

    fun setStatusFilter(status: ProjectStatus?) {
        _uiState.update { currentState ->
            val filtered = applyFiltersAndSearch(currentState.allProjects, status, currentState.searchQuery)
            currentState.copy(
                selectedStatusFilter = status,
                filteredProjects = filtered
            )
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { currentState ->
            val filtered = applyFiltersAndSearch(currentState.allProjects, currentState.selectedStatusFilter, query)
            currentState.copy(
                searchQuery = query,
                filteredProjects = filtered
            )
        }
    }

    private fun applyFiltersAndSearch(
        items: List<ProjectWithSummary>,
        statusFilter: ProjectStatus?,
        query: String
    ): List<ProjectWithSummary> {
        return items.filter { item ->
            val matchesStatus = statusFilter == null || item.project.status == statusFilter
            val trimmedQuery = query.trim().lowercase()
            val matchesQuery = trimmedQuery.isEmpty() ||
                    item.project.name.lowercase().contains(trimmedQuery) ||
                    item.project.location.lowercase().contains(trimmedQuery) ||
                    item.project.ownerName.lowercase().contains(trimmedQuery)
            matchesStatus && matchesQuery
        }
    }

    fun saveProject(project: Project) {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            val result = repository.saveProject(project)
            _uiState.update { currentState ->
                if (result.isSuccess) {
                    currentState.copy(statusMessage = "Project saved successfully.")
                } else {
                    currentState.copy(errorMessage = result.exceptionOrNull()?.message ?: "Failed to save project.")
                }
            }
        }
    }

    fun deleteProject(projectId: String) {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            val result = repository.deleteProject(projectId)
            _uiState.update { currentState ->
                if (result.isSuccess) {
                    currentState.copy(statusMessage = "Project deleted successfully.")
                } else {
                    currentState.copy(errorMessage = result.exceptionOrNull()?.message ?: "Failed to delete project.")
                }
            }
        }
    }

    fun triggerBackup() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            val result = repository.triggerManualBackup()
            _uiState.update { currentState ->
                if (result.isSuccess) {
                    currentState.copy(statusMessage = "Local JSON backup created successfully.")
                } else {
                    currentState.copy(errorMessage = result.exceptionOrNull()?.message ?: "Backup failed.")
                }
            }
        }
    }

    fun getBackupShareUri(): Uri? {
        return repository.getShareableUri()
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    class Factory(private val repository: SiteLedgerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProjectsViewModel::class.java)) {
                return ProjectsViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
