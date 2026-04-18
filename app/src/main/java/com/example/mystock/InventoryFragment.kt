package com.example.mystock

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class InventoryFragment : Fragment() {

    private lateinit var db: AppDatabase
    private lateinit var adapter: ProductAdapter
    private lateinit var sessionManager: SessionManager
    private var allProducts: List<Product> = listOf()

    companion object {
        private const val ARG_TITLE = "inventory_title"
        private const val ARG_CATEGORY = "inventory_category"
        private const val ARG_LOW_STOCK = "low_stock_only"

        fun newInstance(title: String? = null, category: String? = null, lowStockOnly: Boolean = false): InventoryFragment {
            val fragment = InventoryFragment()
            val args = Bundle()
            args.putString(ARG_TITLE, title)
            args.putString(ARG_CATEGORY, category)
            args.putBoolean(ARG_LOW_STOCK, lowStockOnly)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_inventory, container, false)
        db = AppDatabase.getDatabase(requireContext())
        sessionManager = SessionManager(requireContext())

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewProducts)
        val etSearch = view.findViewById<EditText>(R.id.etSearch)
        val btnBack = view.findViewById<ImageView>(R.id.btnBack)
        val tvTitle = view.findViewById<TextView>(R.id.tvInventoryTitle)
        val fabScanner = view.findViewById<FloatingActionButton>(R.id.fabScanner)

        // Set custom title if provided
        arguments?.getString(ARG_TITLE)?.let {
            tvTitle.text = it
        }

        val categoryFilter = arguments?.getString(ARG_CATEGORY)
        val lowStockOnly = arguments?.getBoolean(ARG_LOW_STOCK) ?: false
        val userId = sessionManager.getUserId()

        adapter = ProductAdapter { product ->
            val detailFragment = ProductDetailFragment.newInstance(product)
            parentFragmentManager.beginTransaction()
                .replace(R.id.homeContent, detailFragment)
                .addToBackStack(null)
                .commit()
        }
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter

        btnBack.setOnClickListener {
            if (parentFragmentManager.backStackEntryCount > 0) {
                parentFragmentManager.popBackStack()
            } else {
                activity?.findViewById<View>(R.id.nav_home)?.performClick()
            }
        }

        fabScanner.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.homeContent, ScannerFragment())
                .addToBackStack(null)
                .commit()
        }

        lifecycleScope.launch {
            val flow = when {
                lowStockOnly -> db.productDao().getLowStockProducts(userId)
                categoryFilter != null -> db.productDao().getProductsByCategory(userId, categoryFilter)
                else -> db.productDao().getAllProducts(userId)
            }
            
            flow.collectLatest { products ->
                allProducts = products
                adapter.submitList(products)
            }
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterProducts(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        return view
    }

    private fun filterProducts(query: String) {
        val filteredList = if (query.isEmpty()) {
            allProducts
        } else {
            allProducts.filter {
                it.name.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true)
            }
        }
        adapter.submitList(filteredList)
    }
}