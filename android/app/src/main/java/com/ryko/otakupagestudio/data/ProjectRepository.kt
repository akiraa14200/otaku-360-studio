package com.ryko.otakupagestudio.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ProjectRepository(private val dao: ProjectDao) {
    fun observeProjects(): Flow<List<ProjectEntity>> = dao.observeProjects()

    suspend fun createProject(name: String, type: String) {
        val now = System.currentTimeMillis()
        val projectId = UUID.randomUUID().toString()
        val (width, height) = when (type) {
            "weekly" -> 1080 to 1350
            "cover" -> 1600 to 2400
            else -> 1080 to 1350
        }
        dao.upsertProject(ProjectEntity(projectId, name.trim(), type, now, now))
        dao.upsertPage(
            PageEntity(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                title = "Page 1",
                width = width,
                height = height,
                position = 0
            )
        )
    }

    suspend fun renameProject(id: String, name: String) {
        val project = dao.getProject(id) ?: return
        dao.upsertProject(project.copy(name = name.trim(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun duplicateProject(id: String) {
        val source = dao.getProject(id) ?: return
        val copyId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.upsertProject(source.copy(id = copyId, name = "${source.name} copy", createdAt = now, updatedAt = now))
        dao.getPagesOnce(id).forEach { page ->
            val newPageId = UUID.randomUUID().toString()
            dao.upsertPage(page.copy(id = newPageId, projectId = copyId))
            dao.getLayersOnce(page.id).forEach { layer ->
                dao.upsertLayer(layer.copy(id = UUID.randomUUID().toString(), pageId = newPageId))
            }
        }
    }

    suspend fun deleteProject(id: String) = dao.deleteProject(id)
}
