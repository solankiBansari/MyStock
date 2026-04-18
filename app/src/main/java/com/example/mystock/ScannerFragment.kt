package com.example.mystock

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.concurrent.futures.await
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResult
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ScannerFragment : Fragment() {

    private lateinit var cameraExecutor: ExecutorService
    private lateinit var previewView: PreviewView
    private lateinit var db: AppDatabase
    private lateinit var sessionManager: SessionManager
    private val firebaseManager = FirebaseManager()
    private var isScanning = true
    private var requestKey: String? = null

    companion object {
        private const val ARG_REQUEST_KEY = "request_key"

        fun newInstance(requestKey: String? = null): ScannerFragment {
            val fragment = ScannerFragment()
            val args = Bundle()
            args.putString(ARG_REQUEST_KEY, requestKey)
            fragment.arguments = args
            return fragment
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(context, "Camera permission required", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_scanner, container, false)
        db = AppDatabase.getDatabase(requireContext())
        sessionManager = SessionManager(requireContext())
        previewView = view.findViewById(R.id.previewView)
        cameraExecutor = Executors.newSingleThreadExecutor()

        requestKey = arguments?.getString(ARG_REQUEST_KEY)

        view.findViewById<Button>(R.id.btnCancelScanner).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<ImageView>(R.id.btnBackScanner).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        return view
    }

    private fun allPermissionsGranted() = ContextCompat.checkSelfPermission(
        requireContext(), Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    private fun startCamera() {
        lifecycleScope.launch {
            try {
                val cameraProvider = ProcessCameraProvider.getInstance(requireContext()).await()

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageAnalyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor) { imageProxy ->
                            processImageProxy(imageProxy)
                        }
                    }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    viewLifecycleOwner, cameraSelector, preview, imageAnalyzer
                )
            } catch (exc: Exception) {
                Log.e("ScannerFragment", "Use case binding failed", exc)
            }
        }
    }

    @OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null && isScanning) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            val scanner = BarcodeScanning.getClient()

            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    if (barcodes.isNotEmpty()) {
                        val barcodeValue = barcodes[0].rawValue ?: ""
                        if (barcodeValue.isNotEmpty()) {
                            isScanning = false
                            handleBarcodeResult(barcodeValue)
                        }
                    }
                }
                .addOnFailureListener {
                    Log.e("ScannerFragment", "Barcode scanning failed", it)
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    private fun handleBarcodeResult(barcode: String) {
        if (requestKey != null) {
            val result = Bundle().apply { putString("barcode", barcode) }
            setFragmentResult(requestKey!!, result)
            parentFragmentManager.popBackStack()
            return
        }

        lifecycleScope.launch {
            val userId = sessionManager.getUserId()
            val product = db.productDao().getProductByBarcode(userId, barcode)
            if (product != null) {
                showQuickUpdateDialog(product)
            } else {
                val addFragment = AddProductFragment.newInstanceWithBarcode(barcode)
                parentFragmentManager.beginTransaction()
                    .replace(R.id.homeContent, addFragment)
                    .addToBackStack(null)
                    .commit()
            }
        }
    }

    private fun showQuickUpdateDialog(product: Product) {
        val dialog = BottomSheetDialog(requireContext(), R.style.BottomSheetDialogTheme)
        val dialogView = layoutInflater.inflate(R.layout.dialog_quick_update, null)
        dialog.setContentView(dialogView)

        val tvName = dialogView.findViewById<TextView>(R.id.tvQuickUpdateName)
        val tvBarcode = dialogView.findViewById<TextView>(R.id.tvQuickUpdateBarcode)
        val tvQty = dialogView.findViewById<TextView>(R.id.tvQuickQty)
        val btnDec = dialogView.findViewById<View>(R.id.btnDecrement)
        val btnInc = dialogView.findViewById<View>(R.id.btnIncrement)
        val etUnitPrice = dialogView.findViewById<EditText>(R.id.etQuickUnitPrice)
        val tvPredictedTotal = dialogView.findViewById<TextView>(R.id.tvCalculatedTotalPrice)
        val btnSave = dialogView.findViewById<Button>(R.id.btnQuickSave)

        tvName.text = product.name
        tvBarcode.text = "Barcode: ${product.barcode}"
        
        var currentQty = product.quantity
        tvQty.text = String.format("%02d", currentQty)
        etUnitPrice.setText(String.format("%.2f", product.price))

        fun updatePredictedTotal() {
            val unitPrice = etUnitPrice.text.toString().toDoubleOrNull() ?: 0.0
            if (unitPrice > 0 && currentQty > 0) {
                val totalValue = unitPrice * currentQty
                tvPredictedTotal.text = "Predicted Total Value: ₹${String.format("%.2f", totalValue)}"
            } else {
                tvPredictedTotal.text = "Predicted Total Value: ₹0.00"
            }
        }
        
        updatePredictedTotal()

        btnDec.setOnClickListener {
            if (currentQty > 0) {
                currentQty--
                tvQty.text = String.format("%02d", currentQty)
                updatePredictedTotal()
            }
        }

        btnInc.setOnClickListener {
            currentQty++
            tvQty.text = String.format("%02d", currentQty)
            updatePredictedTotal()
        }

        etUnitPrice.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updatePredictedTotal()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnSave.setOnClickListener {
            val newUnitPrice = etUnitPrice.text.toString().toDoubleOrNull() ?: product.price
            val updatedProduct = product.copy(quantity = currentQty, price = newUnitPrice)

            lifecycleScope.launch {
                db.productDao().insertProduct(updatedProduct)
                try {
                    firebaseManager.syncProductToCloud(updatedProduct)
                } catch (e: Exception) {
                    Log.e("ScannerFragment", "Cloud sync failed", e)
                }
                
                Toast.makeText(context, "Inventory Updated Locally & Cloud!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                parentFragmentManager.popBackStack()
            }
        }

        dialog.setOnDismissListener { isScanning = true }
        dialog.show()
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}