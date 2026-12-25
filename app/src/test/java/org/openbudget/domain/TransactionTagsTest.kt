package org.openbudget.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionTagsTest {
    @Test
    fun parsesCommaSeparatedTagsAndArabicHashtags() {
        assertEquals(
            listOf("food", "groceries", "طعام", "ميزانية"),
            TransactionTags.parse("#food، groceries", "Lunch #طعام #ميزانية")
        )
    }

    @Test
    fun removesDuplicatesWithoutChangingFirstSpelling() {
        assertEquals(
            listOf("Fuel", "HOME"),
            TransactionTags.parse("Fuel, fuel", "Refill #HOME #home")
        )
    }
}
