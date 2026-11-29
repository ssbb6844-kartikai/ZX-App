package com.zx.floatingruler

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(48, 48, 48, 48)
        }

        val logoView = ImageView(this).apply {
            setImageResource(R.drawable.ic_zx_logo)
            layoutParams = LinearLayout.LayoutParams(240, 240).apply {
                bottomMargin = 24
            }
        }

        val title = TextView(this).apply {
            text = "ZX Floating Angle Ruler"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 36)
        }

        val btnStart = Button(this).apply {
            text = "Launch ZX Panel"
            setBackgroundColor(Color.parseColor("#06B6D4"))
            setTextColor(Color.BLACK)
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                    Toast.makeText(this@MainActivity, "Allow 'Display over other apps' for ZX", Toast.LENGTH_LONG).show()
                } else {
                    startService(Intent(this@MainActivity, FloatingRulerService::class.java))
                    finish()
                }
            }
        }

        layout.addView(logoView)
        layout.addView(title)
        layout.addView(btnStart)
        setContentView(layout)
    }
}
