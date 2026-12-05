package com.example.one.ui.home

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.one.R
import com.example.one.data.DiaryEntry
import com.example.one.data.DiaryStore
import com.example.one.ui.settings.SettingsFragment
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.text.SimpleDateFormat
import java.time.LocalTime
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var tvGreeting: TextView
    private lateinit var tvDateTime: TextView
    private lateinit var adapter: DiaryAdapter
    private val diaryList = mutableListOf<DiaryEntry>()

    private val timeFormatter = SimpleDateFormat("yyyy年MM月dd日 EEEE HH:mm:ss", Locale.CHINA)
    private val timeFormatterNoSeconds = SimpleDateFormat("yyyy年MM月dd日 EEEE HH:mm", Locale.CHINA)
    private val timeHandler = Handler(Looper.getMainLooper())
    private val updateTimeRunnable = object : Runnable {
        override fun run() {
            tvGreeting.text = greetingFor(LocalTime.now().hour)
            tvDateTime.text = currentTimeText()
            timeHandler.postDelayed(this, 1000L)
        }
    }

    private fun currentTimeText(): String {
        val prefs = requireContext().getSharedPreferences(
            SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE
        )
        val showSeconds = prefs.getBoolean(SettingsFragment.KEY_SHOW_SECONDS, true)
        val formatter = if (showSeconds) timeFormatter else timeFormatterNoSeconds
        return formatter.format(Date())
    }

    private fun greetingFor(hour: Int): String = when (hour) {
        in 5..11 -> "早上好"
        in 12..17 -> "下午好"
        in 18..22 -> "晚上好"
        else -> "夜深了"
    }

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
        tvGreeting = view.findViewById(R.id.tvGreeting)
        tvDateTime = view.findViewById(R.id.tvDateTime)

        // 日期时间显示，每秒刷新一次
        timeHandler.post(updateTimeRunnable)
        
        // 这里只找 fabAdd 这一个按钮
        val fabAdd = view.findViewById<FloatingActionButton>(R.id.fabAdd)

        adapter = DiaryAdapter(diaryList, onClick = { entry ->
            val bundle = Bundle().apply { putLong("diaryId", entry.id) }
            findNavController().navigate(R.id.action_home_to_edit, bundle)
        }, onLongClick = { entry ->
            showDeleteDialog(entry)
        })

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        // 只给这个唯一的加号按钮设置跳转
        fabAdd.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_edit)
        }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    override fun onDestroyView() {
        timeHandler.removeCallbacks(updateTimeRunnable)
        super.onDestroyView()
    }

    private fun loadData() {
        diaryList.clear()
        diaryList.addAll(DiaryStore.loadAll(requireContext()))
        adapter.notifyDataSetChanged()
        
        if (diaryList.isEmpty()) {
            tvEmpty.visibility = View.VISIBLE
        } else {
            tvEmpty.visibility = View.GONE
        }
    }

    private fun showDeleteDialog(entry: DiaryEntry) {
        AlertDialog.Builder(requireContext())
            .setTitle("删除日记")
            .setMessage("确定要删除这篇日记吗？")
            .setPositiveButton("删除") { _, _ ->
                DiaryStore.delete(requireContext(), entry.id)
                loadData()
            }
            .setNegativeButton("取消", null)
            .show()
    }
}