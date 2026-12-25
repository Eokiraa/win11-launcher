package com.mobilador.win11launcher

import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

data class AppInfoItem(
    val label: String,
    val packageName: String,
    val launchIntent: Intent
)

class MainActivity : AppCompatActivity() {

    private var installedApps: List<AppInfoItem> = emptyList()
    private lateinit var panelContainer: LinearLayout
    private lateinit var desktop: RelativeLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        installedApps = loadInstalledApps()

        desktop = RelativeLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0B2A5B"))
        }

        // Atalhos rápidos na área de trabalho (primeiros 4 apps encontrados)
        val shortcutsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.TOP
            setPadding(36, 48, 36, 36)
        }
        installedApps.take(4).forEach { app ->
            shortcutsBar.addView(createShortcutTile(app))
        }
        val shortcutsParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            addRule(RelativeLayout.ALIGN_PARENT_TOP)
        }
        desktop.addView(shortcutsBar, shortcutsParams)

        // Painel flutuante (Menu Iniciar / Lista e Busca de Apps)
        panelContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(24, 24, 24, 24)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F21C1C1C"))
                cornerRadius = 28f
            }
        }
        val panelParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        ).apply {
            setMargins(32, 80, 32, 165)
        }
        desktop.addView(panelContainer, panelParams)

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

        // Ícones centralizados (Iniciar + Busca)
        val centerIcons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val startBtn = TextView(this).apply {
            text = "⊞"
            setTextColor(Color.parseColor("#60CDFF"))
            textSize = 28f
            setPadding(24, 0, 24, 0)
            setOnClickListener { toggleAppPanel(focusSearch = false) }
        }
        val searchBtn = TextView(this).apply {
            text = "🔍"
            textSize = 20f
            setPadding(24, 0, 24, 0)
            setOnClickListener { toggleAppPanel(focusSearch = true) }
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

        // Relógio no canto direito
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

    private fun loadInstalledApps(): List<AppInfoItem> {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities: List<ResolveInfo> = packageManager.queryIntentActivities(mainIntent, 0)
        return activities
            .filter { it.activityInfo.packageName != packageName }
            .mapNotNull { info ->
                val pkg = info.activityInfo.packageName
                val launch = packageManager.getLaunchIntentForPackage(pkg) ?: return@mapNotNull null
                val label = info.loadLabel(packageManager)?.toString() ?: pkg
                AppInfoItem(label = label, packageName = pkg, launchIntent = launch)
            }
            .sortedBy { it.label.lowercase() }
    }

    private fun createShortcutTile(app: AppInfoItem): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(16, 12, 16, 12)
            setOnClickListener { launchApp(app) }

            val iconView = ImageView(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(96, 96)
                setImageDrawable(packageManager.getApplicationIcon(app.packageName))
            }
            val nameView = TextView(this@MainActivity).apply {
                text = app.label
                setTextColor(Color.WHITE)
                textSize = 12f
                maxLines = 1
                gravity = Gravity.CENTER
                setPadding(0, 8, 0, 0)
            }
            addView(iconView)
            addView(nameView)
        }
    }

    private fun toggleAppPanel(focusSearch: Boolean) {
        if (panelContainer.visibility == View.VISIBLE) {
            panelContainer.visibility = View.GONE
            return
        }
        buildAppPanel(focusSearch)
        panelContainer.visibility = View.VISIBLE
    }

    private fun buildAppPanel(focusSearch: Boolean) {
        panelContainer.removeAllViews()

        val header = TextView(this).apply {
            text = "Aplicativos e Jogos"
            setTextColor(Color.WHITE)
            textSize = 18f
            setPadding(8, 0, 8, 12)
        }
        panelContainer.addView(header)

        val searchInput = EditText(this).apply {
            hint = "Pesquisar app ou jogo..."
            setHintTextColor(Color.parseColor("#9E9E9E"))
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(20, 14, 20, 14)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2B2B2B"))
                cornerRadius = 16f
            }
        }
        panelContainer.addView(searchInput)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply {
                topMargin = 16
            }
        }
        val listLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scrollView.addView(listLayout)
        panelContainer.addView(scrollView)

        fun renderList(query: String) {
            listLayout.removeAllViews()
            val filtered = if (query.isBlank()) {
                installedApps
            } else {
                installedApps.filter { it.label.contains(query.trim(), ignoreCase = true) }
            }

            filtered.forEach { app ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(12, 14, 12, 14)
                    setOnClickListener {
                        panelContainer.visibility = View.GONE
                        launchApp(app)
                    }
                }
                val icon = ImageView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(76, 76)
                    setImageDrawable(packageManager.getApplicationIcon(app.packageName))
                }
                val title = TextView(this).apply {
                    text = app.label
                    setTextColor(Color.WHITE)
                    textSize = 15f
                    setPadding(20, 0, 0, 0)
                }
                row.addView(icon)
                row.addView(title)
                listLayout.addView(row)
            }
        }

        renderList("")

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderList(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        if (focusSearch) {
            searchInput.requestFocus()
        }
    }

    private fun launchApp(app: AppInfoItem) {
        val intent = app.launchIntent.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }
}
