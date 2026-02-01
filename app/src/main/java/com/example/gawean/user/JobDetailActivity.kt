package com.example.gawean.user

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.Log
import android.view.Window
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import coil.load
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.example.gawean.data.model.ApplyJobRequest
import com.example.gawean.data.model.FavoriteToggleRequest
import com.example.gawean.data.model.JobDetailData
import com.example.gawean.databinding.ActivityJobDetailBinding
import com.example.gawean.databinding.DialogApplyLimitBinding
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class JobDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityJobDetailBinding
    private lateinit var sessionManager: SessionManager

    private var jobId: Int = -1
    private var jobDetail: JobDetailData? = null
    private var isFavorited: Boolean = false
    private var isTogglingFavorite: Boolean = false
    private var isApplied: Boolean = false
    private var isApplying: Boolean = false

    // Tab fragments
    private var descriptionFragment: JobDescriptionFragment? = null
    private var companyFragment: CompanyInfoFragment? = null

    companion object {
        const val EXTRA_JOB_ID = "extra_job_id"
        const val EXTRA_IS_SAVED = "ic_saved"
        private const val TAG = "JobDetailActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        binding = ActivityJobDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        // Get job ID from intent
        jobId = intent.getIntExtra(EXTRA_JOB_ID, -1)
        isFavorited = intent.getBooleanExtra(EXTRA_IS_SAVED, false)

        if (jobId == -1) {
            Toast.makeText(this, "Job tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupViews()
        setupTabLayout()
        loadJobDetail()
        checkFavoriteStatus()
        checkAppliedStatus()
    }

    private fun setupViews() {
        // Back button
        binding.btnBack.setOnClickListener {
            finish()
        }

        // Favorite button
        updateFavoriteIcon()
        binding.btnFavorite.setOnClickListener {
            toggleFavorite()
        }

        // Apply button
        binding.btnApply.setOnClickListener {
            if (!isApplied && !isApplying) {
                applyJob()
            }
        }
    }

    private fun setupTabLayout() {
        // Initialize fragments
        descriptionFragment = JobDescriptionFragment.newInstance(null)
        companyFragment = CompanyInfoFragment.newInstance(null)

        // Setup ViewPager adapter
        val pagerAdapter = JobDetailPagerAdapter(this)
        binding.viewPager.adapter = pagerAdapter

        // Connect TabLayout with ViewPager
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> getString(R.string.tab_description)
                1 -> getString(R.string.tab_company)
                else -> ""
            }
        }.attach()
    }

    private fun loadJobDetail() {
        lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getJobDetail(authHeader, jobId)
                }

                if (response.isSuccessful && response.body()?.success == true) {
                    jobDetail = response.body()?.data
                    displayJobDetail()
                    updateFragments()
                } else {
                    Log.e(TAG, "Failed to load job detail: ${response.message()}")
                    Toast.makeText(
                        this@JobDetailActivity,
                        "Gagal memuat detail pekerjaan",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading job detail: ${e.message}")
                Toast.makeText(
                    this@JobDetailActivity,
                    "Terjadi kesalahan: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun displayJobDetail() {
        jobDetail?.let { job ->
            // Company Logo - using Coil
            if (!job.fotoPerusahaan.isNullOrBlank()) {
                binding.ivCompanyLogo.load(job.fotoPerusahaan) {
                    placeholder(R.drawable.dummyimage)
                    error(R.drawable.dummyimage)
                    crossfade(true)
                }
            } else {
                binding.ivCompanyLogo.setImageResource(R.drawable.dummyimage)
            }

            // Company Name
            binding.tvCompanyName.text = job.namaPerusahaan ?: "-"

            // Job Title
            binding.tvJobTitle.text = job.title

            // Job Type & Location
            val jobType = job.tipe ?: "-"
            val location = job.lokasi ?: "-"
            binding.tvJobTypeLocation.text = getString(R.string.job_type_location, jobType, location)

            // Salary
            val salary = job.gaji
            if (!salary.isNullOrBlank()) {
                binding.tvSalary.text = getString(R.string.salary_format, salary)
            } else {
                binding.tvSalary.text = getString(R.string.salary_not_displayed)
            }
        }
    }

    private fun updateFragments() {
        descriptionFragment?.updateJobDetail(jobDetail)
        companyFragment?.updateCompanyData(jobDetail?.perusahaan)
    }

    private fun checkFavoriteStatus() {
        lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.checkFavorite(authHeader, jobId)
                }

                if (response.isSuccessful && response.body()?.success == true) {
                    isFavorited = response.body()?.data?.isFavorited ?: false
                    updateFavoriteIcon()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error checking favorite status: ${e.message}")
            }
        }
    }

    private fun toggleFavorite() {
        if (isTogglingFavorite) return
        isTogglingFavorite = true

        lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()
                val request = FavoriteToggleRequest(jobId)

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.toggleFavorite(authHeader, request)
                }

                if (response.isSuccessful && response.body()?.success == true) {
                    isFavorited = response.body()?.data?.isFavorited ?: !isFavorited
                    updateFavoriteIcon()

                    val message = if (isFavorited) {
                        "Ditambahkan ke favorit"
                    } else {
                        "Dihapus dari favorit"
                    }
                    Toast.makeText(this@JobDetailActivity, message, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(
                        this@JobDetailActivity,
                        "Gagal mengubah status favorit",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error toggling favorite: ${e.message}")
                Toast.makeText(
                    this@JobDetailActivity,
                    "Terjadi kesalahan",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                isTogglingFavorite = false
            }
        }
    }

    private fun updateFavoriteIcon() {
        val iconRes = if (isFavorited) {
            R.drawable.ic_saved
        } else {
            R.drawable.ic_save
        }
        binding.btnFavorite.setImageResource(iconRes)
    }

    /**
     * Check if job is already applied
     */
    private fun checkAppliedStatus() {
        lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.checkApplied(authHeader, jobId)
                }

                if (response.isSuccessful && response.body()?.success == true) {
                    isApplied = response.body()?.data?.isApplied ?: false
                    updateApplyButton()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error checking applied status: ${e.message}")
            }
        }
    }

    /**
     * Apply for job
     */
    private fun applyJob() {
        if (isApplying) return
        isApplying = true

        // Update button to loading state
        binding.btnApply.text = getString(R.string.applying)
        binding.btnApply.isEnabled = false

        lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()
                val request = ApplyJobRequest(jobId)

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.applyJob(authHeader, request)
                }

                if (response.isSuccessful && response.body()?.success == true) {
                    isApplied = true
                    updateApplyButton()
                    Toast.makeText(
                        this@JobDetailActivity,
                        getString(R.string.apply_success),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val errorCode = response.code()
                    val errorBody = response.errorBody()?.string()
                    val errorMessage = response.body()?.message ?: ""
                    when (errorCode) {
                        422 -> {
                            // Try to parse missing documents from errorBody
                            val missing = parseMissingDocuments(errorBody)
                            if (missing.isNotEmpty()) {
                                showMissingDocumentsDialog(missing)
                            } else {
                                showApplyLimitDialog()
                            }
                        }
                        409 -> {
                            isApplied = true
                            updateApplyButton()
                            Toast.makeText(
                                this@JobDetailActivity,
                                errorMessage,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        else -> {
                            // Reset button
                            binding.btnApply.text = getString(R.string.apply_now)
                            binding.btnApply.isEnabled = true
                            Toast.makeText(
                                this@JobDetailActivity,
                                errorMessage.ifEmpty { getString(R.string.apply_failed) },
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error applying job: ${e.message}")
                binding.btnApply.text = getString(R.string.apply_now)
                binding.btnApply.isEnabled = true
                Toast.makeText(
                    this@JobDetailActivity,
                    getString(R.string.apply_failed),
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                isApplying = false
            }
        }
    }

    /**
     * Update apply button state based on isApplied
     */
    private fun updateApplyButton() {
        if (isApplied) {
            binding.btnApply.text = getString(R.string.already_applied)
            binding.btnApply.isEnabled = false
            binding.btnApply.setBackgroundColor(ContextCompat.getColor(this, R.color.hintColor))
        } else {
            binding.btnApply.text = getString(R.string.apply_now)
            binding.btnApply.isEnabled = true
        }
    }

    /**
     * Show dialog when user has reached apply limit (3 jobs)
     */
    private fun showApplyLimitDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val dialogBinding = DialogApplyLimitBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        dialog.setCancelable(true)

        dialogBinding.btnOk.setOnClickListener {
            dialog.dismiss()
        }

        // Reset apply button
        binding.btnApply.text = getString(R.string.apply_now)
        binding.btnApply.isEnabled = true

        dialog.show()
    }

    /**
     * Show dialog when user missing required documents
     */
    private fun showMissingDocumentsDialog(missing: List<String>) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val view = layoutInflater.inflate(R.layout.dialog_missing_documents, null)
        dialog.setContentView(view)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        dialog.setCancelable(true)

        val tvMissingList = view.findViewById<android.widget.TextView>(R.id.tvMissingList)
        val btnLengkapi = view.findViewById<android.widget.Button>(R.id.btnLengkapi)
        val btnBatal = view.findViewById<android.widget.Button>(R.id.btnBatal)

        tvMissingList.text = missing.joinToString(separator = "\n") { "- $it" }

        btnLengkapi.setOnClickListener {
            dialog.dismiss()
            // Reset tombol apply setelah dialog ditutup
            binding.btnApply.text = getString(R.string.apply_now)
            binding.btnApply.isEnabled = true
            // Navigasi ke halaman lengkapi dokumen
            Toast.makeText(this, "Navigasi ke halaman lengkapi dokumen", Toast.LENGTH_SHORT).show()
        }
        btnBatal.setOnClickListener {
            dialog.dismiss()
            // Reset tombol apply setelah dialog ditutup
            binding.btnApply.text = getString(R.string.apply_now)
            binding.btnApply.isEnabled = true
        }
        dialog.show()
    }

    /**
     * ViewPager adapter for job detail tabs
     */
    private inner class JobDetailPagerAdapter(activity: AppCompatActivity) :
        FragmentStateAdapter(activity) {

        override fun getItemCount(): Int = 2

        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> descriptionFragment ?: JobDescriptionFragment.newInstance(jobDetail)
                1 -> companyFragment ?: CompanyInfoFragment.newInstance(jobDetail?.perusahaan)
                else -> throw IllegalArgumentException("Invalid position: $position")
            }
        }
    }

    // Helper to parse missing documents from errorBody JSON
    private fun parseMissingDocuments(errorBody: String?): List<String> {
        if (errorBody.isNullOrEmpty()) return emptyList()
        return try {
            val json = org.json.JSONObject(errorBody)
            if (json.has("missing")) {
                val arr = json.getJSONArray("missing")
                List(arr.length()) { arr.getString(it) }
            } else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}