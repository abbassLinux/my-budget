package org.openbudget.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import org.openbudget.data.ProjectEntity
import java.math.BigDecimal

class TransactionSearchTest {
    private val records = listOf(
        SearchRecord(1, BigDecimal("10.50"), TransactionKind.EXPENSE, 100, "Lunch", 3, 5, 1, setOf(7, 8), "Work", "Food", "Cash", setOf("meal", "team")),
        SearchRecord(2, BigDecimal("100"), TransactionKind.INCOME, 200, "Invoice", 4, 6, 2, setOf(7), "Client", "Salary", "Bank", setOf("client"))
    )

    @Test
    fun filtersByScopeRangeAmountAndAllTags() {
        val result = TransactionSearch.filter(
            records,
            TransactionFilter(
                query = "work",
                scope = SearchScope.PROJECTS,
                from = 50,
                through = 150,
                minAmount = BigDecimal("10"),
                maxAmount = BigDecimal("11"),
                tagIds = setOf(7, 8),
                tagMatch = TagMatch.ALL
            )
        )
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun rejectsInvalidAmountRange() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            TransactionSearch.filter(records, TransactionFilter(minAmount = BigDecimal("9"), maxAmount = BigDecimal("1")))
        }
    }

    @Test
    fun optionallyIncludesNestedProjects() {
        val tree = listOf(
            ProjectEntity(10, "Root", null, 1),
            ProjectEntity(11, "Child", 10, 2),
            ProjectEntity(12, "Leaf", 11, 3)
        )
        val result = TransactionSearch.filter(
            listOf(records.first().copy(projectId = 12)),
            TransactionFilter(projectIds = setOf(10), includeProjectDescendants = true, projects = tree)
        )
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun filtersTransfersAsTheirOwnOperationKind() {
        val result = TransactionSearch.filter(
            records + records.first().copy(id = 3, kind = TransactionKind.TRANSFER),
            TransactionFilter(kinds = setOf(TransactionKind.TRANSFER))
        )
        assertEquals(listOf(3L), result.map { it.id })
    }
}
