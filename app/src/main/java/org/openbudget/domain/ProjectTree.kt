package org.openbudget.domain

import org.openbudget.data.ProjectEntity

object ProjectTree {
    fun validateNew(name: String, parentId: Long?, projects: List<ProjectEntity>) {
        require(name.isNotBlank()) { "Project name cannot be blank" }
        val parent = parentId?.let { id -> projects.firstOrNull { it.id == id } }
        require(parentId == null || parent != null) { "Parent project does not exist" }
        require((parent?.level ?: 0) < 3) { "Projects can have at most three levels" }
    }

    fun validateTree(projects: List<ProjectEntity>) {
        val byId = projects.associateBy(ProjectEntity::id)
        require(byId.size == projects.size) { "Duplicate project id" }
        projects.forEach { project ->
            val visited = mutableSetOf(project.id)
            var parentId = project.parentId
            var depth = 1
            while (parentId != null) {
                require(visited.add(parentId)) { "Project hierarchy contains a cycle" }
                val parent = byId[parentId] ?: error("Missing parent project $parentId")
                require(parent.level == project.level - depth) { "Project levels are inconsistent" }
                depth++
                parentId = parent.parentId
            }
            require(depth == project.level) { "Project level does not match hierarchy" }
            require(depth <= 3) { "Projects can have at most three levels" }
        }
    }

    fun descendants(projectId: Long, projects: List<ProjectEntity>, includeSelf: Boolean = true): Set<Long> {
        validateTree(projects)
        val result = mutableSetOf<Long>()
        if (includeSelf) result += projectId
        var frontier = setOf(projectId)
        while (frontier.isNotEmpty()) {
            frontier = projects.filter { it.parentId != null && it.parentId in frontier }
                .map(ProjectEntity::id).toSet()
            result += frontier
        }
        return result
    }
}
