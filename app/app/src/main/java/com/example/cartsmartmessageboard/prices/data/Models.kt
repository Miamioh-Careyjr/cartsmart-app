package com.example.cartsmartmessageboard.prices.data

import com.google.firebase.Timestamp
import java.util.Date

// Store IDs the cloud price job uses in Firestore (FirestoreSync.kt in cartsmart-kroger-kotlin).
const val KROGER_ID = "kroger-01400412"
const val WALMART_ID = "walmart-2275"

/** One product at one store. Comes from products/{id}.stores or stores/{storeID}/items. */
data class Listing(
    val itemId: String,
    val storeId: String,
    val store: String,
    val name: String,
    val brand: String?,
    val size: String?,
    val price: Double?,
    val regularPrice: Double?,
    val onSale: Boolean,
    val unitPrice: Double?,
    val unit: String?,
    val unitPriceText: String?,
    val where: String?,
    val aisle: String?,
    val inStock: Boolean?,
    val imageUrl: String?,
    val pageUrl: String?,
    val matchesProduct: Boolean,
    val active: Boolean,
    val previousPrice: Double?,
)

/** One item on the price job's list, from products/{id}. */
data class Product(
    val id: String,
    val name: String,
    val searchTerm: String,
    val comparedPer: String?,
    val verdict: String?,
    val cheapest: Listing?,
    val best: List<Listing>,
    val checkedAt: Map<String, Date>,
    val updatedAt: Date?,
) {
    fun bestAt(storeId: String): Listing? = best.firstOrNull { it.storeId == storeId }
}

/**
 * Kroger and Walmart prices for the same amount of one item. Stores often sell different sizes
 * (1 lb of bananas at Kroger, one banana at Walmart; a 16 oz box of spaghetti vs a 4-pack), so
 * adding sticker prices would compare different amounts. The amount is Kroger's package, and
 * Walmart's price for it comes from Walmart's unit price.
 */
data class SameAmount(val amount: Double, val unit: String, val kroger: Double, val walmart: Double, val walmartPackageDiffers: Boolean)

/** Why an item on My list isn't in the totals. */
enum class NotCompared { ONE_STORE, SIZES_UNKNOWN }

/**
 * Null when the two prices can't be put on the same amount. Without matching unit prices, the
 * sticker prices only count when both stores list the same size text ("1 gal" and "1 gal").
 * Dec 2 review: before this, a 16 oz jar and a 64 oz jar could be added up as the same thing.
 */
fun Product.sameAmount(): SameAmount? {
    val k = bestAt(KROGER_ID) ?: return null
    val w = bestAt(WALMART_ID) ?: return null
    val kPrice = k.price?.takeIf { it > 0 } ?: return null
    val wPrice = w.price?.takeIf { it > 0 } ?: return null
    val kUnit = k.unitPrice
    val wUnit = w.unitPrice
    if (kUnit == null || wUnit == null || kUnit <= 0 || wUnit <= 0 || k.unit == null || k.unit != w.unit) {
        return if (sameSizeText(k.size, w.size)) SameAmount(1.0, "package", kPrice, wPrice, walmartPackageDiffers = false) else null
    }
    val amount = kPrice / kUnit
    val walmartAmount = wPrice / wUnit
    val differs = kotlin.math.abs(walmartAmount - amount) / amount > 0.03
    return SameAmount(amount, k.unit, kPrice, if (differs) wUnit * amount else wPrice, differs)
}

fun Product.whyNotCompared(): NotCompared? = when {
    sameAmount() != null -> null
    bestAt(KROGER_ID)?.price == null || bestAt(WALMART_ID)?.price == null -> NotCompared.ONE_STORE
    else -> NotCompared.SIZES_UNKNOWN
}

/** "16 oz" and "16 OZ." match; "16 oz" and "64 oz" don't. A missing size never matches. */
internal fun sameSizeText(a: String?, b: String?): Boolean {
    val norm = { s: String -> s.lowercase().replace(Regex("\\s+"), "").trimEnd('.') }
    return a != null && b != null && norm(a).isNotEmpty() && norm(a) == norm(b)
}

data class Store(
    val id: String,
    val name: String,
    val address: String?,
    val distanceMiles: Double?,
)

/** What a screen needs besides the data: still loading, offline copy, or an error. */
data class Loaded<T>(
    val data: T,
    val loading: Boolean = false,
    val fromCache: Boolean = false,
    val error: String? = null,
)

// Firestore hands back plain maps. These read them without crashing on a missing or odd field,
// because the price job adds fields over time and older docs may lack them.

private fun Map<*, *>.str(key: String): String? = (this[key] as? String)?.takeIf { it.isNotBlank() }
private fun Map<*, *>.num(key: String): Double? = (this[key] as? Number)?.toDouble()
private fun Map<*, *>.bool(key: String): Boolean? = this[key] as? Boolean

private fun Any?.asDate(): Date? = when (this) {
    is Timestamp -> toDate()
    is Date -> this
    else -> null
}

/** Kroger sends aisles like "Aisle 17, aisle 17". Show each part once. */
internal fun cleanAisle(raw: String?): String? {
    if (raw == null) return null
    return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }.joinToString(", ").ifBlank { null }
}

fun listingFrom(m: Map<*, *>, id: String? = null): Listing = Listing(
    itemId = id ?: m.str("itemID") ?: "",
    storeId = m.str("storeID") ?: "",
    store = m.str("store") ?: "",
    name = m.str("name") ?: "",
    brand = m.str("brand"),
    size = m.str("size"),
    price = m.num("price"),
    regularPrice = m.num("regularPrice"),
    onSale = m.bool("onSale") ?: false,
    unitPrice = m.num("unitPrice"),
    unit = m.str("unit"),
    unitPriceText = m.str("unitPriceText"),
    where = m.str("where"),
    aisle = cleanAisle(m.str("aisle")),
    inStock = m.bool("inStock"),
    imageUrl = m.str("imageURL"),
    pageUrl = m.str("pageURL"),
    matchesProduct = m.bool("matchesProduct") ?: true,
    active = m.bool("active") ?: true,
    previousPrice = m.num("previousPrice"),
)

fun productFrom(id: String, m: Map<String, Any?>): Product {
    val stores = (m["stores"] as? Map<*, *>).orEmpty()
    val order = (m["storeOrder"] as? List<*>).orEmpty().filterIsInstance<String>()
    val best = order.mapNotNull { (stores[it] as? Map<*, *>)?.let { s -> listingFrom(s) } }
    val checked = (m["checkedAt"] as? Map<*, *>).orEmpty()
        .mapNotNull { (k, v) -> v.asDate()?.let { k.toString() to it } }
        .toMap()
    return Product(
        id = id,
        name = m.str("name") ?: id,
        searchTerm = m.str("searchTerm") ?: "",
        comparedPer = m.str("comparedPer"),
        verdict = m.str("verdict"),
        cheapest = (m["cheapest"] as? Map<*, *>)?.let { listingFrom(it) },
        best = best,
        checkedAt = checked,
        updatedAt = m["updatedAt"].asDate(),
    )
}

fun storeFrom(id: String, m: Map<String, Any?>): Store = Store(
    id = id,
    name = m.str("name") ?: id,
    address = listOfNotNull(m.str("address"), m.str("city")).joinToString(", ").ifBlank { null },
    distanceMiles = m.num("distanceMiles"),
)
