package com.example.one.ui.diarylist

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.one.R
import com.example.one.data.DiaryEntry
import com.example.one.data.DiaryStore
import com.example.one.ui.detail.DetailFragment
import com.example.one.ui.home.DiaryAdapter

class DiaryListFragment : Fragment() {

    private var mode: String = "favorites"
    private var tag: String = ""

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var adapter: DiaryAdapter
    private val items = mutableListOf<DiaryEntry>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_diary_list, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        mode = arguments?.getString("mode") ?: "favorites"
        tag = arguments?.getString("tag") ?: ""

        val title = when (mode) {
            "trash" -> "回收站"
            "tag" -> "#$tag"
            else -> "收藏"
        }
        view.findViewById<TextView>(R.id.tvTitle).text = title
        view.findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            findNavController().navigateUp()
        }

        recyclerView = view.findViewById(R.id.recycler)
        tvEmpty = view.findViewById(R.id.tvEmpty)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        adapter = DiaryAdapter(items, onClick = { entry ->
            if (mode == "trash") {
                showTrashActions(entry)
            } else {
                openDetail(entry)
            }
        }, onLongClick = { entry ->
            if (mode == "trash") showTrashActions(entry) else openDetail(entry)
        })
        recyclerView.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        val all = DiaryStore.loadAll(requireContext(), includeDeleted = mode == "trash")
        val filtered = when (mode) {
            "trash" -> all.filter { it.deleted }
            "tag" -> all.filter { DetailFragment.splitTags(it.tags).contains(tag) }
            else -> all.filter { it.favorite }
        }
        items.clear()
        items.addAll(filtered)
        adapter.notifyDataSetChanged()
        tvEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        tvEmpty.text = when (mode) {
            "trash" -> "回收站是空的"
            "tag" -> "这个标签下还没有日记"
            else -> "还没有收藏的日记"
        }
    }

    private fun openDetail(entry: DiaryEntry) {
        val bundle = Bundle().apply { putLong("diaryId", entry.id) }
        findNavController().navigate(R.id.nav_detail, bundle)
    }

    private fun showTrashActions(entry: DiaryEntry) {
        AlertDialog.Builder(requireContext())
            .setTitle(if (entry.title.isBlank()) "无标题" else entry.title)
            .setItems(arrayOf("恢复", "彻底删除")) { _, which ->
                if (which == 0) {
                    DiaryStore.restore(requireContext(), entry.id)
                    load()
                } else {
                    confirmPurge(entry)
                }
            }
            .show()
    }

    private fun confirmPurge(entry: DiaryEntry) {
        AlertDialog.Builder(requireContext())
            .setTitle("彻底删除")
            .setMessage("删除后无法恢复，确定继续吗？")
            .setPositiveButton("删除") { _, _ ->
                DiaryStore.purge(requireContext(), entry.id)
                load()
            }
            .setNegativeButton("取消", null)
            .show()
    }
}
