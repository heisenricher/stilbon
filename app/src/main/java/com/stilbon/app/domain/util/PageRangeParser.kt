package com.stilbon.app.domain.util

object PageRangeParser {

    /**
     * Parses a page range string (e.g. "1-5,7,10-20") and returns a sorted list of 1-based page indices.
     * @param rangeStr The user input string.
     * @param maxPages The total page count of the source document.
     * @return List of 1-based page numbers.
     * @throws IllegalArgumentException if the input is malformed or contains page numbers out of bounds.
     */
    fun parse(rangeStr: String, maxPages: Int): List<Int> {
        if (rangeStr.isBlank()) {
            throw IllegalArgumentException("Page range cannot be empty")
        }

        val pages = mutableSetOf<Int>()
        val parts = rangeStr.split(",")

        for (part in parts) {
            val trimmed = part.trim()
            if (trimmed.isEmpty()) continue

            if (trimmed.contains("-")) {
                val rangeParts = trimmed.split("-")
                if (rangeParts.size != 2) {
                    throw IllegalArgumentException("Invalid range format: '$trimmed'")
                }
                val startStr = rangeParts[0].trim()
                val endStr = rangeParts[1].trim()

                val start = startStr.toIntOrNull() 
                    ?: throw IllegalArgumentException("Invalid number in range: '$startStr'")
                val end = endStr.toIntOrNull() 
                    ?: throw IllegalArgumentException("Invalid number in range: '$endStr'")

                if (start <= 0 || end <= 0) {
                    throw IllegalArgumentException("Page numbers must be positive: '$trimmed'")
                }
                if (start > maxPages || end > maxPages) {
                    throw IllegalArgumentException("Page number exceeds total pages ($maxPages): '$trimmed'")
                }
                if (start > end) {
                    throw IllegalArgumentException("Start page must be less than or equal to end page: '$trimmed'")
                }

                for (i in start..end) {
                    pages.add(i)
                }
            } else {
                val page = trimmed.toIntOrNull() 
                    ?: throw IllegalArgumentException("Invalid page number: '$trimmed'")
                if (page <= 0) {
                    throw IllegalArgumentException("Page numbers must be positive: '$page'")
                }
                if (page > maxPages) {
                    throw IllegalArgumentException("Page number $page exceeds total pages ($maxPages)")
                }
                pages.add(page)
            }
        }

        if (pages.isEmpty()) {
            throw IllegalArgumentException("No valid pages specified")
        }

        return pages.sorted()
    }
}
