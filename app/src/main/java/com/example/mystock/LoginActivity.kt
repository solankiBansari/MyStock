package com.example.mystock

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class LoginActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase
    private lateinit var sessionManager: SessionManager
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        db = AppDatabase.getDatabase(this)
        sessionManager = SessionManager(this)

        // Check if already logged in via Firebase
        if (auth.currentUser != null && sessionManager.isLoggedIn()) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }

        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val loginBtn = findViewById<Button>(R.id.btnLogin)
        val createAccount = findViewById<TextView>(R.id.txtCreateAccount)
        val forgotPassword = findViewById<TextView>(R.id.txtForgotPassword)

        createAccount.setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }

        forgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        loginBtn.setOnClickListener {
            val identifier = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (identifier.isNotEmpty() && password.isNotEmpty()) {
                // Professional Internet Check
                if (!NetworkUtils.isInternetAvailable(this)) {
                    showNoInternetAlert()
                    return@setOnClickListener
                }

                lifecycleScope.launch {
                    try {
                        // 1. Resolve Email if username was entered
                        val email = if (identifier.contains("@")) identifier else {
                            val localUser = db.userDao().getUserByUsername(identifier)
                            localUser?.email ?: identifier
                        }

                        // 2. Firebase Authentication
                        val result = auth.signInWithEmailAndPassword(email, password).await()
                        val firebaseUser = result.user

                        if (firebaseUser != null) {
                            // 3. Fetch User Profile from Firestore
                            val doc = firestore.collection("users").document(firebaseUser.uid).get().await()
                            
                            val name = doc.getString("name") ?: "User"
                            val username = doc.getString("username") ?: identifier
                            val profileImage = doc.getString("profileImageUri")

                            // 4. Update Local Database & Session
                            var user = db.userDao().getUserByEmail(email)
                            if (user == null) {
                                user = User(
                                    name = name,
                                    email = email,
                                    username = username,
                                    password = password,
                                    profileImageUri = profileImage
                                )
                                db.userDao().registerUser(user)
                                user = db.userDao().getUserByEmail(email)!!
                            }
                            
                            sessionManager.saveUser(user)
                            
                            // 5. Download Inventory from Cloud
                            downloadInventory(user.id)

                            Toast.makeText(this@LoginActivity, "Welcome back, $name!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this@LoginActivity, HomeActivity::class.java))
                            finish()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@LoginActivity, "Login Failed: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            } else {
                Toast.makeText(this, "Please enter all details", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showNoInternetAlert() {
        AlertDialog.Builder(this)
            .setTitle("No Internet Connection")
            .setMessage("Firebase Login requires an active internet connection. Please turn on your Wi-Fi or Mobile Data and try again.")
            .setPositiveButton("Check Settings") { _, _ ->
                startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS))
            }
            .setNegativeButton("OK", null)
            .show()
    }

    private suspend fun downloadInventory(localUserId: Int) {
        try {
            val firebaseManager = FirebaseManager()
            val cloudProducts = firebaseManager.fetchInventoryFromCloud()
            cloudProducts.forEach { product ->
                db.productDao().insertProduct(product.copy(userId = localUserId))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}