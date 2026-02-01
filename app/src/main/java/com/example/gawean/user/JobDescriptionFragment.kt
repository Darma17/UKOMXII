package com.example.gawean.user

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.gawean.R
import com.example.gawean.data.model.JobDetailData
import com.example.gawean.databinding.FragmentJobDescriptionBinding

class JobDescriptionFragment : Fragment() {

    private var _binding: FragmentJobDescriptionBinding? = null
    private val binding get() = _binding!!

    private var jobDetail: JobDetailData? = null

    companion object {
        private const val ARG_JOB_DETAIL = "job_detail"

        fun newInstance(jobDetail: JobDetailData?): JobDescriptionFragment {
            val fragment = JobDescriptionFragment()
            fragment.jobDetail = jobDetail
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentJobDescriptionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        displayJobDescription()
    }

    private fun displayJobDescription() {
        jobDetail?.let { job ->
            // Job Description
            binding.tvDescription.text = job.deskripsi?.takeIf { it.isNotBlank() }
                ?: getString(R.string.no_description)

            // Bidang
            binding.tvBidang.text = job.bidang?.takeIf { it.isNotBlank() }
                ?: getString(R.string.data_not_available)

            // Jumlah Lowongan
            binding.tvJumlahLowongan.text = job.jumlahLowongan?.let {
                getString(R.string.vacancy_format, it)
            } ?: getString(R.string.data_not_available)

            // Jadwal Kerja
            binding.tvJadwalKerja.text = job.jadwalKerja?.takeIf { it.isNotBlank() }
                ?: getString(R.string.data_not_available)

            // Jam Kerja
            binding.tvJamKerja.text = job.jamKerja?.takeIf { it.isNotBlank() }
                ?: getString(R.string.data_not_available)

            // Skills
            val skills = job.skillYangDibutuhkan?.takeIf { it.isNotBlank() }
            if (skills != null) {
                // Format skills as bullet points if comma-separated
                val formattedSkills = skills.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString("\n") { "• $it" }
                binding.tvSkills.text = formattedSkills.ifEmpty { skills }
            } else {
                binding.tvSkills.text = getString(R.string.data_not_available)
            }
        } ?: run {
            // No job detail available
            binding.tvDescription.text = getString(R.string.no_description)
            binding.tvBidang.text = getString(R.string.data_not_available)
            binding.tvJumlahLowongan.text = getString(R.string.data_not_available)
            binding.tvJadwalKerja.text = getString(R.string.data_not_available)
            binding.tvJamKerja.text = getString(R.string.data_not_available)
            binding.tvSkills.text = getString(R.string.data_not_available)
        }
    }

    fun updateJobDetail(newJobDetail: JobDetailData?) {
        jobDetail = newJobDetail
        if (_binding != null) {
            displayJobDescription()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

