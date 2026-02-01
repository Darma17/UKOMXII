package com.example.gawean.user

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.example.gawean.data.model.AppliedJobData
import com.example.gawean.data.model.FavoriteJobItem
import com.example.gawean.databinding.FragmentMyJobBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MyJobFragment : Fragment() {

    private var _binding: FragmentMyJobBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager
    private lateinit var jobAdapter: JobAdapter
    private lateinit var appliedJobAdapter: AppliedJobAdapter

    private var appliedJobs: MutableList<AppliedJobData> = mutableListOf()
    private var favoriteJobs: MutableList<Job> = mutableListOf()
    private var currentTab: Tab = Tab.APPLIED

    enum class Tab {
        APPLIED, FAVORITE
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMyJobBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        setupRecyclerView()
        setupTabs()

        // Load applied jobs by default
        loadAppliedJobsFromApi()
    }

    private fun setupRecyclerView() {
        // Job adapter for favorites - initialize with empty list and appliedCount 0; will be replaced when data loads
        jobAdapter = JobAdapter(mutableListOf(), null, appliedCount = 0)

        // Applied job adapter
        appliedJobAdapter = AppliedJobAdapter(mutableListOf(), { appliedJob, position ->
            showCancelConfirmDialog(appliedJob, position)
        }, { appliedJob, position ->
            // Accept click
            showAcceptConfirmDialog(appliedJob, position)
        }, { appliedJob, position ->
            // Reject click
            showRejectConfirmDialog(appliedJob, position)
        })

        binding.rvMyJobs.apply {
            isNestedScrollingEnabled = false
        }
    }

    private fun setupTabs() {
        binding.btnAppliedJobs.setOnClickListener {
            if (currentTab != Tab.APPLIED) {
                currentTab = Tab.APPLIED
                updateTabUI()
                loadAppliedJobsFromApi()
            }
        }

        binding.btnFavoriteJobs.setOnClickListener {
            if (currentTab != Tab.FAVORITE) {
                currentTab = Tab.FAVORITE
                updateTabUI()
                loadFavoriteJobsFromApi()
            }
        }
    }

    private fun updateTabUI() {
        when (currentTab) {
            Tab.APPLIED -> {
                binding.btnAppliedJobs.setBackgroundResource(R.drawable.bg_tab_selected_left)
                binding.btnAppliedJobs.setTextColor(resources.getColor(R.color.white, null))
                binding.btnFavoriteJobs.setBackgroundResource(android.R.color.transparent)
                binding.btnFavoriteJobs.setTextColor(resources.getColor(R.color.textPrimary, null))
            }
            Tab.FAVORITE -> {
                binding.btnAppliedJobs.setBackgroundResource(android.R.color.transparent)
                binding.btnAppliedJobs.setTextColor(resources.getColor(R.color.textPrimary, null))
                binding.btnFavoriteJobs.setBackgroundResource(R.drawable.bg_tab_selected_right)
                binding.btnFavoriteJobs.setTextColor(resources.getColor(R.color.white, null))
            }
        }
    }

    private fun showAppliedJobs() {
        // Filter out cancelled jobs
        val filteredJobs = appliedJobs.filter {
            !it.status.equals("cancelled", ignoreCase = true)
        }

        if (filteredJobs.isEmpty()) {
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.scrollView.visibility = View.GONE
            binding.tvEmptyMessage.text = getString(R.string.empty_applied_jobs)
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.scrollView.visibility = View.VISIBLE

            // Use LinearLayoutManager for applied jobs (single column list)
            binding.rvMyJobs.layoutManager = LinearLayoutManager(requireContext())
            appliedJobAdapter.updateData(filteredJobs)
            binding.rvMyJobs.adapter = appliedJobAdapter
        }
    }

    /**
     * Load applied jobs from API
     * GET /api/user/applied
     */
    private fun loadAppliedJobsFromApi() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Show loading state
                binding.layoutEmpty.visibility = View.GONE
                binding.scrollView.visibility = View.GONE

                val authHeader = sessionManager.getAuthHeader()

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getAppliedJobs(authHeader)
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    val appliedList = response.body()?.data

                    if (!appliedList.isNullOrEmpty()) {
                        appliedJobs = appliedList.toMutableList()
                        showAppliedJobs()
                    } else {
                        appliedJobs.clear()
                        showAppliedJobs()
                    }

                    // If favorites tab is visible, refresh favorite adapter state so buttons reflect new applied count
                    if (currentTab == Tab.FAVORITE && favoriteJobs.isNotEmpty()) {
                        refreshFavoriteAdapterState()
                    }
                } else {
                    Log.e("MyJobFragment", "Error: ${response.code()}")
                    appliedJobs.clear()
                    showAppliedJobs()
                    Toast.makeText(requireContext(), "Gagal memuat data lamaran", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("MyJobFragment", "Exception: ${e.message}", e)
                if (_binding != null) {
                    appliedJobs.clear()
                    showAppliedJobs()
                    Toast.makeText(requireContext(), "Terjadi kesalahan jaringan", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /**
     * Show confirmation dialog before cancelling application
     */
    private fun showCancelConfirmDialog(appliedJob: AppliedJobData, position: Int) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.cancel_confirm_title))
            .setMessage(getString(R.string.cancel_confirm_message))
            .setPositiveButton(getString(R.string.yes)) { _, _ ->
                cancelApplication(appliedJob, position)
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun showAcceptConfirmDialog(appliedJob: AppliedJobData, position: Int) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.accept_confirm_title))
            .setMessage(getString(R.string.accept_confirm_message))
            .setPositiveButton(getString(R.string.yes)) { _, _ ->
                confirmOffer(appliedJob, position)
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun showRejectConfirmDialog(appliedJob: AppliedJobData, position: Int) {
        AlertDialog.Builder(requireContext())
            .setTitle("Tolak Penawaran")
            .setMessage("Anda yakin ingin menolak penawaran ini?")
            .setPositiveButton(getString(R.string.yes)) { _, _ ->
                rejectOffer(appliedJob, position)
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    /**
     * Cancel job application via API
     * DELETE /api/user/applied/{id}
     */
    private fun cancelApplication(appliedJob: AppliedJobData, position: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.cancelAppliedJob(authHeader, appliedJob.id)
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(requireContext(), getString(R.string.cancel_success), Toast.LENGTH_SHORT).show()
                    // Reload the list
                    loadAppliedJobsFromApi()
                } else {
                    val errorMsg = response.body()?.message ?: getString(R.string.cancel_failed)
                    Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("MyJobFragment", "Exception: ${e.message}", e)
                if (_binding != null) {
                    Toast.makeText(requireContext(), getString(R.string.cancel_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun confirmOffer(appliedJob: AppliedJobData, position: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()
                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.confirmAppliedJob(authHeader, appliedJob.id)
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(requireContext(), "Berhasil menerima penawaran", Toast.LENGTH_SHORT).show()
                    // refresh
                    loadAppliedJobsFromApi()
                } else {
                    Log.e("MyJobFragment", "confirmOffer failed: code=${response.code()} body=${response.errorBody()?.string()}")
                    val msg = response.body()?.message ?: "Gagal menerimapenawaran"
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("MyJobFragment", "Exception confirmOffer: ${e.message}", e)
                if (_binding != null) {
                    Toast.makeText(requireContext(), "Terjadi kesalahan saat menerima penawaran", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun rejectOffer(appliedJob: AppliedJobData, position: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()
                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.rejectAppliedJob(authHeader, appliedJob.id)
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(requireContext(), "Berhasil menolak/menutup penawaran", Toast.LENGTH_SHORT).show()
                    loadAppliedJobsFromApi()
                } else {
                    // Detailed logging for debugging server responses
                    val rawError = try { response.errorBody()?.string() } catch (ex: Exception) { null }
                    Log.e("MyJobFragment", "rejectOffer failed: code=${response.code()} body=${response.body()} errorBody=$rawError")
                    val msg = response.body()?.message ?: "Gagal menolak penawaran"
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("MyJobFragment", "Exception rejectOffer: ${e.message}", e)
                if (_binding != null) {
                    Toast.makeText(requireContext(), "Terjadi kesalahan saat menolak penawaran", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showFavoriteJobs() {
        if (favoriteJobs.isEmpty()) {
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.scrollView.visibility = View.GONE
            binding.tvEmptyMessage.text = getString(R.string.empty_favorite_jobs)
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.scrollView.visibility = View.VISIBLE

            // Use GridLayoutManager for favorite jobs (2 columns like home)
            binding.rvMyJobs.layoutManager = GridLayoutManager(requireContext(), 2)
            updateJobList(favoriteJobs, isFromFavorite = true)
        }
    }

    /**
     * Load favorite jobs from API
     * GET /api/user/favorites
     */
    private fun loadFavoriteJobsFromApi() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Show loading state
                binding.layoutEmpty.visibility = View.GONE
                binding.scrollView.visibility = View.GONE

                val authHeader = sessionManager.getAuthHeader()

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getFavorites(authHeader)
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    val favoriteList = response.body()?.data

                    if (!favoriteList.isNullOrEmpty()) {
                        // Convert FavoriteJobItem to Job UI model
                        favoriteJobs = favoriteList.mapNotNull { item ->
                            convertToJob(item)
                        }.toMutableList()

                        // Mark all as saved/favorited
                        favoriteJobs.forEach { it.isSaved = true }

                        // Determine applied count (active applications)
                        val activeAppliedCount = appliedJobs.count { !it.status.equals("cancelled", ignoreCase = true) }

                        // Mark favorite jobs as already applied if user has applied to that job
                        val appliedJobIds = appliedJobs.map { it.jobId }
                        favoriteJobs.forEach { job ->
                            job.isApplied = appliedJobIds.contains(job.id)
                        }

                        showFavoriteJobs()

                        // Update adapter with appliedCount
                        jobAdapter = JobAdapter(favoriteJobs.toMutableList(), { job, position ->
                            // remove favorite
                            onRemoveFromFavorite(job)
                        }, appliedCount = activeAppliedCount, onApplySuccess = { job ->
                            // Refresh applied and favorites when apply succeeds
                            loadAppliedJobsFromApi()
                            loadFavoriteJobsFromApi()
                        })

                        binding.rvMyJobs.adapter = jobAdapter
                    } else {
                        favoriteJobs.clear()
                        showFavoriteJobs()
                    }
                } else {
                    Log.e("MyJobFragment", "Error: ${response.code()}")
                    favoriteJobs.clear()
                    showFavoriteJobs()
                    Toast.makeText(requireContext(), "Gagal memuat data favorit", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("MyJobFragment", "Exception: ${e.message}", e)
                if (_binding != null) {
                    favoriteJobs.clear()
                    showFavoriteJobs()
                    Toast.makeText(requireContext(), "Terjadi kesalahan jaringan", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /**
     * Convert FavoriteJobItem from API to Job UI model
     */
    private fun convertToJob(item: FavoriteJobItem): Job? {
        val jobData = item.job ?: return null

        return Job(
            id = jobData.id,
            jobTitle = jobData.title ?: "Untitled",
            companyName = jobData.namaPerusahaan ?: "Unknown Company",
            jobType = jobData.tipe?.replaceFirstChar { it.uppercase() } ?: "Onsite",
            location = jobData.lokasi ?: "",
            salary = jobData.gaji,
            companyImageUrl = jobData.fotoPerusahaan,
            companyImageRes = null,
            isSaved = true // Already favorited
        )
    }

    /**
     * Update job list with callback for handle unfavorite
     */
    private fun updateJobList(jobs: List<Job>, isFromFavorite: Boolean) {
        // Create adapter with callback for favorite toggle
        // compute active applied count
        val activeAppliedCount = appliedJobs.count { !it.status.equals("cancelled", ignoreCase = true) }

        jobAdapter = JobAdapter(jobs.toMutableList(), { job, position ->
            if (isFromFavorite) {
                // Remove from favorites and reload
                onRemoveFromFavorite(job)
            }
        }, appliedCount = activeAppliedCount, onApplySuccess = { job ->
            // refresh lists when apply succeeded
            loadAppliedJobsFromApi()
            loadFavoriteJobsFromApi()
        })
        binding.rvMyJobs.adapter = jobAdapter
    }

    /**
     * Handle remove from favorite - called when user clicks saved icon in favorite list
     */
    private fun onRemoveFromFavorite(job: Job) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()
                val request = com.example.gawean.data.model.FavoriteToggleRequest(jobId = job.id)

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.toggleFavorite(authHeader, request)
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    val isFavorited = response.body()?.data?.isFavorited ?: false

                    if (!isFavorited) {
                        // Successfully removed, reload the list
                        Toast.makeText(requireContext(), "Dihapus dari favorit", Toast.LENGTH_SHORT).show()
                        loadFavoriteJobsFromApi()
                    }
                } else {
                    Toast.makeText(requireContext(), "Gagal menghapus dari favorit", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("MyJobFragment", "Exception: ${e.message}", e)
                if (_binding != null) {
                    Toast.makeText(requireContext(), "Terjadi kesalahan jaringan", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /**
     * Refresh favorite adapter state to sync appliedCount and isApplied flags
     */
    private fun refreshFavoriteAdapterState() {
        // Re-calculate active applied count
        val activeAppliedCount = appliedJobs.count { !it.status.equals("cancelled", ignoreCase = true) }

        // Update each favorite job with current applied status
        favoriteJobs.forEach { job ->
            job.isApplied = appliedJobs.any { it.jobId == job.id && !it.status.equals("cancelled", ignoreCase = true) }
        }

        // Notify adapter about data change
        jobAdapter.updateData(favoriteJobs)

        // Optionally, you can also refresh the whole list if needed
        // jobAdapter.notifyDataSetChanged()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}