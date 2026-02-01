package com.example.gawean.company

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.gawean.R

class CompanyJobAdapter(
    jobs: List<CompanyJob>,
    private val onViewDetails: (CompanyJob) -> Unit,
    private val onViewApplicants: (CompanyJob) -> Unit,
    private val onViewWorkers: (CompanyJob) -> Unit = {},
    private val onEditJob: (CompanyJob) -> Unit = {},
    private val onDeleteJob: (CompanyJob) -> Unit = {}
) : RecyclerView.Adapter<CompanyJobAdapter.JobViewHolder>() {
    private var currentJobs = jobs.toMutableList()

    fun updateJobs(newJobs: List<CompanyJob>) {
        currentJobs.clear()
        currentJobs.addAll(newJobs)
        notifyDataSetChanged()
    }

    // Helper to remove a job by id and notify adapter
    fun removeJobById(jobId: Int) {
        val index = currentJobs.indexOfFirst { it.id == jobId }
        if (index >= 0) {
            currentJobs.removeAt(index)
            notifyItemRemoved(index)
            // If the list is now empty, notify the whole dataset changed to avoid RecyclerView issues
            if (currentJobs.isEmpty()) notifyDataSetChanged()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JobViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_company_job, parent, false)
        return JobViewHolder(view)
    }

    override fun onBindViewHolder(holder: JobViewHolder, position: Int) {
        holder.bind(currentJobs[position])
    }

    override fun getItemCount(): Int = currentJobs.size

    inner class JobViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bind(job: CompanyJob) {
            val ctx = itemView.context
            itemView.findViewById<TextView>(R.id.tvJobTitle).text = job.title
            itemView.findViewById<TextView>(R.id.tvJobType).text = job.type
            itemView.findViewById<TextView>(R.id.tvJobLocation).text = job.location
            itemView.findViewById<TextView>(R.id.tvJobSalary).text = ctx.getString(R.string.format_salary_month, job.salary)
            itemView.findViewById<TextView>(R.id.tvLowongan).text = ctx.getString(R.string.format_vacancies, job.lowongan)
            itemView.findViewById<TextView>(R.id.tvApplicantCount).text = ctx.getString(R.string.format_applicants, job.applicantCount)
            itemView.findViewById<Button>(R.id.btnViewDetails).setOnClickListener {
                onViewDetails(job)
            }
            itemView.findViewById<Button>(R.id.btnViewApplicants).setOnClickListener {
                onViewApplicants(job)
            }
            itemView.findViewById<Button>(R.id.btnViewWorkers).setOnClickListener {
                onViewWorkers(job)
            }
            itemView.findViewById<ImageView>(R.id.ivEdit).setOnClickListener {
                onEditJob(job)
            }
            itemView.findViewById<ImageView>(R.id.ivDelete).setOnClickListener {
                onDeleteJob(job)
            }
        }
    }
}

data class CompanyJob(
    val id: Int,
    val title: String,
    val type: String, // Remote/Onsite
    val location: String,
    val salary: String,
    val lowongan: Int,
    val applicantCount: Int,
    val jadwalKerja: String,
    val jamKerja: String,
    val bidang: String,
    val skill: String,
    val deskripsi: String
)
