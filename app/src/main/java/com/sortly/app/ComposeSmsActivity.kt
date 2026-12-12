package com.sortly.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle

class ComposeSmsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, MainActivity::class.java).apply { data = intent.data })
        finish()
    }
}
