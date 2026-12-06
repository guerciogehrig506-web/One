package com.example.one.ui.home

import android.net.Uri
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.one.R
import com.example.one.data.DiaryEntry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DiaryAdapter(
    private val items: MutableList<DiaryEntry>,
    private val onClick: (DiaryEntry) -> Unit,
    private val onLongClick: (DiaryEntry) -> Unit
) : RecyclerView.Adapter<DiaryAdapter.ViewHolder>() {

    private var gridMode = false

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivThumbnail: ImageView = view.findViewById(R.id.ivThumbnail)
        val ivPinned: ImageView = view.findViewById(R.id.ivPinned)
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
        holder.tvDay.text = formatDate(entry.updatedAt)
        holder.tvTitle.text = entry.title.ifBlank { "无标题" }
        holder.tvTitle.maxLines = if (gridMode) 2 else 1
        holder.tvContent.text = entry.content
        holder.tvContent.maxLines = if (gridMode) 7 else 3
        holder.tvContent.isVisible = entry.content.isNotBlank()
        holder.ivPinned.isVisible = entry.pinned
        holder.tvMood.isVisible = entry.mood.isNotBlank()
        holder.tvMood.text = entry.mood

        val image = entry.images.firstOrNull()?.let(::File)?.takeIf(File::exists)
        holder.ivThumbnail.isVisible = image != null
        if (image != null) {
            holder.ivThumbnail.layoutParams = holder.ivThumbnail.layoutParams.apply {
                height = dp(holder, if (gridMode) 112 else 180)
            }
            holder.ivThumbnail.setImageURI(Uri.fromFile(image))
        } else {
            holder.ivThumbnail.setImageDrawable(null)
        }

        holder.itemView.setOnClickListener { onClick(entry) }
        holder.itemView.setOnLongClickListener {
            onLongClick(entry)
            true
        }
    }

    override fun getItemCount() = items.size

    fun setGridMode(enabled: Boolean) {
        if (gridMode == enabled) return
        gridMode = enabled
        notifyDataSetChanged()
    }

    private fun formatDate(timestamp: Long): String {
        val pattern = when {
            DateUtils.isToday(timestamp) -> "HH:mm"
            isCurrentYear(timestamp) -> "M月d日"
            else -> "yyyy年M月d日"
        }
        return SimpleDateFormat(pattern, Locale.CHINA).format(Date(timestamp))
    }

    private fun isCurrentYear(timestamp: Long): Boolean {
        val now = Calendar.getInstance()
        val date = Calendar.getInstance().apply { timeInMillis = timestamp }
        return now.get(Calendar.YEAR) == date.get(Calendar.YEAR)
    }

    private fun dp(holder: ViewHolder, value: Int): Int =
        (value * holder.itemView.resources.displayMetrics.density).toInt()
}
