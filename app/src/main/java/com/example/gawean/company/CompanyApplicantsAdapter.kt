package com.example.gawean.company

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.gawean.R
import com.example.gawean.data.model.JobApplicant
import coil.load

class CompanyApplicantsAdapter(
    applicants: List<JobApplicant>,
    private val onProcess: (JobApplicant) -> Unit,
    private val onReject: (JobApplicant) -> Unit,
    private val onItemClick: (JobApplicant) -> Unit = {}
) : RecyclerView.Adapter<CompanyApplicantsAdapter.ApplicantViewHolder>() {
    private var currentApplicants = applicants.toMutableList()

    // Track loading state per applicant id
    private val loadingProcess = mutableSetOf<Int>()
    private val loadingReject = mutableSetOf<Int>()

    fun updateApplicants(newApplicants: List<JobApplicant>) {
        currentApplicants.clear()
        currentApplicants.addAll(newApplicants)
        notifyDataSetChanged()
    }

    // Allow fragment to mark loading states
    fun setProcessingLoading(applicantId: Int, loading: Boolean) {
        if (loading) loadingProcess.add(applicantId) else loadingProcess.remove(applicantId)
        val idx = currentApplicants.indexOfFirst { it.id == applicantId }
        if (idx != -1) notifyItemChanged(idx)
    }

    fun setRejectLoading(applicantId: Int, loading: Boolean) {
        if (loading) loadingReject.add(applicantId) else loadingReject.remove(applicantId)
        val idx = currentApplicants.indexOfFirst { it.id == applicantId }
        if (idx != -1) notifyItemChanged(idx)
    }

    // Return Pair(index, removedApplicant) so caller can re-insert if needed
    fun removeApplicantById(applicantId: Int): Pair<Int, JobApplicant?> {
        currentApplicants.forEach {
            Log.d("APPLICANT_ID", "Adapter has id=${it.id}")
        }
        Log.d("APPLICANT_ID", "Trying to remove id=$applicantId")

        val index = currentApplicants.indexOfFirst { it.id == applicantId }
        Log.d("APPLICANT_ID", "Found index=$index")

        return if (index != -1) {
            val removed = currentApplicants.removeAt(index)
            notifyItemRemoved(index)
            Pair(index, removed)
        } else {
            Pair(-1, null)
        }
    }

    // Re-insert applicant at index (or at end if index is out of range)
    fun addApplicantAt(index: Int, applicant: JobApplicant) {
        val insertIndex = when {
            index < 0 -> currentApplicants.size
            index > currentApplicants.size -> currentApplicants.size
            else -> index
        }
        currentApplicants.add(insertIndex, applicant)
        notifyItemInserted(insertIndex)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ApplicantViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_company_applicant, parent, false)
        return ApplicantViewHolder(view)
    }

    override fun onBindViewHolder(holder: ApplicantViewHolder, position: Int) {
        holder.bind(currentApplicants[position])
    }

    override fun getItemCount(): Int = currentApplicants.size

    inner class ApplicantViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bind(applicant: JobApplicant) {
            // Profile image
            val imgProfile = itemView.findViewById<ImageView>(R.id.imgApplicantProfile)
            val baseUrl = "http://192.168.30.101:8000/storage/" // Adjust if needed
            val photoUrl = applicant.foto_profile
            val fullPhotoUrl = if (!photoUrl.isNullOrEmpty()) {
                if (photoUrl.startsWith("http")) photoUrl else "$baseUrl$photoUrl"
            } else null

            if (!fullPhotoUrl.isNullOrEmpty()) {
                imgProfile.load(fullPhotoUrl) {
                    crossfade(true)
                    placeholder(R.drawable.ic_profile)
                    error(R.drawable.ic_profile)
                }
            } else {
                imgProfile.setImageResource(R.drawable.ic_profile)
            }

            // Info
            itemView.findViewById<TextView>(R.id.tvApplicantName).text = applicant.nama
            itemView.findViewById<TextView>(R.id.tvApplicantEmail).text = applicant.email
            itemView.findViewById<TextView>(R.id.tvApplicantPhone).text = applicant.nomor_telepon ?: "N/A"
            // Bind address (alamat) below phone. If null/empty show placeholder text.
            val addressText = if (!applicant.alamat.isNullOrEmpty()) applicant.alamat else "Alamat belum tersedia"
            itemView.findViewById<TextView>(R.id.tvApplicantAddress).text = addressText
            itemView.findViewById<TextView>(R.id.tvApplicantStatus).text = "Status: ${applicant.status}"

            // Buttons
            val cardApplicant = itemView.findViewById<View>(R.id.cardApplicant)
            val btnProcess = itemView.findViewById<Button>(R.id.btnProcess)
            val btnReject = itemView.findViewById<Button>(R.id.btnReject)
            val pbProcess = itemView.findViewById<ProgressBar>(R.id.pbProcess)
            val pbReject = itemView.findViewById<ProgressBar>(R.id.pbReject)

            // --- Updated: show/hide buttons based on status, and change text for interview -> Accepted ---
            val statusLower = applicant.status?.lowercase() ?: ""

            when (statusLower) {
                "pending" -> {
                    btnProcess.visibility = View.VISIBLE
                    btnReject.visibility = View.VISIBLE
                    btnProcess.text = "Process"
                    btnProcess.isEnabled = true
                    btnProcess.alpha = 1f
                    btnReject.isEnabled = true
                    btnReject.alpha = 1f
                }
                "reviewed" -> {
                    btnProcess.visibility = View.VISIBLE
                    btnReject.visibility = View.VISIBLE
                    btnProcess.text = "Interview"
                    btnProcess.isEnabled = true
                    btnProcess.alpha = 1f
                    btnReject.isEnabled = true
                    btnReject.alpha = 1f
                }
                "interview" -> {
                    // Show a single action button that performs final acceptance
                    btnProcess.visibility = View.VISIBLE
                    btnReject.visibility = View.VISIBLE
                    btnProcess.text = "Accepted"
                    btnProcess.isEnabled = true
                    btnProcess.alpha = 1f
                    // allow reject still, unless you want to disallow after interview
                    btnReject.isEnabled = true
                    btnReject.alpha = 1f
                }
                "confirm_accepted", "accepted" -> {
                    // Final accepted state: hide both action buttons
                    btnProcess.visibility = View.GONE
                    btnReject.visibility = View.GONE
                }
                "rejected" -> {
                    // If already rejected, disable process and reject
                    btnProcess.visibility = View.GONE
                    btnReject.visibility = View.GONE
                }
                else -> {
                    btnProcess.visibility = View.GONE
                    btnReject.visibility = View.GONE
                }
            }

            // Show loading indicators if set for this applicant
            val isProcessingLoading = loadingProcess.contains(applicant.id)
            val isRejectLoading = loadingReject.contains(applicant.id)

            pbProcess.visibility = if (isProcessingLoading) View.VISIBLE else View.GONE
            pbReject.visibility = if (isRejectLoading) View.VISIBLE else View.GONE

            // Disable buttons while their respective loading is active
            if (btnProcess.visibility == View.VISIBLE) {
                btnProcess.isEnabled = !isProcessingLoading && !isRejectLoading
            }
            if (btnReject.visibility == View.VISIBLE) {
                // Reject should also respect applicant.status (disabled if already rejected or final accepted)
                val rejectAllowedByStatus = statusLower != "rejected" && statusLower != "confirm_accepted" && statusLower != "accepted"
                btnReject.isEnabled = rejectAllowedByStatus && !isRejectLoading && !isProcessingLoading
                if (!rejectAllowedByStatus) btnReject.alpha = 0.5f else if (!isRejectLoading) btnReject.alpha = 1f
            }

            btnProcess.setOnClickListener {
                // Immediately show loading UI for this item
                setProcessingLoading(applicant.id, true)
                try {
                    onProcess(applicant)
                } catch (e: Exception) {
                    Log.e("ApplicantsAdapter", "onProcess threw", e)
                    setProcessingLoading(applicant.id, false)
                }
            }
            btnReject.setOnClickListener {
                setRejectLoading(applicant.id, true)
                try {
                    onReject(applicant)
                } catch (e: Exception) {
                    Log.e("ApplicantsAdapter", "onReject threw", e)
                    setRejectLoading(applicant.id, false)
                }
            }

            // whole item click to view detail
            // Add debug log so we can verify click reached adapter
            cardApplicant.setOnClickListener {
                Log.d("ApplicantsAdapter", "CARD CLICKED id=${applicant.id}")
                onItemClick(applicant)
            }
        }
    }
}
