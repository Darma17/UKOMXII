package com.example.gawean.user

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.example.gawean.data.model.ApplyJobRequest
import com.example.gawean.data.model.FavoriteToggleRequest
import com.example.gawean.databinding.DialogApplyLimitBinding
import com.example.gawean.databinding.ItemJobBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class JobAdapter(
    private val jobs: MutableList<Job>,
    private val onFavoriteClick: ((Job, Int) -> Unit)? = null,
    private val appliedCount: Int = 0, // number of active applications user currently has
    private val onApplySuccess: ((Job) -> Unit)? = null
) : RecyclerView.Adapter<JobAdapter.JobViewHolder>() {

    inner class JobViewHolder(val binding: ItemJobBinding)
        : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JobViewHolder {
        val binding = ItemJobBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return JobViewHolder(binding)
    }

    override fun onBindViewHolder(holder: JobViewHolder, position: Int) {
        val job = jobs[position]
        with(holder.binding) {
            // Set job title
            tvJobTitle.text = job.jobTitle

            // Set company name
            tvCompany.text = job.companyName

            // Set type and location
            tvType.text = if (job.jobType.equals("Onsite", ignoreCase = true) && job.location.isNotEmpty()) {
                "${job.jobType} (${job.location})"
            } else if (job.location.isNotEmpty()) {
                "${job.jobType} - ${job.location}"
            } else {
                job.jobType
            }

            // Set salary - format: "Rp xxx/Bulan" or "Gaji tidak ditampilkan"
            if (job.salary.isNullOrEmpty()) {
                tvSalary.text = root.context.getString(R.string.salary_not_displayed)
                tvSalary.setTextColor(root.context.getColor(R.color.hintColor))
            } else {
                tvSalary.text = "${job.salary}/Bulan"
                tvSalary.setTextColor(root.context.getColor(R.color.textPrimary))
            }

            // Load company image
            loadCompanyImage(job)

            // Set save button state based on current isSaved value
            updateFavoriteIcon(btnSave, job.isSaved)

            // Save button click - use callback if provided, else toggle via API
            btnSave.setOnClickListener {
                if (onFavoriteClick != null) {
                    // Use custom callback (e.g., from MyJobFragment)
                    onFavoriteClick.invoke(job, position)
                } else {
                    // Default: toggle favorite via API
                    toggleFavorite(root.context, job, position, btnSave)
                }
            }

            // Set apply button state based on isApplied and appliedCount
            updateApplyButton(btnApply, job.isApplied, root.context, appliedCount)

            // Apply button click
            btnApply.setOnClickListener {
                // If already applied, ignore
                if (job.isApplied) return@setOnClickListener

                // If user has reached apply limit, show dialog and prevent applying
                if (appliedCount >= 3) {
                    showApplyLimitDialog(root.context)
                    return@setOnClickListener
                }

                // Proceed to apply
                applyJob(root.context, job, position, btnApply)
            }

            // Card click - open JobDetailActivity
            root.setOnClickListener {
                val context = root.context
                val intent = Intent(context, JobDetailActivity::class.java).apply {
                    putExtra(JobDetailActivity.EXTRA_JOB_ID, job.id)
                    putExtra(JobDetailActivity.EXTRA_IS_SAVED, job.isSaved)
                }
                context.startActivity(intent)
            }
        }
    }

    /**
     * Toggle favorite status via API
     * POST /api/user/favorites/toggle
     * Response: { success: true, data: { is_favorited: true/false } }
     */
    private fun toggleFavorite(context: Context, job: Job, position: Int, button: ImageButton) {
        val sessionManager = SessionManager(context)
        val authHeader = sessionManager.getAuthHeader()

        // Disable button temporarily to prevent double click
        button.isEnabled = false

        CoroutineScope(Dispatchers.Main).launch {
            try {
                val request = FavoriteToggleRequest(jobId = job.id)
                Log.d("JobAdapter", "Toggle favorite for job_id: ${job.id}")

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.toggleFavorite(authHeader, request)
                }

                Log.d("JobAdapter", "Response code: ${response.code()}")

                if (response.isSuccessful) {
                    val body = response.body()
                    Log.d("JobAdapter", "Response body: $body")

                    if (body?.success == true) {
                        // Ambil status is_favorited dari response
                        val isFavorited = body.data?.isFavorited ?: !job.isSaved

                        // Update local state
                        job.isSaved = isFavorited

                        // Update icon
                        updateFavoriteIcon(button, isFavorited)

                        // Show feedback dari API atau default message
                        val message = body.message ?: if (isFavorited) {
                            "Lowongan berhasil ditambahkan ke favorit"
                        } else {
                            "Lowongan berhasil dihapus dari favorit"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    } else {
                        // success = false
                        val errorMsg = body?.message ?: "Gagal mengubah status favorit"
                        Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                    }
                } else {
                    // HTTP error
                    val errorBody = response.errorBody()?.string()
                    Log.e("JobAdapter", "HTTP Error ${response.code()}: $errorBody")
                    Toast.makeText(context, "Error: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("JobAdapter", "Exception: ${e.message}", e)
                Toast.makeText(context, "Terjadi kesalahan jaringan", Toast.LENGTH_SHORT).show()
            } finally {
                // Re-enable button
                button.isEnabled = true
            }
        }
    }

    /**
     * Update favorite icon based on state
     * @param button ImageButton to update
     * @param isFavorited true = filled icon, false = border icon
     */
    private fun updateFavoriteIcon(button: ImageButton, isFavorited: Boolean) {
        button.setImageResource(
            if (isFavorited) R.drawable.ic_saved else R.drawable.ic_save
        )
    }

    /**
     * Apply for job via API
     * POST /api/user/applied
     */
    private fun applyJob(context: Context, job: Job, position: Int, button: Button) {
        val sessionManager = SessionManager(context)
        val authHeader = sessionManager.getAuthHeader()

        // Disable button temporarily
        button.isEnabled = false
        button.text = context.getString(R.string.applying)

        CoroutineScope(Dispatchers.Main).launch {
            try {
                val request = ApplyJobRequest(jobId = job.id)
                Log.d("JobAdapter", "Applying for job_id: ${job.id}")

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.applyJob(authHeader, request)
                }

                Log.d("JobAdapter", "Apply response code: ${response.code()}")

                if (response.isSuccessful && response.body()?.success == true) {
                    // Success
                    job.isApplied = true
                    updateApplyButton(button, true, context, appliedCount + 1)
                    Toast.makeText(context, context.getString(R.string.apply_success), Toast.LENGTH_SHORT).show()

                    // Notify fragment/activity to refresh data if callback provided
                    onApplySuccess?.invoke(job)
                } else {
                    val errorCode = response.code()
                    val errorBody = response.errorBody()?.string()
                    val errorMessage = response.body()?.message ?: ""
                    when (errorCode) {
                        422 -> {
                            // Cek apakah errorBody mengandung field 'missing'
                            val missingDocs = parseMissingDocuments(errorBody)
                            if (missingDocs.isNotEmpty()) {
                                showMissingDocumentsDialog(context, missingDocs)
                            } else {
                                showApplyLimitDialog(context)
                            }
                            button.text = context.getString(R.string.apply_now)
                            button.isEnabled = true
                        }
                        409 -> {
                            // Already applied
                            job.isApplied = true
                            updateApplyButton(button, true, context, appliedCount + 1)
                            Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                        }
                        else -> {
                            button.text = context.getString(R.string.apply_now)
                            button.isEnabled = true
                            Toast.makeText(
                                context,
                                errorMessage.ifEmpty { context.getString(R.string.apply_failed) },
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("JobAdapter", "Apply exception: ${e.message}", e)
                button.text = context.getString(R.string.apply_now)
                button.isEnabled = true
                Toast.makeText(context, context.getString(R.string.apply_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun parseMissingDocuments(errorBody: String?): List<String> {
        // Parsing JSON errorBody untuk ambil field 'missing' jika ada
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

    private fun showMissingDocumentsDialog(context: Context, missing: List<String>) {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_missing_documents, null)
        dialog.setContentView(view)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        dialog.setCancelable(true)

        val tvMissingList = view.findViewById<android.widget.TextView>(R.id.tvMissingList)
        val btnLengkapi = view.findViewById<Button>(R.id.btnLengkapi)
        val btnBatal = view.findViewById<Button>(R.id.btnBatal)

        tvMissingList.text = missing.joinToString(separator = "\n") { "- $it" }

        btnLengkapi.setOnClickListener {
            dialog.dismiss()
            // Navigasi ke halaman profil atau upload dokumen
            if (context is UserMainActivity) {
                context.navigateToProfile()
            } else {
                Toast.makeText(context, "Navigasi ke halaman lengkapi dokumen", Toast.LENGTH_SHORT).show()
            }
        }
        btnBatal.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    /**
     * Update apply button state
     */
    private fun updateApplyButton(button: Button, isApplied: Boolean, context: Context, appliedCountParam: Int) {
        // If already applied -> show already applied
        if (isApplied) {
            button.text = context.getString(R.string.already_applied)
            button.isEnabled = false
            button.setBackgroundColor(ContextCompat.getColor(context, R.color.hintColor))
            return
        }

        // If reached apply limit -> disable
        if (appliedCountParam >= 3) {
            button.text = "Batas melamar tercapai"
            button.isEnabled = false
            button.setBackgroundColor(ContextCompat.getColor(context, R.color.hintColor))
            return
        }

        // Normal state
        button.text = context.getString(R.string.apply_now)
        button.isEnabled = true
        button.setBackgroundColor(ContextCompat.getColor(context, R.color.green_600))
    }

    /**
     * Show dialog when user has reached apply limit (3 jobs)
     */
    private fun showApplyLimitDialog(context: Context) {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val dialogBinding = DialogApplyLimitBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(dialogBinding.root)

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        dialog.setCancelable(true)

        dialogBinding.btnOk.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    /**
     * Load company image with priority:
     * 1. URL from API (if not null)
     * 2. Drawable resource (if set)
     * 3. Default dummy image
     */
    private fun ItemJobBinding.loadCompanyImage(job: Job) {
        when {
            // Priority 1: Load from API URL
            !job.companyImageUrl.isNullOrEmpty() -> {
                val baseUrl = ApiClient.BASE_URL.removeSuffix("/")
                val fullUrl = if (job.companyImageUrl.startsWith("http")) {
                    job.companyImageUrl
                } else {
                    "$baseUrl/storage/${job.companyImageUrl}"
                }

                imgCompany.load(fullUrl) {
                    placeholder(R.drawable.dummyimage)
                    error(R.drawable.dummyimage)
                    crossfade(true)
                }
            }
            // Priority 2: Use drawable resource if set
            job.companyImageRes != null -> {
                imgCompany.setImageResource(job.companyImageRes)
            }
            // Priority 3: Use default dummy image
            else -> {
                imgCompany.setImageResource(R.drawable.dummyimage)
            }
        }
    }

    override fun getItemCount(): Int = jobs.size

    /**
     * Update favorite state for a specific job position
     */
    fun updateFavoriteState(position: Int, isSaved: Boolean) {
        if (position in jobs.indices) {
            jobs[position].isSaved = isSaved
            notifyItemChanged(position)
        }
    }

    /**
     * Update applied state for a specific job position
     */
    fun updateAppliedState(position: Int, isApplied: Boolean) {
        if (position in jobs.indices) {
            jobs[position].isApplied = isApplied
            notifyItemChanged(position)
        }
    }

    /**
     * Update data list dan refresh RecyclerView
     */
    fun updateData(newJobs: List<Job>) {
        jobs.clear()
        jobs.addAll(newJobs)
        notifyDataSetChanged()
    }
}