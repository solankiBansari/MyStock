package com.example.mystock

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private lateinit var db: AppDatabase
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_dashboard, container, false)
        db = AppDatabase.getDatabase(requireContext())
        sessionManager = SessionManager(requireContext())

        val tvTotalProducts = view.findViewById<TextView>(R.id.tvTotalProductCount)
        val tvTotalItems = view.findViewById<TextView>(R.id.tvInStockItemCount)
        val tvLowStock = view.findViewById<TextView>(R.id.tvLowStockCount)
        val tvTotalValue = view.findViewById<TextView>(R.id.tvTotalInventoryPrice)
        
        val btnAddProduct = view.findViewById<CardView>(R.id.cardAddProduct)
        val btnUpdateProduct = view.findViewById<CardView>(R.id.cardUpdateProduct)
        val btnViewProduct = view.findViewById<CardView>(R.id.cardViewProduct)
        val btnReport = view.findViewById<CardView>(R.id.cardReport)
        val cardLowStock = view.findViewById<CardView>(R.id.cardLowStock)
        val cardTotalValue = view.findViewById<CardView>(R.id.cardTotalValue)

        val userId = sessionManager.getUserId()

        // Observe Total Product Count
        lifecycleScope.launch {
            db.productDao().getProductCount(userId).collectLatest { count ->
                tvTotalProducts.text = count.toString()
            }
        }

        // Observe Total Quantity in Stock
        lifecycleScope.launch {
            db.productDao().getTotalQuantity(userId).collectLatest { quantity ->
                tvTotalItems.text = (quantity ?: 0).toString()
            }
        }

        // Observe Total Inventory Value
        lifecycleScope.launch {
            db.productDao().getTotalInventoryValue(userId).collectLatest { totalValue ->
                tvTotalValue.text = "₹${String.format("%.2f", totalValue ?: 0.0)}"
            }
        }

        // Observe Low Stock Alerts
        lifecycleScope.launch {
            db.productDao().getLowStockCount(userId).collectLatest { count ->
                tvLowStock.text = count.toString()
            }
        }

        // Navigation for Quick Actions
        btnAddProduct.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.homeContent, AddProductFragment())
                .addToBackStack(null)
                .commit()
        }

        btnUpdateProduct.setOnClickListener {
            val inventoryFragment = InventoryFragment.newInstance("Update Inventory")
            parentFragmentManager.beginTransaction()
                .replace(R.id.homeContent, inventoryFragment)
                .addToBackStack(null)
                .commit()
        }

        // Show all products with quantity and total value details when clicking total value card
        cardTotalValue.setOnClickListener {
            val fullInventory = InventoryFragment.newInstance(
                title = "Detailed Inventory"
            )
            parentFragmentManager.beginTransaction()
                .replace(R.id.homeContent, fullInventory)
                .addToBackStack(null)
                .commit()
        }

        cardLowStock.setOnClickListener {
            val lowStockInventory = InventoryFragment.newInstance(
                title = "Low Stock Items",
                lowStockOnly = true
            )
            parentFragmentManager.beginTransaction()
                .replace(R.id.homeContent, lowStockInventory)
                .addToBackStack(null)
                .commit()
        }

        btnViewProduct.setOnClickListener {
            activity?.findViewById<View>(R.id.nav_inventory)?.performClick()
        }

        btnReport.setOnClickListener {
            activity?.findViewById<View>(R.id.nav_analytics)?.performClick()
        }

        return view
    }
}