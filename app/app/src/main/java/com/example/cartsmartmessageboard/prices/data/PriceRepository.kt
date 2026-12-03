package com.example.cartsmartmessageboard.prices.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Reads the prices the hourly cloud job writes. The app never calls Kroger or SerpApi itself,
 * so no API keys ship in the APK and phones don't use up the 250 SerpApi searches a month.
 * Firestore keeps an offline copy, so the last prices still show without signal.
 */
class PriceRepository {
    private val db = Firebase.firestore

    // Joseph's placeholder docs from Oct 25. Skip them until they're deleted.
    private val placeholders = setOf("productID", "storeID")

    fun products(): Flow<Loaded<List<Product>>> = callbackFlow {
        var last = emptyList<Product>()
        // INCLUDE (Dec 2 review): the first answer can come from the phone's copy. When the server's
        // answer matches it, only the metadata changes, and without this the "Offline" label stayed.
        val reg = db.collection("products").addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
            if (err != null) {
                // Keep showing what already loaded instead of blanking the list.
                trySend(Loaded(last, error = err.message ?: "Couldn't read prices."))
                return@addSnapshotListener
            }
            if (snap == null) return@addSnapshotListener
            last = snap.documents
                .filter { it.id !in placeholders }
                .map { productFrom(it.id, it.data.orEmpty()) }
                .sortedBy { it.name.lowercase() }
            val fromCache = snap.metadata.isFromCache
            // An empty copy from the phone means nothing is saved yet, so keep waiting for the server.
            trySend(Loaded(last, loading = fromCache && last.isEmpty(), fromCache = fromCache))
        }
        awaitClose { reg.remove() }
    }

    /** Store names and addresses. On an error the screens fall back to the store name on each listing. */
    fun stores(): Flow<Map<String, Store>> = callbackFlow {
        val reg = db.collection("stores").addSnapshotListener { snap, err ->
            if (err != null) Log.w("PriceRepository", "Couldn't read stores", err)
            if (snap == null) return@addSnapshotListener
            trySend(
                snap.documents.filter { it.id !in placeholders }
                    .associate { it.id to storeFrom(it.id, it.data.orEmpty()) }
            )
        }
        awaitClose { reg.remove() }
    }

    /**
     * Every listing the job kept for one product, per store, cheapest per unit first.
     * Items stay in Firestore after a store drops them, so only active ones count.
     */
    fun listings(productId: String, storeIds: List<String>): Flow<Loaded<Map<String, List<Listing>>>> = callbackFlow {
        val found = mutableMapOf<String, List<Listing>>()
        var error: String? = null
        val regs: List<ListenerRegistration> = storeIds.map { storeId ->
            db.collection("stores").document(storeId).collection("items")
                .whereEqualTo("productID", productId)
                .addSnapshotListener { snap, err ->
                    if (err != null) error = err.message ?: "Couldn't read every store's listings."
                    if (snap != null) {
                        found[storeId] = snap.documents
                            .map { listingFrom(it.data.orEmpty(), it.id) }
                            .filter { it.active && it.matchesProduct }
                            .sortedWith(compareBy(nullsLast()) { it.unitPrice })
                    }
                    trySend(Loaded(found.toMap(), error = error))
                }
        }
        awaitClose { regs.forEach { it.remove() } }
    }
}
