package com.example.gawean.company

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CompanyApplicantDetailActivity : AppCompatActivity() {
    private lateinit var sessionManager: SessionManager
    private var jobId: Int = 0
    private var applicantId: Int = 0
    private val TAG = "ApplicantDetailAct"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_company_applicant_detail)

        sessionManager = SessionManager(this)

        jobId = intent?.getIntExtra("job_id", 0) ?: 0
        applicantId = intent?.getIntExtra("applicant_id", 0) ?: 0

        Log.d(TAG, "onCreate - jobId=$jobId applicantId=$applicantId")

        val btnBack = findViewById<ImageView>(R.id.btnBack)
        btnBack.setOnClickListener { finish() }

        // show loading toast
        Toast.makeText(this, "Membuka detail pelamar...", Toast.LENGTH_SHORT).show()

        loadDetail()
    }

    private fun openFullscreenImage(url: String?) {
        if (url.isNullOrBlank()) return
        val intent = Intent(this, FullscreenImageActivity::class.java)
        intent.putExtra(FullscreenImageActivity.EXTRA_IMAGE_URL, url)
        startActivity(intent)
    }

    private fun openExternalUrl(url: String?) {
        if (url.isNullOrBlank()) return
        try {
            val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "http://$url"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
            startActivity(intent)
        } catch (ex: ActivityNotFoundException) {
            Toast.makeText(this, "Tidak dapat membuka tautan", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadDetail() {
        lifecycleScope.launch {
            try {
                val token = sessionManager.getAuthHeader()
                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getApplicantDetail(token, jobId, applicantId)
                }

                if (response.isSuccessful && response.body()?.success == true) {
                    val data = response.body()?.data
                    if (data != null) {
                        findViewById<TextView>(R.id.tvApplicantName).text = data.nama ?: "-"
                        findViewById<TextView>(R.id.tvApplicantEmail).text = data.email ?: "-"
                        findViewById<TextView>(R.id.tvApplicantPhone).text = data.nomor_telepon ?: "-"
                        findViewById<TextView>(R.id.tvApplicantAddress).text = data.alamat ?: "-"
                        findViewById<TextView>(R.id.tvApplicantStatus).text = "Status: ${data.status}"

                        val profileImg = findViewById<ImageView>(R.id.imgApplicantProfile)
                        val baseUrl = "http://192.168.30.101:8000/"
                        val photo = data.foto_profile
                        val fullPhoto = if (!photo.isNullOrEmpty()) if (photo.startsWith("http")) photo else baseUrl + "storage/" + photo else null
                        if (!fullPhoto.isNullOrEmpty()) profileImg.load(fullPhoto) { placeholder(R.drawable.ic_profile); error(R.drawable.ic_profile) }

                        // allow tapping profile image to view fullscreen
                        profileImg.setOnClickListener {
                            openFullscreenImage(fullPhoto)
                        }

                        // documents
                        val imgCv = findViewById<ImageView>(R.id.imgCv)
                        val imgIjazah = findViewById<ImageView>(R.id.imgIjazah)
                        val imgKtp = findViewById<ImageView>(R.id.imgKtp)
                        val imgCert1 = findViewById<ImageView>(R.id.imgCert1)
                        val imgCert2 = findViewById<ImageView>(R.id.imgCert2)

                        val tvPortfolio = findViewById<TextView>(R.id.tvPortfolio)

                        val profile = data.profile
                        if (profile != null) {
                            // helper to normalize storage urls from backend
                            fun norm(u: String?): String? {
                                if (u.isNullOrBlank()) return null
                                return if (u.startsWith("http")) u else baseUrl + u
                            }

                            val cvUrl = norm(profile.cv)
                            val ijazahUrl = norm(profile.ijazah_terakhir)
                            val ktpUrl = norm(profile.ktp)

                            if (!cvUrl.isNullOrBlank()) {
                                imgCv.load(cvUrl) { placeholder(R.drawable.ic_file); error(R.drawable.ic_file) }
                                imgCv.setOnClickListener { openFullscreenImage(cvUrl) }
                            } else {
                                imgCv.setImageResource(R.drawable.ic_file)
                                imgCv.setOnClickListener(null)
                            }

                            if (!ijazahUrl.isNullOrBlank()) {
                                imgIjazah.load(ijazahUrl) { placeholder(R.drawable.ic_file); error(R.drawable.ic_file) }
                                imgIjazah.setOnClickListener { openFullscreenImage(ijazahUrl) }
                            } else {
                                imgIjazah.setImageResource(R.drawable.ic_file)
                                imgIjazah.setOnClickListener(null)
                            }

                            if (!ktpUrl.isNullOrBlank()) {
                                imgKtp.load(ktpUrl) { placeholder(R.drawable.ic_file); error(R.drawable.ic_file) }
                                imgKtp.setOnClickListener { openFullscreenImage(ktpUrl) }
                            } else {
                                imgKtp.setImageResource(R.drawable.ic_file)
                                imgKtp.setOnClickListener(null)
                            }

                            // Portfolio link handling: show link if present, otherwise show placeholder text
                            val portfolioUrl = profile.portfolio_link
                            if (!portfolioUrl.isNullOrBlank()) {
                                tvPortfolio.text = portfolioUrl
                                tvPortfolio.setTextColor(Color.parseColor("#1E88E5"))
                                tvPortfolio.paint.isUnderlineText = true
                                tvPortfolio.setOnClickListener {
                                    openExternalUrl(portfolioUrl)
                                }
                            } else {
                                tvPortfolio.text = "Portofolio tidak ada"
                                tvPortfolio.setTextColor(Color.DKGRAY)
                                tvPortfolio.paint.isUnderlineText = false
                                tvPortfolio.setOnClickListener(null)
                            }

                        } else {
                            // no profile
                            imgCv.setImageResource(R.drawable.ic_file)
                            imgIjazah.setImageResource(R.drawable.ic_file)
                            imgKtp.setImageResource(R.drawable.ic_file)
                            imgCert1.setImageResource(R.drawable.ic_file)
                            imgCert2.setImageResource(R.drawable.ic_file)
                            tvPortfolio.text = "Portofolio tidak ada"
                        }

                        Toast.makeText(this@CompanyApplicantDetailActivity, "Detail pelamar dimuat", Toast.LENGTH_SHORT).show()

                    } else {
                        Toast.makeText(this@CompanyApplicantDetailActivity, "Data pelamar kosong", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val err = response.errorBody()?.string()
                    Log.e(TAG, "loadDetail failed: code=${response.code()} err=$err")
                    Toast.makeText(this@CompanyApplicantDetailActivity, "Gagal mengambil detail pelamar", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "loadDetail exception", e)
                e.printStackTrace()
                Toast.makeText(this@CompanyApplicantDetailActivity, "Terjadi kesalahan jaringan", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
