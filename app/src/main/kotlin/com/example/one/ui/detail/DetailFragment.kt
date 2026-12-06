package com.example.one.ui.detail

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import com.example.one.ui.common.AppDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.one.R
import com.example.one.data.DiaryEntry
import com.example.one.data.DiaryStore
import java.io.File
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
    private lateinit var layoutImages: LinearLayout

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
        layoutImages = view.findViewById(R.id.layoutImages)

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
        renderContent(e)
        tvContent.visibility = if (e.content.isBlank()) View.GONE else View.VISIBLE
        tvMetaDate.text = SimpleDateFormat("M月d日 EEEE  HH:mm", Locale.CHINA).format(Date(e.updatedAt))
        renderImages(e.images)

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

    private fun renderContent(entry: DiaryEntry) {
        val content = SpannableString(entry.content)
        Regex("[☐☑]").findAll(entry.content).forEach { match ->
            val position = match.range.first
            content.setSpan(
                object : ClickableSpan() {
                    override fun onClick(widget: View) = toggleTodo(position)

                    override fun updateDrawState(drawState: TextPaint) {
                        super.updateDrawState(drawState)
                        drawState.isUnderlineText = false
                        drawState.color = ContextCompat.getColor(
                            requireContext(),
                            R.color.accent_dark
                        )
                    }
                },
                position,
                position + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        tvContent.text = content
        tvContent.movementMethod = LinkMovementMethod.getInstance()
        tvContent.highlightColor = Color.TRANSPARENT
    }

    private fun toggleTodo(position: Int) {
        val current = entry ?: return
        val all = DiaryStore.loadAll(requireContext(), includeDeleted = true)
        val stored = all.firstOrNull { it.id == current.id } ?: return
        val symbol = stored.content.getOrNull(position)
        val replacement = when (symbol) {
            '☐' -> '☑'
            '☑' -> '☐'
            else -> return
        }
        stored.content = stored.content.replaceRange(position, position + 1, replacement.toString())
        stored.updatedAt = System.currentTimeMillis()
        DiaryStore.saveAll(requireContext(), all)
        entry = stored
        render(stored)
    }

    private fun renderImages(paths: List<String>) {
        layoutImages.removeAllViews()
        val files = paths.map(::File).filter { it.exists() }
        layoutImages.visibility = if (files.isEmpty()) View.GONE else View.VISIBLE
        files.forEachIndexed { index, file ->
            val imageView = ImageView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(14) }
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = "便签图片 ${index + 1}"
                setImageURI(Uri.fromFile(file))
            }
            layoutImages.addView(imageView)
        }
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

    private fun togglePinned() {
        val e = entry ?: return
        val all = DiaryStore.loadAll(requireContext(), includeDeleted = true)
        val index = all.indexOfFirst { it.id == e.id }
        if (index == -1) return
        all[index].pinned = !all[index].pinned
        DiaryStore.saveAll(requireContext(), all)
        entry = all[index]
        Toast.makeText(
            requireContext(),
            if (all[index].pinned) "已置顶" else "已取消置顶",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun showMoreMenu(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menu.add(if (entry?.pinned == true) "取消置顶" else "置顶")
        popup.menu.add("编辑")
        popup.menu.add("删除")
        popup.setOnMenuItemClickListener { item ->
            when (item.title) {
                "置顶", "取消置顶" -> togglePinned()
                "编辑" -> openEditor()
                "删除" -> confirmDelete()
            }
            true
        }
        popup.show()
    }

    private fun confirmDelete() {
        AppDialog.builder(requireContext())
            .setTitle("删除日记")
            .setMessage("将移入回收站，可稍后恢复。")
            .setPositiveButton("删除") { _, _ ->
                DiaryStore.delete(requireContext(), diaryId)
                findNavController().navigateUp()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        fun splitTags(raw: String): List<String> =
            raw.split(Regex("[,，、\\s]+")).map { it.trim() }.filter { it.isNotEmpty() }
    }
}
