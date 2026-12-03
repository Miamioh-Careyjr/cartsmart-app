package com.example.cartsmartmessageboard.prices

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cartsmartmessageboard.prices.data.KROGER_ID
import com.example.cartsmartmessageboard.prices.data.Loaded
import com.example.cartsmartmessageboard.prices.data.PriceRepository
import com.example.cartsmartmessageboard.prices.data.Product
import com.example.cartsmartmessageboard.prices.data.ShoppingList
import com.example.cartsmartmessageboard.prices.data.WALMART_ID
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class PricesViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = PriceRepository()
    private val list = ShoppingList(app)

    val products = repo.products()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loaded(emptyList<Product>(), loading = true))
    val stores = repo.stores()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    val shoppingList = list.items

    fun setQuantity(productId: String, quantity: Int) = list.set(productId, quantity)

    /** Removes saved items that aren't in the current product list. */
    fun dropMissing() = list.keepOnly(products.value.data.map { it.id }.toSet())

    /** Kroger and Walmart always, plus any Google Shopping store that has this product. */
    fun listings(product: Product) =
        repo.listings(product.id, (listOf(KROGER_ID, WALMART_ID) + product.best.map { it.storeId }).distinct())
}
