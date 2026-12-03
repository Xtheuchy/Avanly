package com.theuchy.avanly

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.theuchy.avanly.data.local.AvanlyDatabase
import com.theuchy.avanly.data.local.AvanlyMigrations
import com.theuchy.avanly.data.local.entity.AgendaEventEntity
import com.theuchy.avanly.data.local.entity.ProjectEntity
import com.theuchy.avanly.data.local.entity.ReminderEntity
import com.theuchy.avanly.data.local.entity.TaskEntity
import com.theuchy.avanly.data.repository.RoomDataManagementRepository
import com.theuchy.avanly.domain.model.AgendaEventType
import com.theuchy.avanly.domain.model.Priority
import com.theuchy.avanly.domain.model.ProjectIconKey
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.TaskStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AvanlyDatabaseDaoTest {

    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AvanlyDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    private lateinit var database: AvanlyDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AvanlyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun migration1To2_preservesDataAndCreatesCompositeIndices() {
        val dbName = "migration_test_avanly.db"
        migrationHelper.createDatabase(dbName, 1).apply {
            execSQL(
                """
                INSERT INTO projects (id, name, description, color_hex, icon_key, priority, start_date, end_date, status, notes, created_at, updated_at)
                VALUES (1, 'Migración', 'Prueba', 8141549, 'CODE', 'HIGH', NULL, 1900000000000, 'ACTIVE', '', 1000, 1000)
                """.trimIndent()
            )
            close()
        }

        val migratedDb = migrationHelper.runMigrationsAndValidate(
            dbName,
            2,
            true,
            AvanlyMigrations.MIGRATION_1_2
        )
        migratedDb.query("SELECT name FROM projects WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Migración", cursor.getString(0))
        }
        migratedDb.close()
    }

    @Test
    fun projectAndTasksRelation_computesSinglePassStatsAndCascadesDelete() = runTest {
        val projectId = database.projectDao().insertProject(
            ProjectEntity(
                name = "Desarrollo web",
                description = "Sitio principal",
                iconKey = ProjectIconKey.CODE,
                priority = Priority.HIGH,
                status = ProjectStatus.ACTIVE
            )
        )

        database.taskDao().insertTask(
            TaskEntity(projectId = projectId, title = "Diseño", status = TaskStatus.COMPLETED, priority = Priority.HIGH)
        )
        database.taskDao().insertTask(
            TaskEntity(projectId = projectId, title = "API", status = TaskStatus.IN_PROGRESS, priority = Priority.URGENT)
        )
        database.taskDao().insertTask(
            TaskEntity(projectId = null, title = "Tarea independiente", status = TaskStatus.PENDING, priority = Priority.LOW)
        )

        val filteredList = database.projectDao()
            .observeFilteredProjectsWithStats(ProjectStatus.ACTIVE, "Desarrollo")
            .first()
        assertEquals(1, filteredList.size)
        assertEquals(2, filteredList.first().totalTasks)
        assertEquals(1, filteredList.first().completedTasks)
        assertEquals(1, filteredList.first().inProgressTasks)

        val metrics = database.projectDao()
            .observeDashboardMetrics(0L, Long.MAX_VALUE, 0L)
            .first()
        assertEquals(1, metrics.activeProjectsCount)
        assertEquals(3, metrics.totalTasksCount)
        assertEquals(1, metrics.urgentTasksCount)

        database.projectDao().deleteProjectById(projectId)
        val remainingTasks = database.taskDao().observeAllTasksWithProject().first()
        assertEquals(1, remainingTasks.size)
        assertNull(remainingTasks.first().task.projectId)
    }

    @Test
    fun reminderDao_snoozesTogglesAndCascadesOnTaskOrEventDelete() = runTest {
        val taskId = database.taskDao().insertTask(
            TaskEntity(title = "Preparar reporte", priority = Priority.HIGH)
        )
        val eventId = database.agendaEventDao().insertEvent(
            AgendaEventEntity(
                title = "Demo cliente",
                startDateTime = 1_800_000_000_000L,
                eventType = AgendaEventType.EVENT
            )
        )

        val taskRemId = database.reminderDao().insertReminder(
            ReminderEntity(taskId = taskId, title = "Aviso tarea", reminderDateTime = 1_800_001_000_000L, isEnabled = true)
        )
        val eventRemId = database.reminderDao().insertReminder(
            ReminderEntity(eventId = eventId, title = "Aviso evento", reminderDateTime = 1_800_000_000_000L, isEnabled = true)
        )

        database.reminderDao().setReminderEnabled(taskRemId, false)
        assertFalse(database.reminderDao().getReminderById(taskRemId)!!.isEnabled)

        database.reminderDao().snoozeReminder(taskRemId, 1_800_005_000_000L)
        val snoozed = database.reminderDao().getReminderById(taskRemId)!!
        assertTrue(snoozed.isEnabled)
        assertEquals(1_800_005_000_000L, snoozed.reminderDateTime)

        database.taskDao().deleteTaskById(taskId)
        assertNull(database.reminderDao().getReminderById(taskRemId))
        assertNotNull(database.reminderDao().getReminderById(eventRemId))

        database.agendaEventDao().deleteEventById(eventId)
        assertNull(database.reminderDao().getReminderById(eventRemId))
    }

    @Test
    fun backupExportAndImport_restoresAllEntitiesAtomically() = runTest {
        val dataRepo = RoomDataManagementRepository(database)
        val projectId = database.projectDao().insertProject(
            ProjectEntity(name = "Proyecto Backup", priority = Priority.HIGH)
        )
        val taskId = database.taskDao().insertTask(
            TaskEntity(projectId = projectId, title = "Tarea Backup", priority = Priority.MEDIUM)
        )
        val eventId = database.agendaEventDao().insertEvent(
            AgendaEventEntity(
                title = "Evento Backup",
                startDateTime = 1_800_000_000_000L,
                eventType = AgendaEventType.GOAL
            )
        )
        database.reminderDao().insertReminder(
            ReminderEntity(
                taskId = taskId,
                title = "Recordatorio Backup",
                reminderDateTime = 1_800_001_000_000L,
                isEnabled = true
            )
        )

        val backupJson = dataRepo.exportBackupJson()
        dataRepo.clearAllLocalData()
        assertTrue(database.projectDao().getAllProjectsSnapshot().isEmpty())
        assertTrue(database.taskDao().getAllTasksSnapshot().isEmpty())

        val restoreResult = dataRepo.importBackupJson(backupJson)
        assertTrue(restoreResult.isSuccess)
        val summary = restoreResult.getOrThrow()
        assertEquals(1, summary.projectsRestored)
        assertEquals(1, summary.tasksRestored)
        assertEquals(1, summary.eventsRestored)
        assertEquals(1, summary.remindersRestored)
        assertNotNull(database.agendaEventDao().getEventById(eventId))
    }
}
