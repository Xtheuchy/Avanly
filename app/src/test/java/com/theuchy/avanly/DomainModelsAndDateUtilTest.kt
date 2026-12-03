package com.theuchy.avanly

import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.domain.model.DashboardStats
import com.theuchy.avanly.domain.model.Project
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.ProjectWithStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DomainModelsAndDateUtilTest {

    @Test
    fun dashboardStats_overallProgressPercent_handlesZeroTasks() {
        val stats = DashboardStats(totalTasksCount = 0, completedTasksCount = 0)
        assertEquals(0, stats.overallProgressPercent)
    }

    @Test
    fun dashboardStats_overallProgressPercent_calculatesCorrectly() {
        val stats = DashboardStats(totalTasksCount = 30, completedTasksCount = 18)
        assertEquals(60, stats.overallProgressPercent)
    }

    @Test
    fun projectWithStats_progressPercent_reflectsCompletedTasks() {
        val project = Project(id = 1L, name = "Desarrollo web")
        val stats = ProjectWithStats(
            project = project,
            totalTasks = 8,
            completedTasks = 5,
            inProgressTasks = 2,
            pendingTasks = 1
        )
        assertEquals(62, stats.progressPercent)
    }

    @Test
    fun projectWithStats_completedProjectWithNoTasks_is100Percent() {
        val project = Project(id = 2L, name = "Cerrado", status = ProjectStatus.COMPLETED)
        val stats = ProjectWithStats(project = project, totalTasks = 0, completedTasks = 0)
        assertEquals(100, stats.progressPercent)
    }

    @Test
    fun dateTimeFormatter_formatsRelativeTodayAndTomorrow() {
        val today = LocalDate.of(2027, 1, 23)
        val todayMillis = DateTimeFormatterUtil.localDateTimeToMillis(
            LocalDateTime.of(2027, 1, 23, 10, 0)
        )
        val tomorrowMillis = DateTimeFormatterUtil.localDateTimeToMillis(
            LocalDateTime.of(2027, 1, 24, 9, 0)
        )

        assertTrue(DateTimeFormatterUtil.formatRelativeDateTime(todayMillis, now = today).startsWith("Hoy,"))
        assertTrue(DateTimeFormatterUtil.formatRelativeDateTime(tomorrowMillis, now = today).startsWith("Mañana,"))
    }
}
