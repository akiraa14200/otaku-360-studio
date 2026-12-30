package com.ryko.otakupagestudio.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(@PrimaryKey val id: String, val name: String, val projectType: String, val createdAt: Long, val updatedAt: Long)
@Entity(tableName = "pages", foreignKeys = [ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"], onDelete = ForeignKey.CASCADE)], indices = [Index("projectId")])
data class PageEntity(@PrimaryKey val id: String, val projectId: String, val title: String, val width: Int, val height: Int, val position: Int)
@Entity(tableName = "layers", foreignKeys = [ForeignKey(entity = PageEntity::class, parentColumns = ["id"], childColumns = ["pageId"], onDelete = ForeignKey.CASCADE)], indices = [Index("pageId")])
data class LayerEntity(@PrimaryKey val id: String, val pageId: String, val layerType: String, val name: String, val payload: String, val position: Int, val isLocked: Boolean = false, val isVisible: Boolean = true)

@Dao
interface ProjectDao {
 @Query("SELECT * FROM projects ORDER BY updatedAt DESC") fun observeProjects(): Flow<List<ProjectEntity>>
 @Query("SELECT * FROM projects WHERE id = :id LIMIT 1") suspend fun getProject(id: String): ProjectEntity?
 @Upsert suspend fun upsertProject(project: ProjectEntity)
 @Query("DELETE FROM projects WHERE id = :id") suspend fun deleteProject(id: String)
 @Query("SELECT * FROM pages WHERE projectId = :projectId ORDER BY position") fun observePages(projectId: String): Flow<List<PageEntity>>
 @Query("SELECT * FROM pages WHERE projectId = :projectId ORDER BY position") suspend fun getPagesOnce(projectId: String): List<PageEntity>
 @Upsert suspend fun upsertPage(page: PageEntity)
 @Query("SELECT * FROM layers WHERE pageId = :pageId ORDER BY position") fun observeLayers(pageId: String): Flow<List<LayerEntity>>
 @Query("SELECT * FROM layers WHERE pageId = :pageId ORDER BY position") suspend fun getLayersOnce(pageId: String): List<LayerEntity>
 @Upsert suspend fun upsertLayer(layer: LayerEntity)
 @Query("DELETE FROM layers WHERE id = :id") suspend fun deleteLayer(id: String)
}

@Database(entities = [ProjectEntity::class, PageEntity::class, LayerEntity::class], version = 1, exportSchema = true)
abstract class ProjectDatabase : RoomDatabase() { abstract fun projectDao(): ProjectDao }
