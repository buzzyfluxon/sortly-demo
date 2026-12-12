package com.sortly.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.telephony.SubscriptionManager

object SimChoice {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("sim", Context.MODE_PRIVATE)

    fun active(ctx: Context): List<Int> {
        if (ctx.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return emptyList()
        return ctx.getSystemService(SubscriptionManager::class.java)
            .activeSubscriptionInfoList.orEmpty().sortedBy { it.simSlotIndex }.map { it.subscriptionId }
    }

    fun get(ctx: Context, address: String): Int? =
        prefs(ctx).getInt(address, -1).takeIf { it in active(ctx) }

    fun set(ctx: Context, address: String, id: Int) = prefs(ctx).edit().putInt(address, id).apply()
}
