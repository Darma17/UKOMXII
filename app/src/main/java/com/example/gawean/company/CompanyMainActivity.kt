package com.example.gawean.company

import android.os.Bundle
import android.view.MenuItem
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.gawean.R
import com.google.android.material.bottomnavigation.BottomNavigationView

class CompanyMainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        supportActionBar?.hide()

        // Set status bar color to match app background
        window.statusBarColor = android.graphics.Color.parseColor("#1ABC9C")

        setContentView(R.layout.activity_company_main)

        // Apply window insets HANYA untuk bottom padding (untuk bottom navigation)
        // JANGAN apply padding top agar tidak ada ruang putih
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // Hanya set padding left, right, dan bottom. TIDAK SET TOP!
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            insets
        }

        setupBottomNavigation()

        // Set default fragment
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.company_fragment_container, CompanyHomeFragment())
                .commit()
        }
    }

    private fun setupBottomNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.company_bottom_nav)
        bottomNav.setOnItemSelectedListener { item: MenuItem ->
            when (item.itemId) {
                R.id.nav_company_home -> switchFragment(CompanyHomeFragment())
                R.id.nav_company_job -> switchFragment(CompanyJobFragment())
                R.id.nav_company_profile -> switchFragment(CompanyProfileFragment())
            }
            true
        }
    }

    private fun switchFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.company_fragment_container, fragment)
            .commit()
    }

    fun navigateToProfile() {
        switchFragment(CompanyProfileFragment())
        // Also update bottom nav selection
        val bottomNav = findViewById<BottomNavigationView>(R.id.company_bottom_nav)
        bottomNav.selectedItemId = R.id.nav_company_profile
    }
}