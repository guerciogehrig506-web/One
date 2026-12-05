package com.example.one.ui.settings

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.one.R
import com.example.one.data.DiaryStore
import com.google.android.material.switchmaterial.SwitchMaterial

class SettingsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val switchSeconds = view.findViewById<SwitchMaterial>(R.id.switchSeconds)
        switchSeconds.isChecked = prefs.getBoolean(KEY_SHOW_SECONDS, true)
        switchSeconds.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SHOW_SECONDS, isChecked).apply()
        }

        view.findViewById<View>(R.id.rowClearDiaries).setOnClickListener {
            confirmClearDiaries()
        }
    }

    private fun confirmClearDiaries() {
        AlertDialog.Builder(requireContext())
            .setTitle("清空所有日记")
            .setMessage("将删除本机保存的全部日记，且无法恢复。确定继续吗？")
            .setPositiveButton("清空") { _, _ ->
                DiaryStore.saveAll(requireContext(), emptyList())
                Toast.makeText(requireContext(), "已清空全部日记", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    companion object {
        const val PREFS_NAME = "one_settings"
        const val KEY_SHOW_SECONDS = "show_seconds"
    }
}
