package com.example.gawean.company

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.gawean.R
import coil.load
import com.example.gawean.data.model.AcceptedApplicantItem

class CompanyAcceptedApplicantsAdapter(
    private var items: List<AcceptedApplicantItem>
) : RecyclerView.Adapter<CompanyAcceptedApplicantsAdapter.VH>() {

    fun updateData(newItems: List<AcceptedApplicantItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_accepted_applicant, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val applicant = items[position]
        holder.tvName.text = applicant.nama
        holder.tvEmail.text = applicant.email
        holder.tvPhone.text = applicant.nomor_telepon ?: "-"
        holder.tvAddress.text = applicant.alamat ?: "-"

        holder.ivAvatar.load(applicant.cv ?: applicant.ktp ?: applicant.ijazah_terakhir) {
            placeholder(R.drawable.ic_profile)
            error(R.drawable.ic_profile)
        }

        holder.itemView.setOnClickListener { view ->
            // Open mail app when card tapped
            val emailAddr = applicant.email
            if (!emailAddr.isNullOrBlank()) {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + emailAddr))
                try {
                    itViewContext(view).startActivity(intent)
                } catch (_: Exception) { }
            }
        }

        holder.tvPortfolio.setOnClickListener { _view ->
            val url = applicant.portfolio_link
            if (!url.isNullOrBlank()) {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    itViewContext(holder.itemView).startActivity(intent)
                } catch (_: Exception) { }
            }
        }
    }

    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val ivAvatar: ImageView = v.findViewById(R.id.ivApplicantAvatar)
        val tvName: TextView = v.findViewById(R.id.tvApplicantName)
        val tvEmail: TextView = v.findViewById(R.id.tvApplicantEmail)
        val tvPhone: TextView = v.findViewById(R.id.tvApplicantPhone)
        val tvAddress: TextView = v.findViewById(R.id.tvApplicantAddress)
        val tvPortfolio: TextView = v.findViewById(R.id.tvApplicantPortfolio)
    }
}

private fun itViewContext(view: View) = view.context
