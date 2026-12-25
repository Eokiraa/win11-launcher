package com.mobilador.win11launcher

import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.GridLayout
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
    private lateinit var dimOverlay: View
    private lateinit var desktop: RelativeLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        installedApps = loadInstalledApps()

        desktop = RelativeLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#0A1E46"),
                    Color.parseColor("#113E82"),
                    Color.parseColor("#0A1E46")
                )
            )
        }

        // Grade de atalhos na área de trabalho (lado esquerdo, estilo Windows 11)
        val desktopGrid = GridLayout(this).apply {
            columnCount = 1
            setPadding(24, 36, 24, 160)
        }
        installedApps.take(6).forEach { app ->
            desktopGrid.addView(createDesktopShortcut(app))
        }
        val desktopGridParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            addRule(RelativeLayout.ALIGN_PARENT_TOP)
            addRule(RelativeLayout.ALIGN_PARENT_START)
        }
        desktop.addView(desktopGrid, desktopGridParams)

        // Camada invisível atrás do Menu Iniciar para fechar ao tocar fora
        dimOverlay = View(this).apply {
            visibility = View.GONE
            setBackgroundColor(Color.parseColor("#44000000"))
            setOnClickListener { closeStartMenu() }
        }
        desktop.addView(
            dimOverlay,
            RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
            )
        )

        // Painel flutuante (Menu Iniciar estilo Windows 11)
        panelContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(28, 28, 28, 24)
            elevation = 16f
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EE1F242D"))
                cornerRadius = 28f
                setStroke(2, Color.parseColor("#33FFFFFF"))
            }
        }
        val panelParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        ).apply {
            addRule(RelativeLayout.CENTER_HORIZONTAL)
            setMargins(36, 90, 36, 170)
        }
        desktop.addView(panelContainer, panelParams)

        // Barra de tarefas inferior (estilo Windows 11)
        val taskbar = RelativeLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E61A1D24"))
                setStroke(1, Color.parseColor("#2AFFFFFF"))
            }
            setPadding(24, 0, 24, 0)
        }
        val taskbarParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            144
        ).apply {
            addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
        }

        // Botão rápido de Configurações no canto esquerdo (para definir como launcher padrão)
        val settingsBtn = TextView(this).apply {
            text = "⚙"
            setTextColor(Color.parseColor("#D0D7E2"))
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(16, 0, 16, 0)
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            }
        }
        val settingsParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        ).apply {
            addRule(RelativeLayout.ALIGN_PARENT_START)
        }
        taskbar.addView(settingsBtn, settingsParams)

        // Ícones centralizados (Iniciar + Busca)
        val centerIcons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val startBtn = TextView(this).apply {
            text = "⊞"
            setTextColor(Color.parseColor("#60CDFF"))
            textSize = 30f
            setPadding(28, 8, 28, 8)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#18FFFFFF"))
                cornerRadius = 14f
            }
            setOnClickListener { toggleAppPanel(focusSearch = false) }
        }
        val searchBtn = TextView(this).apply {
            text = "🔍"
            textSize = 20f
            setPadding(28, 8, 28, 8)
            setOnClickListener { toggleAppPanel(focusSearch = true) }
        }
        centerIcons.addView(startBtn)
        centerIcons.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(16, 1)
        })
        centerIcons.addView(searchBtn)

        val centerParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        ).apply {
            addRule(RelativeLayout.CENTER_IN_PARENT)
        }
        taskbar.addView(centerIcons, centerParams)

        // Bandeja do sistema no canto direito (Hora + Data)
        val trayLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            setPadding(12, 0, 8, 0)
        }
        val clock = TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "HH:mm"
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END
        }
        val date = TextClock(this).apply {
            format24Hour = "dd/MM/yyyy"
            format12Hour = "dd/MM/yyyy"
            setTextColor(Color.parseColor("#C7CED9"))
            textSize = 11f
            gravity = Gravity.END
        }
        trayLayout.addView(clock)
        trayLayout.addView(date)

        val trayParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        ).apply {
            addRule(RelativeLayout.ALIGN_PARENT_END)
        }
        taskbar.addView(trayLayout, trayParams)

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

    private fun createDesktopShortcut(app: AppInfoItem): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(12, 12, 12, 12)
            layoutParams = GridLayout.LayoutParams().apply {
                width = 160
                setMargins(0, 0, 8, 8)
            }
            setOnClickListener { launchApp(app) }

            val iconView = ImageView(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(92, 92)
                setImageDrawable(packageManager.getApplicationIcon(app.packageName))
            }
            val nameView = TextView(this@MainActivity).apply {
                text = app.label
                setTextColor(Color.WHITE)
                textSize = 11f
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                setShadowLayer(4f, 0f, 1f, Color.BLACK)
                setPadding(0, 6, 0, 0)
            }
            addView(iconView)
            addView(nameView)
        }
    }

    private fun toggleAppPanel(focusSearch: Boolean) {
        if (panelContainer.visibility == View.VISIBLE) {
            closeStartMenu()
            return
        }
        buildAppPanel(focusSearch)
        dimOverlay.visibility = View.VISIBLE
        panelContainer.visibility = View.VISIBLE
    }

    private fun closeStartMenu() {
        dimOverlay.visibility = View.GONE
        panelContainer.visibility = View.GONE
    }

    private fun buildAppPanel(focusSearch: Boolean) {
        panelContainer.removeAllViews()

        val searchInput = EditText(this).apply {
            hint = "Pesquisar apps, jogos e configurações"
            setHintTextColor(Color.parseColor("#9DA5B4"))
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(24, 16, 24, 16)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2A303C"))
                cornerRadius = 22f
                setStroke(1, Color.parseColor("#3DFFFFFF"))
            }
        }
        panelContainer.addView(searchInput)

        val pinnedLabel = TextView(this).apply {
            text = "Todos os aplicativos"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(8, 20, 8, 10)
        }
        panelContainer.addView(pinnedLabel)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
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
                    setPadding(16, 14, 16, 14)
                    background = GradientDrawable().apply {
                        setColor(Color.TRANSPARENT)
                        cornerRadius = 14f
                    }
                    setOnClickListener {
                        closeStartMenu()
                        launchApp(app)
                    }
                }
                val icon = ImageView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(72, 72)
                    setImageDrawable(packageManager.getApplicationIcon(app.packageName))
                }
                val title = TextView(this).apply {
                    text = app.label
                    setTextColor(Color.WHITE)
                    textSize = 14f
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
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
