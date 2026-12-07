package com.example.one.ui.stats

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.one.R
import com.example.one.data.DiaryEntry
import com.example.one.data.DiaryStore
import com.example.one.ui.detail.DetailFragment
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class StatsFragment : Fragment() {

    private lateinit var tvRange: TextView
    private lateinit var tvPercent: TextView
    private lateinit var tvPercentLabel: TextView
    private lateinit var tvTopTags: TextView
    private lateinit var tvStreak: TextView
    private lateinit var tvBestHour: TextView
    private lateinit var moodDistribution: MoodChartView
    private lateinit var moodTrend: MoodChartView

    private val dayKeyFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_stats, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvRange = view.findViewById(R.id.tvRange)
        tvPercent = view.findViewById(R.id.tvPercent)
        tvPercentLabel = view.findViewById(R.id.tvPercentLabel)
        tvTopTags = view.findViewById(R.id.tvTopTags)
        tvStreak = view.findViewById(R.id.tvStreak)
        tvBestHour = view.findViewById(R.id.tvBestHour)
        moodDistribution = view.findViewById(R.id.moodDistribution)
        moodTrend = view.findViewById(R.id.moodTrend)
    }

    override fun onResume() {
        super.onResume()
        val all = DiaryStore.loadAll(requireContext())
        renderCore(all)
        renderDistribution(all)
        renderTrend(all)
        renderBento(all)
    }

    private fun last30Days(all: List<DiaryEntry>): List<DiaryEntry> {
        val cutoff = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
        return all.filter { it.createdAt >= cutoff }
    }

    private fun renderCore(all: List<DiaryEntry>) {
        val recent = last30Days(all)
        tvRange.text = "最近30天 · 共 ${recent.size} 篇"
        val withMood = recent.filter { it.mood.isNotBlank() }
        if (withMood.isEmpty()) {
            tvPercent.text = "—"
            tvPercentLabel.text = "暂无情绪数据"
            return
        }
        val top = withMood.groupingBy { it.mood }.eachCount().maxByOrNull { it.value }!!
        val percent = (top.value * 100f / withMood.size).toInt()
        tvPercent.text = "$percent%"
        tvPercentLabel.text = "${top.key}比例最高"
    }

    private fun moodLabels(recent: List<DiaryEntry>): List<String> {
        val known = MOODS.toList()
        val custom = recent.map { it.mood }
            .filter { it.isNotBlank() && it !in MOODS }
            .groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.map { it.key }
        return known + custom
    }

    private fun renderDistribution(all: List<DiaryEntry>) {
        val recent = last30Days(all).filter { it.mood.isNotBlank() }
        val labels = moodLabels(recent)
        val counts = labels.map { label -> recent.count { it.mood == label } }
        val maxCount = counts.maxOrNull() ?: 0
        moodDistribution.labels = labels
        moodDistribution.points = counts.map { if (maxCount == 0) 0f else it.toFloat() / maxCount }
    }

    private fun renderTrend(all: List<DiaryEntry>) {
        val calendar = Calendar.getInstance()
        val labels = mutableListOf<String>()
        val points = mutableListOf<Float?>()
        for (offset in 6 downTo 0) {
            calendar.timeInMillis = System.currentTimeMillis() - offset * 24L * 60 * 60 * 1000
            val key = dayKeyFormat.format(calendar.time)
            labels.add(SimpleDateFormat("M/d", Locale.getDefault()).format(calendar.time))
            // 自定义心情按中性指数 3 计入，保证情绪波动曲线不丢失数据。
            val scores = all.filter {
                dayKeyFormat.format(Date(it.createdAt)) == key && it.mood.isNotBlank()
            }.map { moodScore(it.mood) }
            points.add(
                if (scores.isEmpty()) null
                else (scores.average().toFloat() - 1f) / 4f
            )
        }
        moodTrend.labels = labels
        moodTrend.points = points
    }

    private fun renderBento(all: List<DiaryEntry>) {
        // 高频标签
        val tags = all.flatMap { DetailFragment.splitTags(it.tags) }
        val topTags = tags.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(3).map { it.key }
        tvTopTags.text = if (topTags.isEmpty()) "暂无" else topTags.joinToString(" · ")

        // 连续记录天数（今天没写则从今天前一天往前算）
        val days = all.map { dayKeyFormat.format(Date(it.createdAt)) }.toSet()
        val calendar = Calendar.getInstance()
        if (dayKeyFormat.format(calendar.time) !in days) {
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (dayKeyFormat.format(calendar.time) in days) {
            streak++
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        tvStreak.text = "$streak 天"

        // 高频写作时间（篇数最多的小时）
        val bestHour = all.groupingBy {
            val c = Calendar.getInstance().apply { timeInMillis = it.createdAt }
            c.get(Calendar.HOUR_OF_DAY)
        }.eachCount().maxByOrNull { it.value }?.key
        tvBestHour.text = if (bestHour == null) "—" else String.format("%02d:00", bestHour)
    }

    private fun moodScore(mood: String): Int {
        val index = MOODS.indexOf(mood)
        // 预设心情指数 1-5 依次递增；自定义心情按中性 3 计入趋势。
        return if (index == -1) NEUTRAL_SCORE else index + 1
    }

    companion object {
        // 指数 1-5，依次递增
        private val MOODS = arrayOf("低落", "焦虑", "专注", "平静", "放松")
        private const val NEUTRAL_SCORE = 3
    }
}
