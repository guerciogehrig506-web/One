package com.example.one.ui.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.one.R
import com.example.one.data.DiaryStore
import com.example.one.reminder.ReminderReceiver
import com.example.one.reminder.ReminderScheduler
import com.example.one.settings.Prefs
import com.example.one.ui.common.AppDialog
import com.example.one.ui.common.AvatarStore
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SettingsFragment : Fragment() {

    private lateinit var ivAvatar: ImageView
    private lateinit var tvNickname: TextView
    private lateinit var tvSignature: TextView
    private lateinit var tvDays: TextView
    private lateinit var tvTotal: TextView
    private lateinit var tvStreak: TextView
    private lateinit var tvFontStatus: TextView
    private lateinit var tvDiaryLayoutStatus: TextView
    private lateinit var tvHomeQuoteStatus: TextView
    private lateinit var tvStartPageStatus: TextView
    private lateinit var tvLockStatus: TextView
    private lateinit var tvReminderStatus: TextView
    private lateinit var tvDarkStatus: TextView
    private lateinit var tvVersion: TextView

    private val dayKeyFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())

    private var afterNotificationPermission: (() -> Unit)? = null
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val action = afterNotificationPermission
            afterNotificationPermission = null
            if (granted) {
                action?.invoke()
            } else {
                Toast.makeText(requireContext(), "未获得通知权限，无法发送通知", Toast.LENGTH_LONG).show()
            }
        }

    private val pickAvatar =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri == null) return@registerForActivityResult
            val ctx = context ?: return@registerForActivityResult
            if (AvatarStore.save(ctx, uri)) {
                loadAvatar()
            } else {
                Toast.makeText(ctx, "头像设置失败", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ivAvatar = view.findViewById(R.id.ivAvatar)
        tvNickname = view.findViewById(R.id.tvNickname)
        tvSignature = view.findViewById(R.id.tvSignature)
        tvDays = view.findViewById(R.id.tvDays)
        tvTotal = view.findViewById(R.id.tvTotal)
        tvStreak = view.findViewById(R.id.tvStreak)
        tvFontStatus = view.findViewById(R.id.tvFontStatus)
        tvDiaryLayoutStatus = view.findViewById(R.id.tvDiaryLayoutStatus)
        tvHomeQuoteStatus = view.findViewById(R.id.tvHomeQuoteStatus)
        tvStartPageStatus = view.findViewById(R.id.tvStartPageStatus)
        tvLockStatus = view.findViewById(R.id.tvLockStatus)
        tvReminderStatus = view.findViewById(R.id.tvReminderStatus)
        tvDarkStatus = view.findViewById(R.id.tvDarkStatus)
        tvVersion = view.findViewById(R.id.tvVersion)

        view.findViewById<View>(R.id.btnSettings).setOnClickListener { showAbout() }
        view.findViewById<View>(R.id.profileArea).setOnClickListener { editProfile() }
        ivAvatar.setOnClickListener { showAvatarSheet() }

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
        view.findViewById<View>(R.id.rowDiaryLayout).setOnClickListener { changeDiaryLayout() }
        view.findViewById<View>(R.id.rowHomeQuote).setOnClickListener { toggleHomeQuote() }
        view.findViewById<View>(R.id.rowStartPage).setOnClickListener { changeStartPage() }
        view.findViewById<View>(R.id.rowLock).setOnClickListener { toggleLock() }
        view.findViewById<View>(R.id.rowReminder).setOnClickListener { changeReminder() }
        view.findViewById<View>(R.id.rowNotificationTest).setOnClickListener { showNotificationTestOptions() }
        view.findViewById<View>(R.id.rowDark).setOnClickListener { changeDarkMode() }

        tvVersion.text = "版本 " + appVersion()
    }

    override fun onResume() {
        super.onResume()
        refreshProfile()
        refreshStats()
        refreshPreferenceStatus()
        loadAvatar()
        if (prefs().getBoolean(Prefs.KEY_REMINDER_ENABLED, false)) {
            // 返回页面时校准下一次系统闹钟。
            ReminderScheduler.schedule(requireContext())
        }
    }

    private fun prefs() = Prefs.get(requireContext())

    private fun refreshProfile() {
        tvNickname.text = prefs().getString(Prefs.KEY_NICKNAME, "").orEmpty().ifBlank { "未命名" }
        tvSignature.text = prefs().getString(Prefs.KEY_SIGNATURE, "").orEmpty()
            .ifBlank { "写日记，是在整理自己" }
    }

    private fun loadAvatar() {
        val bitmap = AvatarStore.load(requireContext())
        if (bitmap != null) {
            ivAvatar.setPadding(0, 0, 0, 0)
            ivAvatar.imageTintList = null
            ivAvatar.setImageBitmap(bitmap)
        } else {
            val pad = dp(17)
            ivAvatar.setPadding(pad, pad, pad, pad)
            ivAvatar.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), R.color.accent_dark)
            )
            ivAvatar.setImageResource(R.drawable.ic_pencil)
        }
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

        tvDiaryLayoutStatus.text = if (p.getBoolean(Prefs.KEY_NOTES_GRID, false)) "网格" else "列表"
        setPill(tvDiaryLayoutStatus, styled = true, accent = false)
        val showHomeQuote = p.getBoolean(Prefs.KEY_SHOW_HOME_QUOTE, true)
        tvHomeQuoteStatus.text = if (showHomeQuote) "显示" else "隐藏"
        setPill(tvHomeQuoteStatus, styled = showHomeQuote, accent = showHomeQuote)
        tvStartPageStatus.text = when (p.getString(Prefs.KEY_START_PAGE, "home")) {
            "calendar" -> "日历"
            "stats" -> "统计"
            "settings" -> "我的"
            else -> "日记"
        }
        setPill(tvStartPageStatus, styled = true, accent = false)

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

    private fun showAvatarSheet() {
        val dialog = BottomSheetDialog(requireContext(), R.style.ThemeOverlay_App_BottomSheet)
        val sheet = layoutInflater.inflate(R.layout.dialog_avatar_sheet, null)
        dialog.setContentView(sheet)

        sheet.findViewById<View>(R.id.optPick).setOnClickListener {
            dialog.dismiss()
            pickAvatar.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        sheet.findViewById<View>(R.id.optReset).setOnClickListener {
            dialog.dismiss()
            AvatarStore.clear(requireContext())
            loadAvatar()
        }
        sheet.findViewById<View>(R.id.optCancel).setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun editProfile() {
        val container = layoutInflater.inflate(R.layout.dialog_profile_edit, null)
        val nameInput = container.findViewById<TextInputEditText>(R.id.edtNickname)
        val signatureInput = container.findViewById<TextInputEditText>(R.id.edtSignature)
        nameInput.setText(prefs().getString(Prefs.KEY_NICKNAME, "").orEmpty())
        signatureInput.setText(prefs().getString(Prefs.KEY_SIGNATURE, "").orEmpty())

        AppDialog.builder(requireContext())
            .setTitle("编辑个人信息")
            .setView(container)
            .setPositiveButton("保存") { _, _ ->
                prefs().edit()
                    .putString(Prefs.KEY_NICKNAME, nameInput.text?.toString()?.trim().orEmpty())
                    .putString(Prefs.KEY_SIGNATURE, signatureInput.text?.toString()?.trim().orEmpty())
                    .apply()
                refreshProfile()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showAbout() {
        AppDialog.builder(requireContext())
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

    private fun changeDiaryLayout() {
        val isGrid = prefs().getBoolean(Prefs.KEY_NOTES_GRID, false)
        AppDialog.builder(requireContext())
            .setTitle("日记列表样式")
            .setSingleChoiceItems(arrayOf("列表", "网格"), if (isGrid) 1 else 0) { dialog, which ->
                prefs().edit().putBoolean(Prefs.KEY_NOTES_GRID, which == 1).apply()
                refreshPreferenceStatus()
                dialog.dismiss()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun toggleHomeQuote() {
        val show = !prefs().getBoolean(Prefs.KEY_SHOW_HOME_QUOTE, true)
        prefs().edit().putBoolean(Prefs.KEY_SHOW_HOME_QUOTE, show).apply()
        refreshPreferenceStatus()
    }

    private fun changeStartPage() {
        val labels = arrayOf("日记", "日历", "统计", "我的")
        val values = arrayOf("home", "calendar", "stats", "settings")
        val current = prefs().getString(Prefs.KEY_START_PAGE, "home")
        val checked = values.indexOf(current).let { if (it == -1) 0 else it }
        AppDialog.builder(requireContext())
            .setTitle("默认启动页")
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                prefs().edit().putString(Prefs.KEY_START_PAGE, values[which]).apply()
                refreshPreferenceStatus()
                dialog.dismiss()
                Toast.makeText(requireContext(), "将在下次启动时生效", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun changeFontSize() {
        val labels = arrayOf("小", "中", "大")
        val scales = floatArrayOf(0.9f, 1f, 1.15f)
        val current = prefs().getFloat(Prefs.KEY_FONT_SCALE, 1f)
        val checked = scales.indexOfFirst { kotlin.math.abs(it - current) < 0.01f }
            .let { if (it == -1) 1 else it }
        AppDialog.builder(requireContext())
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
        AppDialog.builder(requireContext())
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
        showPinDialog(
            title = "设置密码锁",
            message = "设置 4 位数字密码，启动应用时需要输入",
            positive = "开启"
        ) { pin ->
            if (pin.length != 4) {
                "请输入 4 位数字"
            } else {
                prefs().edit()
                    .putBoolean(Prefs.KEY_LOCK_ENABLED, true)
                    .putString(Prefs.KEY_LOCK_PIN, pin)
                    .apply()
                com.example.one.LockState.unlocked = true
                refreshPreferenceStatus()
                null
            }
        }
    }

    private fun verifyPinToDisable() {
        showPinDialog(
            title = "关闭密码锁",
            message = "请输入当前密码",
            positive = "关闭"
        ) { pin ->
            val saved = prefs().getString(Prefs.KEY_LOCK_PIN, "").orEmpty()
            if (pin == saved) {
                prefs().edit()
                    .putBoolean(Prefs.KEY_LOCK_ENABLED, false)
                    .remove(Prefs.KEY_LOCK_PIN)
                    .apply()
                refreshPreferenceStatus()
                null
            } else {
                "密码错误"
            }
        }
    }

    /** 返回错误文案表示校验失败，返回 null 表示成功并自动关闭弹窗 */
    private fun showPinDialog(
        title: String,
        message: String,
        positive: String,
        onConfirm: (String) -> String?
    ) {
        val container = layoutInflater.inflate(R.layout.dialog_pin, null)
        val tilPin = container.findViewById<TextInputLayout>(R.id.tilPin)
        val input = container.findViewById<TextInputEditText>(R.id.edtPin)
        val dialog = AppDialog.builder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setView(container)
            .setPositiveButton(positive, null)
            .setNegativeButton("取消", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val error = onConfirm(input.text?.toString().orEmpty())
                if (error == null) {
                    dialog.dismiss()
                } else {
                    tilPin.error = error
                }
            }
        }
        dialog.show()
    }

    private fun changeReminder() {
        val p = prefs()
        val enabled = p.getBoolean(Prefs.KEY_REMINDER_ENABLED, false)
        if (enabled) {
            AppDialog.builder(requireContext())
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
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(p.getInt(Prefs.KEY_REMINDER_HOUR, 21))
            .setMinute(p.getInt(Prefs.KEY_REMINDER_MINUTE, 0))
            .setTitleText("提醒时间")
            .build()

        picker.addOnPositiveButtonClickListener {
            prefs().edit()
                .putBoolean(Prefs.KEY_REMINDER_ENABLED, true)
                .putInt(Prefs.KEY_REMINDER_HOUR, picker.hour)
                .putInt(Prefs.KEY_REMINDER_MINUTE, picker.minute)
                .apply()
            ReminderScheduler.schedule(requireContext())
            refreshPreferenceStatus()
            Toast.makeText(requireContext(), "已设置每日提醒", Toast.LENGTH_SHORT).show()
        }
        picker.show(childFragmentManager, "time_picker")
    }

    private fun disableReminder() {
        prefs().edit().putBoolean(Prefs.KEY_REMINDER_ENABLED, false).apply()
        ReminderScheduler.cancel(requireContext())
        refreshPreferenceStatus()
    }

    private fun ensureNotificationPermission(onGranted: (() -> Unit)? = null) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            onGranted?.invoke()
            return
        }
        afterNotificationPermission = onGranted
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun showNotificationTestOptions() {
        AppDialog.builder(requireContext())
            .setTitle("通知测试")
            .setItems(arrayOf("立即发送", "一分钟后发送")) { _, which ->
                if (which == 0) sendTestNotification() else scheduleTestNotification()
            }
            .show()
    }

    private fun scheduleTestNotification() {
        ensureNotificationPermission {
            ReminderScheduler.scheduleTest(requireContext())
            Toast.makeText(
                requireContext(),
                "定时测试已设置，请锁屏等待一分钟",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun sendTestNotification() {
        ensureNotificationPermission {
            if (ReminderReceiver.send(requireContext(), isTest = true)) {
                Toast.makeText(requireContext(), "测试通知已发送", Toast.LENGTH_SHORT).show()
            } else {
                AppDialog.builder(requireContext())
                    .setTitle("暂时无法发送通知")
                    .setMessage("请在系统设置中开启应用通知，并允许“写日记提醒”通知渠道。")
                    .setPositiveButton("去开启") { _, _ -> openNotificationSettings() }
                    .setNegativeButton("取消", null)
                    .show()
            }
        }
    }

    private fun openNotificationSettings() {
        val context = requireContext()
        try {
            startActivity(
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    putExtra(Settings.EXTRA_CHANNEL_ID, ReminderReceiver.CHANNEL_ID)
                }
            )
        } catch (_: ActivityNotFoundException) {
            startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                )
            )
        }
    }

    companion object {
        const val PREFS_NAME = Prefs.NAME
        const val KEY_SHOW_SECONDS = Prefs.KEY_SHOW_SECONDS
    }
}
