package com.example.mystock

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ForgotPasswordActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        db = AppDatabase.getDatabase(this)

        val etIdentifier = findViewById<EditText>(R.id.etForgotIdentifier)
        val btnSend = findViewById<Button>(R.id.btnGenerateNewPassword)
        val txtBackToLogin = findViewById<TextView>(R.id.txtBackToLogin)

        btnSend.setOnClickListener {
            val identifier = etIdentifier.text.toString().trim()

            if (identifier.isNotEmpty()) {
                lifecycleScope.launch {
                    try {
                        // Firebase works best with Email for password reset
                        val email = if (identifier.contains("@")) identifier else {
                            // Try to find email associated with username locally or just use identifier
                            val user = db.userDao().getUserByUsername(identifier)
                            user?.email ?: identifier
                        }

                        // Use Firebase's official Password Reset system
                        auth.sendPasswordResetEmail(email).await()
                        
                        Toast.makeText(this@ForgotPasswordActivity, 
                            "Password reset link sent to $email. Please check your inbox.", 
                            Toast.LENGTH_LONG).show()
                        finish()
                        
                    } catch (e: Exception) {
                        Toast.makeText(this@ForgotPasswordActivity, 
                            "Error: ${e.message}", 
                            Toast.LENGTH_LONG).show()
                    }
                }
            } else {
                Toast.makeText(this, "Please enter your email or username", Toast.LENGTH_SHORT).show()
            }
        }

        txtBackToLogin.setOnClickListener {
            finish()
        }
    }
}