package com.example.one.ui.calendar

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.one.R
import com.example.one.data.DiaryEntry
import com.example.one.data.DiaryStore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CalendarFragment : Fragment() {

    private lateinit var tvMonth: TextView
    private lateinit var gridDays: LinearLayout
    private lateinit var tvSelectedInfo: TextView
    private lateinit var dayEntries: LinearLayout

    private val month = Calendar.getInstance()
    private var selectedKey = ""
    private var entries = listOf<DiaryEntry>()
    private val dayKeyFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_calendar, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvMonth = view.findViewById(R.id.tvMonth)
        gridDays = view.findViewById(R.id.gridDays)
        tvSelectedInfo = view.findViewById(R.id.tvSelectedInfo)
        dayEntries = view.findViewById(R.id.dayEntries)

        selectedKey = dayKeyFormat.format(Date())
        view.findViewById<View>(R.id.btnPrev).setOnClickListener {
            month.add(Calendar.MONTH, -1)
            buildMonth()
        }
        view.findViewById<View>(R.id.btnNext).setOnClickListener {
            month.add(Calendar.MONTH, 1)
            buildMonth()
        }
    }

    override fun onResume() {
        super.onResume()
        entries = DiaryStore.loadAll(requireContext())
        buildMonth()
    }

    private fun buildMonth() {
        tvMonth.text = SimpleDateFormat("yyyy年M月", Locale.CHINA).format(month.time)
        gridDays.removeAllViews()

        val cal = month.clone() as Calendar
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val firstWeekday = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val daysWithEntries = entries.map { dayKeyFormat.format(Date(it.createdAt)) }.toSet()

        var week = newWeekRow()
        repeat(firstWeekday) { week.addView(dayCell(null, daysWithEntries)) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            week.addView(dayCell(cal.clone() as Calendar, daysWithEntries))
            if (week.childCount == 7) {
                gridDays.addView(week)
                week = newWeekRow()
            }
        }
        if (week.childCount > 0) {
            while (week.childCount < 7) week.addView(dayCell(null, daysWithEntries))
            gridDays.addView(week)
        }
        showSelectedDay()
    }

    private fun newWeekRow() = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun dayCell(day: Calendar?, daysWithEntries: Set<String>): TextView {
        val context = requireContext()
        val view = TextView(context)
        val params = LinearLayout.LayoutParams(0, (48 * resources.displayMetrics.density).toInt(), 1f)
        params.setMargins(2, 2, 2, 2)
        view.layoutParams = params
        view.gravity = Gravity.CENTER
        view.textSize = 14f
        view.setTextColor(ContextCompat.getColor(context, R.color.text_primary))
        if (day != null) {
            val key = dayKeyFormat.format(day.time)
            view.text = day.get(Calendar.DAY_OF_MONTH).toString()
            if (key in daysWithEntries) {
                view.setTypeface(null, Typeface.BOLD)
                view.setTextColor(ContextCompat.getColor(context, R.color.accent_dark))
            }
            if (key == selectedKey) {
                view.setBackgroundResource(R.drawable.bg_tag)
            }
            view.setOnClickListener {
                selectedKey = key
                buildMonth()
            }
        }
        return view
    }

    private fun showSelectedDay() {
        val selected = entries.filter { dayKeyFormat.format(Date(it.createdAt)) == selectedKey }
        val date = dayKeyFormat.parse(selectedKey) ?: Date()
        tvSelectedInfo.text = SimpleDateFormat("M月d日 EEEE", Locale.CHINA).format(date) +
                " · ${selected.size} 篇"
        dayEntries.removeAllViews()
        if (selected.isEmpty()) {
            val empty = TextView(requireContext()).apply {
                text = "这一天没有日记"
                setTextColor(ContextCompat.getColor(context, R.color.text_tertiary))
                textSize = 13f
                setPadding(0, 24, 0, 24)
            }
            dayEntries.addView(empty)
            return
        }
        selected.forEach { entry ->
            val row = TextView(requireContext()).apply {
                text = (if (entry.title.isBlank()) "无标题" else entry.title) +
                        "   " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.createdAt))
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                textSize = 15f
                setPadding(0, 28, 0, 28)
                val outValue = android.util.TypedValue()
                context.theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)
                setBackgroundResource(outValue.resourceId)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    val bundle = Bundle().apply { putLong("diaryId", entry.id) }
                    findNavController().navigate(R.id.nav_detail, bundle)
                }
            }
            dayEntries.addView(row)
        }
    }
}
