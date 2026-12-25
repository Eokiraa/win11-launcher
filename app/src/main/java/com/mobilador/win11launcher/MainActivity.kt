package com.mobilador.win11launcher

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Area de trabalho (fundo estilo Windows 11)
        val desktop = RelativeLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0B2A5B"))
        }

        // Texto simples no centro so para confirmar que abriu
        val title = TextView(this).apply {
            text = "Win11 Launcher - Etapa 1"
            setTextColor(Color.WHITE)
            textSize = 20f
        }
        val titleParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            addRule(RelativeLayout.CENTER_IN_PARENT)
        }
        desktop.addView(title, titleParams)

        // Barra de tarefas embaixo
        val taskbar = RelativeLayout(this).apply {
            setBackgroundColor(Color.parseColor("#E61E1E1E"))
            setPadding(24, 0, 24, 0)
        }
        val taskbarParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            140
        ).apply {
            addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
        }

        // Icones centralizados (Iniciar + Busca)
        val centerIcons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val startBtn = TextView(this).apply {
            text = "⊞"
            setTextColor(Color.parseColor("#60CDFF"))
            textSize = 28f
            setPadding(24, 0, 24, 0)
        }
        val searchBtn = TextView(this).apply {
            text = "🔍"
            textSize = 20f
            setPadding(24, 0, 24, 0)
        }
        centerIcons.addView(startBtn)
        centerIcons.addView(searchBtn)

        val centerParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        ).apply {
            addRule(RelativeLayout.CENTER_IN_PARENT)
        }
        taskbar.addView(centerIcons, centerParams)

        // Relogio no canto direito
        val clock = TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "HH:mm"
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
        }
        val clockParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        ).apply {
            addRule(RelativeLayout.ALIGN_PARENT_END)
        }
        taskbar.addView(clock, clockParams)

        desktop.addView(taskbar, taskbarParams)
        setContentView(desktop)
    }
}
