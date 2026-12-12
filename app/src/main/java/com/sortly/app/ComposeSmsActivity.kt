package com.sortly.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle

class ComposeSmsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val query = intent.data?.schemeSpecificPart?.substringAfter('?', "").orEmpty()
        val body = intent.getStringExtra("sms_body")
            ?: intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: query.split('&').firstOrNull { it.startsWith("body=") }?.removePrefix("body=")?.let(android.net.Uri::decode)
        startActivity(Intent(this, MainActivity::class.java).apply {
            data = intent.data
            putExtra(Intent.EXTRA_TEXT, body)
        })
        finish()
    }
}
