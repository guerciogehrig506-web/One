package com.example.one.ui.home

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.InputFilter
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.one.R
import com.example.one.data.DiaryEntry
import com.example.one.data.DiaryStore
import com.example.one.ui.common.AppDialog
import com.google.android.material.textfield.TextInputEditText
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EditFragment : Fragment() {

    private lateinit var etTitle: EditText
    private lateinit var etContent: EditText
    private lateinit var chipWeather: TextView
    private lateinit var chipMood: TextView
    private lateinit var chipTags: TextView
    private lateinit var tvWordCount: TextView
    private lateinit var tvEditDate: TextView
    private lateinit var imageStrip: View
    private lateinit var layoutImages: LinearLayout

    private var diaryId: Long = -1L
    private var existingEntry: DiaryEntry? = null
    private var weather = ""
    private var mood = ""
    private var tags = ""
    private val images = mutableListOf<String>()

    private val pickImages = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val context = context ?: return@registerForActivityResult
        var failedCount = 0
        uris.forEach { uri ->
            val path = DiaryStore.importImage(context, uri)
            if (path == null) failedCount++ else images.add(path)
        }
        renderImages()
        if (failedCount > 0) {
            Toast.makeText(context, "$failedCount 张图片导入失败", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_edit, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        etTitle = view.findViewById(R.id.etTitle)
        etContent = view.findViewById(R.id.etContent)
        chipWeather = view.findViewById(R.id.chipWeather)
        chipMood = view.findViewById(R.id.chipMood)
        chipTags = view.findViewById(R.id.chipTags)
        tvWordCount = view.findViewById(R.id.tvWordCount)
        tvEditDate = view.findViewById(R.id.tvEditDate)
        imageStrip = view.findViewById(R.id.imageStrip)
        layoutImages = view.findViewById(R.id.layoutImages)

        diaryId = arguments?.getLong("diaryId", -1L) ?: -1L
        if (diaryId != -1L) {
            existingEntry = DiaryStore.loadAll(requireContext()).find { it.id == diaryId }
            existingEntry?.let {
                etTitle.setText(it.title)
                etContent.setText(it.content)
                weather = it.weather
                mood = it.mood
                tags = it.tags
                images.addAll(it.images)
            }
        }
        view.findViewById<TextView>(R.id.tvNavTitle).text =
            if (existingEntry != null) "编辑便签" else "新建便签"
        tvEditDate.text = SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(
            Date(existingEntry?.createdAt ?: System.currentTimeMillis())
        )
        refreshChips()
        renderImages()
        updateWordCount()
        etContent.doAfterTextChanged {
            updateWordCount()
            keepCursorVisible()
        }
        applyKeyboardInsets(view)

        view.findViewById<View>(R.id.btnCancel).setOnClickListener { save(showToast = false) }
        view.findViewById<View>(R.id.btnSave).setOnClickListener { save(showToast = true) }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            save(showToast = false)
        }

        chipWeather.setOnClickListener {
            showSingleChoice("天气", arrayOf("晴", "多云", "阴", "雨", "雪"), weather) {
                weather = it
                refreshChips()
            }
        }
        chipMood.setOnClickListener {
            showSingleChoice("心情", arrayOf("平静", "专注", "放松", "焦虑", "低落"), mood) {
                mood = it
                refreshChips()
            }
        }
        chipTags.setOnClickListener { showTagDialog() }

        view.findViewById<View>(R.id.fmtImage).setOnClickListener {
            pickImages.launch(arrayOf("image/*"))
        }
        view.findViewById<View>(R.id.fmtTitle).setOnClickListener { insertMarker("## ") }
        view.findViewById<View>(R.id.fmtList).setOnClickListener { insertMarker("• ") }
        view.findViewById<View>(R.id.fmtTodo).setOnClickListener { insertMarker("☐ ") }
        view.findViewById<View>(R.id.fmtQuote).setOnClickListener { insertMarker("> ") }
    }

    private fun refreshChips() {
        chipWeather.text = "天气 · " + weather.ifBlank { "未填写" }
        chipMood.text = "心情 · " + mood.ifBlank { "未填写" }
        chipTags.text = "标签 · " + tags.ifBlank { "未填写" }
        chipWeather.setBackgroundResource(if (weather.isBlank()) R.drawable.bg_capsule else R.drawable.bg_tag)
        chipMood.setBackgroundResource(if (mood.isBlank()) R.drawable.bg_capsule else R.drawable.bg_tag)
        chipTags.setBackgroundResource(if (tags.isBlank()) R.drawable.bg_capsule else R.drawable.bg_tag)
    }

    private fun updateWordCount() {
        tvWordCount.text = "${etContent.text?.length ?: 0} 字"
    }

    /**
     * 沉浸式窗口下系统不会自动 resize，手动消费 IME insets：
     * 键盘弹出时给根布局底部留出键盘高度，输入框与底部工具栏就不会被遮挡。
     */
    private fun applyKeyboardInsets(root: View) {
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            val bottomPad = (ime - bars).coerceAtLeast(0)
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, bottomPad)
            insets
        }
        ViewCompat.requestApplyInsets(root)
        // 键盘出现导致 EditText 高度变化时，把光标所在行滚动到可见区域。
        etContent.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            keepCursorVisible()
        }
    }

    private fun keepCursorVisible() {
        etContent.post {
            val layout = etContent.layout ?: return@post
            val offset = etContent.selectionStart.coerceAtLeast(0)
            val line = layout.getLineForOffset(offset)
            val lineTop = layout.getLineTop(line) - etContent.totalPaddingTop
            val lineBottom = layout.getLineBottom(line) - etContent.totalPaddingTop
            val viewHeight = etContent.height -
                etContent.totalPaddingTop - etContent.totalPaddingBottom
            val visibleTop = etContent.scrollY
            val visibleBottom = etContent.scrollY + viewHeight
            when {
                lineTop < visibleTop -> etContent.scrollTo(etContent.scrollX, lineTop)
                lineBottom > visibleBottom ->
                    etContent.scrollTo(etContent.scrollX, lineBottom - viewHeight)
            }
        }
    }

    private fun renderImages() {
        imageStrip.visibility = if (images.isEmpty()) View.GONE else View.VISIBLE
        layoutImages.removeAllViews()
        images.forEachIndexed { index, path ->
            val frame = FrameLayout(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(120), dp(120)).apply {
                    marginEnd = dp(10)
                }
            }
            val imageView = ImageView(requireContext()).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                contentDescription = "便签图片 ${index + 1}"
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundResource(R.drawable.bg_capsule)
                setImageURI(Uri.fromFile(File(path)))
            }
            val removeButton = TextView(requireContext()).apply {
                layoutParams = FrameLayout.LayoutParams(dp(30), dp(30), Gravity.TOP or Gravity.END)
                gravity = Gravity.CENTER
                text = "×"
                textSize = 19f
                setTextColor(Color.WHITE)
                setBackgroundColor(0x77000000)
                contentDescription = "移除图片"
                setOnClickListener {
                    images.removeAt(index)
                    renderImages()
                }
            }
            frame.addView(imageView)
            frame.addView(removeButton)
            layoutImages.addView(frame)
        }
    }

    private fun showSingleChoice(
        title: String,
        items: Array<String>,
        current: String,
        onSelect: (String) -> Unit
    ) {
        val options = items + arrayOf("清除", "自定义")
        val clearIndex = options.lastIndex - 1
        AppDialog.builder(requireContext())
            .setTitle(title)
            .setItems(options) { _, which ->
                when (which) {
                    options.lastIndex -> showCustomChoice(title, current, onSelect)
                    clearIndex -> onSelect("")
                    else -> onSelect(options[which])
                }
            }
            .show()
    }

    private fun showCustomChoice(title: String, current: String, onSelect: (String) -> Unit) {
        val container = layoutInflater.inflate(R.layout.dialog_text_input, null)
        val input = container.findViewById<TextInputEditText>(R.id.edtInput)
        input.hint = "输入自定义$title（最多 12 字）"
        input.filters = arrayOf(InputFilter.LengthFilter(12))
        input.setText(current)
        input.setSelection(input.text?.length ?: 0)
        AppDialog.builder(requireContext())
            .setTitle("自定义$title")
            .setView(container)
            .setPositiveButton("确定") { _, _ ->
                val value = input.text?.toString()?.trim().orEmpty()
                if (value.isEmpty()) {
                    Toast.makeText(requireContext(), "请输入${title}内容", Toast.LENGTH_SHORT).show()
                } else {
                    onSelect(value)
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showTagDialog() {
        val container = layoutInflater.inflate(R.layout.dialog_text_input, null)
        val input = container.findViewById<TextInputEditText>(R.id.edtInput)
        input.setText(tags)
        input.hint = "多个标签用逗号或空格分隔"
        AppDialog.builder(requireContext())
            .setTitle("标签")
            .setView(container)
            .setPositiveButton("确定") { _, _ ->
                tags = input.text?.toString()?.trim().orEmpty()
                refreshChips()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun insertMarker(marker: String) {
        val start = etContent.selectionStart.coerceAtLeast(0)
        val text = etContent.text
        val needNewline = start > 0 && text[start - 1] != '\n'
        val insert = (if (needNewline) "\n" else "") + marker
        text.insert(start, insert)
        etContent.setSelection(start + insert.length)
        etContent.requestFocus()
    }

    private fun save(showToast: Boolean) {
        val title = etTitle.text.toString().trim()
        val content = etContent.text.toString().trim()
        val existing = existingEntry

        // 与系统便签一致，新建空白内容直接退出；已有便签允许清空后保存。
        if (existing == null && title.isEmpty() && content.isEmpty() && images.isEmpty()) {
            findNavController().navigateUp()
            return
        }

        if (existing != null) {
            val all = DiaryStore.loadAll(requireContext(), includeDeleted = true)
            val index = all.indexOfFirst { it.id == diaryId }
            if (index != -1) {
                all[index].title = title
                all[index].content = content
                all[index].weather = weather
                all[index].mood = mood
                all[index].tags = tags
                all[index].images = images.toMutableList()
                all[index].updatedAt = System.currentTimeMillis()
                DiaryStore.saveAll(requireContext(), all)
            }
        } else {
            DiaryStore.add(
                requireContext(),
                DiaryEntry(
                    title = title,
                    content = content,
                    weather = weather,
                    mood = mood,
                    tags = tags,
                    images = images.toMutableList()
                )
            )
        }

        if (showToast) {
            Toast.makeText(requireContext(), "已保存", Toast.LENGTH_SHORT).show()
        }
        findNavController().navigateUp()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
