package com.example.one.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.one.R
import com.example.one.data.DiaryEntry
import com.example.one.data.DiaryStore

class EditFragment : Fragment() {

    private lateinit var etTitle: EditText
    private lateinit var etContent: EditText
    private var diaryId: Long = -1L
    private var existingEntry: DiaryEntry? = null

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
        val btnSave = view.findViewById<Button>(R.id.btnSave)

        // 如果有传过来的 diaryId，说明是编辑模式
        diaryId = arguments?.getLong("diaryId", -1L) ?: -1L
        if (diaryId != -1L) {
            val all = DiaryStore.loadAll(requireContext())
            existingEntry = all.find { it.id == diaryId }
            existingEntry?.let {
                etTitle.setText(it.title)
                etContent.setText(it.content)
            }
        }

        // 保存按钮逻辑
        btnSave.setOnClickListener {
            val title = etTitle.text.toString().trim()
            val content = etContent.text.toString().trim()

            if (title.isEmpty() && content.isEmpty()) {
                Toast.makeText(requireContext(), "内容不能为空", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (existingEntry != null) {
                // 编辑已有日记：修改后重新保存
                val all = DiaryStore.loadAll(requireContext())
                val index = all.indexOfFirst { it.id == diaryId }
                if (index != -1) {
                    all[index].title = title
                    all[index].content = content
                    DiaryStore.saveAll(requireContext(), all)
                }
            } else {
                // 新建日记
                val entry = DiaryEntry(title = title, content = content)
                DiaryStore.add(requireContext(), entry)
            }

            Toast.makeText(requireContext(), "保存成功", Toast.LENGTH_SHORT).show()
            findNavController().navigateUp() // 返回上一页
        }
    }
}