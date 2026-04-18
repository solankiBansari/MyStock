package com.example.mystock

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class FirebaseManager {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // Get current User ID globally
    fun getCurrentUserId(): String? = auth.currentUser?.uid

    // Sync a single product to Cloud
    suspend fun syncProductToCloud(product: Product) {
        val userId = getCurrentUserId() ?: return
        val productMap = hashMapOf(
            "name" to product.name,
            "category" to product.category,
            "quantity" to product.quantity,
            "price" to product.price,
            "imageUri" to product.imageUri,
            "barcode" to product.barcode,
            "lastUpdated" to System.currentTimeMillis()
        )

        db.collection("users")
            .document(userId)
            .collection("inventory")
            .document(product.id.toString())
            .set(productMap, SetOptions.merge())
            .await()
    }

    // Download all products from Cloud for a new phone
    suspend fun fetchInventoryFromCloud(): List<Product> {
        val userId = getCurrentUserId() ?: return emptyList()
        val snapshot = db.collection("users")
            .document(userId)
            .collection("inventory")
            .get()
            .await()

        return snapshot.documents.map { doc ->
            Product(
                id = doc.id.toInt(),
                userId = 0, // Will be mapped to local user ID
                name = doc.getString("name") ?: "",
                category = doc.getString("category") ?: "",
                quantity = doc.getLong("quantity")?.toInt() ?: 0,
                price = doc.getDouble("price") ?: 0.0,
                imageUri = doc.getString("imageUri"),
                barcode = doc.getString("barcode")
            )
        }
    }
}