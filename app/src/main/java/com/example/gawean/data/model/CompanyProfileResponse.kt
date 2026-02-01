package com.example.gawean.data.model

/**
 * Response for GET /api/user/company-profile
 */
data class CompanyProfileResponse(
    val success: Boolean,
    val message: String?,
    val data: CompanyProfilePayload?
)

data class CompanyProfilePayload(
    val user: ProfileUser,
    val company_profile: CompanyProfileItem?,
    val has_company_profile: Boolean
)

data class CompanyProfileItem(
    val id: Int,
    val tahun_berdiri: Int?,
    val bidang_usaha: String?,
    val latar_belakang: String?,
    val visi: String?,
    val misi: String?
)

/**
 * Response for POST /api/user/company-profile (update)
 */
data class UpdateCompanyProfileResponse(
    val success: Boolean,
    val message: String?,
    val data: UpdateCompanyProfileResult?,
    val errors: Map<String, List<String>>?
)

data class UpdateCompanyProfileResult(
    val user: ProfileUser,
    val company_profile: CompanyProfileItem?
)
