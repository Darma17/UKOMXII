package com.example.gawean.company

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.example.gawean.data.model.JobApplicant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CompanyApplicantsFragment : Fragment() {
    private lateinit var sessionManager: SessionManager
    private lateinit var recyclerViewApplicants: RecyclerView
    private lateinit var adapter: CompanyApplicantsAdapter
    private var jobId: Int = 0
    private var jobTitle: String = ""

    private val TAG = "CompanyApplicants"

    companion object {
        private const val ARG_JOB_ID = "job_id"
        private const val ARG_JOB_TITLE = "job_title"

        fun newInstance(jobId: Int, jobTitle: String): CompanyApplicantsFragment {
            val fragment = CompanyApplicantsFragment()
            val args = Bundle()
            args.putInt(ARG_JOB_ID, jobId)
            args.putString(ARG_JOB_TITLE, jobTitle)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            jobId = it.getInt(ARG_JOB_ID)
            jobTitle = it.getString(ARG_JOB_TITLE, "")
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_company_applicants, container, false)
        sessionManager = SessionManager(requireContext())

        // Find views
        val btnBack = view.findViewById<ImageView>(R.id.btnBack)
        val tvJobTitle = view.findViewById<TextView>(R.id.tvJobTitle)
        recyclerViewApplicants = view.findViewById(R.id.recyclerViewApplicants)

        // Set job title
        tvJobTitle.text = jobTitle

        // Back button
        btnBack.setOnClickListener {
            requireActivity().supportFragmentManager.popBackStack()
        }

        // Setup RecyclerView with GridLayoutManager (2 columns)
        recyclerViewApplicants.layoutManager = GridLayoutManager(requireContext(), 2)
        adapter = CompanyApplicantsAdapter(
            applicants = emptyList(),
            onItemClick = { applicant ->
                Log.d("CompanyApplicantsFragment", "OPEN DETAIL id=${applicant.id}")

                // Start activity instead of fragment (use fully-qualified class to avoid resolution issues)
                try {
                    val intent = Intent(requireContext(), CompanyApplicantDetailActivity::class.java)
                    intent.putExtra("job_id", jobId)
                    intent.putExtra("applicant_id", applicant.id)

                    // Check activity exists to avoid ActivityNotFoundException
                    val resolved = intent.resolveActivity(requireContext().packageManager)
                    if (resolved == null) {
                        Log.e(TAG, "CompanyApplicantDetailActivity not found in manifest for intent=$intent")
                        Toast.makeText(requireContext(), "Detail activity tidak ditemukan", Toast.LENGTH_SHORT).show()
                    } else {
                        startActivity(intent)
                        Log.d(TAG, "Started CompanyApplicantDetailActivity for applicant=${applicant.id}")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start CompanyApplicantDetailActivity", e)
                    Toast.makeText(requireContext(), "Gagal membuka detail pelamar: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            },
            onProcess = { applicant ->
                // Show loading on button
                adapter.setProcessingLoading(applicant.id, true)
                // Call API to update status
                updateApplicantStatus(applicant)
            },
            onReject = { applicant ->
                // Show loading on reject button
                adapter.setRejectLoading(applicant.id, true)
                // Call API to reject applicant
                rejectApplicant(applicant)

            },
        )
        recyclerViewApplicants.adapter = adapter

        // Load applicants
        loadApplicants()

        return view
    }

    override fun onResume() {
        super.onResume()
        // Refresh list when returning from details/activity so UI matches server state
        Log.d(TAG, "onResume: refreshing applicants for job=$jobId")
        loadApplicants()
    }

    private fun loadApplicants() {
        lifecycleScope.launch {
            try {
                val token = sessionManager.getAuthHeader()
                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getJobApplicants(token, jobId)
                }

                if (response.isSuccessful && response.body()?.success == true) {
                    val applicants = response.body()?.data ?: emptyList()
                    // Filter out rejected applicants
                    val filteredApplicants = applicants.filter { it.status.lowercase() != "rejected" }
                    adapter.updateApplicants(filteredApplicants)
                } else {
                    val err = response.errorBody()?.string()
                    Log.e(TAG, "loadApplicants failed: code=${response.code()} err=$err")
                    Toast.makeText(requireContext(), "Gagal memuat data pelamar", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "loadApplicants exception", e)
                e.printStackTrace()
                Toast.makeText(requireContext(), "Terjadi kesalahan jaringan", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateApplicantStatus(applicant: JobApplicant) {
        lifecycleScope.launch {
            try {
                val token = sessionManager.getAuthHeader()

                // If current status is reviewed, we should collect interview details via modal first
                if (applicant.status.equals("reviewed", ignoreCase = true)) {
                    showInterviewDialog(applicant, token)
                    return@launch
                }

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.updateApplicantStatus(token, jobId, applicant.id)
                }

                if (response.isSuccessful) {
                    // Try to read body safely
                    val body = try { response.body() } catch (_: Exception) { null }

                    if (body != null && (body.success)) {
                        Toast.makeText(
                            requireContext(),
                            body.message ?: "Status diperbarui",
                            Toast.LENGTH_SHORT
                        ).show()

                        // reload to reflect server canonical state
                        loadApplicants()
                    } else if (response.code() in 200..299) {
                        // Some endpoints might return empty body but success -> treat as success
                        Toast.makeText(requireContext(), "Status diperbarui", Toast.LENGTH_SHORT).show()
                        loadApplicants()
                    } else {
                        val err = response.errorBody()?.string()
                        Log.e(TAG, "updateApplicantStatus failed: code=${response.code()} err=$err")
                        Toast.makeText(requireContext(), "Gagal update status", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val err = response.errorBody()?.string()
                    Log.e(TAG, "updateApplicantStatus not successful: code=${response.code()} err=$err")
                    Toast.makeText(requireContext(), "Gagal update status", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                Log.e(TAG, "updateApplicantStatus exception", e)
                e.printStackTrace()
                Toast.makeText(requireContext(), "Terjadi kesalahan jaringan", Toast.LENGTH_SHORT).show()
            } finally {
                // clear loading indicator whether success or not
                adapter.setProcessingLoading(applicant.id, false)
                // reload applicants to sync UI (server may have changed status)
                // use reload only if not already reloaded above; safe to call
                loadApplicants()
            }
        }
    }

    private fun showInterviewDialog(applicant: JobApplicant, token: String) {
        val builder = AlertDialog.Builder(requireContext())
        val inflater = layoutInflater
        val dialogView = inflater.inflate(R.layout.dialog_interview, null)

        val etDate = dialogView.findViewById<EditText>(R.id.etInterviewDate)
        val etTime = dialogView.findViewById<EditText>(R.id.etInterviewTime)
        val etLink = dialogView.findViewById<EditText>(R.id.etInterviewLink)
        val etMessage = dialogView.findViewById<EditText>(R.id.etInterviewMessage)
        val btnCancel = dialogView.findViewById<View>(R.id.btnCancelDialog)
        val btnSend = dialogView.findViewById<View>(R.id.btnSendInterview)

        builder.setView(dialogView)
        val dialog = builder.create()

        // center and set width to 90% of screen and white background (AlertDialog default is fine)
        dialog.setOnShowListener {
            val window = dialog.window
            window?.setLayout((resources.displayMetrics.widthPixels * 0.9).toInt(), WindowManager.LayoutParams.WRAP_CONTENT)
            window?.setGravity(Gravity.CENTER)
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
            // clear loading indicator
            adapter.setProcessingLoading(applicant.id, false)
        }

        btnSend.setOnClickListener {
            val date = etDate.text.toString().trim()
            val time = etTime.text.toString().trim()
            val link = etLink.text.toString().trim()
            val message = etMessage.text.toString().trim()

            // basic validation
            if (date.isEmpty() || time.isEmpty() || link.isEmpty()) {
                Toast.makeText(requireContext(), "Harap isi tanggal, waktu dan link interview", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // prepare body
            val body: Map<String, String> = mapOf(
                "interview_date" to date,
                "interview_time" to time,
                "interview_link" to link,
                "interview_message" to message
            )

            // call API with interview details
            lifecycleScope.launch {
                try {
                    val resp = withContext(Dispatchers.IO) {
                        ApiClient.apiService.updateApplicantStatusWithInterview(token, jobId, applicant.id, body)
                    }

                    // Log response metadata for debugging
                    Log.d(TAG, "updateApplicantStatusWithInterview response code=${resp.code()}")
                    try {
                        val headers = resp.headers()
                        Log.d(TAG, "updateApplicantStatusWithInterview headers=${headers}")
                    } catch (t: Throwable) {
                        Log.w(TAG, "Failed to read headers: $t")
                    }

                    // Read raw string safely
                    val rawBody: String? = try {
                        val rb = resp.errorBody()?.string() ?: resp.body()?.string()
                        rb
                    } catch (t: Throwable) {
                        Log.e(TAG, "Failed to read raw body", t)
                        null
                    }

                    if (resp.isSuccessful) {
                        // If server returned HTML (e.g., login page), log it and show message
                        if (!rawBody.isNullOrEmpty() && rawBody.trimStart().startsWith("<")) {
                            Log.e(TAG, "Server returned non-JSON response (HTML). Body starts with '<'. RawBody=${rawBody.take(500)}")
                            Toast.makeText(requireContext(), "Gagal mengirim data interview: server returned unexpected response", Toast.LENGTH_LONG).show()
                        } else {
                            // Try parse as JSON using Retrofit's converter was skipped; we can show success
                            Log.d(TAG, "updateApplicantStatusWithInterview rawBody=$rawBody")
                            Toast.makeText(requireContext(), "Interview dijadwalkan", Toast.LENGTH_SHORT).show()
                        }

                        dialog.dismiss()
                        loadApplicants()
                    } else {
                        Log.e(TAG, "updateApplicantStatusWithInterview failed: code=${resp.code()} rawBody=$rawBody")
                        Toast.makeText(requireContext(), "Gagal mengirim data interview", Toast.LENGTH_SHORT).show()
                    }

                } catch (e: Exception) {
                    Log.e(TAG, "updateApplicantStatusWithInterview exception", e)
                    Toast.makeText(requireContext(), "Terjadi kesalahan jaringan", Toast.LENGTH_SHORT).show()
                } finally {
                    adapter.setProcessingLoading(applicant.id, false)
                    loadApplicants()
                }
            }
        }

        dialog.show()
    }

    private fun rejectApplicant(applicant: JobApplicant) {
        lifecycleScope.launch {
            try {
                val token = sessionManager.getAuthHeader()
                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.rejectApplicant(token, jobId, applicant.id)
                }

                Log.d(TAG, "rejectApplicant response code=${response.code()}")
                val rawError = try { response.errorBody()?.string() } catch (_: Exception) { null }
                if (!rawError.isNullOrEmpty()) Log.d(TAG, "rejectApplicant raw errorBody=$rawError")

                if (response.isSuccessful) {
                    // Treat any 2xx as success. Use server message if available.
                    val body = try { response.body() } catch (_: Exception) { null }
                    val message = body?.message ?: "Pelamar berhasil ditolak"
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()

                    // reload to reflect canonical server state (this will remove rejected applicants)
                    loadApplicants()
                } else {
                    Log.e(TAG, "rejectApplicant not successful: code=${response.code()} err=$rawError")
                    Toast.makeText(requireContext(), "Gagal menolak pelamar", Toast.LENGTH_SHORT).show()
                    // reload to ensure UI matches server state (in case server changed it)
                    loadApplicants()
                }

            } catch (e: Exception) {
                Log.e(TAG, "rejectApplicant exception", e)
                e.printStackTrace()
                // reload to reflect server state (safe canonical refresh)
                loadApplicants()
                Toast.makeText(requireContext(), "Terjadi kesalahan jaringan", Toast.LENGTH_SHORT).show()
            } finally {
                // always clear reject loading flag
                adapter.setRejectLoading(applicant.id, false)
                // reload to ensure UI updated
                loadApplicants()
            }
        }
    }

}

