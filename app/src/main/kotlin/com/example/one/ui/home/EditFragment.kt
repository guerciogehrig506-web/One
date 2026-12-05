package com.example.one.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.example.one.ui.common.AppDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.one.R
import com.example.one.data.DiaryEntry
import com.example.one.data.DiaryStore
import com.google.android.material.textfield.TextInputEditText

class EditFragment : Fragment() {

    private lateinit var etTitle: EditText
    private lateinit var etContent: EditText
    private lateinit var chipWeather: TextView
    private lateinit var chipMood: TextView
    private lateinit var chipTags: TextView

    private var diaryId: Long = -1L
    private var existingEntry: DiaryEntry? = null
    private var weather = ""
    private var mood = ""
    private var tags = ""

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

        // 如果有传过来的 diaryId，说明是编辑模式
        diaryId = arguments?.getLong("diaryId", -1L) ?: -1L
        if (diaryId != -1L) {
            existingEntry = DiaryStore.loadAll(requireContext()).find { it.id == diaryId }
            existingEntry?.let {
                etTitle.setText(it.title)
                etContent.setText(it.content)
                weather = it.weather
                mood = it.mood
                tags = it.tags
            }
        }
        view.findViewById<TextView>(R.id.tvNavTitle).text =
            if (existingEntry != null) "编辑日记" else "新建日记"
        refreshChips()

        view.findViewById<View>(R.id.btnCancel).setOnClickListener {
            findNavController().navigateUp()
        }
        view.findViewById<View>(R.id.btnSave).setOnClickListener { save() }

        chipWeather.setOnClickListener {
            showSingleChoice("天气", arrayOf("晴", "多云", "阴", "雨", "雪")) { weather = it; refreshChips() }
        }
        chipMood.setOnClickListener {
            showSingleChoice("心情", arrayOf("平静", "专注", "放松", "焦虑", "低落")) { mood = it; refreshChips() }
        }
        chipTags.setOnClickListener { showTagDialog() }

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

    private fun showSingleChoice(title: String, items: Array<String>, onSelect: (String) -> Unit) {
        val options = items + "清除"
        AppDialog.builder(requireContext())
            .setTitle(title)
            .setItems(options) { _, which ->
                onSelect(if (which == options.lastIndex) "" else options[which])
            }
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

    private fun save() {
        val title = etTitle.text.toString().trim()
        val content = etContent.text.toString().trim()

        if (title.isEmpty() && content.isEmpty()) {
            Toast.makeText(requireContext(), "内容不能为空", Toast.LENGTH_SHORT).show()
            return
        }

        val existing = existingEntry
        if (existing != null) {
            val all = DiaryStore.loadAll(requireContext(), includeDeleted = true)
            val index = all.indexOfFirst { it.id == diaryId }
            if (index != -1) {
                all[index].title = title
                all[index].content = content
                all[index].weather = weather
                all[index].mood = mood
                all[index].tags = tags
                DiaryStore.saveAll(requireContext(), all)
            }
        } else {
            DiaryStore.add(
                requireContext(),
                DiaryEntry(title = title, content = content, weather = weather, mood = mood, tags = tags)
            )
        }

        Toast.makeText(requireContext(), "保存成功", Toast.LENGTH_SHORT).show()
        findNavController().navigateUp()
    }
}
