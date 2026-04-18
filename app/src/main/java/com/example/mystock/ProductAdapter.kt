package com.example.mystock

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.card.MaterialCardView

class ProductAdapter(private val onItemClicked: (Product) -> Unit) : ListAdapter<Product, ProductAdapter.ProductViewHolder>(ProductDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view, onItemClicked)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = getItem(position)
        holder.bind(product)
    }

    class ProductViewHolder(itemView: View, private val onItemClicked: (Product) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val tvName: TextView = itemView.findViewById(R.id.tvProductName)
        private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        private val tvQuantity: TextView = itemView.findViewById(R.id.tvQuantity)
        private val tvUnitPrice: TextView = itemView.findViewById(R.id.tvUnitPrice)
        private val tvTotalPrice: TextView = itemView.findViewById(R.id.tvTotalPrice)
        private val ivProduct: ImageView = itemView.findViewById(R.id.ivProductItemImage)
        private val cardView: MaterialCardView = itemView.findViewById(R.id.productCard)

        fun bind(product: Product) {
            tvName.text = product.name
            tvCategory.text = "Category: ${product.category}"
            tvQuantity.text = "Qty: ${product.quantity}"
            
            // Financial Calculations
            val unitPrice = product.price
            val totalValue = unitPrice * product.quantity
            
            tvUnitPrice.text = "Unit: ₹${String.format("%.2f", unitPrice)}"
            tvTotalPrice.text = "₹${String.format("%.2f", totalValue)}"
            
            if (product.imageUri != null) {
                Glide.with(itemView.context)
                    .load(product.imageUri)
                    .centerCrop()
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(ivProduct)
            } else {
                ivProduct.setImageResource(android.R.drawable.ic_menu_gallery)
            }

            // Dynamic Stroke Color based on quantity
            if (product.quantity < 5) {
                cardView.strokeColor = ContextCompat.getColor(itemView.context, R.color.errorColor)
                tvQuantity.setTextColor(ContextCompat.getColor(itemView.context, R.color.errorColor))
            } else {
                cardView.strokeColor = ContextCompat.getColor(itemView.context, R.color.successColor)
                tvQuantity.setTextColor(ContextCompat.getColor(itemView.context, R.color.successColor))
            }
            
            itemView.setOnClickListener {
                onItemClicked(product)
            }
        }
    }

    class ProductDiffCallback : DiffUtil.ItemCallback<Product>() {
        override fun areItemsTheSame(oldItem: Product, newItem: Product): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Product, newItem: Product): Boolean {
            return oldItem == newItem
        }
    }
}