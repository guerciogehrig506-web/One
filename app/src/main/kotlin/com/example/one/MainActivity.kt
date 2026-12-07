package com.example.one

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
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
        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = when (
                Prefs.get(this).getString(Prefs.KEY_START_PAGE, "home")
            ) {
                "calendar" -> R.id.nav_calendar
                "stats" -> R.id.nav_stats
                "settings" -> R.id.nav_settings
                else -> R.id.nav_home
            }
        }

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
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            binding.appContent.updatePadding(top = bars.top)
            if (binding.bottomNav.isVisible) {
                binding.bottomNav.updatePadding(bottom = bars.bottom)
                navHost.updatePadding(bottom = 0)
            } else {
                binding.bottomNav.updatePadding(bottom = 0)
                navHost.updatePadding(bottom = bars.bottom)
            }
            // 锁屏页输入密码时，把遮罩内容整体上移，避免键盘盖住输入框和按钮。
            val lockOverlay = binding.root.findViewById<View>(R.id.lockOverlay)
            if (lockOverlay.isVisible) {
                val pad = (ime - bars.bottom).coerceAtLeast(0)
                lockOverlay.setPadding(
                    lockOverlay.paddingLeft,
                    lockOverlay.paddingTop,
                    lockOverlay.paddingRight,
                    pad
                )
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

        // 解锁前不绘制主页；遮罩属于当前窗口，可完整覆盖状态栏与导航栏区域。
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        binding.appContent.isVisible = false
        val overlay = binding.root.findViewById<View>(R.id.lockOverlay)
        overlay.isVisible = true
        val backCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        }
        onBackPressedDispatcher.addCallback(this, backCallback)

        val tilPin = overlay.findViewById<TextInputLayout>(R.id.tilLockPin)
        val input = overlay.findViewById<TextInputEditText>(R.id.edtLockPin)
        val unlockButton = overlay.findViewById<View>(R.id.btnUnlock)

        fun tryUnlock() {
            if (input.text?.toString() == pin) {
                LockState.unlocked = true
                WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.ime())
                overlay.isVisible = false
                binding.appContent.isVisible = true
                backCallback.remove()
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                ViewCompat.requestApplyInsets(binding.root)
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
        input.doAfterTextChanged { text ->
            if (text?.length == 4) {
                tryUnlock()
            } else if (!text.isNullOrEmpty()) {
                tilPin.error = null
            }
        }
    }
}

/** 进程内解锁状态：应用被系统回收后会自动重新上锁 */
object LockState {
    var unlocked: Boolean = false
}
