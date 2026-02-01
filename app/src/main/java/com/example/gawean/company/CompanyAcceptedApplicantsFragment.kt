package com.example.gawean.company

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.gawean.R
import com.example.gawean.data.api.ApiClient
import com.example.gawean.data.local.SessionManager
import com.example.gawean.data.model.AcceptedApplicantItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CompanyAcceptedApplicantsFragment : Fragment() {

    private lateinit var sessionManager: SessionManager
    private var jobId: Int = 0
    private var jobTitle: String? = null

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmpty: TextView
    private lateinit var adapter: CompanyAcceptedApplicantsAdapter

    companion object {
        fun newInstance(jobId: Int, jobTitle: String?): CompanyAcceptedApplicantsFragment {
            val frag = CompanyAcceptedApplicantsFragment()
            val args = Bundle()
            args.putInt("job_id", jobId)
            args.putString("job_title", jobTitle)
            frag.arguments = args
            return frag
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = SessionManager(requireContext())
        arguments?.let {
            jobId = it.getInt("job_id", 0)
            jobTitle = it.getString("job_title")
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_company_accepted_applicants, container, false)
        recyclerView = view.findViewById(R.id.recyclerAcceptedApplicants)
        progressBar = view.findViewById(R.id.progressLoading)
        tvEmpty = view.findViewById(R.id.tvEmpty)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        adapter = CompanyAcceptedApplicantsAdapter(emptyList())
        recyclerView.adapter = adapter

        loadAcceptedApplicants()

        return view
    }

    private fun loadAcceptedApplicants() {
        lifecycleScope.launch {
            progressBar.visibility = View.VISIBLE
            try {
                val token = sessionManager.getAuthHeader()
                val resp = withContext(Dispatchers.IO) { ApiClient.apiService.getJobAcceptedApplicants(token, jobId) }
                Log.d("CompanyAccepted", "response code=${resp.code()} body=${resp.body()} success=${resp.isSuccessful}")

                if (resp.isSuccessful && resp.body()?.success == true) {
                    val data = resp.body()?.data ?: emptyList()
                    if (data.isEmpty()) {
                        tvEmpty.visibility = View.VISIBLE
                        recyclerView.visibility = View.GONE
                    } else {
                        tvEmpty.visibility = View.GONE
                        recyclerView.visibility = View.VISIBLE
                        val items = data.map {
                            AcceptedApplicantItem(
                                id = it.id,
                                user_id = it.user_id,
                                nama = it.nama,
                                email = it.email,
                                nomor_telepon = it.nomor_telepon ?: "-",
                                alamat = it.alamat ?: "-",
                                cv = it.cv,
                                ktp = it.ktp,
                                ijazah_terakhir = it.ijazah_terakhir,
                                portfolio_link = it.portfolio_link,
                                accepted_at = it.accepted_at
                            )
                        }
                        adapter.updateData(items)
                    }
                } else {
                    Log.e("CompanyAccepted", "failed load: code=${resp.code()} error=${resp.errorBody()} body=${resp.body()}")
                    tvEmpty.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                }
            } catch (e: Exception) {
                Log.e("CompanyAccepted", "exception loadAcceptedApplicants", e)
                tvEmpty.visibility = View.VISIBLE
                recyclerView.visibility = View.GONE
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }
}
