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

class VerifyResetOtpActivity : AppCompatActivity() {

    private lateinit var etOtp: EditText
    private lateinit var btnVerify: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmail: TextView
    private lateinit var tvBack: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify_reset_otp)

        supportActionBar?.hide()

        etOtp = findViewById(R.id.etOtp)
        btnVerify = findViewById(R.id.btnVerify)
        progressBar = findViewById(R.id.progressBar)
        tvEmail = findViewById(R.id.tvEmail)
        tvBack = findViewById(R.id.tvBack)

        val email = intent.getStringExtra("email")
        tvEmail.text = email ?: ""

        btnVerify.setOnClickListener {
            val otp = etOtp.text.toString().trim()
            if (otp.length != 6) {
                Toast.makeText(this, "Kode OTP harus 6 digit", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            verifyOtp(email ?: "", otp)
        }

        tvBack.setOnClickListener { finish() }
    }

    private fun verifyOtp(email: String, otp: String) {
        setLoading(true)
        lifecycleScope.launch {
            try {
                val response = ApiClient.apiService.verifyResetOtp(mapOf("email" to email, "otp" to otp))
                setLoading(false)
                if (response.isSuccessful) {
                    val body: ApiSimpleResponse? = response.body()
                    if (body != null && body.success) {
                        Toast.makeText(this@VerifyResetOtpActivity, body.message ?: "OTP terverifikasi", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this@VerifyResetOtpActivity, ResetPasswordActivity::class.java)
                        intent.putExtra("email", email)
                        startActivity(intent)
                    } else {
                        Toast.makeText(this@VerifyResetOtpActivity, body?.message ?: "Gagal", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@VerifyResetOtpActivity, "Verifikasi OTP gagal. Kode: ${response.code()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                setLoading(false)
                Toast.makeText(this@VerifyResetOtpActivity, "Gagal terhubung ke server: ${e.message}", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        btnVerify.isEnabled = !loading
        btnVerify.alpha = if (loading) 0.6f else 1f
        etOtp.isEnabled = !loading
    }
}
