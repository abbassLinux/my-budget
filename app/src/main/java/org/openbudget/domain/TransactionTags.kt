package org.openbudget.domain

import java.util.Locale

object TransactionTags {
    private val inlineTag = Regex("#([\\p{L}\\p{N}_-]+)")

    fun parse(input: String, note: String): List<String> {
        val enteredTags = input.split(',', '،')
            .map { it.trim().removePrefix("#").trim() }
            .filter(String::isNotBlank)
        val noteTags = inlineTag.findAll(note).map { it.groupValues[1] }.toList()
        return (enteredTags + noteTags).distinctBy { it.lowercase(Locale.ROOT) }
    }
}
