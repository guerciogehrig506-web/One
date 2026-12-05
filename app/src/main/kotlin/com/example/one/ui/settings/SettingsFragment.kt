package com.example.one.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.one.R
import com.example.one.data.DiaryStore
import com.example.one.reminder.ReminderScheduler
import com.example.one.settings.Prefs
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SettingsFragment : Fragment() {

    private lateinit var tvNickname: TextView
    private lateinit var tvSignature: TextView
    private lateinit var tvDays: TextView
    private lateinit var tvTotal: TextView
    private lateinit var tvStreak: TextView
    private lateinit var tvFontStatus: TextView
    private lateinit var tvLockStatus: TextView
    private lateinit var tvReminderStatus: TextView
    private lateinit var tvDarkStatus: TextView
    private lateinit var tvVersion: TextView

    private val dayKeyFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvNickname = view.findViewById(R.id.tvNickname)
        tvSignature = view.findViewById(R.id.tvSignature)
        tvDays = view.findViewById(R.id.tvDays)
        tvTotal = view.findViewById(R.id.tvTotal)
        tvStreak = view.findViewById(R.id.tvStreak)
        tvFontStatus = view.findViewById(R.id.tvFontStatus)
        tvLockStatus = view.findViewById(R.id.tvLockStatus)
        tvReminderStatus = view.findViewById(R.id.tvReminderStatus)
        tvDarkStatus = view.findViewById(R.id.tvDarkStatus)
        tvVersion = view.findViewById(R.id.tvVersion)

        view.findViewById<View>(R.id.btnSettings).setOnClickListener { showAbout() }
        view.findViewById<View>(R.id.profileArea).setOnClickListener { editProfile() }

        view.findViewById<View>(R.id.mgAll).setOnClickListener {
            requireActivity().findViewById<BottomNavigationView>(R.id.bottomNav)
                ?.selectedItemId = R.id.nav_home
        }
        view.findViewById<View>(R.id.mgFavorites).setOnClickListener {
            openDiaryList("favorites", null)
        }
        view.findViewById<View>(R.id.mgTags).setOnClickListener {
            findNavController().navigate(R.id.nav_tags)
        }
        view.findViewById<View>(R.id.mgTrash).setOnClickListener {
            openDiaryList("trash", null)
        }

        view.findViewById<View>(R.id.rowFont).setOnClickListener { changeFontSize() }
        view.findViewById<View>(R.id.rowLock).setOnClickListener { toggleLock() }
        view.findViewById<View>(R.id.rowReminder).setOnClickListener { changeReminder() }
        view.findViewById<View>(R.id.rowDark).setOnClickListener { changeDarkMode() }

        tvVersion.text = "版本 " + appVersion()
    }

    override fun onResume() {
        super.onResume()
        refreshProfile()
        refreshStats()
        refreshPreferenceStatus()
    }

    private fun prefs() = Prefs.get(requireContext())

    private fun refreshProfile() {
        tvNickname.text = prefs().getString(Prefs.KEY_NICKNAME, "").orEmpty().ifBlank { "未命名" }
        tvSignature.text = prefs().getString(Prefs.KEY_SIGNATURE, "").orEmpty()
            .ifBlank { "写日记，是在整理自己" }
    }

    private fun refreshStats() {
        val all = DiaryStore.loadAll(requireContext())
        val days = all.map { dayKeyFormat.format(Date(it.createdAt)) }.distinct()
        tvDays.text = "${days.size} 天"
        tvTotal.text = "${all.size} 篇"

        val daySet = days.toSet()
        val calendar = Calendar.getInstance()
        if (dayKeyFormat.format(calendar.time) !in daySet) {
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (dayKeyFormat.format(calendar.time) in daySet) {
            streak++
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        tvStreak.text = "$streak 天"
    }

    private fun refreshPreferenceStatus() {
        val p = prefs()
        val scale = p.getFloat(Prefs.KEY_FONT_SCALE, 1f)
        tvFontStatus.text = when {
            scale < 0.95f -> "小"
            scale > 1.05f -> "大"
            else -> "中"
        }
        setPill(tvFontStatus, styled = true, accent = false)

        val locked = p.getBoolean(Prefs.KEY_LOCK_ENABLED, false)
        tvLockStatus.text = if (locked) "已开启" else "未开启"
        setPill(tvLockStatus, styled = locked, accent = locked)

        val reminderOn = p.getBoolean(Prefs.KEY_REMINDER_ENABLED, false)
        tvReminderStatus.text = if (reminderOn) {
            String.format(
                Locale.getDefault(),
                "%02d:%02d",
                p.getInt(Prefs.KEY_REMINDER_HOUR, 21),
                p.getInt(Prefs.KEY_REMINDER_MINUTE, 0)
            )
        } else {
            "未设置"
        }
        setPill(tvReminderStatus, styled = false)

        tvDarkStatus.text = when (p.getInt(Prefs.KEY_DARK_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)) {
            AppCompatDelegate.MODE_NIGHT_NO -> "浅色"
            AppCompatDelegate.MODE_NIGHT_YES -> "深色"
            else -> "跟随系统"
        }
        setPill(tvDarkStatus, styled = true, accent = false)
    }

    private fun setPill(tv: TextView, styled: Boolean, accent: Boolean = false) {
        if (styled) {
            tv.setBackgroundResource(if (accent) R.drawable.bg_tag else R.drawable.bg_capsule)
            val pad = dp(10)
            tv.setPadding(pad, dp(4), pad, dp(4))
            tv.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (accent) R.color.accent_dark else R.color.text_secondary
                )
            )
        } else {
            tv.background = null
            tv.setPadding(0, 0, 0, 0)
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun editProfile() {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), 0)
        }
        val nameInput = EditText(requireContext()).apply {
            hint = "昵称"
            setText(prefs().getString(Prefs.KEY_NICKNAME, "").orEmpty())
            setSingleLine()
        }
        val signatureInput = EditText(requireContext()).apply {
            hint = "个人签名"
            setText(prefs().getString(Prefs.KEY_SIGNATURE, "").orEmpty())
            setSingleLine()
        }
        container.addView(nameInput)
        container.addView(signatureInput)

        AlertDialog.Builder(requireContext())
            .setTitle("编辑个人信息")
            .setView(container)
            .setPositiveButton("保存") { _, _ ->
                prefs().edit()
                    .putString(Prefs.KEY_NICKNAME, nameInput.text.toString().trim())
                    .putString(Prefs.KEY_SIGNATURE, signatureInput.text.toString().trim())
                    .apply()
                refreshProfile()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showAbout() {
        AlertDialog.Builder(requireContext())
            .setTitle("关于 One")
            .setMessage("极简日记本\n版本 ${appVersion()}")
            .setPositiveButton("知道了", null)
            .show()
    }

    private fun appVersion(): String {
        return try {
            requireContext().packageManager
                .getPackageInfo(requireContext().packageName, 0).versionName ?: "1.0"
        } catch (e: Exception) {
            "1.0"
        }
    }

    private fun openDiaryList(mode: String, tag: String?) {
        val args = Bundle().apply {
            putString("mode", mode)
            if (tag != null) putString("tag", tag)
        }
        findNavController().navigate(R.id.nav_diary_list, args)
    }

    private fun changeFontSize() {
        val labels = arrayOf("小", "中", "大")
        val scales = floatArrayOf(0.9f, 1f, 1.15f)
        val current = prefs().getFloat(Prefs.KEY_FONT_SCALE, 1f)
        val checked = scales.indexOfFirst { kotlin.math.abs(it - current) < 0.01f }
            .let { if (it == -1) 1 else it }
        AlertDialog.Builder(requireContext())
            .setTitle("字体大小")
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                prefs().edit().putFloat(Prefs.KEY_FONT_SCALE, scales[which]).apply()
                dialog.dismiss()
                requireActivity().recreate()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun changeDarkMode() {
        val labels = arrayOf("跟随系统", "浅色", "深色")
        val values = intArrayOf(
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO,
            AppCompatDelegate.MODE_NIGHT_YES
        )
        val current = prefs().getInt(Prefs.KEY_DARK_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        val checked = values.indexOf(current).let { if (it == -1) 0 else it }
        AlertDialog.Builder(requireContext())
            .setTitle("深色模式")
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                prefs().edit().putInt(Prefs.KEY_DARK_MODE, values[which]).apply()
                dialog.dismiss()
                AppCompatDelegate.setDefaultNightMode(values[which])
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun toggleLock() {
        val p = prefs()
        if (p.getBoolean(Prefs.KEY_LOCK_ENABLED, false)) {
            verifyPinToDisable()
        } else {
            setNewPin()
        }
    }

    private fun setNewPin() {
        val input = pinInput()
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("设置密码锁")
            .setMessage("设置 4 位数字密码，启动应用时需要输入")
            .setView(input)
            .setPositiveButton("开启", null)
            .setNegativeButton("取消", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val pin = input.text.toString()
                if (pin.length != 4) {
                    input.error = "请输入 4 位数字"
                } else {
                    prefs().edit()
                        .putBoolean(Prefs.KEY_LOCK_ENABLED, true)
                        .putString(Prefs.KEY_LOCK_PIN, pin)
                        .apply()
                    com.example.one.LockState.unlocked = true
                    dialog.dismiss()
                    refreshPreferenceStatus()
                }
            }
        }
        dialog.show()
    }

    private fun verifyPinToDisable() {
        val input = pinInput()
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("关闭密码锁")
            .setMessage("请输入当前密码")
            .setView(input)
            .setPositiveButton("关闭", null)
            .setNegativeButton("取消", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val saved = prefs().getString(Prefs.KEY_LOCK_PIN, "").orEmpty()
                if (input.text.toString() == saved) {
                    prefs().edit()
                        .putBoolean(Prefs.KEY_LOCK_ENABLED, false)
                        .remove(Prefs.KEY_LOCK_PIN)
                        .apply()
                    dialog.dismiss()
                    refreshPreferenceStatus()
                } else {
                    input.error = "密码错误"
                }
            }
        }
        dialog.show()
    }

    private fun pinInput(): EditText = EditText(requireContext()).apply {
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        hint = "4 位数字密码"
        setPadding(dp(24), dp(12), dp(24), 0)
    }

    private fun changeReminder() {
        val p = prefs()
        val enabled = p.getBoolean(Prefs.KEY_REMINDER_ENABLED, false)
        if (enabled) {
            AlertDialog.Builder(requireContext())
                .setTitle("提醒时间")
                .setItems(arrayOf("修改提醒时间", "关闭提醒")) { _, which ->
                    if (which == 0) showTimePicker() else disableReminder()
                }
                .show()
        } else {
            ensureNotificationPermission()
            showTimePicker()
        }
    }

    private fun showTimePicker() {
        val p = prefs()
        val hour = p.getInt(Prefs.KEY_REMINDER_HOUR, 21)
        val minute = p.getInt(Prefs.KEY_REMINDER_MINUTE, 0)
        TimePickerDialog(requireContext(), { _, h, m ->
            prefs().edit()
                .putBoolean(Prefs.KEY_REMINDER_ENABLED, true)
                .putInt(Prefs.KEY_REMINDER_HOUR, h)
                .putInt(Prefs.KEY_REMINDER_MINUTE, m)
                .apply()
            ReminderScheduler.schedule(requireContext())
            refreshPreferenceStatus()
            Toast.makeText(requireContext(), "已设置每日提醒", Toast.LENGTH_SHORT).show()
        }, hour, minute, true).show()
    }

    private fun disableReminder() {
        prefs().edit().putBoolean(Prefs.KEY_REMINDER_ENABLED, false).apply()
        ReminderScheduler.cancel(requireContext())
        refreshPreferenceStatus()
    }

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                requireActivity(),
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                1001
            )
        }
    }

    companion object {
        const val PREFS_NAME = Prefs.NAME
        const val KEY_SHOW_SECONDS = Prefs.KEY_SHOW_SECONDS
    }
}
