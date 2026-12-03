package com.example.cartsmartmessageboard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cartsmartmessageboard.prices.PricesViewModel
import com.example.cartsmartmessageboard.prices.ui.ProductDetailScreen
import com.example.cartsmartmessageboard.prices.ui.ProductListScreen
import com.example.cartsmartmessageboard.prices.ui.ShoppingListScreen

/**
 * The app's three tabs: Prices and My list (Jacob, Dec 2026) and the message board (John).
 * Prices come from Firestore, where the hourly cloud price job writes them.
 */
@Composable
fun CartSmartApp(vm: PricesViewModel = viewModel()) {
    val products by vm.products.collectAsState()
    val stores by vm.stores.collectAsState()
    val list by vm.shoppingList.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val open = openId?.let { id -> products.data.firstOrNull { it.id == id } }
    // Only items the price job still tracks count; My list offers to clear the rest (Dec 2 review).
    val known = products.data.map { it.id }.toSet()
    val listCount = if (products.loading) 0 else list.filterKeys { it in known }.values.sum()

    // Only while a product page is showing, so Back isn't swallowed during the first load.
    BackHandler(enabled = open != null) { openId = null }

    Scaffold(
        // Each price screen's TopAppBar handles the status bar, so the Scaffold only pads for the bottom bar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0; openId = null },
                    icon = { Icon(painterResource(R.drawable.ic_prices), contentDescription = null) },
                    label = { Text("Prices") },
                    modifier = Modifier.testTag("tab_prices"),
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1; openId = null },
                    icon = { Icon(painterResource(R.drawable.ic_list), contentDescription = null) },
                    label = { Text(if (listCount == 0) "My list" else "My list ($listCount)") },
                    modifier = Modifier.testTag("tab_list"),
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2; openId = null },
                    icon = { Icon(painterResource(R.drawable.ic_board), contentDescription = null) },
                    label = { Text("Board") },
                    modifier = Modifier.testTag("tab_board"),
                )
            }
        },
    ) { padding ->
        // consumeWindowInsets stops MessageBoard's systemBarsPadding from adding the bottom bar's space twice.
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            when {
                open != null -> {
                    val flow = remember(open.id) { vm.listings(open) }
                    ProductDetailScreen(
                        product = open,
                        stores = stores,
                        quantity = list[open.id] ?: 0,
                        listingsFlow = flow,
                        onQuantity = { vm.setQuantity(open.id, it) },
                        onBack = { openId = null },
                    )
                }
                tab == 0 -> ProductListScreen(
                    state = products,
                    query = query,
                    onQuery = { query = it },
                    list = list,
                    onOpen = { openId = it },
                    onQuantity = vm::setQuantity,
                )
                tab == 1 -> ShoppingListScreen(
                    state = products,
                    list = list,
                    onQuantity = vm::setQuantity,
                    onOpen = { openId = it },
                    onDropMissing = vm::dropMissing,
                )
                else -> MessageBoard()
            }
        }
    }
}
