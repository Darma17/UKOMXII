package com.example.gawean.auth

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.model.RegisterRequest
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        supportActionBar?.hide()
        setContentView(R.layout.activity_register)

        // Show/hide password logic
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val ivShowPassword = findViewById<ImageView>(R.id.ivShowPassword)
        var isPasswordVisible = false
        ivShowPassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                etPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
                ivShowPassword.setImageResource(R.drawable.ic_visibility)
            } else {
                etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
                ivShowPassword.setImageResource(R.drawable.ic_visibility_off)
            }
            etPassword.setSelection(etPassword.text?.length ?: 0)
        }

        val etConfirmPassword = findViewById<EditText>(R.id.etConfirmPassword)
        val ivShowConfirmPassword = findViewById<ImageView>(R.id.ivShowConfirmPassword)
        var isConfirmPasswordVisible = false
        ivShowConfirmPassword.setOnClickListener {
            isConfirmPasswordVisible = !isConfirmPasswordVisible
            if (isConfirmPasswordVisible) {
                etConfirmPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
                ivShowConfirmPassword.setImageResource(R.drawable.ic_visibility)
            } else {
                etConfirmPassword.transformationMethod = PasswordTransformationMethod.getInstance()
                ivShowConfirmPassword.setImageResource(R.drawable.ic_visibility_off)
            }
            etConfirmPassword.setSelection(etConfirmPassword.text?.length ?: 0)
        }

        // Arahkan ke halaman login saat tombol 'Masuk' diklik
        val tvLogin = findViewById<TextView>(R.id.tvLogin)
        tvLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }

        // Tombol Daftar
        val btnRegister = findViewById<LinearLayout>(R.id.btnRegister)
        btnRegister.setOnClickListener {
            val nama = findViewById<EditText>(R.id.etNama).text.toString().trim()
            val email = findViewById<EditText>(R.id.etEmail).text.toString().trim()
            val nomorTelepon = findViewById<EditText>(R.id.etPhone).text.toString().trim()
            val password = findViewById<EditText>(R.id.etPassword).text.toString()
            val confirmPassword = findViewById<EditText>(R.id.etConfirmPassword).text.toString()
            val alamat = findViewById<EditText>(R.id.etAlamat).text.toString().trim()

            // Validasi
            if (nama.isEmpty() || email.isEmpty() || nomorTelepon.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
                Toast.makeText(this, "Semua field wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Format email tidak valid", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.length < 6) {
                Toast.makeText(this, "Password minimal 6 karakter", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password != confirmPassword) {
                Toast.makeText(this, "Konfirmasi password tidak sama", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Panggil API register
            lifecycleScope.launch {
                try {
                    val request = RegisterRequest(nama, email, nomorTelepon, password, if (alamat.isEmpty()) null else alamat)
                    val response = ApiClient.apiService.register(request)
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        if (body.success) {
                            Toast.makeText(this@RegisterActivity, body.message, Toast.LENGTH_SHORT).show()
                            // Arahkan ke halaman OTP
                            val intent = Intent(this@RegisterActivity, OtpActivity::class.java)
                            intent.putExtra("email", email)
                            intent.putExtra("from_register", true)
                            startActivity(intent)
                            finish()
                        } else {
                            Toast.makeText(this@RegisterActivity, body.message, Toast.LENGTH_SHORT).show()
                        }
                    } else if (response.code() == 422 && response.errorBody() != null) {
                        Toast.makeText(this@RegisterActivity, "Validasi gagal. Email mungkin sudah terdaftar.", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@RegisterActivity, "Registrasi gagal. Coba lagi nanti.", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@RegisterActivity, "Gagal terhubung ke server: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}