package com.example.mystock

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int, // Associate product with a specific user
    val name: String,
    val category: String,
    val quantity: Int,
    val price: Double,
    val imageUri: String? = null,
    val barcode: String? = null
)