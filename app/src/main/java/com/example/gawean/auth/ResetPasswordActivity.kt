package com.example.gawean.auth

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.databinding.ActivityResetPasswordBinding
import kotlinx.coroutines.launch

class ResetPasswordActivity : AppCompatActivity() {
    private lateinit var binding: ActivityResetPasswordBinding
    private val TAG = "ResetPasswordActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResetPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.hide()

        val email = intent.getStringExtra("email")
        binding.tvEmail.text = email ?: ""

        binding.btnReset.setOnClickListener {
            val password = binding.etPassword.text.toString().trim()
            val passwordConfirm = binding.etConfirmPassword.text.toString().trim()
            if (password.length < 8) {
                Toast.makeText(this, "Password minimal 8 karakter", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password != passwordConfirm) {
                Toast.makeText(this, "Konfirmasi password tidak cocok", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            resetPassword(email ?: "", password, passwordConfirm)
        }

        binding.tvBack.setOnClickListener { finish() }
    }

    private fun resetPassword(email: String, password: String, passwordConfirm: String) {
        setLoading(true)
        lifecycleScope.launch {
            try {
                val response = ApiClient.apiService.resetPassword(mapOf("email" to email, "password" to password, "password_confirmation" to passwordConfirm))
                setLoading(false)

                Log.d(TAG, "resetPassword: response code=${response.code()}")

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    Log.d(TAG, "resetPassword: response body=$body")
                    if (body.success) {
                        Toast.makeText(this@ResetPasswordActivity, body.message, Toast.LENGTH_SHORT).show()

                        // Navigate back to login screen and clear back stack
                        val intent = Intent(this@ResetPasswordActivity, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(this@ResetPasswordActivity, body.message, Toast.LENGTH_SHORT).show()
                    }
                } else {
                    // try to log error body for debugging
                    val err = try {
                        response.errorBody()?.string()
                    } catch (ex: Exception) {
                        "(unable to read errorBody)"
                    }
                    Log.e(TAG, "resetPassword failed: code=${response.code()} errorBody=$err")
                    Toast.makeText(this@ResetPasswordActivity, "Gagal reset password. Kode: ${response.code()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                setLoading(false)
                Log.e(TAG, "resetPassword exception", e)
                Toast.makeText(this@ResetPasswordActivity, "Gagal terhubung ke server: ${e.message}", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnReset.isEnabled = !loading
        binding.btnReset.alpha = if (loading) 0.6f else 1f
        binding.etPassword.isEnabled = !loading
        binding.etConfirmPassword.isEnabled = !loading
    }
}
