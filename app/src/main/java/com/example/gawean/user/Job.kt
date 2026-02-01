package com.example.gawean.user

import com.example.gawean.data.model.JobData

/**
 * UI Model untuk Job item di RecyclerView
 */
data class Job(
    val id: Int,
    val jobTitle: String,
    val companyName: String,
    val jobType: String, // Remote / Onsite
    val location: String,
    val salary: String?, // Gaji (nullable)
    val companyImageUrl: String?, // URL foto perusahaan dari API
    val companyImageRes: Int? = null, // Resource drawable untuk fallback/dummy
    var isSaved: Boolean = false,
    var isApplied: Boolean = false
) {
    companion object {
        /**
         * Convert JobData dari API response ke Job UI model
         */
        fun fromApiResponse(jobData: JobData): Job {
            return Job(
                id = jobData.id,
                jobTitle = jobData.title,
                companyName = jobData.nama_perusahaan,
                jobType = jobData.tipe.replaceFirstChar { it.uppercase() }, // "onsite" -> "Onsite"
                location = jobData.lokasi ?: "",
                salary = jobData.gaji,
                companyImageUrl = jobData.foto_perusahaan,
                companyImageRes = null,
                isSaved = false,
                isApplied = false
            )
        }

        /**
         * Convert list JobData ke list Job
         */
        fun fromApiResponseList(jobDataList: List<JobData>): List<Job> {
            return jobDataList.map { fromApiResponse(it) }
        }
    }
}
