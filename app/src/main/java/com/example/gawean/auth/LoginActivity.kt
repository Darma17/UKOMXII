package com.example.gawean.auth

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.example.gawean.data.model.LoginRequest
import com.example.gawean.databinding.ActivityLoginBinding
import com.example.gawean.user.UserMainActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var sessionManager: SessionManager
    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        // Initialize SessionManager
        sessionManager = SessionManager(this)

        // Cek apakah user sudah login
        if (sessionManager.isLoggedIn()) {
            navigateToHome()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupPasswordToggle()
        setupClickListeners()
    }

    private fun navigateToHome() {
        val role = sessionManager.getUserRole()
        val intent = if (role == "perusahaan") {
            Intent(this, com.example.gawean.company.CompanyMainActivity::class.java)
        } else {
            Intent(this, UserMainActivity::class.java)
        }
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun setupPasswordToggle() {
        binding.ivTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                // Show password
                binding.etPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
                binding.ivTogglePassword.setImageResource(R.drawable.ic_visibility)
            } else {
                // Hide password
                binding.etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
                binding.ivTogglePassword.setImageResource(R.drawable.ic_visibility_off)
            }
            // Move cursor to end of text
            binding.etPassword.setSelection(binding.etPassword.text?.length ?: 0)
        }
    }

    private fun setupClickListeners() {
        // Login Button
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (email.isEmpty()) {
                Toast.makeText(this, "Email tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                Toast.makeText(this, "Password tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Format email tidak valid", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Call API Login tanpa role
            performLogin(email, password)
        }

        // Forgot Password - buka ForgotPasswordActivity
        binding.tvForgotPassword.setOnClickListener {
            val intent = Intent(this, ForgotPasswordActivity::class.java)
            startActivity(intent)
        }

        // Google Login
        binding.btnGoogleLogin.setOnClickListener {
            Toast.makeText(this, "Login dengan Google akan segera hadir", Toast.LENGTH_SHORT).show()
            // Implement Google Sign In (nanti)
        }

        // Register
        binding.tvRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }

    private fun performLogin(email: String, password: String) {
        showLoading(true)

        lifecycleScope.launch {
            try {
                val response = ApiClient.apiService.login(LoginRequest(email, password))

                showLoading(false)

                if (response.isSuccessful && response.body() != null) {
                    val loginResponse = response.body()!!

                    if (loginResponse.success) {
                        Toast.makeText(this@LoginActivity, loginResponse.message, Toast.LENGTH_SHORT).show()

                        // Navigate to OTP Verification Activity
                        val intent = Intent(this@LoginActivity, OtpActivity::class.java)
                        intent.putExtra("email", email)
                        // Tidak perlu kirim role, role akan didapat dari response OTP
                        startActivity(intent)
                    } else {
                        Toast.makeText(this@LoginActivity, loginResponse.message, Toast.LENGTH_SHORT).show()
                    }
                } else {
                    // Handle error response
                    when (response.code()) {
                        401 -> Toast.makeText(this@LoginActivity, "Email atau password salah", Toast.LENGTH_SHORT).show()
                        403 -> {
                            // Show modal dialog for inactive account
                            MaterialAlertDialogBuilder(this@LoginActivity)
                                .setTitle("Akun Tidak Aktif")
                                .setMessage("Akun anda tidak aktif. Silahkan hubungi admin untuk meminta di aktifkan.")
                                .setPositiveButton("OK") { dialog, _ ->
                                    dialog.dismiss()
                                }
                                .show()
                        }
                        422 -> Toast.makeText(this@LoginActivity, "Data tidak valid", Toast.LENGTH_SHORT).show()
                        500 -> Toast.makeText(this@LoginActivity, "Gagal mengirim OTP ke email", Toast.LENGTH_SHORT).show()
                        else -> Toast.makeText(this@LoginActivity, "Terjadi kesalahan. Coba lagi nanti.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                showLoading(false)
                Toast.makeText(
                    this@LoginActivity,
                    "Gagal terhubung ke server: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                e.printStackTrace()
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        if (isLoading) {
            binding.tvBtnLogin.text = getString(R.string.btn_processing)
            binding.btnLogin.isClickable = false
            binding.btnLogin.alpha = 0.8f
            binding.progressBar.visibility = View.VISIBLE
            binding.etEmail.isEnabled = false
            binding.etPassword.isEnabled = false
            binding.btnGoogleLogin.isClickable = false
            binding.btnGoogleLogin.alpha = 0.5f
        } else {
            binding.tvBtnLogin.text = getString(R.string.btn_login)
            binding.btnLogin.isClickable = true
            binding.btnLogin.alpha = 1.0f
            binding.progressBar.visibility = View.GONE
            binding.etEmail.isEnabled = true
            binding.etPassword.isEnabled = true
            binding.btnGoogleLogin.isClickable = true
            binding.btnGoogleLogin.alpha = 1.0f
        }
    }
}
