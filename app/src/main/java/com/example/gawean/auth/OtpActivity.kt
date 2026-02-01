package com.example.gawean.auth

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.gawean.R
import com.example.gawean.company.CompanyMainActivity
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.example.gawean.data.model.ResendOtpRequest
import com.example.gawean.data.model.VerifyOtpRequest
import com.example.gawean.databinding.ActivityOtpBinding
import com.example.gawean.user.UserMainActivity
import kotlinx.coroutines.launch

class OtpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOtpBinding
    private lateinit var otpFields: List<EditText>
    private lateinit var sessionManager: SessionManager
    private var countDownTimer: CountDownTimer? = null
    private var isTimerRunning = false
    private var isExpired = false
    private var userEmail: String = ""

    // 5 menit dalam milliseconds
    private val otpExpiryTime: Long = 5 * 60 * 1000

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        binding = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize SessionManager
        sessionManager = SessionManager(this)

        // Get email from intent (dari LoginActivity)
        userEmail = intent.getStringExtra("email") ?: ""
        binding.tvEmail.text = userEmail
        // userRole akan diambil dari response OTP

        // Initialize OTP fields
        otpFields = listOf(
            binding.etOtp1,
            binding.etOtp2,
            binding.etOtp3,
            binding.etOtp4,
            binding.etOtp5,
            binding.etOtp6
        )

        setupOtpInputs()
        setupClickListeners()
        startTimer()

        val fromRegister = intent.getBooleanExtra("from_register", false)
        if (fromRegister) {
            Toast.makeText(this, "Register berhasil", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Login berhasil", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupOtpInputs() {
        for (i in otpFields.indices) {
            val currentField = otpFields[i]

            // Auto focus ke field selanjutnya setelah input
            currentField.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (s?.length == 1 && i < otpFields.size - 1) {
                        otpFields[i + 1].requestFocus()
                    }
                }
            })

            // Handle backspace untuk pindah ke field sebelumnya
            currentField.setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_DEL && event.action == KeyEvent.ACTION_DOWN) {
                    if (currentField.text.isEmpty() && i > 0) {
                        otpFields[i - 1].requestFocus()
                        otpFields[i - 1].text.clear()
                        return@setOnKeyListener true
                    }
                }
                false
            }
        }

        // Focus ke field pertama
        otpFields[0].requestFocus()
    }

    private fun setupClickListeners() {
        // Back button
        binding.btnBack.setOnClickListener {
            finish()
        }

        // Verify button
        binding.btnVerify.setOnClickListener {
            if (isExpired) {
                Toast.makeText(this, getString(R.string.otp_expired_warning), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!isAllFieldsFilled()) {
                Toast.makeText(this, getString(R.string.otp_fill_all), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            verifyOtp()
        }

        // Resend button
        binding.tvResend.setOnClickListener {
            if (!isTimerRunning || isExpired) {
                resendOtp()
            } else {
                Toast.makeText(this, "Tunggu hingga timer selesai", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startTimer() {
        isExpired = false
        isTimerRunning = true
        binding.tvExpiredWarning.visibility = View.GONE
        binding.tvResend.setTextColor(ContextCompat.getColor(this, R.color.hintColor))

        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(otpExpiryTime, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val minutes = (millisUntilFinished / 1000) / 60
                val seconds = (millisUntilFinished / 1000) % 60
                binding.tvTimer.text = String.format("%02d:%02d", minutes, seconds)

                // Ubah warna timer jika tinggal 1 menit
                if (millisUntilFinished <= 60000) {
                    binding.tvTimer.setTextColor(ContextCompat.getColor(this@OtpActivity, android.R.color.holo_red_light))
                } else {
                    binding.tvTimer.setTextColor(ContextCompat.getColor(this@OtpActivity, R.color.green_600))
                }
            }

            override fun onFinish() {
                isTimerRunning = false
                isExpired = true
                binding.tvTimer.text = "00:00"
                binding.tvTimer.setTextColor(ContextCompat.getColor(this@OtpActivity, android.R.color.holo_red_light))
                binding.tvExpiredWarning.visibility = View.VISIBLE
                binding.tvResend.setTextColor(ContextCompat.getColor(this@OtpActivity, R.color.green_600))
            }
        }.start()
    }

    private fun isAllFieldsFilled(): Boolean {
        return otpFields.all { it.text.isNotEmpty() }
    }

    private fun getOtpCode(): String {
        return otpFields.joinToString("") { it.text.toString() }
    }

    private fun clearOtpFields() {
        otpFields.forEach { it.text.clear() }
        otpFields[0].requestFocus()
    }

    private fun verifyOtp() {
        val otpCode = getOtpCode()
        showLoading(true)

        lifecycleScope.launch {
            try {
                val response = ApiClient.apiService.verifyOtp(
                    VerifyOtpRequest(email = userEmail, otp = otpCode)
                )

                showLoading(false)

                if (response.isSuccessful && response.body() != null) {
                    val verifyResponse = response.body()!!

                    if (verifyResponse.success) {
                        // Simpan session (token dan data user)
                        verifyResponse.data?.let { data ->
                            if (data.user != null && data.token != null) {
                                sessionManager.saveSession(
                                    token = data.token,
                                    tokenType = data.token_type ?: "Bearer",
                                    user = data.user
                                )
                            }
                        }

                        Toast.makeText(this@OtpActivity, verifyResponse.message, Toast.LENGTH_SHORT).show()
                        countDownTimer?.cancel()

                        // Cek role user dari response OTP dan arahkan ke activity yang sesuai
                        val roleToCheck = verifyResponse.data?.user?.role
                        val intent = if (roleToCheck == "perusahaan") {
                            Intent(this@OtpActivity, CompanyMainActivity::class.java)
                        } else {
                            Intent(this@OtpActivity, UserMainActivity::class.java)
                        }
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(this@OtpActivity, verifyResponse.message, Toast.LENGTH_SHORT).show()
                        clearOtpFields()
                    }
                } else {
                    val message = when (response.code()) {
                        400 -> "Kode OTP tidak valid atau sudah kadaluarsa"
                        404 -> "Email tidak terdaftar"
                        422 -> "Validasi gagal"
                        else -> "Terjadi kesalahan. Coba lagi."
                    }
                    Toast.makeText(this@OtpActivity, message, Toast.LENGTH_SHORT).show()
                    clearOtpFields()
                }
            } catch (e: Exception) {
                showLoading(false)
                Toast.makeText(
                    this@OtpActivity,
                    "Gagal terhubung ke server: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                e.printStackTrace()
            }
        }
    }

    private fun resendOtp() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                val response = ApiClient.apiService.resendOtp(ResendOtpRequest(email = userEmail))

                showLoading(false)

                if (response.isSuccessful && response.body() != null) {
                    val resendResponse = response.body()!!

                    if (resendResponse.success) {
                        Toast.makeText(this@OtpActivity, resendResponse.message, Toast.LENGTH_SHORT).show()
                        clearOtpFields()
                        startTimer()
                    } else {
                        Toast.makeText(this@OtpActivity, resendResponse.message, Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val message = when (response.code()) {
                        403 -> "Akun tidak aktif. Silakan hubungi admin."
                        404 -> "Email tidak terdaftar"
                        429 -> "Mohon tunggu sebentar sebelum meminta OTP baru"
                        500 -> "Gagal mengirim OTP ke email"
                        else -> "Terjadi kesalahan. Coba lagi."
                    }
                    Toast.makeText(this@OtpActivity, message, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                showLoading(false)
                Toast.makeText(
                    this@OtpActivity,
                    "Gagal terhubung ke server: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                e.printStackTrace()
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        if (isLoading) {
            binding.tvBtnVerify.text = getString(R.string.otp_verifying)
            binding.progressBar.visibility = View.VISIBLE
            binding.btnVerify.isClickable = false
            binding.btnVerify.alpha = 0.8f
            otpFields.forEach { it.isEnabled = false }
        } else {
            binding.tvBtnVerify.text = getString(R.string.otp_verify)
            binding.progressBar.visibility = View.GONE
            binding.btnVerify.isClickable = true
            binding.btnVerify.alpha = 1.0f
            otpFields.forEach { it.isEnabled = true }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}