package com.ultratv.premium

import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

private val background = Color.rgb(16, 16, 16)
private val red = Color.rgb(229, 9, 20)
private val white = Color.WHITE

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val root = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(24, 35, 24, 24)
        setBackgroundColor(background)
    }

    val title = TextView(this).apply {
        text = "ULTRATV PREMIUM"
        textSize = 27f
        setTextColor(red)
        gravity = Gravity.CENTER
    }

    root.addView(title)

    val subtitle = TextView(this).apply {
        text = "Il tuo intrattenimento, in un'unica app"
        textSize = 14f
        setTextColor(white)
        gravity = Gravity.CENTER
        setPadding(0, 12, 0, 30)
    }

    root.addView(subtitle)

    addSection(root, "🎬 Cinema e intrattenimento")
    addSection(root, "⚽ Sport")
    addSection(root, "📺 Canali TV")
    addSection(root, "⭐ Preferiti")
    addSection(root, "📊 Dashboard")
    addSection(root, "⚙ Impostazioni")

    val footer = TextView(this).apply {
        text = "ULTRATV PREMIUM • VERSIONE 1.0"
        textSize = 11f
        setTextColor(Color.GRAY)
        gravity = Gravity.CENTER
        setPadding(0, 30, 0, 0)
    }

    root.addView(footer)

    setContentView(root)
}

private fun addSection(
    root: LinearLayout,
    label: String
) {
    val button = Button(this).apply {
        text = label
        textSize = 16f
        setTextColor(white)
        setBackgroundColor(Color.rgb(38, 38, 38))
        setOnClickListener {
            Toast.makeText(
                this@MainActivity,
                "$label: sezione in sviluppo",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val params = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        58
    )

    params.bottomMargin = 12

    root.addView(button, params)
}

}
