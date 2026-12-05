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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var tvClock: TextView
    private lateinit var adapter: DiaryAdapter
    private val diaryList = mutableListOf<DiaryEntry>()

    private val dayKeyFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    private val headerDateFormat = SimpleDateFormat("M月d日 EEEE", Locale.CHINA)
    private val clockSeconds = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val clockMinutes = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val timeHandler = Handler(Looper.getMainLooper())
    private val updateTimeRunnable = object : Runnable {
        override fun run() {
            val prefs = requireContext().getSharedPreferences(
                SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE
            )
            val showSeconds = prefs.getBoolean(SettingsFragment.KEY_SHOW_SECONDS, true)
            tvClock.text = (if (showSeconds) clockSeconds else clockMinutes).format(Date())
            timeHandler.postDelayed(this, 1000L)
        }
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
        tvSubtitle = view.findViewById(R.id.tvSubtitle)
        tvClock = view.findViewById(R.id.tvClock)

        timeHandler.post(updateTimeRunnable)

        adapter = DiaryAdapter(diaryList, onClick = { entry ->
            val bundle = Bundle().apply { putLong("diaryId", entry.id) }
            findNavController().navigate(R.id.action_home_to_detail, bundle)
        }, onLongClick = { entry ->
            showDeleteDialog(entry)
        })

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        view.findViewById<View>(R.id.btnWrite).setOnClickListener {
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
        tvEmpty.visibility = if (diaryList.isEmpty()) View.VISIBLE else View.GONE
        updateHeader()
    }

    private fun updateHeader() {
        val now = Date()
        val days = diaryList.map { dayKeyFormat.format(Date(it.createdAt)) }.distinct().size
        val todayKey = dayKeyFormat.format(now)
        val todayWeather = diaryList.firstOrNull {
            dayKeyFormat.format(Date(it.createdAt)) == todayKey && it.weather.isNotBlank()
        }?.weather
        val text = buildString {
            append(headerDateFormat.format(now))
            if (!todayWeather.isNullOrBlank()) append(" · ").append(todayWeather)
            append(" · 已记录 ").append(days).append(" 天")
        }
        tvSubtitle.text = text
    }

    private fun showDeleteDialog(entry: DiaryEntry) {
        AlertDialog.Builder(requireContext())
            .setTitle("删除日记")
            .setMessage("将移入回收站，可稍后恢复。")
            .setPositiveButton("删除") { _, _ ->
                DiaryStore.delete(requireContext(), entry.id)
                loadData()
            }
            .setNegativeButton("取消", null)
            .show()
    }
}
