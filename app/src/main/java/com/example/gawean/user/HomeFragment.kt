package com.example.gawean.user

import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.GravityCompat
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.example.gawean.databinding.FragmentHomeBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager
    private lateinit var jobAdapter: JobAdapter
    private lateinit var jobList: MutableList<Job>
    private lateinit var displayList: MutableList<Job>

    // Set of favorited job IDs
    private val favoriteJobIds: MutableSet<Int> = mutableSetOf()

    // Set of applied job IDs
    private val appliedJobIds: MutableSet<Int> = mutableSetOf()

    // Track current filter selection
    private var selectedFilter: String = "Semua"
    private val selectedCities: MutableSet<String> = mutableSetOf()
    private var currentQuery: String = ""

    // City list for filter - loaded from API
    private val cityList: MutableList<String> = mutableListOf()

    private var logoAnimator: ObjectAnimator? = null

    // Testimonial rotator (slower)
    private val testimonialIntervalMs: Long = 6000L
    private var testimonialIndex: Int = 0
    private lateinit var testimonialRunnable: Runnable

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())

        // Load greeting with username
        loadUserGreeting()

        // init testimonial runnable here to avoid recursive type-check issues
        testimonialRunnable = Runnable {
            if (_binding == null) return@Runnable
            showTestimonial(testimonialIndex + 1)
            scheduleNextTestimonial()
        }

        // init testimonial stack state
        showTestimonial(0)

        setupCompanyLogoCarousel()
        setupRecyclerView()
        setupSearch()
        setupFilterButtons()
        setupFilterDrawer()

        // Load cities from API for filter
        loadCitiesFromApi()
    }

    /**
     * Load user greeting - first from cache, then refresh from API
     */
    private fun loadUserGreeting() {
        // First, load from cache immediately
        val cachedName = sessionManager.getUserNama()
        updateGreeting(cachedName)

        // Then refresh from API
        fetchUserFromApi()
    }

    /**
     * Update greeting text with first name
     */
    private fun updateGreeting(fullName: String?) {
        if (_binding == null) return

        val firstName = getFirstName(fullName)
        binding.tvGreeting.text = getString(R.string.greeting_with_name, firstName)
    }

    /**
     * Get first name from full name
     * e.g. "Darma Sugiansyah" -> "Darma"
     */
    private fun getFirstName(fullName: String?): String {
        if (fullName.isNullOrBlank()) return "User"
        return fullName.trim().split(" ").firstOrNull() ?: "User"
    }

    /**
     * Fetch user data from API to get latest name
     */
    private fun fetchUserFromApi() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getUserMe(authHeader)
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    val userData = response.body()?.data
                    userData?.let { user ->
                        // Update greeting with fresh data
                        updateGreeting(user.nama)
                    }
                }
            } catch (e: Exception) {
                // If API fails, cached data is already displayed
                e.printStackTrace()
            }
        }
    }

    private fun showTestimonial(index: Int) {
        val imgs: List<ImageView> = listOf(binding.imgTesti1, binding.imgTesti2, binding.imgTesti3)
        testimonialIndex = ((index % imgs.size) + imgs.size) % imgs.size

        // slower + smoother transition
        val inDuration = 650L
        val outDuration = 420L
        val interp = DecelerateInterpolator()

        imgs.forEachIndexed { i, iv ->
            val shouldShow = i == testimonialIndex

            // avoid stacking animations
            iv.animate().cancel()

            if (shouldShow) {
                if (!iv.isVisible) {
                    iv.apply {
                        alpha = 0f
                        scaleX = 1.04f
                        scaleY = 1.04f
                        visibility = View.VISIBLE
                    }
                } else {
                    // ensure consistent start state even if already visible
                    iv.alpha = iv.alpha.coerceIn(0f, 1f)
                    iv.scaleX = iv.scaleX.coerceAtLeast(1f)
                    iv.scaleY = iv.scaleY.coerceAtLeast(1f)
                }

                iv.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(inDuration)
                    .setInterpolator(interp)
                    .start()
            } else {
                if (iv.isVisible) {
                    iv.animate()
                        .alpha(0f)
                        .scaleX(0.98f)
                        .scaleY(0.98f)
                        .setDuration(outDuration)
                        .setInterpolator(interp)
                        .withEndAction {
                            iv.visibility = View.GONE
                            iv.alpha = 1f
                            iv.scaleX = 1f
                            iv.scaleY = 1f
                        }
                        .start()
                } else {
                    iv.visibility = View.GONE
                }
            }
        }
    }

    private fun setupCompanyLogoCarousel() {
        // Replace/extend with real company logos if you have them.
        val logos: List<Int> = listOf(
            R.drawable.pertamina,
            R.drawable.pln,
            R.drawable.idstar,
            R.drawable.bca,
            R.drawable.telkomsel,
            R.drawable.cafe
        )

        binding.llCompanyLogos.removeAllViews()

        // Explicitly-typed list (avoids recursive type inference issues)
        val repeated: MutableList<Int> = mutableListOf()
        repeat(6) { repeated.addAll(logos) }

        repeated.forEach { resId: Int ->
            binding.llCompanyLogos.addView(ImageView(requireContext()).apply {
                setImageResource(resId)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(
                    resources.getDimensionPixelSize(R.dimen.logo_item_size),
                    LinearLayout.LayoutParams.MATCH_PARENT
                ).apply {
                    marginEnd = resources.getDimensionPixelSize(R.dimen.logo_item_spacing)
                }
                setPadding(12, 8, 12, 8)
            })
        }

        // Start animation after layout knows scroll range
        binding.hsvCompanyLogos.post { restartLogoAutoScroll() }
    }

    private fun restartLogoAutoScroll() {
        val hsv = binding.hsvCompanyLogos
        val content = binding.llCompanyLogos

        // total scrollable width
        val maxScroll = (content.width - hsv.width).coerceAtLeast(0)
        if (maxScroll == 0) return

        logoAnimator?.cancel()

        // Start from right edge then move to left
        hsv.scrollTo(maxScroll, 0)

        logoAnimator = ObjectAnimator.ofInt(hsv, "scrollX", maxScroll, 0).apply {
            duration = (maxScroll * 12L).coerceAtLeast(8000L) // tune speed
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.RESTART
            start()
        }
    }

    private fun scheduleNextTestimonial() {
        binding.cardTestimonial.removeCallbacks(testimonialRunnable)
        binding.cardTestimonial.postDelayed(testimonialRunnable, testimonialIntervalMs)
    }

    override fun onResume() {
        super.onResume()
        binding.hsvCompanyLogos.post { restartLogoAutoScroll() }

        // start rotating testimonials
        if (this::testimonialRunnable.isInitialized) {
            scheduleNextTestimonial()
        }

        // Refresh favorite status setiap kali halaman dikunjungi
        loadFavoriteStatus()

        // Refresh applied status setiap kali halaman dikunjungi
        loadAppliedStatus()
    }

    override fun onPause() {
        // stop rotating testimonials
        if (_binding != null && this::testimonialRunnable.isInitialized) {
            binding.cardTestimonial.removeCallbacks(testimonialRunnable)
        }

        logoAnimator?.cancel()
        logoAnimator = null
        super.onPause()
    }

    private fun setupRecyclerView() {
        // Initialize with empty list
        jobList = mutableListOf()
        displayList = mutableListOf()

        jobAdapter = JobAdapter(displayList)

        binding.rvJobs.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = jobAdapter
            isNestedScrollingEnabled = false
        }

        // Load jobs from API
        loadJobsFromApi()
    }

    /**
     * Fetch jobs from API
     */
    private fun loadJobsFromApi() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getJobs(authHeader)
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    val jobDataList = response.body()?.data
                    if (!jobDataList.isNullOrEmpty()) {
                        // Convert API response to Job UI model
                        val jobs = Job.fromApiResponseList(jobDataList)
                        jobList.clear()
                        jobList.addAll(jobs)
                        applyFilters()
                    } else {
                        // No jobs from API, use dummy data as fallback
                        loadDummyJobs()
                    }
                } else {
                    // API error, use dummy data as fallback
                    loadDummyJobs()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                if (_binding != null) {
                    // Network error, use dummy data as fallback
                    loadDummyJobs()
                }
            }
        }
    }

    /**
     * Load dummy jobs as fallback when API fails
     */
    private fun loadDummyJobs() {
        jobList.clear()
        jobList.addAll(getDummyJobs())
        applyFilters()
    }

    /**
     * Load cities from API for filter
     * GET /api/jobs/cities
     */
    private fun loadCitiesFromApi() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getCities()
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    val cities = response.body()?.data
                    if (!cities.isNullOrEmpty()) {
                        cityList.clear()
                        cityList.addAll(cities)
                        // Refresh city grid UI
                        setupCityGrid()
                        Log.d("HomeFragment", "Loaded ${cities.size} cities: $cities")
                    } else {
                        // Use fallback cities if API returns empty
                        loadFallbackCities()
                    }
                } else {
                    // API error, use fallback cities
                    loadFallbackCities()
                }
            } catch (e: Exception) {
                Log.e("HomeFragment", "Failed to load cities: ${e.message}")
                if (_binding != null) {
                    loadFallbackCities()
                }
            }
        }
    }

    /**
     * Load fallback cities when API fails
     */
    private fun loadFallbackCities() {
        cityList.clear()
        cityList.addAll(listOf(
            "Jakarta", "Bandung", "Surabaya", "Yogyakarta", "Semarang", "Malang"
        ))
        setupCityGrid()
    }

    /**
     * Load favorite status from API
     * GET /api/user/favorites
     * Update isSaved status for jobs that are favorited
     */
    private fun loadFavoriteStatus() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getFavorites(authHeader)
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    val favoriteList = response.body()?.data

                    // Clear and rebuild favorite IDs set
                    favoriteJobIds.clear()

                    if (!favoriteList.isNullOrEmpty()) {
                        // Extract job IDs from favorite list
                        favoriteList.forEach { favoriteItem ->
                            favoriteJobIds.add(favoriteItem.jobId)
                        }
                    }

                    // Update isSaved status for all jobs in jobList
                    updateJobsSavedStatus()

                    Log.d("HomeFragment", "Loaded ${favoriteJobIds.size} favorite jobs: $favoriteJobIds")
                }
            } catch (e: Exception) {
                Log.e("HomeFragment", "Failed to load favorites: ${e.message}")
            }
        }
    }

    /**
     * Update isSaved status untuk semua job berdasarkan favoriteJobIds
     */
    private fun updateJobsSavedStatus() {
        var hasChanges = false

        jobList.forEach { job ->
            val isFavorited = favoriteJobIds.contains(job.id)
            if (job.isSaved != isFavorited) {
                job.isSaved = isFavorited
                hasChanges = true
            }
        }

        displayList.forEach { job ->
            val isFavorited = favoriteJobIds.contains(job.id)
            if (job.isSaved != isFavorited) {
                job.isSaved = isFavorited
                hasChanges = true
            }
        }

        // Refresh adapter jika ada perubahan
        if (hasChanges) {
            jobAdapter.notifyDataSetChanged()
        }
    }

    /**
     * Load applied status from API
     * GET /api/user/applied
     * Update isApplied status for jobs that are applied
     */
    private fun loadAppliedStatus() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()

                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getAppliedJobs(authHeader)
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    val appliedList = response.body()?.data

                    // Clear and rebuild applied IDs set
                    appliedJobIds.clear()

                    if (!appliedList.isNullOrEmpty()) {
                        // Extract job IDs from applied list
                        appliedList.forEach { appliedItem ->
                            appliedJobIds.add(appliedItem.jobId)
                        }
                    }

                    // Update isApplied status for all jobs in jobList
                    updateJobsAppliedStatus()

                    Log.d("HomeFragment", "Loaded ${appliedJobIds.size} applied jobs: $appliedJobIds")
                }
            } catch (e: Exception) {
                Log.e("HomeFragment", "Failed to load applied jobs: ${e.message}")
            }
        }
    }

    /**
     * Update isApplied status untuk semua job berdasarkan appliedJobIds
     */
    private fun updateJobsAppliedStatus() {
        var hasChanges = false

        jobList.forEach { job ->
            val isApplied = appliedJobIds.contains(job.id)
            if (job.isApplied != isApplied) {
                job.isApplied = isApplied
                hasChanges = true
            }
        }

        displayList.forEach { job ->
            val isApplied = appliedJobIds.contains(job.id)
            if (job.isApplied != isApplied) {
                job.isApplied = isApplied
                hasChanges = true
            }
        }

        // Refresh adapter jika ada perubahan
        if (hasChanges) {
            jobAdapter.notifyDataSetChanged()
        }
    }

    private fun setupSearch() {
        binding.etSearch.doOnTextChanged { text, _, _, _ ->
            currentQuery = text?.toString().orEmpty()
            applyFilters()
        }
    }

    private fun setupFilterButtons() {
        val btnAll = binding.btnFilterAll
        val btnOnsite = binding.btnFilterOnsite
        val btnRemote = binding.btnFilterRemote

        val buttons = listOf(btnAll, btnOnsite, btnRemote)

        fun selectButton(selected: TextView) {
            buttons.forEach { btn ->
                if (btn == selected) {
                    btn.setBackgroundResource(R.drawable.bg_filter_selected)
                    btn.setTextColor(resources.getColor(R.color.white, null))
                } else {
                    btn.setBackgroundResource(R.drawable.bg_filter_unselected)
                    btn.setTextColor(resources.getColor(R.color.textPrimary, null))
                }
            }
        }

        btnAll.setOnClickListener {
            selectedFilter = "Semua"
            selectButton(btnAll)
            applyFilters()
        }

        btnOnsite.setOnClickListener {
            selectedFilter = "Onsite"
            selectButton(btnOnsite)
            applyFilters()
        }

        btnRemote.setOnClickListener {
            selectedFilter = "Remote"
            selectButton(btnRemote)
            applyFilters()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupFilterDrawer() {
        // Open drawer when filter button is clicked
        binding.btnFilter.setOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        // Close button
        binding.filterDrawer.btnCloseFilter.setOnClickListener {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }

        // Setup city grid
        setupCityGrid()

        // Reset button
        binding.filterDrawer.btnResetFilter.setOnClickListener {
            selectedCities.clear()
            updateCityGridUI()
            updateSelectedCountText()
        }

        // Apply button
        binding.filterDrawer.btnApplyFilter.setOnClickListener {
            applyFilters()
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }
    }

    private fun setupCityGrid() {
        val gridLayout = binding.filterDrawer.gridCities
        gridLayout.removeAllViews()

        cityList.forEach { city ->
            val itemView = layoutInflater.inflate(R.layout.item_city_filter, gridLayout, false)

            val tvCityName = itemView.findViewById<TextView>(R.id.tvCityName)
            val ivCityAction = itemView.findViewById<ImageView>(R.id.ivCityAction)
            val container = itemView.findViewById<LinearLayout>(R.id.cityItemContainer)

            tvCityName.text = city

            // Set grid layout params
            val params = GridLayout.LayoutParams()
            params.width = 0
            params.height = GridLayout.LayoutParams.WRAP_CONTENT
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            params.setMargins(4, 4, 4, 4)
            itemView.layoutParams = params

            // Update initial state
            updateCityItemUI(container, ivCityAction, selectedCities.contains(city))

            // Click listener
            itemView.setOnClickListener {
                if (selectedCities.contains(city)) {
                    selectedCities.remove(city)
                } else {
                    selectedCities.add(city)
                }
                updateCityItemUI(container, ivCityAction, selectedCities.contains(city))
                updateSelectedCountText()
            }

            gridLayout.addView(itemView)
        }

        updateSelectedCountText()
    }

    private fun updateCityItemUI(container: LinearLayout, iconView: ImageView, isSelected: Boolean) {
        if (isSelected) {
            container.setBackgroundResource(R.drawable.bg_city_selected)
            iconView.setImageResource(R.drawable.ic_cross)
        } else {
            container.setBackgroundResource(R.drawable.bg_city_unselected)
            iconView.setImageResource(R.drawable.ic_plus)
        }
    }

    private fun updateCityGridUI() {
        val gridLayout = binding.filterDrawer.gridCities
        for (i in 0 until gridLayout.childCount) {
            val itemView = gridLayout.getChildAt(i)
            val tvCityName = itemView.findViewById<TextView>(R.id.tvCityName)
            val ivCityAction = itemView.findViewById<ImageView>(R.id.ivCityAction)
            val container = itemView.findViewById<LinearLayout>(R.id.cityItemContainer)

            val city = tvCityName.text.toString()
            updateCityItemUI(container, ivCityAction, selectedCities.contains(city))
        }
    }

    private fun updateSelectedCountText() {
        val count = selectedCities.size
        binding.filterDrawer.tvSelectedCount.text = if (count == 0) {
            getString(R.string.filter_select_cities)
        } else {
            getString(R.string.filter_selected_count, count)
        }
    }

    private fun applyFilters() {
        val query = currentQuery.lowercase()

        val filtered = jobList.asSequence()
            .filter { job ->
                // search by title or company name
                job.jobTitle.lowercase().contains(query) ||
                    job.companyName.lowercase().contains(query)
            }
            .filter { job ->
                // type filter (Semua, Onsite, Remote)
                selectedFilter == "Semua" || job.jobType == selectedFilter
            }
            .filter { job ->
                // city filter (multi-select)
                if (selectedCities.isEmpty()) {
                    true // No city filter, show all
                } else {
                    selectedCities.any { city ->
                        job.location.contains(city, ignoreCase = true)
                    }
                }
            }
            .toList()

        updateList(filtered)
    }

    private fun updateList(list: List<Job>) {
        displayList.clear()
        displayList.addAll(list)
        jobAdapter.notifyDataSetChanged()
    }

    override fun onDestroyView() {
        if (_binding != null && this::testimonialRunnable.isInitialized) {
            binding.cardTestimonial.removeCallbacks(testimonialRunnable)
        }

        logoAnimator?.cancel()
        logoAnimator = null
        super.onDestroyView()
        _binding = null
    }

    private fun getDummyJobs(): MutableList<Job> {
        return mutableListOf(
            Job(1, "Android Developer", "PT Gawean Jaya", "Onsite", "Jakarta Selatan", "Rp 12.000.000", null, R.drawable.ic_company),
            Job(2, "UI/UX Designer", "Startup Keren", "Remote", "", "Rp 8.000.000", null, R.drawable.ic_company),
            Job(3, "Backend Developer", "Tech Nusantara", "Onsite", "Bandung", "Rp 15.000.000", null, R.drawable.ic_company),
            Job(4, "Frontend Developer", "Digital Solusi", "Onsite", "Surabaya", null, null, R.drawable.ic_company), // Gaji null
            Job(5, "Data Analyst", "PT Data Indonesia", "Remote", "", "Rp 10.000.000", null, R.drawable.ic_company),
            Job(6, "DevOps Engineer", "Cloud Tech", "Onsite", "Jakarta", "Rp 18.000.000", null, R.drawable.ic_company),
            Job(7, "Product Manager", "Startup Hebat", "Onsite", "Yogyakarta", "Rp 20.000.000", null, R.drawable.ic_company),
            Job(8, "QA Engineer", "Quality First", "Remote", "", null, null, R.drawable.ic_company), // Gaji null
            Job(9, "Mobile Developer", "App Maker", "Onsite", "Malang", "Rp 14.000.000", null, R.drawable.ic_company),
            Job(10, "Full Stack Developer", "Tech Corp", "Onsite", "Bandung", "Rp 16.000.000", null, R.drawable.ic_company)
        )
    }
}
