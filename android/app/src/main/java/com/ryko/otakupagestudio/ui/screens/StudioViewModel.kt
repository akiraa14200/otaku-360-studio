package com.ryko.otakupagestudio.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ryko.otakupagestudio.data.ProjectEntity
import com.ryko.otakupagestudio.data.ProjectRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudioViewModel(private val repository: ProjectRepository) : ViewModel() {
    val projects = repository.observeProjects().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    fun createProject(name: String, type: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createProject(name, type) }
    }

    fun renameProject(project: ProjectEntity, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.renameProject(project.id, name) }
    }

    fun duplicateProject(project: ProjectEntity) {
        viewModelScope.launch { repository.duplicateProject(project.id) }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch { repository.deleteProject(project.id) }
    }

    class Factory(private val repository: ProjectRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(StudioViewModel::class.java))
            return StudioViewModel(repository) as T
        }
    }
}
