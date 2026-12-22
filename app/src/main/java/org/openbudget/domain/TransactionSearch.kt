package org.openbudget.domain

import org.openbudget.data.ProjectEntity
import java.math.BigDecimal

enum class SearchScope { ALL, NOTES, PROJECTS, CATEGORIES, TAGS, ACCOUNTS }
enum class TagMatch { ANY, ALL }

data class SearchRecord(
    val id: Long,
    val amount: BigDecimal,
    val kind: TransactionKind,
    val occurredAt: Long,
    val note: String,
    val projectId: Long?,
    val categoryId: Long?,
    val accountId: Long,
    val tagIds: Set<Long> = emptySet(),
    val projectName: String = "",
    val categoryName: String = "",
    val accountName: String = "",
    val tagNames: Set<String> = emptySet(),
    val hasAttachment: Boolean = false,
    val recurring: Boolean = false
)

data class TransactionFilter(
    val query: String = "",
    val scope: SearchScope = SearchScope.ALL,
    val from: Long? = null,
    val through: Long? = null,
    val minAmount: BigDecimal? = null,
    val maxAmount: BigDecimal? = null,
    val kinds: Set<TransactionKind> = emptySet(),
    val projectIds: Set<Long> = emptySet(),
    val includeProjectDescendants: Boolean = false,
    val projects: List<ProjectEntity> = emptyList(),
    val categoryIds: Set<Long> = emptySet(),
    val tagIds: Set<Long> = emptySet(),
    val tagMatch: TagMatch = TagMatch.ANY,
    val accountIds: Set<Long> = emptySet(),
    val attachment: Boolean? = null,
    val recurring: Boolean? = null
)

object TransactionSearch {
    fun filter(records: Iterable<SearchRecord>, filter: TransactionFilter): List<SearchRecord> {
        require(filter.minAmount == null || filter.maxAmount == null || filter.minAmount <= filter.maxAmount) {
            "Minimum amount cannot exceed maximum amount"
        }
        val selectedProjectIds = if (filter.includeProjectDescendants && filter.projectIds.isNotEmpty()) {
            filter.projectIds.flatMap { ProjectTree.descendants(it, filter.projects) }.toSet()
        } else filter.projectIds
        val query = filter.query.trim().lowercase()
        return records.filter { item ->
            val searchMatches = query.isEmpty() || searchFields(item, filter.scope)
                .any { query in it.lowercase() }
            searchMatches &&
                (filter.from == null || item.occurredAt >= filter.from) &&
                (filter.through == null || item.occurredAt <= filter.through) &&
                (filter.minAmount == null || item.amount >= filter.minAmount) &&
                (filter.maxAmount == null || item.amount <= filter.maxAmount) &&
                (filter.kinds.isEmpty() || item.kind in filter.kinds) &&
                (selectedProjectIds.isEmpty() ||
                    (item.projectId != null && item.projectId in selectedProjectIds)) &&
                (filter.categoryIds.isEmpty() ||
                    (item.categoryId != null && item.categoryId in filter.categoryIds)) &&
                (filter.accountIds.isEmpty() || item.accountId in filter.accountIds) &&
                (filter.tagIds.isEmpty() || when (filter.tagMatch) {
                    TagMatch.ANY -> item.tagIds.intersect(filter.tagIds).isNotEmpty()
                    TagMatch.ALL -> item.tagIds.containsAll(filter.tagIds)
                }) &&
                (filter.attachment == null || item.hasAttachment == filter.attachment) &&
                (filter.recurring == null || item.recurring == filter.recurring)
        }
    }

    private fun searchFields(item: SearchRecord, scope: SearchScope): List<String> = when (scope) {
        SearchScope.ALL -> listOf(
            item.note, item.amount.toPlainString(), item.projectName,
            item.categoryName, item.accountName
        ) + item.tagNames
        SearchScope.NOTES -> listOf(item.note)
        SearchScope.PROJECTS -> listOf(item.projectName)
        SearchScope.CATEGORIES -> listOf(item.categoryName)
        SearchScope.TAGS -> item.tagNames.toList()
        SearchScope.ACCOUNTS -> listOf(item.accountName)
    }
}
