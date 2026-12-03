package com.example.cartsmartmessageboard.prices.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cartsmartmessageboard.R
import com.example.cartsmartmessageboard.prices.data.Listing
import com.example.cartsmartmessageboard.prices.data.Loaded
import com.example.cartsmartmessageboard.prices.data.Product
import com.example.cartsmartmessageboard.prices.data.Store
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    product: Product,
    stores: Map<String, Store>,
    quantity: Int,
    listingsFlow: Flow<Loaded<Map<String, List<Listing>>>>,
    onQuantity: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val listings by listingsFlow.collectAsState(initial = null)
    val expanded = remember(product.id) { mutableStateMapOf<String, Boolean>() }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_back), contentDescription = "Back") }
            },
            title = { Text(product.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text(product.verdict ?: "No store had a listing that fits.", style = MaterialTheme.typography.titleMedium)
                    product.comparedPer?.let {
                        Text("Compared $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                if (quantity == 0) {
                    Button(onClick = { onQuantity(1) }, modifier = Modifier.testTag("addToList")) { Text("Add to list") }
                } else {
                    QuantityStepper(quantity, onQuantity, label = "On your list")
                }
            }
            items(product.best.distinctBy { it.storeId }.sortedBy { storeRank(it.storeId) }, key = { "best-" + it.storeId }) { l ->
                BestCard(l, product)
            }

            listings?.error?.let { err ->
                item(key = "listings-error") {
                    Text(
                        "Couldn't load every listing: $err",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            val all = listings?.data.orEmpty().entries
                .filter { it.value.size > 1 }
                .sortedBy { storeRank(it.key) }
            for ((storeId, rows) in all) {
                val open = expanded[storeId] == true
                item(key = "head-$storeId") {
                    Column {
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "All ${stores[storeId]?.name ?: rows.first().store} listings (${rows.size})",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { expanded[storeId] = !open },
                                modifier = Modifier.testTag("show-$storeId"),
                            ) { Text(if (open) "Hide" else "Show") }
                        }
                    }
                }
                if (open) {
                    // The store ID is in the key because two stores can use the same item ID (Dec 2 review).
                    items(rows, key = { "row-$storeId-${it.itemId}" }) { l -> ListingRow(l) }
                }
            }
        }
    }
}

@Composable
private fun BestCard(l: Listing, product: Product) {
    val uri = LocalUriHandler.current
    Card(Modifier.fillMaxWidth().testTag("listing")) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProductImage(l.imageUrl, 72.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    listOfNotNull(l.store, l.where).joinToString(", "),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(l.name, style = MaterialTheme.typography.bodyMedium)
                l.size?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                PriceLine(l)
                val extra = listOfNotNull(
                    l.aisle,
                    if (l.inStock == false) "Out of stock" else null,
                    ago(product.checkedAt[sourceKey(l.storeId)])?.let { "checked $it" },
                )
                if (extra.isNotEmpty()) {
                    Text(
                        extra.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                l.pageUrl?.let { url ->
                    TextButton(onClick = { uri.openUri(url) }, contentPadding = PaddingValues(0.dp)) { Text("Store page") }
                }
            }
        }
    }
}

@Composable
private fun ListingRow(l: Listing) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        ProductImage(l.imageUrl, 40.dp)
        Column(Modifier.weight(1f)) {
            Text(l.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(l.size, l.aisle).joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(money(l.price), style = MaterialTheme.typography.bodyMedium)
            l.unitPriceText?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
fun QuantityStepper(quantity: Int, onQuantity: (Int) -> Unit, label: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        label?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 8.dp)) }
        TextButton(onClick = { onQuantity(quantity - 1) }) { Text("-", style = MaterialTheme.typography.titleMedium) }
        Text("$quantity", style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = { onQuantity(quantity + 1) }) { Text("+", style = MaterialTheme.typography.titleMedium) }
    }
}
