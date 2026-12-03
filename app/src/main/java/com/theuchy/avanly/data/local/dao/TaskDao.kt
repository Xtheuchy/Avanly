package com.theuchy.avanly.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.theuchy.avanly.data.local.entity.TaskEntity
import com.theuchy.avanly.data.local.entity.TaskWithProjectTuple
import com.theuchy.avanly.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Query(
        """
        SELECT t.*, p.name AS project_name
        FROM tasks t
        LEFT JOIN projects p ON t.project_id = p.id
        ORDER BY
            CASE t.status
                WHEN 'IN_PROGRESS' THEN 0
                WHEN 'PENDING' THEN 1
                ELSE 2
            END,
            CASE WHEN t.due_date IS NULL THEN 1 ELSE 0 END,
            t.due_date ASC,
            t.updated_at DESC
        """
    )
    fun observeAllTasksWithProject(): Flow<List<TaskWithProjectTuple>>

    @Query(
        """
        SELECT t.*, p.name AS project_name
        FROM tasks t
        LEFT JOIN projects p ON t.project_id = p.id
        WHERE (:filterByStatus = 0 OR t.status = :status)
          AND (
            :searchQuery = ''
            OR t.title LIKE '%' || :searchQuery || '%'
            OR t.description LIKE '%' || :searchQuery || '%'
            OR p.name LIKE '%' || :searchQuery || '%'
          )
        ORDER BY
            CASE t.status
                WHEN 'IN_PROGRESS' THEN 0
                WHEN 'PENDING' THEN 1
                ELSE 2
            END,
            CASE WHEN t.due_date IS NULL THEN 1 ELSE 0 END,
            t.due_date ASC,
            t.updated_at DESC
        """
    )
    fun observeFilteredTasksWithProject(
        filterByStatus: Int,
        status: TaskStatus,
        searchQuery: String
    ): Flow<List<TaskWithProjectTuple>>

    @Query(
        """
        SELECT t.*, p.name AS project_name
        FROM tasks t
        LEFT JOIN projects p ON t.project_id = p.id
        WHERE (t.due_date BETWEEN :todayStartMillis AND :todayEndMillis)
           OR (t.status != 'COMPLETED')
        ORDER BY
            CASE WHEN t.due_date BETWEEN :todayStartMillis AND :todayEndMillis THEN 0 ELSE 1 END,
            CASE t.status WHEN 'IN_PROGRESS' THEN 0 WHEN 'PENDING' THEN 1 ELSE 2 END,
            CASE WHEN t.due_date IS NULL THEN 1 ELSE 0 END,
            t.due_date ASC
        LIMIT :limit
        """
    )
    fun observeHomeActivityTasks(
        todayStartMillis: Long,
        todayEndMillis: Long,
        limit: Int = 5
    ): Flow<List<TaskWithProjectTuple>>

    @Query(
        """
        SELECT t.*, p.name AS project_name
        FROM tasks t
        LEFT JOIN projects p ON t.project_id = p.id
        WHERE t.project_id = :projectId
        ORDER BY
            CASE t.status
                WHEN 'IN_PROGRESS' THEN 0
                WHEN 'PENDING' THEN 1
                ELSE 2
            END,
            CASE WHEN t.due_date IS NULL THEN 1 ELSE 0 END,
            t.due_date ASC,
            t.updated_at DESC
        """
    )
    fun observeTasksByProject(projectId: Long): Flow<List<TaskWithProjectTuple>>

    @Query("SELECT * FROM tasks WHERE project_id = :projectId")
    suspend fun getTasksByProjectSnapshot(projectId: Long): List<TaskEntity>

    @Query(
        """
        SELECT t.*, p.name AS project_name
        FROM tasks t
        LEFT JOIN projects p ON t.project_id = p.id
        WHERE t.due_date BETWEEN :startMillis AND :endMillis
        ORDER BY t.due_date ASC
        """
    )
    fun observeTasksInDateRange(startMillis: Long, endMillis: Long): Flow<List<TaskWithProjectTuple>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Query("SELECT * FROM tasks ORDER BY updated_at DESC")
    suspend fun getAllTasksSnapshot(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("UPDATE tasks SET status = :status, updated_at = :updatedAt WHERE id = :taskId")
    suspend fun updateTaskStatus(taskId: Long, status: TaskStatus, updatedAt: Long)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()
}
