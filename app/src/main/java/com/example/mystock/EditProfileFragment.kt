package com.example.mystock

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class EditProfileFragment : Fragment() {

    private lateinit var db: AppDatabase
    private lateinit var sessionManager: SessionManager
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    
    private var selectedImageUri: Uri? = null
    private lateinit var ivProfileImage: ImageView

    private val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            Glide.with(this).load(it).circleCrop().into(ivProfileImage)
            ivProfileImage.imageTintList = null
            ivProfileImage.setPadding(0, 0, 0, 0)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_edit_profile, container, false)
        db = AppDatabase.getDatabase(requireContext())
        sessionManager = SessionManager(requireContext())

        ivProfileImage = view.findViewById(R.id.ivEditProfileImage)
        val etName = view.findViewById<EditText>(R.id.etEditName)
        val etEmail = view.findViewById<EditText>(R.id.etEditEmail)
        val btnUpdate = view.findViewById<Button>(R.id.btnUpdateProfile)
        val btnBack = view.findViewById<ImageView>(R.id.btnBack)

        etName.setText(sessionManager.getUserName())
        etEmail.setText(sessionManager.getUserEmail())
        
        val currentImageUri = sessionManager.getUserImage()
        if (currentImageUri != null) {
            selectedImageUri = Uri.parse(currentImageUri)
            Glide.with(this).load(currentImageUri).circleCrop().into(ivProfileImage)
            ivProfileImage.imageTintList = null
            ivProfileImage.setPadding(0, 0, 0, 0)
        }

        ivProfileImage.setOnClickListener {
            getContent.launch("image/*")
        }

        btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        btnUpdate.setOnClickListener {
            val newName = etName.text.toString().trim()
            val newEmail = etEmail.text.toString().trim()

            if (newName.isNotEmpty() && newEmail.isNotEmpty()) {
                val userId = sessionManager.getUserId()
                lifecycleScope.launch {
                    try {
                        val user = db.userDao().getUserById(userId)
                        if (user != null) {
                            val savedImageUri = selectedImageUri?.let { saveImageToInternalStorage(it) }
                            val finalImageUri = savedImageUri ?: user.profileImageUri
                            
                            val updatedUser = user.copy(
                                name = newName, 
                                email = newEmail,
                                profileImageUri = finalImageUri
                            )

                            val firebaseUser = auth.currentUser
                            // Note: updateEmail is deprecated but still functional. 
                            // For a production app, verifyBeforeUpdateEmail is preferred but requires email verification flow.
                            if (newEmail != user.email) {
                                firebaseUser?.updateEmail(newEmail)?.await()
                            }

                            // Define profile map with correct types to avoid unchecked cast warnings
                            val userProfile: MutableMap<String, Any?> = mutableMapOf(
                                "name" to newName,
                                "email" to newEmail,
                                "profileImageUri" to finalImageUri
                            )
                            
                            firebaseUser?.let {
                                firestore.collection("users").document(it.uid).update(userProfile).await()
                            }

                            db.userDao().updateUser(updatedUser)
                            sessionManager.saveUser(updatedUser)
                            
                            Toast.makeText(context, "Profile Updated Globally", Toast.LENGTH_SHORT).show()
                            parentFragmentManager.popBackStack()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, "Cloud Sync Failed: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            } else {
                Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }

        return view
    }

    private suspend fun saveImageToInternalStorage(uri: Uri): String? {
        return withContext(Dispatchers.IO) {
            try {
                if (uri.toString().startsWith("file://")) return@withContext uri.toString()
                val inputStream = requireContext().contentResolver.openInputStream(uri)
                val file = File(requireContext().filesDir, "profile_${System.currentTimeMillis()}.jpg")
                val outputStream = FileOutputStream(file)
                inputStream?.use { input -> outputStream.use { output -> input.copyTo(output) } }
                Uri.fromFile(file).toString()
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }
}