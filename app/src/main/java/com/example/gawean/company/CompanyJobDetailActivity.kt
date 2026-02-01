package com.example.gawean.company

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CompanyJobDetailActivity : AppCompatActivity() {
    private lateinit var sessionManager: SessionManager
    private val gson = Gson()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_company_job_detail)
        sessionManager = SessionManager(this)

        val jobId = intent.getIntExtra("job_id", -1)
        val jobTitle = intent.getStringExtra("job_title") ?: getString(R.string.job_details)
        findViewById<TextView>(R.id.tvJobTitle).text = jobTitle

        if (jobId == -1) {
            Toast.makeText(this, "Job id tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadJobDetail(jobId)
    }

    private fun loadJobDetail(jobId: Int) {
        lifecycleScope.launch {
            try {
                val token = sessionManager.getAuthHeader()
                Log.d("CompanyJobDetail", "Fetching job detail for id=$jobId with token=$token")
                val resp = withContext(Dispatchers.IO) { ApiClient.apiService.getJobDetailCompany(token, jobId) }

                val rawBody = try { resp.body()?.string() } catch (e: Exception) {
                    Log.e("CompanyJobDetail", "Error reading response body: ${e.message}")
                    null
                }

                Log.d("CompanyJobDetail", "HTTP response success=${resp.isSuccessful} code=${resp.code()} rawBodyPreview=${rawBody?.take(300)}")

                if (rawBody == null) {
                    Log.e("CompanyJobDetail", "Empty response body")
                    Toast.makeText(this@CompanyJobDetailActivity, "Gagal mengambil data pekerjaan (kosong)", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val trimmed = rawBody.trimStart()
                if (trimmed.startsWith("<")) {
                    Log.e("CompanyJobDetail", "Server returned non-JSON response (HTML). RawBody=${rawBody.take(2000)}")
                    Toast.makeText(this@CompanyJobDetailActivity, "Sesi berakhir atau server mengembalikan halaman HTML. Silakan login kembali.", Toast.LENGTH_LONG).show()
                    return@launch
                }

                if (resp.isSuccessful) {
                    try {
                        val type = object : TypeToken<Map<String, Any>>() {}.type
                        val top: Map<String, Any> = gson.fromJson(rawBody, type)
                        Log.d("CompanyJobDetail", "Parsed top-level keys=${top.keys}")

                        val success = top["success"] as? Boolean ?: false
                        if (success) {
                            val data = top["data"] as? Map<*, *>

                            // populate UI
                            val tipe = data?.get("tipe") as? String
                            val lokasi = data?.get("lokasi_kerja") as? String ?: data?.get("lokasi") as? String
                            val gaji = data?.get("gaji") as? String
                            findViewById<TextView>(R.id.tvJobMeta).text = getString(R.string.format_job_meta, tipe ?: "-", lokasi ?: "-", gaji ?: "-")
                            findViewById<TextView>(R.id.tvDescription).text = (data?.get("deskripsi") as? String) ?: getString(R.string.no_description)

                            findViewById<TextView>(R.id.tvField).text = getString(R.string.format_field, (data?.get("bidang") as? String) ?: getString(R.string.data_not_available))

                            // Skills: render as list items
                            val skillsRaw = (data?.get("skill_yang_dibutuhkan") as? String) ?: ""
                            val skillsContainer = findViewById<LinearLayout>(R.id.skillsContainer)
                            skillsContainer.removeAllViews()
                            if (skillsRaw.isBlank()) {
                                val tv = TextView(this@CompanyJobDetailActivity)
                                tv.text = getString(R.string.data_not_available)
                                tv.setTextColor(ContextCompat.getColor(this@CompanyJobDetailActivity, R.color.hintColor))
                                skillsContainer.addView(tv)
                            } else {
                                // Assume skills separated by comma or newline
                                val skills = skillsRaw.split(Regex("[,\n|;]+"))
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                for (s in skills) {
                                    val tv = TextView(this@CompanyJobDetailActivity)
                                    tv.text = "• " + s
                                    tv.setTextColor(ContextCompat.getColor(this@CompanyJobDetailActivity, R.color.black))
                                    tv.textSize = 14f
                                    val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                                    lp.setMargins(0, 6, 0, 0)
                                    tv.layoutParams = lp
                                    skillsContainer.addView(tv)
                                }
                            }

                            findViewById<TextView>(R.id.tvSchedule).text = getString(R.string.format_schedule, (data?.get("jadwal_kerja") as? String) ?: getString(R.string.data_not_available))

                            // Work hours (jam kerja)
                            findViewById<TextView>(R.id.tvWorkHours).text = (data?.get("jam_kerja") as? String) ?: getString(R.string.data_not_available)

                            val jumlahAny = data?.get("jumlah_lowongan")
                            val jumlah = when (jumlahAny) {
                                is Double -> jumlahAny.toInt()
                                is Int -> jumlahAny
                                else -> 0
                            }
                            findViewById<TextView>(R.id.tvPositions).text = getString(R.string.format_positions, jumlah)

                            Log.d("CompanyJobDetail", "Populated UI for job id=$jobId title=${findViewById<TextView>(R.id.tvJobTitle).text}")

                        } else {
                            Log.e("CompanyJobDetail", "API returned success=false, message=${top["message"]}")
                            Toast.makeText(this@CompanyJobDetailActivity, "Gagal mengambil data pekerjaan", Toast.LENGTH_SHORT).show()
                        }

                    } catch (jex: JsonSyntaxException) {
                        Log.e("CompanyJobDetail", "JSON parse error: ${jex.message} rawBody=${rawBody.take(2000)}")
                        Toast.makeText(this@CompanyJobDetailActivity, "Gagal memproses data server", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Log.e("CompanyJobDetail", "Unexpected parsing error: ${e.message}")
                        Toast.makeText(this@CompanyJobDetailActivity, "Kesalahan memproses data", Toast.LENGTH_SHORT).show()
                    }

                } else {
                    Log.e("CompanyJobDetail", "Failed to load job detail: code=${resp.code()} body=${rawBody}")
                    Toast.makeText(this@CompanyJobDetailActivity, "Gagal mengambil data pekerjaan (HTTP ${resp.code()})", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                Log.e("CompanyJobDetail", "Exception while fetching job detail: ${e.message}")
                e.printStackTrace()
                Toast.makeText(this@CompanyJobDetailActivity, "Kesalahan jaringan", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
