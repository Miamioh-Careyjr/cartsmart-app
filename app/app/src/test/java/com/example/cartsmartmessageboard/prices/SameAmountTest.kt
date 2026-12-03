package com.example.cartsmartmessageboard.prices

import com.example.cartsmartmessageboard.prices.data.KROGER_ID
import com.example.cartsmartmessageboard.prices.data.Listing
import com.example.cartsmartmessageboard.prices.data.NotCompared
import com.example.cartsmartmessageboard.prices.data.Product
import com.example.cartsmartmessageboard.prices.data.WALMART_ID
import com.example.cartsmartmessageboard.prices.data.sameAmount
import com.example.cartsmartmessageboard.prices.data.whyNotCompared
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The cases from the Dec 2 review of PR 14, plus the bananas case the totals were built for. */
class SameAmountTest {
    private fun listing(storeId: String, price: Double?, unitPrice: Double?, unit: String?, size: String?) = Listing(
        itemId = "$storeId-item", storeId = storeId, store = storeId, name = "item", brand = null, size = size,
        price = price, regularPrice = null, onSale = false, unitPrice = unitPrice, unit = unit, unitPriceText = null,
        where = null, aisle = null, inStock = true, imageUrl = null, pageUrl = null, matchesProduct = true,
        active = true, previousPrice = null,
    )

    private fun product(vararg best: Listing) = Product(
        id = "p", name = "p", searchTerm = "p", comparedPer = null, verdict = null, cheapest = null,
        best = best.toList(), checkedAt = emptyMap(), updatedAt = null,
    )

    @Test
    fun differentSizesWithoutUnitPricesAreLeftOut() {
        val p = product(
            listing(KROGER_ID, 2.99, null, null, "16 oz"),
            listing(WALMART_ID, 8.99, null, null, "64 oz"),
        )
        assertNull(p.sameAmount())
        assertEquals(NotCompared.SIZES_UNKNOWN, p.whyNotCompared())
    }

    @Test
    fun sameSizeTextWithoutUnitPricesCompares() {
        val s = product(
            listing(KROGER_ID, 2.99, null, null, "16 oz"),
            listing(WALMART_ID, 2.50, null, null, "16 OZ."),
        ).sameAmount()!!
        assertEquals("package", s.unit)
        assertEquals(2.50, s.walmart, 0.001)
    }

    @Test
    fun zeroWalmartUnitPriceNeverGivesZero() {
        // Same size text: the sticker price counts, not $0.
        val same = product(
            listing(KROGER_ID, 3.49, 0.027, "fl oz", "1 gal"),
            listing(WALMART_ID, 3.28, 0.0, "fl oz", "1 gal"),
        ).sameAmount()!!
        assertEquals(3.28, same.walmart, 0.001)
        // Different size text: left out.
        val differs = product(
            listing(KROGER_ID, 3.49, 0.027, "fl oz", "1 gal"),
            listing(WALMART_ID, 1.98, 0.0, "fl oz", "half gal"),
        )
        assertNull(differs.sameAmount())
    }

    @Test
    fun differentUnitsAreLeftOut() {
        val p = product(
            listing(KROGER_ID, 0.59, 0.59, "lb", "1 lb"),
            listing(WALMART_ID, 0.17, 0.17, "each", "1 each"),
        )
        assertNull(p.sameAmount())
    }

    @Test
    fun walmartIsPricedForKrogersAmount() {
        // Kroger 1 lb for $0.59; Walmart sells 3 lb for $1.32 ($0.44/lb), so 1 lb is $0.44.
        val s = product(
            listing(KROGER_ID, 0.59, 0.59, "lb", "1 lb"),
            listing(WALMART_ID, 1.32, 0.44, "lb", "3 lb"),
        ).sameAmount()!!
        assertEquals(1.0, s.amount, 0.001)
        assertEquals(0.44, s.walmart, 0.001)
        assertTrue(s.walmartPackageDiffers)
    }

    @Test
    fun samePackageKeepsWalmartsStickerPrice() {
        val s = product(
            listing(KROGER_ID, 3.49, 3.49 / 128, "fl oz", "1 gal"),
            listing(WALMART_ID, 3.28, 3.28 / 128, "fl oz", "128 fl oz"),
        ).sameAmount()!!
        assertEquals(3.28, s.walmart, 0.001)
        assertFalse(s.walmartPackageDiffers)
    }

    @Test
    fun oneStoreOnly() {
        val p = product(listing(KROGER_ID, 2.99, 0.19, "oz", "16 oz"))
        assertNull(p.sameAmount())
        assertEquals(NotCompared.ONE_STORE, p.whyNotCompared())
    }
}
