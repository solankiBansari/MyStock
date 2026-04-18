package com.example.mystock

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ProductDetailFragment : Fragment() {

    private var product: Product? = null
    private lateinit var db: AppDatabase
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    companion object {
        fun newInstance(product: Product): ProductDetailFragment {
            val fragment = ProductDetailFragment()
            fragment.product = product
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_product_detail, container, false)
        db = AppDatabase.getDatabase(requireContext())

        val btnBack = view.findViewById<ImageView>(R.id.btnBack)
        val btnEditIcon = view.findViewById<ImageView>(R.id.btnDetailEditIcon)
        val ivImage = view.findViewById<ImageView>(R.id.ivDetailImage)
        val tvName = view.findViewById<TextView>(R.id.tvDetailName)
        val tvCategory = view.findViewById<TextView>(R.id.tvDetailCategory)
        val tvQuantity = view.findViewById<TextView>(R.id.tvDetailQuantity)
        val tvPrice = view.findViewById<TextView>(R.id.tvDetailPrice)
        val btnDelete = view.findViewById<Button>(R.id.btnDetailDelete)
        val btnUpdate = view.findViewById<Button>(R.id.btnDetailEdit)

        product?.let { p ->
            tvName.text = p.name
            tvCategory.text = "Category: ${p.category}"
            tvQuantity.text = p.quantity.toString()
            tvPrice.text = "₹${String.format("%.2f", p.price)}"

            if (p.imageUri != null) {
                Glide.with(this).load(p.imageUri).into(ivImage)
            }
        }

        btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        val openEdit = View.OnClickListener {
            // Enforcement: Check for internet before opening Edit screen
            if (!NetworkUtils.isInternetAvailable(requireContext())) {
                showNoInternetAlert("You need an internet connection to update product details.")
                return@OnClickListener
            }

            product?.let { p ->
                val editFragment = AddProductFragment.newInstance(p)
                parentFragmentManager.beginTransaction()
                    .replace(R.id.homeContent, editFragment)
                    .addToBackStack(null)
                    .commit()
            }
        }

        btnEditIcon.setOnClickListener(openEdit)
        btnUpdate.setOnClickListener(openEdit)

        btnDelete.setOnClickListener {
            // Enforcement: Check for internet before Delete
            if (!NetworkUtils.isInternetAvailable(requireContext())) {
                showNoInternetAlert("You need an internet connection to delete products.")
            } else {
                showDeleteConfirmation()
            }
        }

        return view
    }

    private fun showNoInternetAlert(message: String) {
        AlertDialog.Builder(requireContext())
            .setTitle("Network Required")
            .setMessage(message)
            .setPositiveButton("Check Settings") { _, _ ->
                startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS))
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeleteConfirmation() {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Product")
            .setMessage("Are you sure you want to delete ${product?.name} from Cloud and Local?")
            .setPositiveButton("Delete") { _, _ ->
                product?.let { p ->
                    lifecycleScope.launch {
                        try {
                            // 1. Delete from Firebase Firestore
                            val userId = auth.currentUser?.uid
                            if (userId != null) {
                                firestore.collection("users")
                                    .document(userId)
                                    .collection("inventory")
                                    .document(p.id.toString())
                                    .delete()
                                    .await()
                            }

                            // 2. Delete from Local Room Database
                            db.productDao().deleteProduct(p)
                            
                            Toast.makeText(context, "Product Deleted Globally", Toast.LENGTH_SHORT).show()
                            parentFragmentManager.popBackStack()
                        } catch (e: Exception) {
                            Toast.makeText(context, "Failed to delete from Cloud: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}