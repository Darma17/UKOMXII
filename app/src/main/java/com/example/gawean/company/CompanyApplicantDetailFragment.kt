package com.example.gawean.company

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

class CompanyApplicantDetailFragment : Fragment() {
    private lateinit var sessionManager: SessionManager
    private var jobId: Int = 0
    private var applicantId: Int = 0
    private val TAG = "ApplicantDetail"

    companion object {
        private const val ARG_JOB_ID = "job_id"
        private const val ARG_APPLICANT_ID = "applicant_id"

        fun newInstance(jobId: Int, applicantId: Int): CompanyApplicantDetailFragment {
            val frag = CompanyApplicantDetailFragment()
            val args = Bundle()
            args.putInt(ARG_JOB_ID, jobId)
            args.putInt(ARG_APPLICANT_ID, applicantId)
            frag.arguments = args
            return frag
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            jobId = it.getInt(ARG_JOB_ID)
            applicantId = it.getInt(ARG_APPLICANT_ID)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_company_applicant_detail, container, false)
        sessionManager = SessionManager(requireContext())

        Log.d(TAG, "onCreateView - fragment created for jobId=$jobId applicantId=$applicantId")
        Toast.makeText(requireContext(), "Membuka detail pelamar...", Toast.LENGTH_SHORT).show()

        val btnBack = view.findViewById<ImageView>(R.id.btnBack)
        btnBack.setOnClickListener {
            requireActivity().supportFragmentManager.popBackStack()
        }

        loadDetail(view)

        return view
    }

    private fun loadDetail(root: View) {
        lifecycleScope.launch {
            try {
                val token = sessionManager.getAuthHeader()
                val response = withContext(Dispatchers.IO) {
                    ApiClient.apiService.getApplicantDetail(token, jobId, applicantId)
                }

                if (response.isSuccessful && response.body()?.success == true) {
                    val data = response.body()?.data
                    if (data != null) {
                        Log.d(TAG, "loadDetail - data received for applicant id=$applicantId: ${data.nama}")
                        root.findViewById<TextView>(R.id.tvApplicantName).text = data.nama ?: "-"
                        root.findViewById<TextView>(R.id.tvApplicantEmail).text = data.email ?: "-"
                        root.findViewById<TextView>(R.id.tvApplicantPhone).text = data.nomor_telepon ?: "-"
                        root.findViewById<TextView>(R.id.tvApplicantAddress).text = data.alamat ?: "-"
                        root.findViewById<TextView>(R.id.tvApplicantStatus).text = "Status: ${data.status}"

                        val profileImg = root.findViewById<ImageView>(R.id.imgApplicantProfile)
                        val baseUrl = "http://192.168.30.101:8000/"
                        val photo = data.foto_profile
                        val fullPhoto = if (!photo.isNullOrEmpty()) if (photo.startsWith("http")) photo else baseUrl + "storage/" + photo else null
                        if (!fullPhoto.isNullOrEmpty()) profileImg.load(fullPhoto) { placeholder(R.drawable.ic_profile); error(R.drawable.ic_profile) }

                        // documents
                        val imgCv = root.findViewById<ImageView>(R.id.imgCv)
                        val imgIjazah = root.findViewById<ImageView>(R.id.imgIjazah)
                        val imgKtp = root.findViewById<ImageView>(R.id.imgKtp)
                        val imgCert1 = root.findViewById<ImageView>(R.id.imgCert1)
                        val imgCert2 = root.findViewById<ImageView>(R.id.imgCert2)

                        val profile = data.profile
                        if (profile != null) {
                            profile.cv?.let { imgCv.load(it) { placeholder(R.drawable.ic_file); error(R.drawable.ic_file) } }
                            profile.ijazah_terakhir?.let { imgIjazah.load(it) { placeholder(R.drawable.ic_file); error(R.drawable.ic_file) } }
                            profile.ktp?.let { imgKtp.load(it) { placeholder(R.drawable.ic_file); error(R.drawable.ic_file) } }

                            val certs = profile.certificates ?: emptyList()
                            if (certs.isNotEmpty()) imgCert1.load(certs.getOrNull(0)?.file ?: "") { placeholder(R.drawable.ic_file); error(R.drawable.ic_file) }
                            if (certs.size > 1) imgCert2.load(certs.getOrNull(1)?.file ?: "") { placeholder(R.drawable.ic_file); error(R.drawable.ic_file) }
                        }

                        Toast.makeText(requireContext(), "Detail pelamar dimuat", Toast.LENGTH_SHORT).show()

                    } else {
                        Toast.makeText(requireContext(), "Data pelamar kosong", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val err = response.errorBody()?.string()
                    Log.e(TAG, "loadDetail failed: code=${response.code()} err=$err")
                    Toast.makeText(requireContext(), "Gagal mengambil detail pelamar", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "loadDetail exception", e)
                e.printStackTrace()
                Toast.makeText(requireContext(), "Terjadi kesalahan jaringan", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
