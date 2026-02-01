package com.example.gawean.user

import android.content.res.ColorStateList
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.gawean.databinding.ActivityUserMainBinding
import com.example.gawean.R

class UserMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUserMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        binding = ActivityUserMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Selected/unselected colors (plays well with active indicator)
        val selected = ContextCompat.getColor(this, R.color.bottomnav_icon_selected)
        val unselected = ContextCompat.getColor(this, R.color.bottomnav_icon_unselected)
        val csl = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf(-android.R.attr.state_checked)),
            intArrayOf(selected, unselected)
        )
        binding.bottomNav.itemIconTintList = csl
        binding.bottomNav.itemTextColor = csl

        // Cek intent extra untuk navigasi langsung ke ProfileFragment
        val goToProfile = intent.getBooleanExtra("navigate_to_profile", false)
        if (goToProfile) {
            binding.bottomNav.selectedItemId = R.id.menu_profile
            loadFragment(ProfileFragment())
        } else {
            // Default fragment
            loadFragment(HomeFragment())
        }

        binding.bottomNav.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.menu_home -> loadFragment(HomeFragment())
                R.id.menu_myjob -> loadFragment(MyJobFragment())
                R.id.menu_profile -> loadFragment(ProfileFragment())
                R.id.menu_about -> loadFragment(AboutFragment())
            }
            true
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    fun navigateToProfile() {
        binding.bottomNav.selectedItemId = R.id.menu_profile
        loadFragment(ProfileFragment())
    }
}
