package com.lipun.geminibubble

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(60, 120, 60, 60)
        }

        val infoText = TextView(this).apply {
            text = "1. Pehle Overlay permission allow karo.\n2. Phir Start Bubble par tap karo.\n\nGboard kholte hi Gemini bubble ready rahega!"
            textSize = 18f
            setPadding(0, 0, 0, 60)
        }

        val startBtn = Button(this).apply {
            text = "Start Gemini Bubble"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    startService(Intent(this@MainActivity, BubbleService::class.java))
                    finish()
                }
            }
        }

        layout.addView(infoText)
        layout.addView(startBtn)
        setContentView(layout)
    }
}
