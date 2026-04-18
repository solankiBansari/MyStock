package com.example.mystock

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE userId = :userId")
    fun getAllProducts(userId: Int): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE userId = :userId AND category = :category")
    fun getProductsByCategory(userId: Int, category: String): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE userId = :userId AND quantity < 5")
    fun getLowStockProducts(userId: Int): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE userId = :userId AND barcode = :barcode LIMIT 1")
    suspend fun getProductByBarcode(userId: Int, barcode: String): Product?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Delete
    suspend fun deleteProduct(product: Product)

    @Query("DELETE FROM products WHERE userId = :userId")
    suspend fun deleteAllProducts(userId: Int)

    @Query("DELETE FROM products")
    suspend fun wipeAllProducts()

    @Query("SELECT COUNT(*) FROM products WHERE userId = :userId")
    fun getProductCount(userId: Int): Flow<Int>

    @Query("SELECT SUM(quantity) FROM products WHERE userId = :userId")
    fun getTotalQuantity(userId: Int): Flow<Int>

    @Query("SELECT SUM(quantity * price) FROM products WHERE userId = :userId")
    fun getTotalInventoryValue(userId: Int): Flow<Double>

    @Query("SELECT COUNT(*) FROM products WHERE userId = :userId AND quantity < 5")
    fun getLowStockCount(userId: Int): Flow<Int>

    @Query("SELECT * FROM products WHERE userId = :userId AND quantity < 5")
    suspend fun getLowStockProductsSync(userId: Int): List<Product>

    @Query("SELECT category, SUM(quantity) as totalQuantity FROM products WHERE userId = :userId GROUP BY category")
    fun getCategorySummaries(userId: Int): Flow<List<CategorySummary>>
}