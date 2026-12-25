package com.mobilador.win11launcher

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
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
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

data class AppInfoItem(
    val label: String,
    val packageName: String,
    val launchIntent: Intent
)

class MainActivity : AppCompatActivity() {

    private var installedApps: List<AppInfoItem> = emptyList()
    private lateinit var pinnedGrid: GridLayout
    private lateinit var panelContainer: LinearLayout
    private lateinit var dimOverlay: View
    private lateinit var desktop: RelativeLayout

    private val prefs by lazy {
        getSharedPreferences("win11_launcher_prefs", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        installedApps = loadInstalledApps()

        desktop = RelativeLayout(this).apply {
            background = Win11WallpaperDrawable()
        }

        // Grade de atalhos fixados na área de trabalho
        pinnedGrid = GridLayout(this).apply {
            columnCount = 1
            setPadding(24, 36, 24, 160)
        }
        val gridParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            addRule(RelativeLayout.ALIGN_PARENT_TOP)
            addRule(RelativeLayout.ALIGN_PARENT_START)
        }
        desktop.addView(pinnedGrid, gridParams)
        refreshDesktopShortcuts()

        // Camada escura atrás do Menu Iniciar para fechar ao tocar fora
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
                setColor(Color.parseColor("#F01F242D"))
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

        // Botão rápido de Configurações no canto esquerdo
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

        // Ícones centralizados: Logo Windows 11 + Lupa estilo Windows 11
        val centerIcons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val startBtn = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(84, 84)
            setPadding(16, 16, 16, 16)
            setImageDrawable(Win11StartIconDrawable())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#18FFFFFF"))
                cornerRadius = 14f
            }
            setOnClickListener { toggleAppPanel(focusSearch = false) }
        }
        val searchBtn = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(84, 84)
            setPadding(16, 16, 16, 16)
            setImageDrawable(Win11SearchIconDrawable(Color.parseColor("#E6EBF2")))
            setOnClickListener { toggleAppPanel(focusSearch = true) }
        }
        centerIcons.addView(startBtn)
        centerIcons.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(18, 1)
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

    private fun getPinnedPackages(): List<String> {
        val saved = prefs.getString("pinned_apps", null)
        if (saved == null) {
            val defaults = installedApps.take(5).map { it.packageName }
            prefs.edit().putString("pinned_apps", defaults.joinToString(",")).apply()
            return defaults
        }
        return if (saved.isBlank()) emptyList() else saved.split(",").distinct()
    }

    private fun togglePinApp(app: AppInfoItem) {
        val current = getPinnedPackages().toMutableList()
        if (current.contains(app.packageName)) {
            current.remove(app.packageName)
            Toast.makeText(this, "Removido da área de trabalho: ${app.label}", Toast.LENGTH_SHORT).show()
        } else {
            current.add(app.packageName)
            Toast.makeText(this, "Fixado na área de trabalho: ${app.label}", Toast.LENGTH_SHORT).show()
        }
        prefs.edit().putString("pinned_apps", current.joinToString(",")).apply()
        refreshDesktopShortcuts()
    }

    private fun refreshDesktopShortcuts() {
        pinnedGrid.removeAllViews()
        val pinned = getPinnedPackages()
        val appsToShow = pinned.mapNotNull { pkg ->
            installedApps.find { it.packageName == pkg }
        }
        appsToShow.forEach { app ->
            pinnedGrid.addView(createDesktopShortcut(app))
        }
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
            setOnLongClickListener {
                togglePinApp(app)
                true
            }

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

        val searchBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(18, 12, 22, 12)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2A303C"))
                cornerRadius = 22f
                setStroke(1, Color.parseColor("#3DFFFFFF"))
            }
        }
        val searchIcon = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(44, 44)
            setImageDrawable(Win11SearchIconDrawable(Color.parseColor("#A5B0C2")))
        }
        val searchInput = EditText(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = 14
            }
            hint = "Pesquisar apps, jogos e configurações"
            setHintTextColor(Color.parseColor("#9DA5B4"))
            setTextColor(Color.WHITE)
            textSize = 14f
            background = null
        }
        searchBox.addView(searchIcon)
        searchBox.addView(searchInput)
        panelContainer.addView(searchBox)

        val helperHint = TextView(this).apply {
            text = "Todos os aplicativos  •  Toque longo fixa/remove da tela"
            setTextColor(Color.parseColor("#B6C0D0"))
            textSize = 12f
            setPadding(8, 18, 8, 10)
        }
        panelContainer.addView(helperHint)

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
                    setOnLongClickListener {
                        togglePinApp(app)
                        true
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

private class Win11StartIconDrawable : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0078D4")
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val size = minOf(b.width(), b.height()).toFloat()
        val left = b.centerX() - size / 2f
        val top = b.centerY() - size / 2f
        val gap = size * 0.06f
        val cell = (size - gap) / 2f
        val radius = cell * 0.14f

        for (row in 0..1) {
            for (col in 0..1) {
                val x0 = left + col * (cell + gap)
                val y0 = top + row * (cell + gap)
                val rect = RectF(x0, y0, x0 + cell, y0 + cell)
                canvas.drawRoundRect(rect, radius, radius, paint)
            }
        }
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

private class Win11SearchIconDrawable(color: Int) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val size = minOf(b.width(), b.height()).toFloat()
        paint.strokeWidth = maxOf(2.5f, size * 0.095f)

        val cx = b.centerX() - size * 0.05f
        val cy = b.centerY() - size * 0.05f
        val radius = size * 0.28f

        canvas.drawCircle(cx, cy, radius, paint)

        val angle = Math.toRadians(45.0)
        val startX = cx + (radius * Math.cos(angle)).toFloat()
        val startY = cy + (radius * Math.sin(angle)).toFloat()
        val endX = startX + size * 0.22f
        val endY = startY + size * 0.22f

        canvas.drawLine(startX, startY, endX, endY, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

private class Win11WallpaperDrawable : Drawable() {
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#07193A")
    }
    private val wave1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0D3B7A")
    }
    private val wave2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1864B8")
    }
    private val wave3Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38A3F1")
    }

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        canvas.drawRect(0f, 0f, w, h, basePaint)

        val p1 = Path().apply {
            moveTo(0f, h * 0.52f)
            cubicTo(w * 0.28f, h * 0.22f, w * 0.62f, h * 0.78f, w, h * 0.36f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(p1, wave1Paint)

        val p2 = Path().apply {
            moveTo(0f, h * 0.66f)
            cubicTo(w * 0.35f, h * 0.42f, w * 0.68f, h * 0.88f, w, h * 0.54f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(p2, wave2Paint)

        val p3 = Path().apply {
            moveTo(w * 0.12f, h * 0.78f)
            cubicTo(w * 0.45f, h * 0.58f, w * 0.75f, h * 0.92f, w, h * 0.68f)
            lineTo(w, h)
            lineTo(w * 0.12f, h)
            close()
        }
        canvas.drawPath(p3, wave3Paint)
    }

    override fun setAlpha(alpha: Int) {
        basePaint.alpha = alpha
        wave1Paint.alpha = alpha
        wave2Paint.alpha = alpha
        wave3Paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        basePaint.colorFilter = colorFilter
        wave1Paint.colorFilter = colorFilter
        wave2Paint.colorFilter = colorFilter
        wave3Paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
