package com.example

import com.example.ui.components.Code128Encoder
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BakeryLogicTest {
    @Test
    fun code128Encoder_producesValidBarWidths() {
        val widths = Code128Encoder.encode("PC1001")
        // Start (6) + 6 chars (36) + checksum (6) + stop (7) = 55 bar/space elements
        assertEquals(55, widths.size)
        assertTrue(widths.all { it in 1..4 })
    }

    @Test
    fun currencyUtils_formatsIndianRupees() {
        val formatted = CurrencyUtils.formatRupees(1250.0)
        assertTrue(formatted.contains("₹"))
        assertTrue(formatted.contains("1,250"))
    }

    @Test
    fun dateUtils_formatsIsoDate() {
        val display = DateUtils.formatDisplayDate("2026-12-17")
        assertEquals("17 Dec 2026", display)
    }
}
