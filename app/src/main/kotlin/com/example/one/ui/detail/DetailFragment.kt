package com.example.one.ui.detail

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.one.R
import com.example.one.data.DiaryEntry
import com.example.one.data.DiaryStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetailFragment : Fragment() {

    private var diaryId: Long = -1L
    private var entry: DiaryEntry? = null

    private lateinit var tvMetaDate: TextView
    private lateinit var tvMetaWeatherMood: TextView
    private lateinit var tvMetaTags: TextView
    private lateinit var tvTitle: TextView
    private lateinit var tvContent: TextView
    private lateinit var ivFavorite: ImageView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_detail, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        diaryId = arguments?.getLong("diaryId", -1L) ?: -1L

        tvMetaDate = view.findViewById(R.id.tvMetaDate)
        tvMetaWeatherMood = view.findViewById(R.id.tvMetaWeatherMood)
        tvMetaTags = view.findViewById(R.id.tvMetaTags)
        tvTitle = view.findViewById(R.id.tvTitle)
        tvContent = view.findViewById(R.id.tvContent)
        ivFavorite = view.findViewById(R.id.ivFavorite)

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            findNavController().navigateUp()
        }
        view.findViewById<ImageButton>(R.id.btnMore).setOnClickListener { anchor ->
            showMoreMenu(anchor)
        }
        view.findViewById<View>(R.id.btnFavorite).setOnClickListener { toggleFavorite() }
        view.findViewById<View>(R.id.btnEdit).setOnClickListener { openEditor() }
        view.findViewById<View>(R.id.btnShare).setOnClickListener { shareEntry() }
    }

    override fun onResume() {
        super.onResume()
        loadEntry()
    }

    private fun loadEntry() {
        entry = DiaryStore.loadAll(requireContext()).find { it.id == diaryId }
        val e = entry
        if (e == null) {
            Toast.makeText(requireContext(), "日记不存在", Toast.LENGTH_SHORT).show()
            findNavController().navigateUp()
            return
        }
        render(e)
    }

    private fun render(e: DiaryEntry) {
        tvTitle.text = if (e.title.isBlank()) "无标题" else e.title
        tvContent.text = e.content
        tvMetaDate.text = SimpleDateFormat("M月d日 EEEE  HH:mm", Locale.CHINA).format(Date(e.createdAt))

        val weatherMood = buildString {
            if (e.weather.isNotBlank()) append("天气 ").append(e.weather)
            if (e.mood.isNotBlank()) {
                if (isNotEmpty()) append("    ")
                append("心情 ").append(e.mood)
            }
        }
        tvMetaWeatherMood.text = weatherMood
        tvMetaWeatherMood.visibility = if (weatherMood.isEmpty()) View.GONE else View.VISIBLE

        val tags = splitTags(e.tags)
        tvMetaTags.text = if (tags.isEmpty()) "" else "标签 " + tags.joinToString(" · ")
        tvMetaTags.visibility = if (tags.isEmpty()) View.GONE else View.VISIBLE

        val tint = if (e.favorite) R.color.accent_dark else R.color.text_secondary
        ivFavorite.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), tint))
    }

    private fun toggleFavorite() {
        val e = entry ?: return
        val all = DiaryStore.loadAll(requireContext(), includeDeleted = true)
        val index = all.indexOfFirst { it.id == e.id }
        if (index == -1) return
        all[index].favorite = !all[index].favorite
        DiaryStore.saveAll(requireContext(), all)
        entry = all[index]
        render(all[index])
    }

    private fun openEditor() {
        val e = entry ?: return
        val bundle = Bundle().apply { putLong("diaryId", e.id) }
        findNavController().navigate(R.id.nav_edit, bundle)
    }

    private fun shareEntry() {
        val e = entry ?: return
        val text = (if (e.title.isBlank()) "" else e.title + "\n\n") + e.content
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "分享日记"))
    }

    private fun showMoreMenu(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menu.add("编辑")
        popup.menu.add("删除")
        popup.setOnMenuItemClickListener { item ->
            when (item.title) {
                "编辑" -> openEditor()
                "删除" -> confirmDelete()
            }
            true
        }
        popup.show()
    }

    private fun confirmDelete() {
        AlertDialog.Builder(requireContext())
            .setTitle("删除日记")
            .setMessage("将移入回收站，可稍后恢复。")
            .setPositiveButton("删除") { _, _ ->
                DiaryStore.delete(requireContext(), diaryId)
                findNavController().navigateUp()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    companion object {
        fun splitTags(raw: String): List<String> =
            raw.split(Regex("[,，、\\s]+")).map { it.trim() }.filter { it.isNotEmpty() }
    }
}
