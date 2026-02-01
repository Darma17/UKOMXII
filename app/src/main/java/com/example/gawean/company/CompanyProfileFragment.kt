package com.example.gawean.company

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.gawean.R
import com.example.gawean.auth.LoginActivity
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.NestedScrollView
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody

class CompanyProfileFragment : Fragment() {
    private lateinit var sessionManager: SessionManager
    private var imagePickerLauncher: ActivityResultLauncher<String>? = null
    private var pickedImageUri: Uri? = null
    // dialog references for live preview
    private var currentEditDialog: AlertDialog? = null
    private var currentDialogImgPreview: android.widget.ImageView? = null
    private var currentDialogPlaceholder: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // register image picker (GetContent) for images
        imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            pickedImageUri = uri
            // if dialog open, update preview immediately
            try {
                if (uri != null) {
                    currentDialogImgPreview?.visibility = View.VISIBLE
                    currentDialogImgPreview?.setImageURI(uri)
                    currentDialogPlaceholder?.visibility = View.GONE
                }
            } catch (ex: Exception) {
                Log.w("CompanyProfile", "Failed to set preview image: ${ex.message}")
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_company_profile, container, false)
        sessionManager = SessionManager(requireContext())

        // Set default placeholders to '-' for all displayed fields so first load shows '-' for null values
        try {
            fun setDash(id: Int) {
                view.findViewById<android.widget.TextView?>(id)?.text = "-"
            }

            setDash(R.id.tvName)
            setDash(R.id.tvEmail)
            setDash(R.id.tvCompanyPhone)
            setDash(R.id.tvCompanyAddress)
            setDash(R.id.tvBidangUsaha)
            setDash(R.id.tvTahunBerdiri)
            setDash(R.id.tvVisi)
            setDash(R.id.tvMisi)
            setDash(R.id.tvLatarBelakang)
        } catch (e: Exception) {
            Log.w("CompanyProfile", "Failed to set initial placeholders: ${e.message}")
        }

