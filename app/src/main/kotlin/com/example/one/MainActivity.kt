package com.example.one

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.navigation.findNavController
import androidx.navigation.ui.setupWithNavController
import com.example.one.databinding.ActivityMainBinding
import com.example.one.settings.Prefs
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val topLevelDestinations = setOf(
        R.id.nav_home, R.id.nav_calendar, R.id.nav_stats, R.id.nav_settings
    )

    override fun attachBaseContext(newBase: Context) {
        val scale = Prefs.get(newBase).getFloat(Prefs.KEY_FONT_SCALE, 1f)
        if (scale == 1f) {
            super.attachBaseContext(newBase)
        } else {
            val config = Configuration(newBase.resources.configuration).apply {
                fontScale = scale
            }
            super.attachBaseContext(newBase.createConfigurationContext(config))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navController = findNavController(R.id.nav_host_fragment_content_main)
        binding.bottomNav.setupWithNavController(navController)

        // 详情/写日记等二级页面隐藏底部导航
        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.bottomNav.isVisible = destination.id in topLevelDestinations
            ViewCompat.requestApplyInsets(binding.root)
        }

        setupImmersiveSystemBars()
        requestUnlockIfNeeded()
    }

    /**
     * 沉浸式系统栏：系统栏透明，图标颜色随深浅色模式切换；
     * 顶部按状态栏高度留白，底部按导航栏高度留白。
     */
    private fun setupImmersiveSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNight
            isAppearanceLightNavigationBars = !isNight
        }

        val navHost = findViewById<View>(R.id.nav_host_fragment_content_main)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.root.updatePadding(top = bars.top)
            if (binding.bottomNav.isVisible) {
                binding.bottomNav.updatePadding(bottom = bars.bottom)
                navHost.updatePadding(bottom = 0)
            } else {
                binding.bottomNav.updatePadding(bottom = 0)
                navHost.updatePadding(bottom = bars.bottom)
            }
            insets
        }
    }

    private fun requestUnlockIfNeeded() {
        val prefs = Prefs.get(this)
        if (!prefs.getBoolean(Prefs.KEY_LOCK_ENABLED, false)) return
        if (LockState.unlocked) return
        val pin = prefs.getString(Prefs.KEY_LOCK_PIN, "").orEmpty()
        if (pin.isEmpty()) return

        // 使用全屏、不透明的独立窗口，而不是普通对话框，避免解锁前看到首页。
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val dialog = AppCompatDialog(this, R.style.Theme_AppLock).apply {
            setCancelable(false)
            setContentView(R.layout.dialog_lock)
        }
        val tilPin = dialog.findViewById<TextInputLayout>(R.id.tilLockPin)!!
        val input = dialog.findViewById<TextInputEditText>(R.id.edtLockPin)!!
        val unlockButton = dialog.findViewById<View>(R.id.btnUnlock)!!

        fun tryUnlock() {
            if (input.text?.toString() == pin) {
                LockState.unlocked = true
                dialog.dismiss()
            } else {
                tilPin.error = "密码错误"
                input.text?.clear()
            }
        }

        unlockButton.setOnClickListener { tryUnlock() }
        input.setOnEditorActionListener { _, _, _ ->
            tryUnlock()
            true
        }
        dialog.setOnDismissListener {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        dialog.show()
        dialog.window?.apply {
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
            setBackgroundDrawableResource(R.color.bg)
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
        }
    }
}

/** 进程内解锁状态：应用被系统回收后会自动重新上锁 */
object LockState {
    var unlocked: Boolean = false
}
