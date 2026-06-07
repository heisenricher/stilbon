package com.stilbon.app.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PageRangeParserTest {

    @Test
    fun `parse single page returns list with one element`() {
        val result = PageRangeParser.parse("5", maxPages = 10)
        assertEquals(listOf(5), result)
    }

    @Test
    fun `parse simple range returns all elements inclusive`() {
        val result = PageRangeParser.parse("2-6", maxPages = 10)
        assertEquals(listOf(2, 3, 4, 5, 6), result)
    }

    @Test
    fun `parse compound range returns merged sorted elements`() {
        val result = PageRangeParser.parse("1-3,5,7-9", maxPages = 10)
        assertEquals(listOf(1, 2, 3, 5, 7, 8, 9), result)
    }

    @Test
    fun `parse with spaces handles whitespace correctly`() {
        val result = PageRangeParser.parse(" 1 - 3 ,  5 , 7 - 9 ", maxPages = 10)
        assertEquals(listOf(1, 2, 3, 5, 7, 8, 9), result)
    }

    @Test
    fun `parse duplicate pages returns deduplicated sorted list`() {
        val result = PageRangeParser.parse("1-3, 2, 3-4", maxPages = 10)
        assertEquals(listOf(1, 2, 3, 4), result)
    }

    @Test
    fun `parse empty range throws exception`() {
        assertThrows(IllegalArgumentException::class.java) {
            PageRangeParser.parse("", maxPages = 10)
        }
        assertThrows(IllegalArgumentException::class.java) {
            PageRangeParser.parse("   ", maxPages = 10)
        }
    }

    @Test
    fun `parse page exceeding maxPages throws exception`() {
        assertThrows(IllegalArgumentException::class.java) {
            PageRangeParser.parse("12", maxPages = 10)
        }
        assertThrows(IllegalArgumentException::class.java) {
            PageRangeParser.parse("1-15", maxPages = 10)
        }
    }

    @Test
    fun `parse negative page number throws exception`() {
        assertThrows(IllegalArgumentException::class.java) {
            PageRangeParser.parse("-3", maxPages = 10)
        }
        assertThrows(IllegalArgumentException::class.java) {
            PageRangeParser.parse("1--5", maxPages = 10)
        }
    }

    @Test
    fun `parse descending range throws exception`() {
        assertThrows(IllegalArgumentException::class.java) {
            PageRangeParser.parse("5-2", maxPages = 10)
        }
    }

    @Test
    fun `parse malformed tokens throws exception`() {
        assertThrows(IllegalArgumentException::class.java) {
            PageRangeParser.parse("1-2-3", maxPages = 10)
        }
        assertThrows(IllegalArgumentException::class.java) {
            PageRangeParser.parse("1-a", maxPages = 10)
        }
        assertThrows(IllegalArgumentException::class.java) {
            PageRangeParser.parse("abc", maxPages = 10)
        }
    }
}
