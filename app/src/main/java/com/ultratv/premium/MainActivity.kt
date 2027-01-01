package com.ultratv.premium

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val bgColor = Color.rgb(16, 16, 16)
    private val red = Color.rgb(229, 9, 20)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 35, 24, 24)
            setBackgroundColor(bgColor)
        }

        val title = TextView(this).apply {
            text = "ULTRATV PREMIUM"
            textSize = 27f
            setTextColor(red)
            gravity = Gravity.CENTER
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "Il tuo intrattenimento, in..." // Completa qui la tua frase tagliata nello screenshot
            textSize = 14f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 30)
        }
        root.addView(subtitle)

        setContentView(root)
    }
}