        // Ensure logout button visible and progress hidden
        try {
            val btnLogout = view.findViewById<MaterialButton?>(R.id.btnLogout)
            btnLogout?.visibility = View.VISIBLE
            val logoutProgress = view.findViewById<LinearLayout?>(R.id.layoutLogoutProgress)
            logoutProgress?.visibility = View.GONE
            btnLogout?.setOnClickListener {
                lifecycleScope.launch {
                    try {
                        val token = sessionManager.getAuthHeader()
                        val response = ApiClient.apiService.logout(token)
                        if (response.isSuccessful && response.body()?.success == true) {
                            sessionManager.clearSession()
                            Toast.makeText(requireContext(), getString(R.string.logout_success), Toast.LENGTH_SHORT).show()
                            val intent = Intent(requireContext(), LoginActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                        } else {
                            Toast.makeText(requireContext(), getString(R.string.logout_failed), Toast.LENGTH_SHORT).show()
                        }
                    } catch (ex: Exception) {
                        ex.printStackTrace()
                        Toast.makeText(requireContext(), ex.message ?: getString(R.string.logout_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("CompanyProfile", "Logout UI setup failed: ${e.message}")
        }

        // edit button -> open dialog
        try {
            val btnEdit = view.findViewById<View>(R.id.btnEdit)
            btnEdit?.setOnClickListener {
                showEditCompanyDialog()
            }
        } catch (e: Exception) {
            Log.w("CompanyProfile", "Edit button setup failed: ${e.message}")
        }

        // Load company profile data and populate views
        loadCompanyProfile(view)

        // Apply WindowInsets to the NestedScrollView so logout button isn't covered by system bars
        try {
            val scrollView = view.findViewById<NestedScrollView>(R.id.scrollViewProfile)
            if (scrollView != null) {
                ViewCompat.setOnApplyWindowInsetsListener(scrollView) { v, insets ->
                    val sysInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                    // preserve existing bottom padding and add system inset + small extra so button sits above nav
                    val origBottom = v.paddingBottom
                    val extra = dpToPx(8)
                    v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, origBottom + sysInsets.bottom + extra)
                    // Also adjust logout button margin so it sits above navigation bar
                    try {
                        val btnLogout = view?.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnLogout)
                        if (btnLogout != null) {
                            val params = btnLogout.layoutParams
                            if (params is android.widget.FrameLayout.LayoutParams) {
                                params.bottomMargin = params.bottomMargin + sysInsets.bottom + extra
                                btnLogout.layoutParams = params
                            }
                        }
                    } catch (ignored: Exception) {
                    }
                    insets
                }
                // request apply so listener runs
                ViewCompat.requestApplyInsets(scrollView)
            }
        } catch (ex: Exception) {
            Log.w("CompanyProfile", "Insets apply failed: ${ex.message}")
        }

        return view
    }

    private fun showEditCompanyDialog() {
        val ctx = requireContext()
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_company, null)

        // find views
        val imgPreview = dialogView.findViewById<android.widget.ImageView>(R.id.imgPreviewCompany)
        val placeholder = dialogView.findViewById<View>(R.id.placeholderCompany)
        val fieldPhoto = dialogView.findViewById<View>(R.id.fieldCompanyPhoto)
        val etName = dialogView.findViewById<android.widget.EditText>(R.id.etCompanyName)
        val etPhone = dialogView.findViewById<android.widget.EditText>(R.id.etCompanyPhone)
        val etAddress = dialogView.findViewById<android.widget.EditText>(R.id.etCompanyAddress)
        val etBidang = dialogView.findViewById<android.widget.EditText>(R.id.etBidangUsaha)
        val actTahun = dialogView.findViewById<android.widget.AutoCompleteTextView>(R.id.actTahunBerdiri)
        val etVisi = dialogView.findViewById<android.widget.EditText>(R.id.etVisi)
        val etMisi = dialogView.findViewById<android.widget.EditText>(R.id.etMisi)
        val etLatar = dialogView.findViewById<android.widget.EditText>(R.id.etLatarBelakang)

        // keep refs for image picker callback
        currentDialogImgPreview = imgPreview
        currentDialogPlaceholder = placeholder

        // Prefill current values from the fragment views (if available)
        val root = view
        root?.let {
            val tvName = it.findViewById<android.widget.TextView>(R.id.tvName)
            val tvPhone = it.findViewById<android.widget.TextView>(R.id.tvCompanyPhone)
            val tvAddress = it.findViewById<android.widget.TextView>(R.id.tvCompanyAddress)

            etName.setText(tvName?.text ?: "")
            etPhone.setText(tvPhone?.text ?: "")
            etAddress.setText(tvAddress?.text ?: "")
        }

        // year suggestions: from current year down to 1950
        val years = (1950..java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)).toList().reversed().map { it.toString() }
        val adapter = android.widget.ArrayAdapter(ctx, android.R.layout.simple_dropdown_item_1line, years)
        actTahun.setAdapter(adapter)
        actTahun.setText(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString(), false)

        // photo picker
        fieldPhoto.setOnClickListener {
            // launch image picker
            imagePickerLauncher?.launch("image/*")
            // preview will be updated in callback
        }

        // if a pickedImageUri exists already, show it
        pickedImageUri?.let { uri ->
            try {
                imgPreview.visibility = View.VISIBLE
                placeholder.visibility = View.GONE
                imgPreview.setImageURI(uri)
            } catch (ex: Exception) {
                // ignore
            }
        }

        val dialog = AlertDialog.Builder(ctx)
            .setView(dialogView)
            .create()

        currentEditDialog = dialog
        dialog.setOnDismissListener {
            // clear refs
            currentEditDialog = null
            currentDialogImgPreview = null
            currentDialogPlaceholder = null
        }

        // wire cancel/save
        dialogView.findViewById<android.widget.Button>(R.id.btnCancelCompany).setOnClickListener {
            dialog.dismiss()
        }
        val btnSave = dialogView.findViewById<android.widget.Button>(R.id.btnSaveCompany)
        val btnCancel = dialogView.findViewById<android.widget.Button>(R.id.btnCancelCompany)
        val saveProgressLayout = dialogView.findViewById<View?>(R.id.layoutSaveProgressCompany)

        btnSave.setOnClickListener {
            // copy values back to fragment views (no backend save implemented here)
            val rootView = view
            rootView?.findViewById<android.widget.TextView>(R.id.tvName)?.text = etName.text.toString()
            rootView?.findViewById<android.widget.TextView>(R.id.tvCompanyPhone)?.text = etPhone.text.toString()
            rootView?.findViewById<android.widget.TextView>(R.id.tvCompanyAddress)?.text = etAddress.text.toString()
            rootView?.findViewById<android.widget.TextView>(R.id.tvBidangUsaha)?.text = etBidang.text.toString()
            // set other fields if required

            // if image picked, set to main profile image
            pickedImageUri?.let { uri ->
                rootView?.findViewById<android.widget.ImageView>(R.id.imgCompanyProfile)?.setImageURI(uri)
            }

            // call API to save company profile
            lifecycleScope.launch {
                // Show progress, disable buttons
                withContext(Dispatchers.Main) {
                    saveProgressLayout?.visibility = View.VISIBLE
                    btnSave.isEnabled = false
                    btnCancel.isEnabled = false
                }
                try {
                    val token = SessionManager(requireContext()).getAuthHeader()

                    // prepare parts
                    fun toPart(value: String?): RequestBody? = value?.toRequestBody("text/plain".toMediaTypeOrNull())

                    var imagePart: MultipartBody.Part? = null
                    pickedImageUri?.let { uri ->
                        // convert uri to file/stream
                        val inputStream = requireContext().contentResolver.openInputStream(uri)
                        inputStream?.let { ins ->
                            val bytes = ins.readBytes()
                            val requestFile = bytes.toRequestBody("image/*".toMediaTypeOrNull())
                            imagePart = MultipartBody.Part.createFormData("foto_profile", "profile.jpg", requestFile)
                        }
                    }

                    val namaPart = toPart(etName.text.toString().takeIf { it.isNotBlank() })
                    val phonePart = toPart(etPhone.text.toString().takeIf { it.isNotBlank() })
                    val alamatPart = toPart(etAddress.text.toString().takeIf { it.isNotBlank() })
                    val tahunPart = toPart(actTahun.text.toString().takeIf { it.isNotBlank() })
                    val bidangPart = toPart(etBidang.text.toString().takeIf { it.isNotBlank() })
                    val latarPart = toPart(etLatar.text.toString().takeIf { it.isNotBlank() })
                    val visiPart = toPart(etVisi.text.toString().takeIf { it.isNotBlank() })
                    val misiPart = toPart(etMisi.text.toString().takeIf { it.isNotBlank() })

                    val response = withContext(Dispatchers.IO) {
                        ApiClient.apiService.updateCompanyProfile(
                            token,
                            namaPart,
                            phonePart,
                            alamatPart,
                            imagePart,
                            tahunPart,
                            bidangPart,
                            latarPart,
                            visiPart,
                            misiPart
                        )
                    }

                    if (response.isSuccessful && response.body()?.success == true) {
                        // update UI and session
                        val data = response.body()?.data
                        data?.user?.let { u ->
                            rootView?.findViewById<android.widget.TextView>(R.id.tvName)?.text = u.nama
                            rootView?.findViewById<android.widget.TextView>(R.id.tvCompanyPhone)?.text = u.nomor_telepon
                            rootView?.findViewById<android.widget.TextView>(R.id.tvCompanyAddress)?.text = u.alamat
                            // update session
                            SessionManager(requireContext()).updateUserNama(u.nama)
                            SessionManager(requireContext()).updateUserPhone(u.nomor_telepon)
                            SessionManager(requireContext()).updateUserAddress(u.alamat)
                            // update photo url in session if backend returned full path
                            u.foto_profile?.let { SessionManager(requireContext()).updateUserPhoto(it) }
                        }

                        // update company fields in UI
                        data?.company_profile?.let { cp ->
                            rootView?.findViewById<android.widget.TextView>(R.id.tvBidangUsaha)?.text = cp.bidang_usaha ?: "-"
                            rootView?.findViewById<android.widget.TextView>(R.id.tvTahunBerdiri)?.text = cp.tahun_berdiri?.toString() ?: "-"
                            rootView?.findViewById<android.widget.TextView>(R.id.tvVisi)?.text = cp.visi ?: "-"
                            rootView?.findViewById<android.widget.TextView>(R.id.tvMisi)?.text = cp.misi ?: "-"
                            rootView?.findViewById<android.widget.TextView>(R.id.tvLatarBelakang)?.text = cp.latar_belakang ?: "-"
                        }

                        withContext(Dispatchers.Main) {
                            dialog.dismiss()
                            Toast.makeText(ctx, response.body()?.message ?: "Berhasil disimpan", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(ctx, "Gagal menyimpan: ${response.code()}", Toast.LENGTH_SHORT).show()
                            // hide progress and re-enable
                            saveProgressLayout?.visibility = View.GONE
                            btnSave.isEnabled = true
                            btnCancel.isEnabled = true
                        }
                    }
                } catch (ex: Exception) {
                    ex.printStackTrace()
                    withContext(Dispatchers.Main) {
                        Toast.makeText(ctx, "Error: ${ex.message}", Toast.LENGTH_SHORT).show()
                        saveProgressLayout?.visibility = View.GONE
                        btnSave.isEnabled = true
                        btnCancel.isEnabled = true
                    }
                }
            }
         }

        dialog.show()
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density + 0.5f).toInt()
    }

    private fun loadCompanyProfile(root: View) {
        lifecycleScope.launch {
            try {
                val token = sessionManager.getAuthHeader()
                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getCompanyProfile(token)
                }

                if (response.isSuccessful && response.body()?.success == true) {
                    val payload = response.body()?.data
                    payload?.let { data ->
                        val user = data.user
                        val company = data.company_profile

                        // Find views (try primary ids) and set with '-' when null/blank
                        val tvName = root.findViewById<android.widget.TextView?>(R.id.tvName)
                            ?: root.findViewById(R.id.tvCompanyName)
                        val tvEmail = root.findViewById<android.widget.TextView?>(R.id.tvEmail)
                            ?: root.findViewById(R.id.tvCompanyEmail)
                        val tvPhone = root.findViewById<android.widget.TextView?>(R.id.tvCompanyPhone)
                        val tvAddress = root.findViewById<android.widget.TextView?>(R.id.tvCompanyAddress)

                        tvName?.text = user.nama?.takeIf { it.isNotBlank() } ?: "-"
                        tvEmail?.text = user.email?.takeIf { it.isNotBlank() } ?: "-"
                        tvPhone?.text = user.nomor_telepon?.takeIf { it.isNotBlank() } ?: "-"
                        tvAddress?.text = user.alamat?.takeIf { it.isNotBlank() } ?: "-"

                        // Load profile image
                        val imgView = root.findViewById<android.widget.ImageView>(R.id.imgCompanyProfile)
                        val baseUrl = ApiClient.BASE_URL.removeSuffix("/")
                        val photoUrl = user.foto_profile
                        val fullPhotoUrl = if (!photoUrl.isNullOrEmpty()) {
                            if (photoUrl.startsWith("http")) photoUrl else "$baseUrl/storage/$photoUrl"
                        } else null

                        if (!fullPhotoUrl.isNullOrEmpty()) {
                            try {
                                imgView.load(fullPhotoUrl) { crossfade(true); placeholder(R.drawable.ic_profile); error(R.drawable.ic_profile) }
                            } catch (e: Exception) {
                                imgView.setImageResource(R.drawable.ic_profile)
                            }
                        } else {
                            imgView.setImageResource(R.drawable.ic_profile)
                        }

                        // Populate company info fields from company payload, use '-' for null/blank
                        root.findViewById<android.widget.TextView>(R.id.tvBidangUsaha)?.text = company?.bidang_usaha?.takeIf { it.isNotBlank() } ?: "-"
                        root.findViewById<android.widget.TextView>(R.id.tvTahunBerdiri)?.text = company?.tahun_berdiri?.toString() ?: "-"
                        root.findViewById<android.widget.TextView>(R.id.tvVisi)?.text = company?.visi?.takeIf { it.isNotBlank() } ?: "-"
                        root.findViewById<android.widget.TextView>(R.id.tvMisi)?.text = company?.misi?.takeIf { it.isNotBlank() } ?: "-"
                        root.findViewById<android.widget.TextView>(R.id.tvLatarBelakang)?.text = company?.latar_belakang?.takeIf { it.isNotBlank() } ?: "-"

                        // Ensure logout button is visible by scrolling to bottom after data binds
                        try {
                            val scrollView = root.findViewById<androidx.core.widget.NestedScrollView>(R.id.scrollViewProfile)
                            scrollView?.post {
                                scrollView.fullScroll(View.FOCUS_DOWN)
                            }
                        } catch (ex: Exception) {
                            // ignore, non-critical
                        }

                    }
                } else {
                    Log.w("CompanyProfile", "Failed to load company profile: ${response.code()} ${response.message()}")
                }

             } catch (e: Exception) {
                 Log.e("CompanyProfile", "Error loading profile: ${e.message}", e)
             }
         }
     }

}
