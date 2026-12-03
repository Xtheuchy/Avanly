package com.theuchy.avanly.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.theuchy.avanly.data.local.entity.DashboardMetricsTuple
import com.theuchy.avanly.data.local.entity.ProjectAttachmentEntity
import com.theuchy.avanly.data.local.entity.ProjectEntity
import com.theuchy.avanly.data.local.entity.ProjectWithStatsTuple
import com.theuchy.avanly.domain.model.ProjectStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {

    /**
     * Single-pass aggregated JOIN using covering index `idx_tasks_project_status_due`
     * instead of per-row correlated subqueries.
     */
    @Query(
        """
        SELECT p.*,
            COALESCE(ts.total_tasks, 0) AS total_tasks,
            COALESCE(ts.completed_tasks, 0) AS completed_tasks,
            COALESCE(ts.in_progress_tasks, 0) AS in_progress_tasks,
            COALESCE(ts.pending_tasks, 0) AS pending_tasks,
            COALESCE(att.attachments_count, 0) AS attachments_count
        FROM projects p
        LEFT JOIN (
            SELECT project_id,
                COUNT(*) AS total_tasks,
                SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_tasks,
                SUM(CASE WHEN status = 'IN_PROGRESS' THEN 1 ELSE 0 END) AS in_progress_tasks,
                SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END) AS pending_tasks
            FROM tasks
            WHERE project_id IS NOT NULL
            GROUP BY project_id
        ) ts ON ts.project_id = p.id
        LEFT JOIN (
            SELECT project_id, COUNT(*) AS attachments_count
            FROM project_attachments
            GROUP BY project_id
        ) att ON att.project_id = p.id
        ORDER BY p.updated_at DESC
        """
    )
    fun observeAllProjectsWithStats(): Flow<List<ProjectWithStatsTuple>>

    @Query(
        """
        SELECT p.*,
            COALESCE(ts.total_tasks, 0) AS total_tasks,
            COALESCE(ts.completed_tasks, 0) AS completed_tasks,
            COALESCE(ts.in_progress_tasks, 0) AS in_progress_tasks,
            COALESCE(ts.pending_tasks, 0) AS pending_tasks,
            COALESCE(att.attachments_count, 0) AS attachments_count
        FROM projects p
        LEFT JOIN (
            SELECT project_id,
                COUNT(*) AS total_tasks,
                SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_tasks,
                SUM(CASE WHEN status = 'IN_PROGRESS' THEN 1 ELSE 0 END) AS in_progress_tasks,
                SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END) AS pending_tasks
            FROM tasks
            WHERE project_id IS NOT NULL
            GROUP BY project_id
        ) ts ON ts.project_id = p.id
        LEFT JOIN (
            SELECT project_id, COUNT(*) AS attachments_count
            FROM project_attachments
            GROUP BY project_id
        ) att ON att.project_id = p.id
        WHERE p.status = :status
          AND (:searchQuery = '' OR p.name LIKE '%' || :searchQuery || '%' OR p.description LIKE '%' || :searchQuery || '%')
        ORDER BY p.updated_at DESC
        """
    )
    fun observeFilteredProjectsWithStats(
        status: ProjectStatus,
        searchQuery: String
    ): Flow<List<ProjectWithStatsTuple>>

    @Query(
        """
        SELECT p.*,
            COALESCE(ts.total_tasks, 0) AS total_tasks,
            COALESCE(ts.completed_tasks, 0) AS completed_tasks,
            COALESCE(ts.in_progress_tasks, 0) AS in_progress_tasks,
            COALESCE(ts.pending_tasks, 0) AS pending_tasks,
            COALESCE(att.attachments_count, 0) AS attachments_count
        FROM projects p
        LEFT JOIN (
            SELECT project_id,
                COUNT(*) AS total_tasks,
                SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_tasks,
                SUM(CASE WHEN status = 'IN_PROGRESS' THEN 1 ELSE 0 END) AS in_progress_tasks,
                SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END) AS pending_tasks
            FROM tasks
            WHERE project_id IS NOT NULL
            GROUP BY project_id
        ) ts ON ts.project_id = p.id
        LEFT JOIN (
            SELECT project_id, COUNT(*) AS attachments_count
            FROM project_attachments
            GROUP BY project_id
        ) att ON att.project_id = p.id
        WHERE p.status = 'ACTIVE'
        ORDER BY p.updated_at DESC
        LIMIT :limit
        """
    )
    fun observeRecentActiveProjectsWithStats(limit: Int = 3): Flow<List<ProjectWithStatsTuple>>

    @Query(
        """
        SELECT p.*,
            (SELECT COUNT(*) FROM tasks t WHERE t.project_id = p.id) AS total_tasks,
            (SELECT COUNT(*) FROM tasks t WHERE t.project_id = p.id AND t.status = 'COMPLETED') AS completed_tasks,
            (SELECT COUNT(*) FROM tasks t WHERE t.project_id = p.id AND t.status = 'IN_PROGRESS') AS in_progress_tasks,
            (SELECT COUNT(*) FROM tasks t WHERE t.project_id = p.id AND t.status = 'PENDING') AS pending_tasks,
            (SELECT COUNT(*) FROM project_attachments a WHERE a.project_id = p.id) AS attachments_count
        FROM projects p
        WHERE p.id = :projectId
        LIMIT 1
        """
    )
    fun observeProjectWithStatsById(projectId: Long): Flow<ProjectWithStatsTuple?>

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM projects WHERE status = 'ACTIVE') AS active_projects,
            (SELECT COUNT(*) FROM projects) AS total_projects,
            (SELECT COUNT(*) FROM projects WHERE status = 'COMPLETED') AS completed_projects,
            (SELECT COUNT(*) FROM tasks) AS total_tasks,
            (SELECT COUNT(*) FROM tasks WHERE status = 'COMPLETED') AS completed_tasks,
            (SELECT COUNT(*) FROM tasks WHERE status = 'IN_PROGRESS') AS in_progress_tasks,
            (SELECT COUNT(*) FROM tasks WHERE status = 'PENDING') AS pending_tasks,
            (SELECT COUNT(*) FROM tasks WHERE status != 'COMPLETED' AND priority = 'URGENT') AS urgent_tasks,
            (SELECT COUNT(*) FROM tasks WHERE status != 'COMPLETED' AND due_date IS NOT NULL AND due_date < :todayStartMillis) AS overdue_tasks,
            (SELECT COUNT(*) FROM agenda_events WHERE start_date_time BETWEEN :todayStartMillis AND :todayEndMillis) AS today_events,
            (SELECT COUNT(*) FROM agenda_events) AS total_events,
            (SELECT COUNT(*) FROM reminders WHERE is_enabled = 1 AND reminder_date_time >= :nowMillis) AS upcoming_reminders
        """
    )
    fun observeDashboardMetrics(
        todayStartMillis: Long,
        todayEndMillis: Long,
        nowMillis: Long
    ): Flow<DashboardMetricsTuple>

    @Query("SELECT * FROM projects ORDER BY updated_at DESC")
    suspend fun getAllProjectsSnapshot(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("UPDATE projects SET status = :status, updated_at = :updatedAt WHERE id = :projectId")
    suspend fun updateProjectStatus(projectId: Long, status: ProjectStatus, updatedAt: Long)

    @Query("UPDATE projects SET notes = :notes, updated_at = :updatedAt WHERE id = :projectId")
    suspend fun updateProjectNotes(projectId: Long, notes: String, updatedAt: Long)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: Long)

    @Query("DELETE FROM projects")
    suspend fun deleteAllProjects()

    @Query("SELECT * FROM project_attachments WHERE project_id = :projectId ORDER BY created_at DESC")
    fun observeAttachmentsForProject(projectId: Long): Flow<List<ProjectAttachmentEntity>>

    @Query("SELECT * FROM project_attachments ORDER BY created_at DESC")
    suspend fun getAllAttachmentsSnapshot(): List<ProjectAttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: ProjectAttachmentEntity): Long

    @Query("DELETE FROM project_attachments WHERE id = :attachmentId")
    suspend fun deleteAttachmentById(attachmentId: Long)

    @Query("DELETE FROM project_attachments")
    suspend fun deleteAllAttachments()
}
