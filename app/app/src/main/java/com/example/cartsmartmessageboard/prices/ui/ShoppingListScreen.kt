package com.example.cartsmartmessageboard.prices.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cartsmartmessageboard.prices.data.KROGER_ID
import com.example.cartsmartmessageboard.prices.data.Loaded
import com.example.cartsmartmessageboard.prices.data.NotCompared
import com.example.cartsmartmessageboard.prices.data.Product
import com.example.cartsmartmessageboard.prices.data.WALMART_ID
import com.example.cartsmartmessageboard.prices.data.sameAmount
import com.example.cartsmartmessageboard.prices.data.whyNotCompared
import kotlin.math.abs
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListScreen(
    state: Loaded<List<Product>>,
    list: Map<String, Int>,
    onQuantity: (String, Int) -> Unit,
    onOpen: (String) -> Unit,
    onDropMissing: () -> Unit,
) {
    val rows = state.data.filter { it.id in list }
    val missing = list.keys.count { id -> state.data.none { it.id == id } }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("My list") })
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.error != null && state.data.isEmpty() ->
                Text("Couldn't load prices: ${state.error}", Modifier.padding(16.dp))
            rows.isEmpty() && missing == 0 ->
                Text("Your list is empty. Add items from Prices.", Modifier.padding(16.dp))
            else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (missing > 0) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (missing == 1) "1 saved item is no longer on the price list."
                                else "$missing saved items are no longer on the price list.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onDropMissing, modifier = Modifier.testTag("dropMissing")) { Text("Remove") }
                        }
                    }
                }
                if (rows.isNotEmpty()) item { Totals(rows, list) }
                items(rows, key = { it.id }) { p ->
                    Column {
                        ListRow(p, list[p.id] ?: 0, onQuantity, onOpen)
                        HorizontalDivider(Modifier.padding(top = 12.dp))
                    }
                }
            }
        }
    }
}

/**
 * Totals only count items both stores carry, priced for the same amount at each (see SameAmount),
 * so the two numbers buy the same groceries.
 */
@Composable
private fun Totals(rows: List<Product>, list: Map<String, Int>) {
    val both = rows.mapNotNull { p -> p.sameAmount()?.let { p to it } }
    val qty = { p: Product -> list[p.id] ?: 0 }
    val kroger = both.sumOf { (p, s) -> s.kroger * qty(p) }
    val walmart = both.sumOf { (p, s) -> s.walmart * qty(p) }
    val split = both.sumOf { (p, s) -> min(s.kroger, s.walmart) * qty(p) }
    val oneStore = rows.filter { it.whyNotCompared() == NotCompared.ONE_STORE }
    val sizesUnknown = rows.filter { it.whyNotCompared() == NotCompared.SIZES_UNKNOWN }

    Card(Modifier.fillMaxWidth().testTag("totals")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth()) {
                StoreTotal("Kroger", kroger, cheaper = both.isNotEmpty() && kroger < walmart, Modifier.weight(1f))
                StoreTotal("Walmart", walmart, cheaper = both.isNotEmpty() && walmart < kroger, Modifier.weight(1f))
            }
            if (both.isNotEmpty()) {
                val diff = abs(kroger - walmart)
                Text(
                    when {
                        diff < 0.005 -> "Same total at both stores."
                        kroger < walmart -> "Kroger is ${money(diff)} less for this list."
                        else -> "Walmart is ${money(diff)} less for this list."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (split < min(kroger, walmart) - 0.005) {
                    Text("Each item where it's cheaper: ${money(split)}", style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (oneStore.isNotEmpty()) {
                Text(
                    "Not in the totals, only one store has it: " + oneStore.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (sizesUnknown.isNotEmpty()) {
                Text(
                    "Not in the totals, the sizes can't be matched: " + sizesUnknown.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StoreTotal(store: String, total: Double, cheaper: Boolean, modifier: Modifier) {
    Column(modifier) {
        Text(store, style = MaterialTheme.typography.labelLarge)
        Text(
            money(total),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = if (cheaper) FontWeight.Bold else FontWeight.Normal,
            color = if (cheaper) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ListRow(p: Product, quantity: Int, onQuantity: (String, Int) -> Unit, onOpen: (String) -> Unit) {
    val k = p.bestAt(KROGER_ID)
    val w = p.bestAt(WALMART_ID)
    val same = p.sameAmount()
    Column(Modifier.fillMaxWidth().clickable { onOpen(p.id) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            QuantityStepper(quantity, { onQuantity(p.id, it) })
        }
        if (same == null) {
            // Different or unknown amounts, so each price shows its own size and neither is bold.
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StorePrice("Kroger", k?.price, bold = false, size = k?.size)
                StorePrice("Walmart", w?.price, bold = false, size = w?.size)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    if (same.unit == "package") k?.size ?: "1 package" else amountText(same.amount, same.unit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StorePrice("Kroger", same.kroger, bold = same.kroger < same.walmart)
                StorePrice("Walmart", same.walmart, bold = same.walmart < same.kroger)
            }
            if (same.walmartPackageDiffers && w != null) {
                Text(
                    "Walmart sells ${w.size ?: "a different size"} for ${money(w.price)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** "1 lb", "16 oz", "12 each", "128 fl oz". Rounds off the drift from rounded unit prices. */
private fun amountText(amount: Double, unit: String): String {
    val nearest = Math.round(amount)
    val shown = if (nearest > 0 && abs(amount - nearest) / amount < 0.02) nearest.toString()
        else String.format(java.util.Locale.US, "%.1f", amount)
    return if (unit == "each" && shown != "1") "$shown ct" else "$shown $unit"
}

@Composable
private fun StorePrice(store: String, price: Double?, bold: Boolean, size: String? = null) {
    Text(
        when {
            price == null -> "$store: none"
            size != null -> "$store ${money(price)} ($size)"
            else -> "$store ${money(price)}"
        },
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    )
}
