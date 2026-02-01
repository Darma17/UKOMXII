package com.example.gawean.user

import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.model.AppliedJobData
import com.example.gawean.databinding.ItemAppliedJobBinding

class AppliedJobAdapter(
    private val appliedJobs: MutableList<AppliedJobData>,
    private val onCancelClick: (AppliedJobData, Int) -> Unit,
    private val onAcceptClick: (AppliedJobData, Int) -> Unit,
    private val onRejectClick: (AppliedJobData, Int) -> Unit
) : RecyclerView.Adapter<AppliedJobAdapter.AppliedJobViewHolder>() {

    inner class AppliedJobViewHolder(val binding: ItemAppliedJobBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppliedJobViewHolder {
        val binding = ItemAppliedJobBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AppliedJobViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AppliedJobViewHolder, position: Int) {
        val appliedJob = appliedJobs[position]
        val job = appliedJob.job
        val context = holder.binding.root.context

        with(holder.binding) {
            // Job Title
            tvJobTitle.text = job?.title ?: "Untitled"

            // Company Name
            tvCompany.text = job?.namaPerusahaan ?: "Unknown Company"

            // Type & Location
            val jobType = job?.tipe?.replaceFirstChar { it.uppercase() } ?: "Onsite"
            val location = job?.lokasi ?: ""
            tvType.text = if (location.isNotEmpty()) {
                "$jobType ($location)"
            } else {
                jobType
            }

            // Salary
            val salary = job?.gaji
            if (!salary.isNullOrBlank()) {
                tvSalary.text = "$salary/Bulan"
                tvSalary.setTextColor(ContextCompat.getColor(context, R.color.textPrimary))
            } else {
                tvSalary.text = context.getString(R.string.salary_not_displayed)
                tvSalary.setTextColor(ContextCompat.getColor(context, R.color.hintColor))
            }

            // Company Image
            loadCompanyImage(job?.fotoPerusahaan)

            // Status
            setStatus(appliedJob.status, context)

            // Debug log
            Log.d("AppliedJobAdapter", "onBind position=$position status=${appliedJob.status}")

            // Accept/Reject layout visibility when status == confirm_accepted
            val statusLower = appliedJob.status?.lowercase() ?: ""
            if (statusLower == "confirm_accepted" || statusLower == "confirmaccepted") {
                Log.d("AppliedJobAdapter", "Showing accept/reject for position=$position")
                layoutAcceptReject.visibility = View.VISIBLE
                btnCancel.visibility = View.GONE
            } else {
                layoutAcceptReject.visibility = View.GONE
                // Cancel button - hide for final statuses (accepted/rejected/cancelled)
                val hideStatuses = listOf("rejected", "ditolak", "accepted", "diterima", "cancelled", "canceled")

                if (statusLower in hideStatuses) {
                    Log.d("AppliedJobAdapter", "Hiding cancel button for status=\"$statusLower\" at position=$position")
                    btnCancel.visibility = View.GONE
                    btnCancel.isEnabled = false
                } else {
                    Log.d("AppliedJobAdapter", "Showing cancel button for status=\"$statusLower\" at position=$position")
                    btnCancel.visibility = View.VISIBLE
                    btnCancel.isEnabled = true
                    btnCancel.alpha = 1f
                    btnCancel.setOnClickListener {
                        onCancelClick(appliedJob, position)
                    }
                }
            }

            // Accept / Reject click handlers
            btnAccept.setOnClickListener {
                Log.d("AppliedJobAdapter", "btnAccept clicked at position=$position")
                onAcceptClick(appliedJob, position)
            }

            btnReject.setOnClickListener {
                Log.d("AppliedJobAdapter", "btnReject clicked at position=$position")
                onRejectClick(appliedJob, position)
            }

            // Card click - open JobDetailActivity
            root.setOnClickListener {
                job?.let {
                    val intent = Intent(context, JobDetailActivity::class.java).apply {
                        putExtra(JobDetailActivity.EXTRA_JOB_ID, it.id)
                        putExtra(JobDetailActivity.EXTRA_IS_SAVED, false)
                    }
                    context.startActivity(intent)
                }
            }
        }
    }

    private fun ItemAppliedJobBinding.loadCompanyImage(imageUrl: String?) {
        if (!imageUrl.isNullOrEmpty()) {
            val fullUrl = if (imageUrl.startsWith("http")) {
                imageUrl
            } else {
                "${ApiClient.BASE_URL.removeSuffix("/")}/storage/$imageUrl"
            }

            imgCompany.load(fullUrl) {
                placeholder(R.drawable.dummyimage)
                error(R.drawable.dummyimage)
                crossfade(true)
            }
        } else {
            imgCompany.setImageResource(R.drawable.dummyimage)
        }
    }

    private fun ItemAppliedJobBinding.setStatus(status: String, context: Context) {
        when (status.lowercase()) {
            "pending" -> {
                tvStatus.text = context.getString(R.string.status_pending)
                tvStatus.setBackgroundResource(R.drawable.bg_status_pending)
            }
            "accepted", "diterima" -> {
                tvStatus.text = context.getString(R.string.status_accepted)
                tvStatus.setBackgroundResource(R.drawable.bg_status_accepted)
            }
            "rejected", "ditolak" -> {
                tvStatus.text = context.getString(R.string.status_rejected)
                tvStatus.setBackgroundResource(R.drawable.bg_status_rejected)
            }
            "confirm_accepted" -> {
                tvStatus.text = context.getString(R.string.status_confirm_accepted)
                tvStatus.setBackgroundResource(R.drawable.bg_status_pending)
            }
            else -> {
                tvStatus.text = status.replaceFirstChar { it.uppercase() }
                tvStatus.setBackgroundResource(R.drawable.bg_status_pending)
            }
        }
    }

    override fun getItemCount(): Int = appliedJobs.size

    fun updateData(newAppliedJobs: List<AppliedJobData>) {
        appliedJobs.clear()
        appliedJobs.addAll(newAppliedJobs)
        notifyDataSetChanged()
    }

    fun removeItem(position: Int) {
        if (position in appliedJobs.indices) {
            appliedJobs.removeAt(position)
            notifyItemRemoved(position)
            notifyItemRangeChanged(position, appliedJobs.size)
        }
    }
}
