package com.fathan.framr.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

object AppIconSwitcher {
    fun apply(context: Context, selected: AppIconVariant) {
        val pm = context.packageManager
        val pkg = context.packageName
        AppIconVariant.entries.forEach { variant ->
            val component = ComponentName(pkg, pkg + variant.aliasSuffix)
            val newState = if (variant == selected) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            pm.setComponentEnabledSetting(component, newState, PackageManager.DONT_KILL_APP)
        }
    }
}
