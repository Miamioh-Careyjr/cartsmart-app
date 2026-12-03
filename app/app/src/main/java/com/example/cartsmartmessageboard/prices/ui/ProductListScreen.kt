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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cartsmartmessageboard.prices.data.Loaded
import com.example.cartsmartmessageboard.prices.data.Product

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductListScreen(
    state: Loaded<List<Product>>,
    query: String,
    onQuery: (String) -> Unit,
    list: Map<String, Int>,
    onOpen: (String) -> Unit,
    onQuantity: (String, Int) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = {
            Column {
                Text("CartSmart")
                Text(statusLine(state), style = MaterialTheme.typography.bodySmall)
            }
        })
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            placeholder = { Text("Search ${state.data.size} items") },
            singleLine = true,
            trailingIcon = if (query.isEmpty()) null else {
                { TextButton(onClick = { onQuery("") }) { Text("Clear") } }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("search"),
        )
        val shown = state.data.filter { matches(it, query) }
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.error != null && state.data.isEmpty() ->
                Text("Couldn't load prices: ${state.error}", Modifier.padding(16.dp))
            state.data.isEmpty() ->
                Text("No prices yet.", Modifier.padding(16.dp))
            shown.isEmpty() ->
                Text("No items match \"$query\".", Modifier.padding(16.dp))
            else -> LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                items(shown, key = { it.id }) { p ->
                    Column {
                        ProductRow(p, list[p.id] ?: 0, onOpen, onQuantity)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

private fun statusLine(state: Loaded<List<Product>>): String {
    if (state.loading) return "Loading prices"
    if (state.error != null) return "Couldn't refresh, showing saved prices"
    if (state.fromCache) return "Offline, showing saved prices"
    val newest = state.data.mapNotNull { it.updatedAt }.maxOrNull()
    return listOfNotNull("Oxford, OH", ago(newest)?.let { "updated $it" }).joinToString(", ")
}

/** Every word typed must appear in the item's name or search term ("whole milk", "pb"). */
private fun matches(p: Product, query: String): Boolean {
    val words = query.lowercase().split(" ").filter { it.isNotBlank() }
    val text = "${p.name} ${p.searchTerm}".lowercase()
    return words.all { it in text }
}

@Composable
private fun ProductRow(p: Product, quantity: Int, onOpen: (String) -> Unit, onQuantity: (String, Int) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(p.id) }
            .testTag("product")
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        ProductImage(p.cheapest?.imageUrl, 56.dp)
        Column(Modifier.weight(1f)) {
            Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                p.verdict ?: "No store had a listing that fits.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            p.cheapest?.let {
                Text(money(it.price), style = MaterialTheme.typography.titleMedium)
                Text(it.store, style = MaterialTheme.typography.labelSmall)
            }
            TextButton(
                onClick = { onQuantity(p.id, if (quantity == 0) 1 else 0) },
                modifier = Modifier.testTag("addButton"),
            ) { Text(if (quantity == 0) "Add" else "Remove") }
        }
    }
}
