package com.example.one.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.example.one.R
import com.example.one.data.DiaryEntry
import com.example.one.data.DiaryStore
import com.example.one.settings.Prefs
import com.example.one.ui.common.AppDialog
import java.util.Locale

class HomeFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var etSearch: EditText
    private lateinit var btnLayout: ImageButton
    private lateinit var adapter: DiaryAdapter
    private val allEntries = mutableListOf<DiaryEntry>()
    private val diaryList = mutableListOf<DiaryEntry>()
    private var gridMode = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerDiary)
        tvEmpty = view.findViewById(R.id.tvEmpty)
        tvSubtitle = view.findViewById(R.id.tvSubtitle)
        etSearch = view.findViewById(R.id.etSearch)
        btnLayout = view.findViewById(R.id.btnLayout)

        adapter = DiaryAdapter(diaryList, onClick = { entry ->
            val bundle = Bundle().apply { putLong("diaryId", entry.id) }
            findNavController().navigate(R.id.action_home_to_detail, bundle)
        }, onLongClick = { entry ->
            showNoteActions(entry)
        })
        recyclerView.adapter = adapter

        gridMode = Prefs.get(requireContext()).getBoolean(Prefs.KEY_NOTES_GRID, false)
        applyLayoutMode()
        btnLayout.setOnClickListener {
            gridMode = !gridMode
            Prefs.get(requireContext()).edit().putBoolean(Prefs.KEY_NOTES_GRID, gridMode).apply()
            applyLayoutMode()
        }

        etSearch.doAfterTextChanged { filterNotes() }
        view.findViewById<View>(R.id.cardQuote).setOnClickListener {
            findNavController().navigate(R.id.action_home_to_quote)
        }
        view.findViewById<View>(R.id.btnWrite).setOnClickListener {
            findNavController().navigate(R.id.action_home_to_edit)
        }
    }

    override fun onResume() {
        super.onResume()
        val prefs = Prefs.get(requireContext())
        view?.findViewById<View>(R.id.cardQuote)?.visibility = if (
            prefs.getBoolean(Prefs.KEY_SHOW_HOME_QUOTE, true)
        ) View.VISIBLE else View.GONE
        val storedGridMode = prefs.getBoolean(Prefs.KEY_NOTES_GRID, false)
        if (storedGridMode != gridMode) {
            gridMode = storedGridMode
            applyLayoutMode()
        }
        loadData()
    }

    private fun applyLayoutMode() {
        recyclerView.layoutManager = if (gridMode) {
            StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL)
        } else {
            LinearLayoutManager(requireContext())
        }
        adapter.setGridMode(gridMode)
        btnLayout.setImageResource(if (gridMode) R.drawable.ic_list else R.drawable.ic_grid)
        btnLayout.contentDescription = if (gridMode) "切换为列表视图" else "切换为网格视图"
    }

    private fun loadData() {
        allEntries.clear()
        allEntries.addAll(DiaryStore.loadAll(requireContext()))
        filterNotes()
    }

    private fun filterNotes() {
        val query = etSearch.text?.toString()?.trim().orEmpty()
        val normalized = query.lowercase(Locale.getDefault())
        val filtered = if (normalized.isEmpty()) {
            allEntries
        } else {
            allEntries.filter { entry ->
                listOf(entry.title, entry.content, entry.tags, entry.mood, entry.weather)
                    .any { it.lowercase(Locale.getDefault()).contains(normalized) }
            }
        }
        diaryList.clear()
        diaryList.addAll(filtered)
        adapter.notifyDataSetChanged()

        tvSubtitle.text = if (query.isEmpty()) {
            "${allEntries.size} 条便签"
        } else {
            "找到 ${diaryList.size} 条便签"
        }
        tvEmpty.text = when {
            query.isNotEmpty() -> "没有找到相关便签"
            allEntries.isEmpty() -> "还没有便签\n点击右下角 + 开始记录"
            else -> ""
        }
        tvEmpty.visibility = if (diaryList.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showNoteActions(entry: DiaryEntry) {
        val actions = arrayOf(
            if (entry.pinned) "取消置顶" else "置顶",
            if (entry.favorite) "取消收藏" else "收藏",
            "分享",
            "删除"
        )
        AppDialog.builder(requireContext())
            .setTitle(entry.title.ifBlank { "无标题" })
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> updateEntry(entry.id) { it.pinned = !it.pinned }
                    1 -> updateEntry(entry.id) { it.favorite = !it.favorite }
                    2 -> shareEntry(entry)
                    3 -> confirmDelete(entry)
                }
            }
            .show()
    }

    private fun updateEntry(id: Long, change: (DiaryEntry) -> Unit) {
        val all = DiaryStore.loadAll(requireContext(), includeDeleted = true)
        val entry = all.firstOrNull { it.id == id } ?: return
        change(entry)
        DiaryStore.saveAll(requireContext(), all)
        loadData()
    }

    private fun shareEntry(entry: DiaryEntry) {
        val text = buildString {
            if (entry.title.isNotBlank()) append(entry.title).append("\n\n")
            append(entry.content)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "分享便签"))
    }

    private fun confirmDelete(entry: DiaryEntry) {
        AppDialog.builder(requireContext())
            .setTitle("删除便签")
            .setMessage("将移入回收站，可稍后恢复。")
            .setPositiveButton("删除") { _, _ ->
                DiaryStore.delete(requireContext(), entry.id)
                loadData()
            }
            .setNegativeButton("取消", null)
            .show()
    }
}
