package com.example.gawean.user

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.gawean.R
import com.example.gawean.auth.LoginActivity
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.example.gawean.data.model.ProfileUser
import com.example.gawean.databinding.FragmentProfileBinding
import com.example.gawean.utils.FileUploadUtil
import com.example.gawean.utils.ImageStorageUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager

    // Track which field is currently picking image
    private var currentImageField: ImageField? = null

    // Store selected image URIs
    private var selectedProfileUri: Uri? = null
    private var selectedCVUri: Uri? = null
    private var selectedIjazahUri: Uri? = null
    private var selectedKTPUri: Uri? = null

    enum class ImageField {
        PROFILE, CV, IJAZAH, KTP
    }

    // Image picker launcher
    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { handleImageSelected(it) }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())

        setupProfileData()
        setupImageClickListeners()
        setupImageViewer()
        setupEditModal()
        setupLogout()
    }

    private fun setupProfileData() {
        // First load from local cache immediately
        loadFromCache()
        // Then try to refresh from API
        loadUserProfile()
    }

    private fun loadFromCache() {
        if (_binding == null) return

        // Load from SessionManager cache
        val nama = sessionManager.getUserNama()
        val email = sessionManager.getUserEmail()
        val phone = sessionManager.getUserPhone()
        val address = sessionManager.getUserAddress()
        val photoUrl = sessionManager.getUserPhoto()
        val localPhotoPath = sessionManager.getLocalProfilePhotoPath()

        // Set name
        binding.tvName.text = nama ?: "User"

        // Set email
        binding.tvEmail.text = email ?: "-"

        // Set phone number
        if (!phone.isNullOrEmpty()) {
            binding.tvPhone.text = phone
            binding.tvPhone.visibility = View.VISIBLE
        } else {
            binding.tvPhone.visibility = View.GONE
        }

        // Set address
        if (!address.isNullOrEmpty()) {
            binding.tvAddress.text = address
            binding.tvAddress.visibility = View.VISIBLE
        } else {
            binding.tvAddress.visibility = View.GONE
        }

        // Load profile photo with priority:
        // 1. Local file path (fastest)
        // 2. API URL
        // 3. Default drawable
        loadProfileImageWithPriority(localPhotoPath, photoUrl)
    }

    private fun loadUserProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()

                // Network call on IO dispatcher to prevent ANR
                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getUserProfile(authHeader)
                }

                // Check if binding is still valid
                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    val profileData = response.body()?.data
                    profileData?.let { data ->
                        val user = data.user

                        // Update cache with new data
                        updateCacheFromProfile(user)

                        // Set name
                        binding.tvName.text = user.nama

                        // Set email
                        binding.tvEmail.text = user.email

                        // Set phone number
                        if (!user.nomor_telepon.isNullOrEmpty()) {
                            binding.tvPhone.text = user.nomor_telepon
                            binding.tvPhone.visibility = View.VISIBLE
                        } else {
                            binding.tvPhone.visibility = View.GONE
                        }

                        // Set address
                        if (!user.alamat.isNullOrEmpty()) {
                            binding.tvAddress.text = user.alamat
                            binding.tvAddress.visibility = View.VISIBLE
                        } else {
                            binding.tvAddress.visibility = View.GONE
                        }

                        // Load and cache profile photo
                        val localPath = sessionManager.getLocalProfilePhotoPath()
                        loadProfileImageWithPriority(localPath, user.foto_profile)

                        // If API has photo and we don't have local copy, download and save
                        if (!user.foto_profile.isNullOrEmpty() && !ImageStorageUtil.fileExists(localPath)) {
                            downloadAndCacheProfileImage(user.foto_profile)
                        }

                        // --- New: load user_profile files (cv, ijazah, ktp) if exist ---
                        val baseUrl = ApiClient.BASE_URL.removeSuffix("/")
                        fun buildFullUrl(path: String?): String? {
                            if (path.isNullOrEmpty()) return null
                            return if (path.startsWith("http")) path else "$baseUrl/storage/$path"
                        }

                        val userProfile = data.user_profile
                        if (userProfile != null) {
                            // CV
                            val cvUrl = buildFullUrl(userProfile.cv)
                            if (!cvUrl.isNullOrEmpty()) {
                                // Show CV preview (if image) or file icon
                                try {
                                    binding.imgCV.load(cvUrl) { crossfade(true) }
                                    binding.imgCV.visibility = View.VISIBLE
                                } catch (_: Exception) {
                                    binding.imgCV.visibility = View.VISIBLE
                                    binding.imgCV.setImageResource(R.drawable.dummyimage)
                                }
                                binding.imgCV.setOnClickListener {
                                    openUrl(cvUrl)
                                }
                            } else {
                                binding.imgCV.visibility = View.GONE
                            }

                            // Ijazah
                            val ijazahUrl = buildFullUrl(userProfile.ijazah_terakhir)
                            if (!ijazahUrl.isNullOrEmpty()) {
                                try {
                                    binding.imgIjazah.load(ijazahUrl) { crossfade(true) }
                                    binding.imgIjazah.visibility = View.VISIBLE
                                } catch (_: Exception) {
                                    binding.imgIjazah.visibility = View.VISIBLE
                                    binding.imgIjazah.setImageResource(R.drawable.dummyimage)
                                }
                                binding.imgIjazah.setOnClickListener { openUrl(ijazahUrl) }
                            } else {
                                binding.imgIjazah.visibility = View.GONE
                            }

                            // KTP
                            val ktpUrl = buildFullUrl(userProfile.ktp)
                            if (!ktpUrl.isNullOrEmpty()) {
                                try {
                                    binding.imgKTP.load(ktpUrl) { crossfade(true) }
                                    binding.imgKTP.visibility = View.VISIBLE
                                } catch (_: Exception) {
                                    binding.imgKTP.visibility = View.VISIBLE
                                    binding.imgKTP.setImageResource(R.drawable.dummyimage)
                                }
                                binding.imgKTP.setOnClickListener { openUrl(ktpUrl) }
                            } else {
                                binding.imgKTP.visibility = View.GONE
                            }

                            // Pre-fill portfolio text if exists
                            if (!userProfile.portofolio.isNullOrEmpty()) {
                                val dialog = binding.editProfileDialog
                                dialog.etPortfolio.setText(userProfile.portofolio)
                            }
                        }

                        // --- End new file loading logic ---
                    }
                }
                // If API fails, data from cache is already displayed
            } catch (e: Exception) {
                Log.e(TAG, "Error loading profile: ${e.message}", e)
                // If network error, data from cache is already displayed
            }
        }
    }

    /**
     * Update cache dari ProfileUser
     */
    private fun updateCacheFromProfile(user: ProfileUser) {
        sessionManager.updateUserNama(user.nama)
        sessionManager.updateUserPhone(user.nomor_telepon)
        sessionManager.updateUserAddress(user.alamat)
        sessionManager.updateUserPhoto(user.foto_profile)
    }

    /**
     * Load profile image dengan prioritas:
     * 1. Local file path (jika ada dan valid)
     * 2. API URL (jika ada)
     * 3. Default drawable
     */
    private fun loadProfileImageWithPriority(localPath: String?, apiUrl: String?) {
        if (_binding == null) return

        when {
            // Priority 1: Local file
            ImageStorageUtil.fileExists(localPath) -> {
                Log.d(TAG, "Loading profile from local: $localPath")
                binding.imgProfile.load(File(localPath!!)) {
                    placeholder(R.drawable.ic_profile)
                    error(R.drawable.ic_profile)
                    crossfade(true)
                }
            }
            // Priority 2: API URL
            !apiUrl.isNullOrEmpty() -> {
                Log.d(TAG, "Loading profile from API: $apiUrl")
                loadProfileImage(apiUrl)
            }
            // Priority 3: Default drawable
            else -> {
                Log.d(TAG, "Using default profile image")
                binding.imgProfile.setImageResource(R.drawable.ic_profile)
            }
        }
    }

    private fun loadProfileImage(imageUrl: String) {
        if (_binding == null) return

        try {
            val baseUrl = ApiClient.BASE_URL.removeSuffix("/")
            val fullUrl = if (imageUrl.startsWith("http")) imageUrl else "$baseUrl/storage/$imageUrl"

            binding.imgProfile.load(fullUrl) {
                placeholder(R.drawable.ic_profile)
                error(R.drawable.ic_profile)
                crossfade(true)
            }
        } catch (e: Exception) {
            binding.imgProfile.setImageResource(R.drawable.ic_profile)
        }
    }

    /**
     * Download gambar dari API dan simpan ke local storage
     */
    private fun downloadAndCacheProfileImage(imageUrl: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val baseUrl = ApiClient.BASE_URL.removeSuffix("/")
                val fullUrl = if (imageUrl.startsWith("http")) imageUrl else "$baseUrl/storage/$imageUrl"

                val localPath = ImageStorageUtil.downloadAndSaveImage(
                    requireContext(),
                    fullUrl,
                    "profile_photo.jpg"
                )

                localPath?.let {
                    Log.d(TAG, "Profile image cached locally: $it")
                    sessionManager.saveLocalProfilePhotoPath(it)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error caching profile image: ${e.message}", e)
            }
        }
    }

    companion object {
        private const val TAG = "ProfileFragment"
    }

    private fun setupImageClickListeners() {
        // CV Image click
        binding.imgCV.setOnClickListener {
            showImageFullscreen(binding.imgCV)
        }

        // Ijazah Image click
        binding.imgIjazah.setOnClickListener {
            showImageFullscreen(binding.imgIjazah)
        }

        // KTP Image click
        binding.imgKTP.setOnClickListener {
            showImageFullscreen(binding.imgKTP)
        }

        // Edit button click - show edit modal
        binding.btnEdit.setOnClickListener {
            showEditModal()
        }
    }

    private fun setupImageViewer() {
        // Close viewer when clicking X button
        binding.btnCloseViewer.setOnClickListener {
            hideImageFullscreen()
        }

        // Close viewer when clicking outside the image
        binding.layoutImageViewer.setOnClickListener {
            hideImageFullscreen()
        }
    }

    private fun setupEditModal() {
        val dialog = binding.editProfileDialog

        // Image picker click listeners
        dialog.fieldFotoProfile.setOnClickListener {
            currentImageField = ImageField.PROFILE
            openImagePicker()
        }

        dialog.fieldCV.setOnClickListener {
            currentImageField = ImageField.CV
            openImagePicker()
        }

        dialog.fieldIjazah.setOnClickListener {
            currentImageField = ImageField.IJAZAH
            openImagePicker()
        }

        dialog.fieldKTP.setOnClickListener {
            currentImageField = ImageField.KTP
            openImagePicker()
        }

        // Cancel button
        dialog.btnCancelEdit.setOnClickListener {
            hideEditModal()
        }

        // Save button
        dialog.btnSaveEdit.setOnClickListener {
            saveProfile()
        }

        // Close modal when clicking outside
        binding.layoutEditModal.setOnClickListener {
            hideEditModal()
        }
    }

    private fun openImagePicker() {
        // Choose MIME type based on which field we are picking
        val mime = when (currentImageField) {
            ImageField.PROFILE -> "image/*" // profile photo: images only
            ImageField.CV, ImageField.IJAZAH, ImageField.KTP -> "*/*" // allow any file (pdf, doc, images)
            else -> "*/*"
        }
        imagePickerLauncher.launch(mime)
    }

    private fun handleImageSelected(uri: Uri) {
        val dialog = binding.editProfileDialog

        when (currentImageField) {
            ImageField.PROFILE -> {
                selectedProfileUri = uri
                dialog.imgPreviewProfile.setImageURI(uri)
                dialog.imgPreviewProfile.visibility = View.VISIBLE
                dialog.placeholderProfile.visibility = View.GONE
            }
            ImageField.CV -> {
                selectedCVUri = uri
                dialog.imgPreviewCV.setImageURI(uri)
                dialog.imgPreviewCV.visibility = View.VISIBLE
                dialog.placeholderCV.visibility = View.GONE
            }
            ImageField.IJAZAH -> {
                selectedIjazahUri = uri
                dialog.imgPreviewIjazah.setImageURI(uri)
                dialog.imgPreviewIjazah.visibility = View.VISIBLE
                dialog.placeholderIjazah.visibility = View.GONE
            }
            ImageField.KTP -> {
                selectedKTPUri = uri
                dialog.imgPreviewKTP.setImageURI(uri)
                dialog.imgPreviewKTP.visibility = View.VISIBLE
                dialog.placeholderKTP.visibility = View.GONE
            }
            null -> {}
        }
    }

    private fun saveProfile() {
        val dialog = binding.editProfileDialog
        val namaText = dialog.etNama.text.toString().trim()
        val teleponText = dialog.etEditPhone.text.toString().trim()
        val portfolioUrl = dialog.etPortfolio.text.toString().trim()

        // Validasi minimal
        if (namaText.isEmpty()) {
            Toast.makeText(requireContext(), "Nama tidak boleh kosong", Toast.LENGTH_SHORT).show()
            return
        }

        // Show loading
        dialog.btnSaveEdit.isEnabled = false
        dialog.btnSaveEdit.text = "Menyimpan..."

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()
                val context = requireContext()

                // Create request body parts
                val namaBody = FileUploadUtil.createTextRequestBody(namaText)
                val teleponBody = if (teleponText.isNotEmpty()) {
                    FileUploadUtil.createTextRequestBody(teleponText)
                } else null

                // Alamat
                val alamatText = dialog.etEditAlamat?.text?.toString()?.trim() ?: ""
                val alamatBody = if (alamatText.isNotEmpty()) FileUploadUtil.createTextRequestBody(alamatText) else null

                // Portofolio (text)
                val portofolioBody = if (portfolioUrl.isNotEmpty()) {
                    FileUploadUtil.createTextRequestBody(portfolioUrl)
                } else null

                // Create file parts
                val fotoProfilePart = selectedProfileUri?.let {
                    FileUploadUtil.createMultipartFromUri(context, it, "foto_profile")
                }
                val cvPart = selectedCVUri?.let {
                    FileUploadUtil.createMultipartFromUri(context, it, "cv")
                }
                val ijazahPart = selectedIjazahUri?.let {
                    FileUploadUtil.createMultipartFromUri(context, it, "ijazah_terakhir")
                }
                val ktpPart = selectedKTPUri?.let {
                    FileUploadUtil.createMultipartFromUri(context, it, "ktp")
                }

                // Network call
                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.updateProfile(
                        token = authHeader,
                        nama = namaBody,
                        nomorTelepon = teleponBody,
                        alamat = alamatBody,
                        fotoProfile = fotoProfilePart,
                        cv = cvPart,
                        ijazahTerakhir = ijazahPart,
                        ktp = ktpPart,
                        portofolio = portofolioBody,
                        sertifikatPendukung = null
                    )
                }

                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true) {
                    val data = response.body()?.data

                    // Save files to local storage
                    selectedProfileUri?.let { uri ->
                        val localPath = ImageStorageUtil.saveImageFromUri(
                            context, uri, "profile_photo.jpg"
                        )
                        localPath?.let {
                            sessionManager.saveLocalProfilePhotoPath(it)
                            Log.d(TAG, "Profile photo saved locally: $it")
                        }
                    }

                    selectedCVUri?.let { uri ->
                        val localPath = ImageStorageUtil.saveImageFromUri(
                            context, uri, "cv_document.jpg"
                        )
                        localPath?.let { sessionManager.saveLocalCVPath(it) }
                    }

                    selectedIjazahUri?.let { uri ->
                        val localPath = ImageStorageUtil.saveImageFromUri(
                            context, uri, "ijazah_document.jpg"
                        )
                        localPath?.let { sessionManager.saveLocalIjazahPath(it) }
                    }

                    selectedKTPUri?.let { uri ->
                        val localPath = ImageStorageUtil.saveImageFromUri(
                            context, uri, "ktp_document.jpg"
                        )
                        localPath?.let { sessionManager.saveLocalKTPPath(it) }
                    }

                    // Update UI with new data
                    data?.user?.let { user ->
                        binding.tvName.text = user.nama

                        if (!user.nomor_telepon.isNullOrEmpty()) {
                            binding.tvPhone.text = user.nomor_telepon
                            binding.tvPhone.visibility = View.VISIBLE
                        }

                        // Update cache
                        updateCacheFromProfile(user)
                    }

                    // Update profile images in main view
                    selectedProfileUri?.let {
                        val localPath = sessionManager.getLocalProfilePhotoPath()
                        loadProfileImageWithPriority(localPath, data?.user?.foto_profile)
                    }
                    selectedCVUri?.let { binding.imgCV.setImageURI(it) }
                    selectedIjazahUri?.let { binding.imgIjazah.setImageURI(it) }
                    selectedKTPUri?.let { binding.imgKTP.setImageURI(it) }

                    // Update portfolio link
                    if (portfolioUrl.isNotEmpty()) {
                        binding.tvPortfolioLink.text = portfolioUrl
                    }

                    Toast.makeText(requireContext(), "Profil berhasil disimpan", Toast.LENGTH_SHORT).show()
                    hideEditModal()
                } else {
                    val errorMsg = response.body()?.message ?: "Gagal menyimpan profil"
                    Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving profile: ${e.message}", e)
                if (_binding != null) {
                    Toast.makeText(
                        requireContext(),
                        "Terjadi kesalahan: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } finally {
                if (_binding != null) {
                    dialog.btnSaveEdit.isEnabled = true
                    dialog.btnSaveEdit.text = getString(R.string.btn_save_profile)
                }
            }
        }
    }

    private fun showEditModal() {
        // Reset modal state
        resetEditModalState()

        // Pre-fill current data
        prefillEditModal()

        binding.layoutEditModal.visibility = View.VISIBLE
    }

    /**
     * Pre-fill edit modal dengan data saat ini
     */
    private fun prefillEditModal() {
        val dialog = binding.editProfileDialog

        // Set current name
        val nama = sessionManager.getUserNama()
        dialog.etNama.setText(nama ?: "")

        // Set current phone
        val phone = sessionManager.getUserPhone()
        dialog.etEditPhone.setText(phone ?: "")

        // Set current address (ALAMAT)
        val address = sessionManager.getUserAddress()
        dialog.etEditAlamat.setText(address ?: "")

        // Load current profile photo if exists
        val localPath = sessionManager.getLocalProfilePhotoPath()
        val apiUrl = sessionManager.getUserPhoto()

        when {
            ImageStorageUtil.fileExists(localPath) -> {
                dialog.imgPreviewProfile.load(File(localPath!!)) {
                    crossfade(true)
                }
                dialog.imgPreviewProfile.visibility = View.VISIBLE
                dialog.placeholderProfile.visibility = View.GONE
            }
            !apiUrl.isNullOrEmpty() -> {
                val baseUrl = ApiClient.BASE_URL.removeSuffix("/")
                val fullUrl = if (apiUrl.startsWith("http")) apiUrl else "$baseUrl/storage/$apiUrl"
                dialog.imgPreviewProfile.load(fullUrl) {
                    crossfade(true)
                }
                dialog.imgPreviewProfile.visibility = View.VISIBLE
                dialog.placeholderProfile.visibility = View.GONE
            }
        }
    }

    private fun hideEditModal() {
        binding.layoutEditModal.visibility = View.GONE
    }

    private fun resetEditModalState() {
        val dialog = binding.editProfileDialog

        // Reset all previews and show placeholders
        dialog.imgPreviewProfile.visibility = View.GONE
        dialog.placeholderProfile.visibility = View.VISIBLE

        dialog.imgPreviewCV.visibility = View.GONE
        dialog.placeholderCV.visibility = View.VISIBLE

        dialog.imgPreviewIjazah.visibility = View.GONE
        dialog.placeholderIjazah.visibility = View.VISIBLE

        dialog.imgPreviewKTP.visibility = View.GONE
        dialog.placeholderKTP.visibility = View.VISIBLE

        dialog.etPortfolio.setText("")

        // Reset URIs
        selectedProfileUri = null
        selectedCVUri = null
        selectedIjazahUri = null
        selectedKTPUri = null
    }

    private fun showImageFullscreen(imageView: ImageView) {
        // Copy the drawable from clicked image to fullscreen viewer
        binding.imgFullscreen.setImageDrawable(imageView.drawable)
        binding.layoutImageViewer.visibility = View.VISIBLE
    }

    private fun hideImageFullscreen() {
        binding.layoutImageViewer.visibility = View.GONE
    }

    private fun setupLogout() {
        binding.btnLogout.setOnClickListener {
            showLogoutConfirmDialog()
        }
    }

    private fun showLogoutConfirmDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.logout_confirm_title)
            .setMessage(R.string.logout_confirm_message)
            .setPositiveButton(R.string.yes) { dialog, _ ->
                dialog.dismiss()
                performLogout()
            }
            .setNegativeButton(R.string.cancel) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun performLogout() {
        // Show loading state
        binding.btnLogout.visibility = View.GONE
        binding.layoutLogoutProgress.visibility = View.VISIBLE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val authHeader = sessionManager.getAuthHeader()

                // Network call on IO dispatcher to prevent ANR
                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.logout(authHeader)
                }

                if (response.isSuccessful && response.body()?.success == true) {
                    // Clear session
                    sessionManager.clearSession()

                    // Show success message
                    Toast.makeText(
                        requireContext(),
                        R.string.logout_success,
                        Toast.LENGTH_SHORT
                    ).show()

                    // Navigate to login
                    navigateToLogin()
                } else {
                    // Even if API fails, clear local session and redirect
                    sessionManager.clearSession()
                    navigateToLogin()
                }
            } catch (e: Exception) {
                // In case of network error, clear session locally anyway
                sessionManager.clearSession()

                Toast.makeText(
                    requireContext(),
                    R.string.logout_success,
                    Toast.LENGTH_SHORT
                ).show()

                navigateToLogin()
            }
        }
    }

    private fun navigateToLogin() {
        val intent = Intent(requireContext(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        activity?.finish()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // Helper to open file urls
    private fun openUrl(url: String?) {
        if (url.isNullOrEmpty()) return
        try {
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse(url)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Tidak bisa membuka file", Toast.LENGTH_SHORT).show()
        }
    }
}
