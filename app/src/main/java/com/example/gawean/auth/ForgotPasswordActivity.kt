package com.example.gawean.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.model.ApiSimpleResponse
import kotlinx.coroutines.launch

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var btnSendOtp: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var tvBack: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        supportActionBar?.hide()

        etEmail = findViewById(R.id.etEmail)
        btnSendOtp = findViewById(R.id.btnSendOtp)
        progressBar = findViewById(R.id.progressBar)
        tvBack = findViewById(R.id.tvBack)

        btnSendOtp.setOnClickListener {
            val email = etEmail.text.toString().trim()
            if (email.isEmpty()) {
                Toast.makeText(this, "Email tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Format email tidak valid", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            sendOtp(email)
        }

        tvBack.setOnClickListener { finish() }
    }

    private fun sendOtp(email: String) {
        setLoading(true)
        lifecycleScope.launch {
            try {
                val response = ApiClient.apiService.forgotPassword(mapOf("email" to email))
                setLoading(false)
                if (response.isSuccessful) {
                    val body: ApiSimpleResponse? = response.body()
                    if (body != null && body.success) {
                        Toast.makeText(this@ForgotPasswordActivity, body.message ?: "OTP dikirim", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this@ForgotPasswordActivity, VerifyResetOtpActivity::class.java)
                        intent.putExtra("email", email)
                        startActivity(intent)
                    } else {
                        Toast.makeText(this@ForgotPasswordActivity, body?.message ?: "Gagal", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@ForgotPasswordActivity, "Gagal mengirim OTP. Kode: ${response.code()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                setLoading(false)
                Toast.makeText(this@ForgotPasswordActivity, "Gagal terhubung ke server: ${e.message}", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        btnSendOtp.isEnabled = !loading
        btnSendOtp.alpha = if (loading) 0.6f else 1f
        etEmail.isEnabled = !loading
    }
}
