package com.example.mystock

import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResultListener
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AddProductFragment : Fragment() {

    private lateinit var db: AppDatabase
    private lateinit var sessionManager: SessionManager
    private val firebaseManager = FirebaseManager() // Cloud Manager
    
    private var selectedImageUri: Uri? = null
    private lateinit var ivProductImage: ImageView
    private var existingProduct: Product? = null
    private var scannedBarcode: String? = null

    companion object {
        private const val ARG_BARCODE = "scanned_barcode"
        private const val BARCODE_REQUEST_KEY = "barcode_request_key"

        fun newInstance(product: Product? = null): AddProductFragment {
            val fragment = AddProductFragment()
            fragment.existingProduct = product
            return fragment
        }

        fun newInstanceWithBarcode(barcode: String): AddProductFragment {
            val fragment = AddProductFragment()
            val args = Bundle()
            args.putString(ARG_BARCODE, barcode)
            fragment.arguments = args
            return fragment
        }
    }

    private val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            Glide.with(this).load(it).into(ivProductImage)
            ivProductImage.setPadding(0, 0, 0, 0)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setFragmentResultListener(BARCODE_REQUEST_KEY) { _, bundle ->
            val barcode = bundle.getString("barcode")
            view?.findViewById<EditText>(R.id.etBarcode)?.setText(barcode)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_add_product, container, false)
        db = AppDatabase.getDatabase(requireContext())
        sessionManager = SessionManager(requireContext())

        ivProductImage = view.findViewById(R.id.ivProductImage)
        val etName = view.findViewById<EditText>(R.id.etProductName)
        val actvCategory = view.findViewById<AutoCompleteTextView>(R.id.actvCategory)
        val etQuantity = view.findViewById<EditText>(R.id.etQuantity)
        val etPrice = view.findViewById<EditText>(R.id.etPrice)
        val etBarcode = view.findViewById<EditText>(R.id.etBarcode)
        val ivScanBarcode = view.findViewById<ImageView>(R.id.ivScanBarcode)
        val btnSave = view.findViewById<Button>(R.id.btnSaveProduct)
        val btnBack = view.findViewById<ImageView>(R.id.btnBack)
        val tvTitle = view.findViewById<TextView>(R.id.tvAddProductTitle)

        setupCategoryDropdown(actvCategory)

        scannedBarcode = arguments?.getString(ARG_BARCODE)
        scannedBarcode?.let { etBarcode.setText(it) }

        existingProduct?.let { p ->
            tvTitle.text = "Update Product"
            btnSave.text = "UPDATE PRODUCT"
            btnSave.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.secondaryColor))
            etName.setText(p.name)
            actvCategory.setText(p.category, false)
            etQuantity.setText(p.quantity.toString())
            etPrice.setText(p.price.toString())
            etBarcode.setText(p.barcode)
            p.imageUri?.let {
                selectedImageUri = Uri.parse(it)
                Glide.with(this).load(it).into(ivProductImage)
                ivProductImage.setPadding(0, 0, 0, 0)
            }
        }

        ivProductImage.setOnClickListener { getContent.launch("image/*") }
        
        ivScanBarcode.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.homeContent, ScannerFragment.newInstance(BARCODE_REQUEST_KEY))
                .addToBackStack(null).commit()
        }
        
        btnBack.setOnClickListener { parentFragmentManager.popBackStack() }

        btnSave.setOnClickListener {
            // Enforcement: Check for internet before Add/Update
            if (!NetworkUtils.isInternetAvailable(requireContext())) {
                showNoInternetAlert()
                return@setOnClickListener
            }

            val name = etName.text.toString().trim()
            val category = actvCategory.text.toString().trim()
            val quantity = etQuantity.text.toString().toIntOrNull() ?: 0
            val price = etPrice.text.toString().toDoubleOrNull() ?: 0.0
            val barcode = etBarcode.text.toString().trim()
            val userId = sessionManager.getUserId()

            if (name.isNotEmpty() && category.isNotEmpty()) {
                lifecycleScope.launch {
                    if (barcode.isNotEmpty()) {
                        val duplicateProduct = db.productDao().getProductByBarcode(userId, barcode)
                        if (duplicateProduct != null && duplicateProduct.id != (existingProduct?.id ?: -1)) {
                            showDuplicateBarcodeAlert(duplicateProduct)
                            return@launch
                        }
                    }

                    val product = Product(
                        id = existingProduct?.id ?: 0,
                        userId = userId,
                        name = name,
                        category = category,
                        quantity = quantity,
                        price = price,
                        imageUri = selectedImageUri?.toString(),
                        barcode = if (barcode.isEmpty()) null else barcode
                    )
                    
                    val savedId = db.productDao().insertProduct(product)
                    val productWithId = if (product.id == 0) product.copy(id = savedId.toInt()) else product
                    
                    try {
                        firebaseManager.syncProductToCloud(productWithId)
                    } catch (e: Exception) {
                    }

                    if (quantity < 5 && sessionManager.isNotificationsEnabled()) {
                        NotificationHelper(requireContext()).showLowStockNotification(name, quantity, productWithId.id)
                    }

                    Toast.makeText(context, "Inventory Updated Locally & Cloud!", Toast.LENGTH_SHORT).show()
                    activity?.findViewById<View>(R.id.nav_inventory)?.performClick()
                }
            } else {
                Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }
        return view
    }

    private fun showNoInternetAlert() {
        AlertDialog.Builder(requireContext())
            .setTitle("Network Required")
            .setMessage("Adding or Updating products requires an active internet connection to ensure your data is synced with the cloud. Please turn on your Wi-Fi or Mobile Data.")
            .setPositiveButton("Check Settings") { _, _ ->
                startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS))
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDuplicateBarcodeAlert(duplicateProduct: Product) {
        AlertDialog.Builder(requireContext())
            .setTitle("Duplicate Barcode")
            .setMessage("The product '${duplicateProduct.name}' already has this barcode. Would you like to view/update that product instead?")
            .setPositiveButton("View Product") { _, _ ->
                val detailFragment = ProductDetailFragment.newInstance(duplicateProduct)
                parentFragmentManager.beginTransaction()
                    .replace(R.id.homeContent, detailFragment)
                    .addToBackStack(null)
                    .commit()
            }
            .setNegativeButton("Change Barcode", null)
            .show()
    }

    private fun setupCategoryDropdown(actv: AutoCompleteTextView) {
        val userId = sessionManager.getUserId()
        lifecycleScope.launch {
            val products = db.productDao().getAllProducts(userId).first()
            val categories = products.map { it.category }.filter { it.isNotEmpty() }.distinct().toMutableList()
            val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, categories)
            actv.setAdapter(adapter)
            actv.setOnClickListener { actv.showDropDown() }
        }
    }
}