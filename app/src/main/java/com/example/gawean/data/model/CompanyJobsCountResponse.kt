package com.example.gawean.data.model

data class CompanyJobsCountResponse(
    val success: Boolean,
    val message: String?,
    val data: CompanyJobsCountData?
)

data class CompanyJobsCountData(
    val total_jobs: Int
)

data class CompanyJobApplicantsResponse(
    val success: Boolean,
    val message: String?,
    val data: CompanyJobApplicantsData?
)

data class CompanyJobApplicantsData(
    val total_applicants: Int,
    val total_jobs: Int,
    val job_applicants: List<JobApplicantsItem>?
)

data class JobApplicantsItem(
    val job_id: Int,
    val job_title: String,
    val applicant_count: Int
)

