package com.example.mystock

import android.content.Intent
import android.os.Bundle
import android.text.util.Linkify
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {

    private lateinit var sessionManager: SessionManager
    private lateinit var db: AppDatabase

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_settings, container, false)
        sessionManager = SessionManager(requireContext())
        db = AppDatabase.getDatabase(requireContext())

        val tvName = view.findViewById<TextView>(R.id.tvUserName)
        val tvEmail = view.findViewById<TextView>(R.id.tvUserEmail)
        val ivProfile = view.findViewById<ImageView>(R.id.ivUserProfileImage)
        val cardProfile = view.findViewById<CardView>(R.id.cardProfileHeader)
        
        val layoutProfile = view.findViewById<RelativeLayout>(R.id.layoutProfile)
        val layoutTheme = view.findViewById<RelativeLayout>(R.id.layoutTheme)
        val tvCurrentTheme = view.findViewById<TextView>(R.id.tvCurrentTheme)
        val layoutChangePassword = view.findViewById<RelativeLayout>(R.id.layoutChangePassword)
        val switchNotifications = view.findViewById<MaterialSwitch>(R.id.switchNotifications)
        val layoutAbout = view.findViewById<RelativeLayout>(R.id.layoutAbout)
        val layoutResetData = view.findViewById<RelativeLayout>(R.id.layoutResetData)
        val layoutLogout = view.findViewById<RelativeLayout>(R.id.layoutLogout)
        val btnBack = view.findViewById<ImageView>(R.id.btnBack)

        // Set User Data from Session
        tvName.text = sessionManager.getUserName()
        tvEmail.text = sessionManager.getUserEmail()
        
        // Update Theme Text
        updateThemeText(tvCurrentTheme)

        // Load Profile Image
        val imageUri = sessionManager.getUserImage()
        if (imageUri != null) {
            Glide.with(this)
                .load(imageUri)
                .circleCrop()
                .placeholder(android.R.drawable.ic_menu_myplaces)
                .into(ivProfile)
            
            ivProfile.imageTintList = null
            ivProfile.setPadding(0, 0, 0, 0)
        } else {
            ivProfile.setImageResource(android.R.drawable.ic_menu_myplaces)
            ivProfile.setPadding(12, 12, 12, 12)
        }

        // Set Notification Switch State
        switchNotifications.isChecked = sessionManager.isNotificationsEnabled()

        btnBack.setOnClickListener {
            activity?.findViewById<View>(R.id.nav_home)?.performClick()
        }

        val openEditProfile = View.OnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.homeContent, EditProfileFragment())
                .addToBackStack(null)
                .commit()
        }
        
        cardProfile.setOnClickListener(openEditProfile)
        layoutProfile.setOnClickListener(openEditProfile)

        layoutTheme.setOnClickListener {
            showThemeSelectionDialog(tvCurrentTheme)
        }

        layoutChangePassword.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.homeContent, ChangePasswordFragment())
                .addToBackStack(null)
                .commit()
        }
        
        switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            sessionManager.setNotificationsEnabled(isChecked)
            val msg = if (isChecked) "Notifications Enabled" else "Notifications Disabled"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }

        layoutAbout.setOnClickListener {
            showAboutDialog()
        }

        layoutResetData.setOnClickListener {
            showResetConfirmationDialog()
        }

        layoutLogout.setOnClickListener {
            performLogout()
        }

        return view
    }

    private fun updateThemeText(textView: TextView) {
        val theme = when (sessionManager.getThemeMode()) {
            AppCompatDelegate.MODE_NIGHT_NO -> "Light"
            AppCompatDelegate.MODE_NIGHT_YES -> "Dark"
            else -> "System"
        }
        textView.text = theme
    }

    private fun showThemeSelectionDialog(tvCurrentTheme: TextView) {
        val themes = arrayOf("Light", "Dark", "System Default")
        val checkedItem = when (sessionManager.getThemeMode()) {
            AppCompatDelegate.MODE_NIGHT_NO -> 0
            AppCompatDelegate.MODE_NIGHT_YES -> 1
            else -> 2
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Choose Theme")
            .setSingleChoiceItems(themes, checkedItem) { dialog, which ->
                val mode = when (which) {
                    0 -> AppCompatDelegate.MODE_NIGHT_NO
                    1 -> AppCompatDelegate.MODE_NIGHT_YES
                    else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                }
                sessionManager.setThemeMode(mode)
                AppCompatDelegate.setDefaultNightMode(mode)
                updateThemeText(tvCurrentTheme)
                dialog.dismiss()
            }
            .show()
    }

    private fun showAboutDialog() {
        val aboutMessage = """
            MyStock is a professional inventory management application designed to help businesses track products, monitor stock levels, and view real-time analytics. It features barcode scanning and automated low-stock notifications to ensure seamless operations.
            
            Developed by:
            • SOLANKI BANSARI 
            
            • KHUNGALA SOHAM 

        """.trimIndent()

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("About MyStock")
            .setMessage(aboutMessage)
            .setPositiveButton("Close", null)
            .show()

        // Make the links clickable
        val messageView = dialog.findViewById<TextView>(android.R.id.message)
        messageView?.let {
            it.autoLinkMask = Linkify.WEB_URLS
            it.linksClickable = true
        }
    }

    private fun showResetConfirmationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Reset App Data?")
            .setMessage("This will permanently delete ALL products and ALL user accounts. You will be logged out. Are you sure?")
            .setPositiveButton("Reset Everything") { _, _ ->
                lifecycleScope.launch {
                    db.productDao().wipeAllProducts()
                    db.userDao().deleteAllUsers()
                    sessionManager.logout()
                    
                    Toast.makeText(context, "App Reset Successfully", Toast.LENGTH_LONG).show()
                    
                    val intent = Intent(requireActivity(), LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    requireActivity().finish()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performLogout() {
        sessionManager.logout()
        Toast.makeText(context, "Logged Out", Toast.LENGTH_SHORT).show()
        
        val intent = Intent(requireActivity(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        requireActivity().finish()
    }
}