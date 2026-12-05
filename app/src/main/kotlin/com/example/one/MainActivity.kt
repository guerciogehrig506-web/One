package com.example.one

import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.navigation.findNavController
import androidx.navigation.ui.setupWithNavController
import com.example.one.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val topLevelDestinations = setOf(
        R.id.nav_home, R.id.nav_calendar, R.id.nav_stats, R.id.nav_settings
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navController = findNavController(R.id.nav_host_fragment_content_main)
        binding.bottomNav.setupWithNavController(navController)

        // 详情/写日记为全屏页面，隐藏底部导航
        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.bottomNav.isVisible = destination.id in topLevelDestinations
            ViewCompat.requestApplyInsets(binding.root)
        }

        setupImmersiveSystemBars()
    }

    /**
     * 沉浸式系统栏：系统栏透明、图标深色；
     * 顶部按状态栏高度留白，底部按导航栏高度留白，避免内容被遮挡。
     */
    private fun setupImmersiveSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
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
}
