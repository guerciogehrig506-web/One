package com.example.one.ui.diarylist

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.one.R
import com.example.one.data.DiaryStore
import com.example.one.ui.detail.DetailFragment

class TagListFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_tag_list, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            findNavController().navigateUp()
        }
    }

    override fun onResume() {
        super.onResume()
        buildTags()
    }

    private fun buildTags() {
        val view = view ?: return
        val container = view.findViewById<LinearLayout>(R.id.tagContainer)
        val empty = view.findViewById<TextView>(R.id.tvEmpty)
        container.removeAllViews()

        val counts = mutableMapOf<String, Int>()
        DiaryStore.loadAll(requireContext()).forEach { entry ->
            DetailFragment.splitTags(entry.tags).forEach { tag ->
                counts[tag] = (counts[tag] ?: 0) + 1
            }
        }
        val sorted = counts.entries.sortedByDescending { it.value }
        empty.visibility = if (sorted.isEmpty()) View.VISIBLE else View.GONE

        sorted.forEach { (tag, count) ->
            container.addView(tagRow(tag, count))
            container.addView(divider())
        }
    }

    private fun tagRow(tag: String, count: Int): View {
        val context = requireContext()
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(16), 0, dp(16))
            isClickable = true
            isFocusable = true
            val outValue = android.util.TypedValue()
            context.theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)
            setBackgroundResource(outValue.resourceId)
            setOnClickListener {
                val args = Bundle().apply {
                    putString("mode", "tag")
                    putString("tag", tag)
                }
                findNavController().navigate(R.id.nav_diary_list, args)
            }
        }

        val name = TextView(context).apply {
            text = "#$tag"
            textSize = 15f
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val countView = TextView(context).apply {
            text = "$count 篇"
            textSize = 12f
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        }
        val chevron = ImageView(context).apply {
            setImageResource(R.drawable.ic_chevron_right)
            imageTintList = android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.text_tertiary)
            )
            layoutParams = LinearLayout.LayoutParams(dp(16), dp(16)).apply {
                marginStart = dp(8)
            }
        }

        row.addView(name)
        row.addView(countView)
        row.addView(chevron)
        return row
    }

    private fun divider(): View = View(requireContext()).apply {
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1)
        setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.border))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
