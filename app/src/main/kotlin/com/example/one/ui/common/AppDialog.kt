package com.example.one.ui.common

import android.content.Context
import com.example.one.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** 统一风格的弹窗构建器 */
object AppDialog {
    fun builder(context: Context): MaterialAlertDialogBuilder =
        MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_App_MaterialAlertDialog)
}
