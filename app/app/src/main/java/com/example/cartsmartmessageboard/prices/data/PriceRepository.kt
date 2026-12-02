package com.example.cartsmartmessageboard.prices.data

import com.google.firebase.Firebase
import com.google.firebase.firestore.ListenerRegistration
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
        val reg = db.collection("products").addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(Loaded(emptyList(), error = err.message ?: "Couldn't read prices."))
                return@addSnapshotListener
            }
            if (snap == null) return@addSnapshotListener
            val list = snap.documents
                .filter { it.id !in placeholders }
                .map { productFrom(it.id, it.data.orEmpty()) }
                .sortedBy { it.name.lowercase() }
            trySend(Loaded(list, fromCache = snap.metadata.isFromCache))
        }
        awaitClose { reg.remove() }
    }

    fun stores(): Flow<Map<String, Store>> = callbackFlow {
        val reg = db.collection("stores").addSnapshotListener { snap, _ ->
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
    fun listings(productId: String, storeIds: List<String>): Flow<Map<String, List<Listing>>> = callbackFlow {
        val found = mutableMapOf<String, List<Listing>>()
        val regs: List<ListenerRegistration> = storeIds.map { storeId ->
            db.collection("stores").document(storeId).collection("items")
                .whereEqualTo("productID", productId)
                .addSnapshotListener { snap, _ ->
                    if (snap == null) return@addSnapshotListener
                    found[storeId] = snap.documents
                        .map { listingFrom(it.data.orEmpty(), it.id) }
                        .filter { it.active && it.matchesProduct }
                        .sortedWith(compareBy(nullsLast()) { it.unitPrice })
                    trySend(found.toMap())
                }
        }
        awaitClose { regs.forEach { it.remove() } }
    }
}
