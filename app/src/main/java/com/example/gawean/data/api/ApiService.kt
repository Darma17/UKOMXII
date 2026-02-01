package com.example.gawean.data.api

import com.example.gawean.data.model.AppliedCheckResponse
import com.example.gawean.data.model.AppliedCountResponse
import com.example.gawean.data.model.AppliedJobListResponse
import com.example.gawean.data.model.ApplyJobRequest
import com.example.gawean.data.model.ApplyJobResponse
import com.example.gawean.data.model.CitiesResponse
import com.example.gawean.data.model.FavoriteCheckResponse
import com.example.gawean.data.model.FavoriteListResponse
import com.example.gawean.data.model.FavoriteToggleRequest
import com.example.gawean.data.model.FavoriteToggleResponse
import com.example.gawean.data.model.JobDetailResponse
import com.example.gawean.data.model.JobsResponse
import com.example.gawean.data.model.LoginRequest
import com.example.gawean.data.model.LoginResponse
import com.example.gawean.data.model.LogoutResponse
import com.example.gawean.data.model.ProfileResponse
import com.example.gawean.data.model.RegisterRequest
import com.example.gawean.data.model.ResendOtpRequest
import com.example.gawean.data.model.UpdateProfileResponse
import com.example.gawean.data.model.UserMeResponse
import com.example.gawean.data.model.VerifyOtpRequest
import com.example.gawean.data.model.VerifyOtpResponse
import com.example.gawean.data.model.JobRequest
import com.example.gawean.data.model.JobStoreResponse
import com.example.gawean.data.model.JobApplicantsResponse
import com.example.gawean.data.model.UpdateApplicantStatusResponse
import com.example.gawean.data.model.DeleteJobResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    /**
     * Delete a company job by id
     * DELETE /api/user/company/jobs/{jobId}
     */
    @DELETE("api/user/company/jobs/{jobId}")
    suspend fun deleteCompanyJob(
        @Header("Authorization") token: String,
        @Path("jobId") jobId: Int
    ): Response<DeleteJobResponse>

    @POST("api/user/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/user/login-company")
    suspend fun loginCompany(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/user/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<VerifyOtpResponse>

    @POST("api/user/resend-otp")
    suspend fun resendOtp(@Body request: ResendOtpRequest): Response<LoginResponse>

    @POST("api/user/logout")
    suspend fun logout(@Header("Authorization") token: String): Response<LogoutResponse>

    @GET("api/user/me")
    suspend fun getUserMe(@Header("Authorization") token: String): Response<UserMeResponse>

    // ========== Jobs Endpoints ==========

    /**
     * Get list of jobs
     * @param token Authorization header
     * @param search Optional search query for job title or company name
     * @param tipe Optional filter by job type (onsite/remote)
     * @param lokasi Optional filter by location
     */
    @GET("api/jobs")
    suspend fun getJobs(
        @Header("Authorization") token: String,
        @Query("search") search: String? = null,
        @Query("tipe") tipe: String? = null,
        @Query("lokasi") lokasi: String? = null
    ): Response<JobsResponse>

    /**
     * Get list of cities for filter
     * GET /api/jobs/cities
     */
    @GET("api/jobs/cities")
    suspend fun getCities(): Response<CitiesResponse>

    /**
     * Get job detail by ID
     * GET /api/jobs/{id}
     */
    @GET("api/jobs/{id}")
    suspend fun getJobDetail(
        @Header("Authorization") token: String,
        @Path("id") jobId: Int
    ): Response<JobDetailResponse>

    /**
     * Get job detail by ID (raw response)
     * GET /api/user/company/jobs/{jobId}
     *
     * NOTE: This endpoint returns raw ResponseBody to allow the client to detect HTML responses (e.g. login page) and parse JSON manually.
     */
    @GET("api/user/company/jobs/{jobId}")
    suspend fun getJobDetailCompany(
        @Header("Authorization") token: String,
        @Path("jobId") jobId: Int
    ): Response<ResponseBody>

    // ========== Profile Endpoints ==========

    /**
     * Get user profile with all documents
     */
    @GET("api/user/profile")
    suspend fun getUserProfile(
        @Header("Authorization") token: String
    ): Response<ProfileResponse>

    /**
     * Update user profile dengan multipart (untuk upload file)
     */
    @Multipart
    @POST("api/user/profile")
    suspend fun updateProfile(
        @Header("Authorization") token: String,
        @Part("nama") nama: RequestBody?,
        @Part("nomor_telepon") nomorTelepon: RequestBody?,
        @Part("alamat") alamat: RequestBody?,
        @Part fotoProfile: MultipartBody.Part?,
        @Part cv: MultipartBody.Part?,
        @Part ijazahTerakhir: MultipartBody.Part?,
        @Part ktp: MultipartBody.Part?,
        @Part("portofolio") portofolio: RequestBody?,
        @Part sertifikatPendukung: List<MultipartBody.Part>?
    ): Response<UpdateProfileResponse>

    // ========== Company Profile Endpoints ==========

    /**
     * Get company profile for current company user
     */
    @GET("api/user/company-profile")
    suspend fun getCompanyProfile(
        @Header("Authorization") token: String
    ): Response<com.example.gawean.data.model.CompanyProfileResponse>

    /**
     * Update company profile (multipart) — accepts foto_profile and company fields
     */
    @Multipart
    @POST("api/user/company-profile")
    suspend fun updateCompanyProfile(
        @Header("Authorization") token: String,
        @Part("nama") nama: RequestBody?,
        @Part("nomor_telepon") nomorTelepon: RequestBody?,
        @Part("alamat") alamat: RequestBody?,
        @Part fotoProfile: MultipartBody.Part?,
        @Part("tahun_berdiri") tahunBerdiri: RequestBody?,
        @Part("bidang_usaha") bidangUsaha: RequestBody?,
        @Part("latar_belakang") latarBelakang: RequestBody?,
        @Part("visi") visi: RequestBody?,
        @Part("misi") misi: RequestBody?
    ): Response<com.example.gawean.data.model.UpdateCompanyProfileResponse>

    // Company jobs statistics
    @GET("api/user/company/jobs/count")
    suspend fun getCompanyJobsCount(
        @Header("Authorization") token: String
    ): Response<com.example.gawean.data.model.CompanyJobsCountResponse>

    @GET("api/user/company/jobs/applicants/count")
    suspend fun getCompanyJobApplicantsCount(
        @Header("Authorization") token: String
    ): Response<com.example.gawean.data.model.CompanyJobApplicantsResponse>

    @GET("api/user/company/jobs")
    suspend fun getCompanyJobs(
        @Header("Authorization") token: String
    ): Response<com.example.gawean.data.model.CompanyJobsListResponse>

    /**
     * Store a new job for company
     * POST /api/user/company/jobs
     */
    @POST("api/user/company/jobs")
    suspend fun storeJob(
        @Header("Authorization") token: String,
        @Body request: JobRequest
    ): Response<JobStoreResponse>

    /**
     * Update existing company job
     * PATCH /api/user/company/jobs/{jobId}
     */
    @PATCH("api/user/company/jobs/{jobId}")
    suspend fun updateCompanyJob(
        @Header("Authorization") token: String,
        @Path("jobId") jobId: Int,
        @Body request: JobRequest
    ): Response<JobStoreResponse>

    /**
     * Get applicants for a specific job
     * GET /api/user/company/jobs/{jobId}/applicants
     */
    @GET("api/user/company/jobs/{jobId}/applicants")
    suspend fun getJobApplicants(
        @Header("Authorization") token: String,
        @Path("jobId") jobId: Int
    ): Response<com.example.gawean.data.model.JobApplicantsResponse>

    /**
     * Get accepted applicants for a specific job
     * GET /api/user/company/jobs/{jobId}/accepted-applicants
     */
    @GET("api/user/company/jobs/{jobId}/accepted-applicants")
    suspend fun getJobAcceptedApplicants(
        @Header("Authorization") token: String,
        @Path("jobId") jobId: Int
    ): Response<com.example.gawean.data.model.AcceptedApplicantsResponse>

    /**
     * Get applicant detail for a specific job
     * GET /api/user/company/jobs/{jobId}/applicants/{applicantId}/detail
     */
    @GET("api/user/company/jobs/{jobId}/applicants/{applicantId}/detail")
    suspend fun getApplicantDetail(
        @Header("Authorization") token: String,
        @Path("jobId") jobId: Int,
        @Path("applicantId") applicantId: Int
    ): Response<com.example.gawean.data.model.JobApplicantDetailResponse>

    /**
     * Update applicant status for a job
     * PATCH /api/user/company/jobs/{jobId}/applicants/{applicantId}/status
     */
    @PATCH("api/user/company/jobs/{jobId}/applicants/{applicantId}/status")
    suspend fun updateApplicantStatus(
        @Header("Authorization") token: String,
        @Path("jobId") jobId: Int,
        @Path("applicantId") applicantId: Int
    ): Response<UpdateApplicantStatusResponse>

    /**
     * Update applicant status (with interview details) for a job
     * Use this when moving from reviewed -> interview and you need to send interview fields
     *
     * NOTE: Changed to return raw ResponseBody to allow callers to inspect non-JSON responses (e.g. HTML login page)
     */
    @PATCH("api/user/company/jobs/{jobId}/applicants/{applicantId}/status")
    suspend fun updateApplicantStatusWithInterview(
        @Header("Authorization") token: String,
        @Path("jobId") jobId: Int,
        @Path("applicantId") applicantId: Int,
        @Body body: Map<String, String>
    ): Response<ResponseBody>

    /**
     * Reject applicant for a job
     * PATCH /api/user/company/jobs/{jobId}/applicants/{applicantId}/reject
     */
    @PATCH("api/user/company/jobs/{jobId}/applicants/{applicantId}/reject")
    suspend fun rejectApplicant(
        @Header("Authorization") token: String,
        @Path("jobId") jobId: Int,
        @Path("applicantId") applicantId: Int
    ): Response<UpdateApplicantStatusResponse>

    // ========== Favorite Endpoints ==========

    /**
     * Get list of favorite jobs
     * GET /api/user/favorites
     */
    @GET("api/user/favorites")
    suspend fun getFavorites(
        @Header("Authorization") token: String
    ): Response<FavoriteListResponse>

    /**
     * Toggle favorite status untuk job
     * POST /api/user/favorites/toggle
     */
    @POST("api/user/favorites/toggle")
    suspend fun toggleFavorite(
        @Header("Authorization") token: String,
        @Body request: FavoriteToggleRequest
    ): Response<FavoriteToggleResponse>

    /**
     * Check apakah job sudah di-favorite
     * GET /api/user/favorites/check/{jobId}
     */
    @GET("api/user/favorites/check/{jobId}")
    suspend fun checkFavorite(
        @Header("Authorization") token: String,
        @Path("jobId") jobId: Int
    ): Response<FavoriteCheckResponse>

    // ========== Applied Job Endpoints ==========

    /**
     * Get list of applied jobs
     * GET /api/user/applied
     */
    @GET("api/user/applied")
    suspend fun getAppliedJobs(
        @Header("Authorization") token: String
    ): Response<AppliedJobListResponse>

    /**
     * Apply for a job
     * POST /api/user/applied
     */
    @POST("api/user/applied")
    suspend fun applyJob(
        @Header("Authorization") token: String,
        @Body request: ApplyJobRequest
    ): Response<ApplyJobResponse>

    /**
     * Check if job is already applied
     * GET /api/user/applied/check/{jobId}
     */
    @GET("api/user/applied/check/{jobId}")
    suspend fun checkApplied(
        @Header("Authorization") token: String,
        @Path("jobId") jobId: Int
    ): Response<AppliedCheckResponse>

    /**
     * Get applied jobs count
     * GET /api/user/applied/count
     */
    @GET("api/user/applied/count")
    suspend fun getAppliedCount(
        @Header("Authorization") token: String
    ): Response<AppliedCountResponse>

    /**
     * Cancel/remove an applied job
     * DELETE /api/user/applied/{id}
     */
    @DELETE("api/user/applied/{id}")
    suspend fun cancelAppliedJob(
        @Header("Authorization") token: String,
        @Path("id") appliedId: Int
    ): Response<ApplyJobResponse>

    /**
     * Confirm accepted offer (user accepts confirm_accepted)
     * PATCH /api/user/applied/{id}/confirm
     */
    @PATCH("api/user/applied/{id}/confirm")
    suspend fun confirmAppliedJob(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<ApplyJobResponse>

    /**
     * Reject an offered job (user rejects confirm_accepted)
     * PATCH /api/user/applied/{id}/reject
     */
    @PATCH("api/user/applied/{id}/reject")
    suspend fun rejectAppliedJob(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<ApplyJobResponse>

    /**
     * Register a new user
     * POST /api/user/register
     */
    @POST("api/user/register")
    suspend fun register(@Body request: RegisterRequest): Response<LoginResponse>

    // Add password reset endpoints (forgot/verify/reset)
    @POST("api/user/forgot-password")
    suspend fun forgotPassword(@Body body: Map<String, String>): Response<com.example.gawean.data.model.ApiSimpleResponse>

    @POST("api/user/verify-reset-otp")
    suspend fun verifyResetOtp(@Body body: Map<String, String>): Response<com.example.gawean.data.model.ApiSimpleResponse>

    @POST("api/user/reset-password")
    suspend fun resetPassword(@Body body: Map<String, String>): Response<com.example.gawean.data.model.ApiSimpleResponse>
}
