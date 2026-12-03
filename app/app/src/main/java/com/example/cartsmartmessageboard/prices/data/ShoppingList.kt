package com.example.cartsmartmessageboard.prices.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The user's list: product ID to quantity. Kept on the phone, since the app has no sign-in yet. */
class ShoppingList(context: Context) {
    private val prefs = context.getSharedPreferences("shopping_list", Context.MODE_PRIVATE)
    private val _items = MutableStateFlow(load())
    val items: StateFlow<Map<String, Int>> = _items.asStateFlow()

    fun set(productId: String, quantity: Int) {
        val next = _items.value.toMutableMap()
        if (quantity <= 0) next.remove(productId) else next[productId] = quantity
        save(next)
    }

    /** Drops items the price job no longer tracks, which otherwise stay in the tab's count. */
    fun keepOnly(productIds: Set<String>) {
        val next = _items.value.filterKeys { it in productIds }
        if (next.size != _items.value.size) save(next)
    }

    private fun save(next: Map<String, Int>) {
        _items.value = next
        prefs.edit().putString("items", next.entries.joinToString(";") { "${it.key}=${it.value}" }).apply()
    }

    private fun load(): Map<String, Int> =
        prefs.getString("items", "").orEmpty().split(";").mapNotNull { part ->
            val bits = part.split("=")
            if (bits.size != 2) return@mapNotNull null
            bits[1].toIntOrNull()?.let { bits[0] to it }
        }.toMap()
}
