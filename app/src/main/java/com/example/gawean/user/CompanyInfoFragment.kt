package com.example.gawean.user

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import coil.load
import com.example.gawean.R
import com.example.gawean.data.model.CompanyData
import com.example.gawean.databinding.FragmentCompanyInfoBinding

class CompanyInfoFragment : Fragment() {

    private var _binding: FragmentCompanyInfoBinding? = null
    private val binding get() = _binding!!

    private var companyData: CompanyData? = null

    companion object {
        fun newInstance(companyData: CompanyData?): CompanyInfoFragment {
            val fragment = CompanyInfoFragment()
            fragment.companyData = companyData
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCompanyInfoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        displayCompanyInfo()
        setupClickListeners()
    }

    private fun displayCompanyInfo() {
        companyData?.let { company ->
            // Company Logo - using Coil
            if (!company.fotoProfile.isNullOrBlank()) {
                binding.ivCompanyLogo.load(company.fotoProfile) {
                    placeholder(R.drawable.dummyimage)
                    error(R.drawable.dummyimage)
                    crossfade(true)
                }
            } else {
                binding.ivCompanyLogo.setImageResource(R.drawable.dummyimage)
            }

            // Company Name
            binding.tvCompanyName.text = company.nama?.takeIf { it.isNotBlank() }
                ?: getString(R.string.data_not_available)

            // Company Email
            binding.tvCompanyEmail.text = company.email?.takeIf { it.isNotBlank() }
                ?: getString(R.string.data_not_available)

            // Company Description
            val description = company.companyProfile?.deskripsi?.takeIf { it.isNotBlank() }
            binding.tvCompanyDescription.text = description
                ?: getString(R.string.no_description)

            // Phone
            val phone = company.nomorTelepon?.takeIf { it.isNotBlank() }
            if (phone != null) {
                binding.layoutPhone.visibility = View.VISIBLE
                binding.tvPhone.text = phone
            } else {
                binding.layoutPhone.visibility = View.GONE
            }

            // Address
            val address = company.alamat?.takeIf { it.isNotBlank() }
            if (address != null) {
                binding.layoutAddress.visibility = View.VISIBLE
                binding.tvAddress.text = address
            } else {
                binding.layoutAddress.visibility = View.GONE
            }

            // Website
            val website = company.companyProfile?.website?.takeIf { it.isNotBlank() }
            if (website != null) {
                binding.layoutWebsite.visibility = View.VISIBLE
                binding.tvWebsite.text = website
            } else {
                binding.layoutWebsite.visibility = View.GONE
            }
        } ?: run {
            // No company data
            binding.ivCompanyLogo.setImageResource(R.drawable.dummyimage)
            binding.tvCompanyName.text = getString(R.string.data_not_available)
            binding.tvCompanyEmail.text = getString(R.string.data_not_available)
            binding.tvCompanyDescription.text = getString(R.string.no_description)
            binding.layoutPhone.visibility = View.GONE
            binding.layoutAddress.visibility = View.GONE
            binding.layoutWebsite.visibility = View.GONE
        }
    }

    private fun setupClickListeners() {
        // Phone click - open dialer
        binding.layoutPhone.setOnClickListener {
            companyData?.nomorTelepon?.let { phone ->
                val intent = Intent(Intent.ACTION_DIAL).apply {
                    data = Uri.parse("tel:$phone")
                }
                startActivity(intent)
            }
        }

        // Website click - open browser
        binding.layoutWebsite.setOnClickListener {
            companyData?.companyProfile?.website?.let { website ->
                var url = website
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    url = "https://$url"
                }
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                startActivity(intent)
            }
        }
    }

    fun updateCompanyData(newCompanyData: CompanyData?) {
        companyData = newCompanyData
        if (_binding != null) {
            displayCompanyInfo()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

