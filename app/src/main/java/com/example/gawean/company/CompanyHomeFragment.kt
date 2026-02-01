package com.example.gawean.company

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.example.gawean.data.model.CompanyProfileItem
import com.example.gawean.data.model.JobRequest
import com.example.gawean.data.model.JobStoreResponse
import coil.load
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CompanyHomeFragment : Fragment() {
    private lateinit var sessionManager: SessionManager
    private var tvPekerjaanCount: TextView? = null
    private var tvTotalApplicantsCount: TextView? = null
    private var imgProfile: ImageView? = null
    private lateinit var recyclerViewJobs: RecyclerView
    private lateinit var layoutEmptyState: View
    private lateinit var adapter: CompanyJobAdapter
    private var companyProfile: CompanyProfileItem? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_company_home, container, false)
        sessionManager = SessionManager(requireContext())

        // find views explicitly (avoid synthetic imports)
        tvPekerjaanCount = view.findViewById(R.id.tvPekerjaanCount)
        tvTotalApplicantsCount = view.findViewById(R.id.tvTotalApplicantsCount)
        imgProfile = view.findViewById(R.id.imgCompanyProfileHome)
        recyclerViewJobs = view.findViewById(R.id.recyclerViewJobs)
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState)

        // Setup button click listener
        val btnPostNewJob = view.findViewById<Button>(R.id.btnPostNewJob)
        btnPostNewJob.setOnClickListener {
            checkCompanyProfileAndPostJob()
        }

        // Setup RecyclerView
        recyclerViewJobs.layoutManager = LinearLayoutManager(requireContext())
        adapter = CompanyJobAdapter(
            jobs = emptyList(), // Start with empty list
            onViewDetails = { job ->
                // Open new Activity for job details
                Log.d("CompanyHomeFragment", "Opening detail for job id=${job.id}")
                val intent = Intent(requireContext(), CompanyJobDetailActivity::class.java)
                intent.putExtra("job_id", job.id)
                intent.putExtra("job_title", job.title)
                startActivity(intent)
            },
            onViewApplicants = { job ->
                // Navigate to applicants fragment
                Log.d("CompanyHomeFragment", "View applicants for job id=${job.id}")
                val fragment = CompanyApplicantsFragment.newInstance(job.id, job.title)
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(R.id.company_fragment_container, fragment)
                    .addToBackStack(null)
                    .commit()
            },
            onViewWorkers = { job ->
                // Open accepted applicants fragment (workers)
                Log.d("CompanyHomeFragment", "View workers for job id=${job.id}")
                val fragment = CompanyAcceptedApplicantsFragment.newInstance(job.id, job.title)
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(R.id.company_fragment_container, fragment)
                    .addToBackStack(null)
                    .commit()
            },
            onEditJob = { job ->
                Log.d("CompanyHomeFragment", "Edit job id=${job.id}")
                showEditJobDialog(job)
            },
            onDeleteJob = { job ->
                Log.d("CompanyHomeFragment", "Delete job id=${job.id} clicked")
                showDeleteConfirmation(job.id)
            }
        )
        recyclerViewJobs.adapter = adapter

        // load counts after view created
        view.post {
            loadCompanyStats()
        }

        return view
    }

    private fun showDeleteConfirmation(jobId: Int) {
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val view = layoutInflater.inflate(R.layout.dialog_confirm_delete, null)
        dialog.setContentView(view)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (resources.displayMetrics.widthPixels * 0.85).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setGravity(android.view.Gravity.CENTER)
        }

        val btnCancel = view.findViewById<Button>(R.id.btnCancelDelete)
        val btnConfirm = view.findViewById<Button>(R.id.btnConfirmDelete)
        val tvMessage = view.findViewById<TextView>(R.id.tvDeleteMessage)
        tvMessage.text = "Apakah Anda yakin ingin menghapus pekerjaan ini? Semua data terkait akan dihapus."

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnConfirm.setOnClickListener {
            dialog.dismiss()
            performDeleteJob(jobId)
        }

        dialog.show()
    }

    private fun performDeleteJob(jobId: Int) {
        lifecycleScope.launch {
            try {
                val token = sessionManager.getAuthHeader()
                Log.d("CompanyHomeFragment", "Calling DELETE /company/jobs/$jobId")
                val resp = withContext(Dispatchers.IO) { ApiClient.apiService.deleteCompanyJob(token, jobId) }
                Log.d("CompanyHomeFragment", "DELETE response: code=${resp.code()} body=${resp.errorBody()?.string()} success=${resp.isSuccessful}")

                if (resp.isSuccessful && resp.body()?.success == true) {
                    Toast.makeText(requireContext(), "Pekerjaan berhasil dihapus", Toast.LENGTH_SHORT).show()
                    // remove from adapter
                    adapter.removeJobById(jobId)
                } else {
                    val msg = resp.body()?.message ?: resp.errorBody()?.string() ?: "Gagal menghapus pekerjaan"
                    Log.e("CompanyHomeFragment", "Failed delete job: $msg")
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                Log.e("CompanyHomeFragment", "Exception deleting job: ${e.message}")
                Toast.makeText(requireContext(), "Terjadi kesalahan jaringan saat menghapus", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadCompanyStats() {
        lifecycleScope.launch {
            try {
                val token = sessionManager.getAuthHeader()

                // Load company profile for user data including photo
                val profileResp = withContext(Dispatchers.IO) { ApiClient.apiService.getCompanyProfile(token) }
                if (profileResp.isSuccessful && profileResp.body()?.success == true) {
                    val user = profileResp.body()?.data?.user
                    val companyProf = profileResp.body()?.data?.company_profile
                    companyProfile = companyProf // Simpan data company profile

                    user?.let {
                        // Load profile image
                        val baseUrl = ApiClient.BASE_URL.removeSuffix("/")
                        val photoUrl = it.foto_profile
                        val fullPhotoUrl = if (!photoUrl.isNullOrEmpty()) {
                            if (photoUrl.startsWith("http")) photoUrl else "$baseUrl/storage/$photoUrl"
                        } else null

                        if (!fullPhotoUrl.isNullOrEmpty()) {
                            imgProfile?.load(fullPhotoUrl) {
                                crossfade(true)
                                placeholder(R.drawable.ic_profile)
                                error(R.drawable.ic_profile)
                            }
                        } else {
                            imgProfile?.setImageResource(R.drawable.ic_profile)
                        }
                    }
                }

                // Load company jobs
                val jobsResp = withContext(Dispatchers.IO) { ApiClient.apiService.getCompanyJobs(token) }
                if (jobsResp.isSuccessful && jobsResp.body()?.success == true) {
                    val jobsData = jobsResp.body()?.data ?: emptyList()
                    val jobs = jobsData.map { item ->
                        CompanyJob(
                            id = item.id,
                            title = item.title,
                            type = item.tipe,
                            location = item.lokasi_kerja,
                            salary = item.gaji ?: "N/A",
                            lowongan = item.jumlah_lowongan,
                            applicantCount = item.total_applicants,
                            jadwalKerja = item.jadwal_kerja,
                            jamKerja = item.jam_kerja,
                            bidang = item.bidang,
                            skill = item.skill_yang_dibutuhkan,
                            deskripsi = item.deskripsi
                        )
                    }
                    adapter.updateJobs(jobs)
                    if (jobs.isEmpty()) {
                        recyclerViewJobs.visibility = View.GONE
                        layoutEmptyState.visibility = View.VISIBLE
                    } else {
                        recyclerViewJobs.visibility = View.VISIBLE
                        layoutEmptyState.visibility = View.GONE
                    }
                } else {
                    // On error, show empty state
                    recyclerViewJobs.visibility = View.GONE
                    layoutEmptyState.visibility = View.VISIBLE
                }

                // get job count
                val jobsCountResp = withContext(Dispatchers.IO) { ApiClient.apiService.getCompanyJobsCount(token) }
                if (jobsCountResp.isSuccessful && jobsCountResp.body()?.success == true) {
                    val totalJobs = jobsCountResp.body()?.data?.total_jobs ?: 0
                    tvPekerjaanCount?.text = totalJobs.toString()
                }

                // get applicants count
                val appsResp = withContext(Dispatchers.IO) { ApiClient.apiService.getCompanyJobApplicantsCount(token) }
                if (appsResp.isSuccessful && appsResp.body()?.success == true) {
                    val totalApplicants = appsResp.body()?.data?.total_applicants ?: 0
                    tvTotalApplicantsCount?.text = totalApplicants.toString()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                // On error, show empty state
                recyclerViewJobs.visibility = View.GONE
                layoutEmptyState.visibility = View.VISIBLE
            }
        }
    }

    private fun checkCompanyProfileAndPostJob() {
        val profile = companyProfile
        if (profile == null || profile.tahun_berdiri == null || profile.bidang_usaha.isNullOrEmpty()) {
            showIncompleteProfileDialog()
        } else {
            // Profile lengkap, show post job dialog
            showPostJobDialog()
        }
    }

    private fun showIncompleteProfileDialog() {
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val view = layoutInflater.inflate(R.layout.dialog_missing_documents, null)
        dialog.setContentView(view)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        dialog.setCancelable(true)

        val tvMissingList = view.findViewById<TextView>(R.id.tvMissingList)
        val btnLengkapi = view.findViewById<Button>(R.id.btnLengkapi)
        val btnBatal = view.findViewById<Button>(R.id.btnBatal)

        // Set message for incomplete profile
        tvMissingList.text = "Company profile belum lengkap. Silakan lengkapi profile perusahaan terlebih dahulu."

        btnLengkapi.setOnClickListener {
            dialog.dismiss()
            // Navigate to company profile fragment
            // Assuming CompanyMainActivity has navigation to profile
            (activity as? CompanyMainActivity)?.navigateToProfile()
        }
        btnBatal.setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun showPostJobDialog() {
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val view = layoutInflater.inflate(R.layout.dialog_post_job, null)
        dialog.setContentView(view)

        dialog.setCancelable(true)

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (resources.displayMetrics.widthPixels * 0.9).toInt(), // 90% layar
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setGravity(android.view.Gravity.CENTER)
        }

        // ==== View Binding Manual ====
        val etJobTitle = view.findViewById<EditText>(R.id.etJobTitle)
        val etLocation = view.findViewById<EditText>(R.id.etLocation)
        val etPositions = view.findViewById<EditText>(R.id.etPositions)
        val etField = view.findViewById<EditText>(R.id.etField)
        val etSkills = view.findViewById<EditText>(R.id.etSkills)
        val etSalary = view.findViewById<EditText>(R.id.etSalary)
        val etSchedule = view.findViewById<EditText>(R.id.etSchedule)
        val etHours = view.findViewById<EditText>(R.id.etHours)
        val etDescription = view.findViewById<EditText>(R.id.etDescription)
        val rgJobType = view.findViewById<RadioGroup>(R.id.rgJobType)
        val btnPost = view.findViewById<Button>(R.id.btnPost)
        val btnCancel = view.findViewById<Button>(R.id.btnCancel)

        // ==== Button POST ====
        btnPost.setOnClickListener {
            val title = etJobTitle.text.toString().trim()
            val location = etLocation.text.toString().trim()
            val positionsStr = etPositions.text.toString().trim()
            val field = etField.text.toString().trim()
            val skills = etSkills.text.toString().trim()
            val salary = etSalary.text.toString().trim()
            val schedule = etSchedule.text.toString().trim()
            val hours = etHours.text.toString().trim()
            val description = etDescription.text.toString().trim()
            val typeId = rgJobType.checkedRadioButtonId

            if (title.isEmpty() || location.isEmpty() || positionsStr.isEmpty()
                || field.isEmpty() || skills.isEmpty() || typeId == -1
            ) {
                Toast.makeText(requireContext(), "Lengkapi semua field wajib", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val positions = positionsStr.toIntOrNull()
            if (positions == null || positions <= 0) {
                Toast.makeText(requireContext(), "Jumlah posisi harus angka > 0", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val jobType = when (typeId) {
                R.id.rbOnsite -> "onsite"
                R.id.rbRemote -> "remote"
                else -> "onsite"
            }

            val jobRequest = JobRequest(
                title = title,
                lokasi_kerja = location,
                tipe = jobType,
                jumlah_lowongan = positions,
                bidang = field,
                skill_yang_dibutuhkan = skills,
                gaji = salary.ifEmpty { null },
                jadwal_kerja = schedule.ifEmpty { null },
                jam_kerja = hours.ifEmpty { null },
                deskripsi = description.ifEmpty { null }
            )

            lifecycleScope.launch {
                try {
                    val token = sessionManager.getAuthHeader()
                    val response = withContext(Dispatchers.IO) {
                        ApiClient.apiService.storeJob(token, jobRequest)
                    }

                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(requireContext(), "Lowongan berhasil diposting", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        loadCompanyStats()
                    } else {
                        Toast.makeText(requireContext(), "Gagal memposting lowongan", Toast.LENGTH_SHORT).show()
                    }

                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(requireContext(), "Terjadi kesalahan jaringan", Toast.LENGTH_SHORT).show()
                }
            }
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    // NEW: Edit dialog that pre-fills fields with available job data and PATCHes to update
    private fun showEditJobDialog(job: CompanyJob) {
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val view = layoutInflater.inflate(R.layout.dialog_post_job, null)
        dialog.setContentView(view)

        dialog.setCancelable(true)

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (resources.displayMetrics.widthPixels * 0.9).toInt(), // 90% layar
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setGravity(android.view.Gravity.CENTER)
        }

        // ==== View Binding Manual ====
        val etJobTitle = view.findViewById<EditText>(R.id.etJobTitle)
        val etLocation = view.findViewById<EditText>(R.id.etLocation)
        val etPositions = view.findViewById<EditText>(R.id.etPositions)
        val etField = view.findViewById<EditText>(R.id.etField)
        val etSkills = view.findViewById<EditText>(R.id.etSkills)
        val etSalary = view.findViewById<EditText>(R.id.etSalary)
        val etSchedule = view.findViewById<EditText>(R.id.etSchedule)
        val etHours = view.findViewById<EditText>(R.id.etHours)
        val etDescription = view.findViewById<EditText>(R.id.etDescription)
        val rgJobType = view.findViewById<RadioGroup>(R.id.rgJobType)
        val btnPost = view.findViewById<Button>(R.id.btnPost)
        val btnCancel = view.findViewById<Button>(R.id.btnCancel)

        // Prefill with available fields from CompanyJob
        etJobTitle.setText(job.title)
        etLocation.setText(job.location)
        etPositions.setText(job.lowongan.toString())
        etSchedule.setText(job.jadwalKerja)
        etHours.setText(job.jamKerja)
        etField.setText(job.bidang)
        etSkills.setText(job.skill)
        etDescription.setText(job.deskripsi)
        // Some fields are not present in CompanyJob model (field, skills, schedule, hours, description)
        // We'll leave them blank so the user can fill/edit them.
        etSalary.setText(job.salary)
        // Set radio checked based on type
        if (job.type.equals("onsite", ignoreCase = true)) {
            rgJobType.check(R.id.rbOnsite)
        } else if (job.type.equals("remote", ignoreCase = true)) {
            rgJobType.check(R.id.rbRemote)
        }

        // Change button text to Update
        // Use a literal fallback to avoid missing string resource during incremental builds
        btnPost.text = "Update Job"

        btnPost.setOnClickListener {
            val title = etJobTitle.text.toString().trim()
            val location = etLocation.text.toString().trim()
            val positionsStr = etPositions.text.toString().trim()
            val field = etField.text.toString().trim()
            val skills = etSkills.text.toString().trim()
            val salary = etSalary.text.toString().trim()
            val schedule = etSchedule.text.toString().trim()
            val hours = etHours.text.toString().trim()
            val description = etDescription.text.toString().trim()
            val typeId = rgJobType.checkedRadioButtonId

            if (title.isEmpty() || location.isEmpty() || positionsStr.isEmpty()
                || field.isEmpty() || skills.isEmpty() || typeId == -1
            ) {
                Toast.makeText(requireContext(), "Lengkapi semua field wajib", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val positions = positionsStr.toIntOrNull()
            if (positions == null || positions <= 0) {
                Toast.makeText(requireContext(), "Jumlah posisi harus angka > 0", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val jobType = when (typeId) {
                R.id.rbOnsite -> "onsite"
                R.id.rbRemote -> "remote"
                else -> "onsite"
            }

            val jobRequest = JobRequest(
                title = title,
                lokasi_kerja = location,
                tipe = jobType,
                jumlah_lowongan = positions,
                bidang = field,
                skill_yang_dibutuhkan = skills,
                gaji = salary.ifEmpty { null },
                jadwal_kerja = schedule.ifEmpty { null },
                jam_kerja = hours.ifEmpty { null },
                deskripsi = description.ifEmpty { null }
            )

            lifecycleScope.launch {
                try {
                    val token = sessionManager.getAuthHeader()
                    Log.d("CompanyHomeFragment", "Calling PATCH /company/jobs/${job.id} with payload: $jobRequest")
                    val response = withContext(Dispatchers.IO) {
                        ApiClient.apiService.updateCompanyJob(token, job.id, jobRequest)
                    }
                    Log.d("CompanyHomeFragment", "PATCH response: code=${response.code()} success=${response.isSuccessful} body=${response.body()?.toString()} error=${response.errorBody()?.string()}")

                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(requireContext(), "Pekerjaan berhasil diperbarui", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        loadCompanyStats()
                    } else {
                        val msg = response.body()?.message ?: response.errorBody()?.string() ?: "Gagal memperbarui pekerjaan"
                        Log.e("CompanyHomeFragment", "Failed update job: $msg")
                        Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
                    }

                } catch (e: Exception) {
                    e.printStackTrace()
                    Log.e("CompanyHomeFragment", "Exception updating job: ${e.message}")
                    Toast.makeText(requireContext(), "Terjadi kesalahan jaringan saat memperbarui", Toast.LENGTH_SHORT).show()
                }
            }
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

}
