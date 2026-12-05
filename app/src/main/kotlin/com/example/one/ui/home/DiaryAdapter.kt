package com.example.one.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.one.R
import com.example.one.data.DiaryEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DiaryAdapter(
    private val items: MutableList<DiaryEntry>,
    private val onClick: (DiaryEntry) -> Unit,
    private val onLongClick: (DiaryEntry) -> Unit
) : RecyclerView.Adapter<DiaryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDay: TextView = view.findViewById(R.id.tvDay)
        val tvTitle: TextView = view.findViewById(R.id.tvTitle)
        val tvContent: TextView = view.findViewById(R.id.tvContent)
        val tvMood: TextView = view.findViewById(R.id.tvMood)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_diary, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = items[position]
        holder.tvDay.text = SimpleDateFormat("MM.dd", Locale.getDefault()).format(Date(entry.createdAt))
        holder.tvTitle.text = if (entry.title.isBlank()) "无标题" else entry.title
        holder.tvContent.text = entry.content
        if (entry.mood.isBlank()) {
            holder.tvMood.visibility = View.GONE
        } else {
            holder.tvMood.visibility = View.VISIBLE
            holder.tvMood.text = entry.mood
        }

        holder.itemView.setOnClickListener { onClick(entry) }
        holder.itemView.setOnLongClickListener {
            onLongClick(entry)
            true
        }
    }

    override fun getItemCount() = items.size
}
