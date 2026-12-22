package org.openbudget.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.openbudget.data.ProjectEntity

class ProjectTreeTest {
    @Test
    fun aggregatesDescendantsAcrossThreeLevels() {
        val projects = listOf(
            ProjectEntity(1, "Studio", null, 1),
            ProjectEntity(2, "Client", 1, 2),
            ProjectEntity(3, "Website", 2, 3)
        )
        assertEquals(setOf(1L, 2L, 3L), ProjectTree.descendants(1, projects))
        assertEquals(setOf(3L), ProjectTree.descendants(3, projects))
    }

    @Test
    fun rejectsCyclesAndFourthLevelProjects() {
        assertThrows(IllegalArgumentException::class.java) {
            ProjectTree.validateTree(
                listOf(ProjectEntity(1, "One", 2, 1), ProjectEntity(2, "Two", 1, 2))
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            ProjectTree.validateNew("Too deep", 3, listOf(ProjectEntity(3, "Leaf", 2, 3)))
        }
    }
}
