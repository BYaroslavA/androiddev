package com.example.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun wishItem_creationAndToggle_isCorrect() {
        val item = WishItem(
            id = 1L,
            title = "Навушники",
            description = "Бездротові навушники",
            price = 4500.0,
            holiday = "🎄 Новий Рік",
            iconResId = R.drawable.ic_headphones,
            isFulfilled = false
        )

        assertEquals("Навушники", item.title)
        assertEquals(4500.0, item.price, 0.001)
        assertFalse(item.isFulfilled)

        item.isFulfilled = true
        assertTrue(item.isFulfilled)
    }

    @Test
    fun wishList_sumAndFilter_isCorrect() {
        val list = listOf(
            WishItem(title = "Item 1", description = "Desc 1", price = 1000.0, holiday = "🎄 Новий Рік", iconResId = 0),
            WishItem(title = "Item 2", description = "Desc 2", price = 2500.0, holiday = "🎂 День Народження", iconResId = 0),
            WishItem(title = "Item 3", description = "Desc 3", price = 1500.0, holiday = "🎄 Новий Рік", iconResId = 0)
        )

        val totalCost = list.sumOf { it.price }
        assertEquals(5000.0, totalCost, 0.001)

        val newYearItems = list.filter { it.holiday.contains("Новий Рік") }
        assertEquals(2, newYearItems.size)
        assertEquals(2500.0, newYearItems.sumOf { it.price }, 0.001)
    }
}
