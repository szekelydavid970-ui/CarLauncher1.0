package com.carlauncher.pcm

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var prefs: SharedPreferences
    private lateinit var audio: AudioManager

    /** Pixels per "design pixel". The design is 1024x600; everything scales from that. */
    private var scale = 1f

    private var apps: List<AppEntry> = emptyList()
    private var icons: Map<ComponentName, Drawable> = emptyMap()

    private var page = 0
    private var showingApps = false
    private var lastPlaying: Boolean? = null

    private lateinit var homeView: SwipeFrame
    private lateinit var grid: LinearLayout
    private lateinit var dotsRow: LinearLayout
    private lateinit var chevLeft: View
    private lateinit var chevRight: View
    private lateinit var appsView: ScrollView
    private lateinit var appsGrid: LinearLayout
    private lateinit var titleText: TextView
    private lateinit var backBtn: View
    private lateinit var topBar: View
    private lateinit var playIcon: IconView
    private lateinit var blackout: View

    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            reloadApps()
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            updatePlayIcon()
            handler.postDelayed(this, 1500)
        }
    }

    // ---------------------------------------------------------------- lifecycle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("launcher", MODE_PRIVATE)
        audio = getSystemService(AUDIO_SERVICE) as AudioManager

        val dm = resources.displayMetrics
        scale = minOf(dm.widthPixels / 1024f, dm.heightPixels / 600f)

        setContentView(buildUi())
        showHome(0)
        reloadApps()

        val filter = IntentFilter()
        filter.addAction(Intent.ACTION_PACKAGE_ADDED)
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED)
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED)
        filter.addDataScheme("package")
        registerReceiver(pkgReceiver, filter)
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(pkgReceiver)
        } catch (e: Exception) {
            // already unregistered
        }
        worker.shutdownNow()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // Home button pressed while the launcher is already on top: go to the first page.
        if (intent != null && intent.hasCategory(Intent.CATEGORY_HOME)) {
            blackout.visibility = View.GONE
            showHome(0)
        }
    }

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onBackPressed() {
        if (showingApps) {
            showHome(page)
        } else if (page != 0) {
            showHome(0)
        }
        // On the first home page Back does nothing; a launcher must never close itself.
    }

    // ---------------------------------------------------------------- size helpers

    private fun u(v: Float): Int = (v * scale).toInt()

    private fun uf(v: Float): Float = v * scale

    // ---------------------------------------------------------------- drawable helpers

    private fun grad(top: Int, bottom: Int, radius: Float = 0f, stroke: Int = 0, strokeW: Int = 0): GradientDrawable {
        val d = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom))
        d.cornerRadius = radius
        if (strokeW > 0) d.setStroke(strokeW, stroke)
        return d
    }

    private fun radialBg(): GradientDrawable {
        val d = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Theme.CENTER_A, Theme.CENTER_B))
        d.setGradientType(GradientDrawable.RADIAL_GRADIENT)
        d.setGradientRadius(uf(700f))
        d.setGradientCenter(0.5f, 0.4f)
        return d
    }

    private fun tileBg(radius: Float): StateListDrawable {
        val s = StateListDrawable()
        s.addState(
            intArrayOf(android.R.attr.state_pressed),
            grad(Theme.TILE_SEL_A, Theme.TILE_SEL_B, radius, Theme.ACCENT, maxOf(2, u(2f)))
        )
        s.addState(
            intArrayOf(),
            grad(Theme.TILE_A, Theme.TILE_B, radius, Theme.TILE_BORDER, maxOf(1, u(1f)))
        )
        return s
    }

    private fun pressBg(radius: Float): StateListDrawable {
        val pressed = GradientDrawable()
        pressed.setColor(0x33FFFFFF)
        pressed.cornerRadius = radius
        val s = StateListDrawable()
        s.addState(intArrayOf(android.R.attr.state_pressed), pressed)
        s.addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        return s
    }

    private fun label(s: String, sizePx: Int, color: Int): TextView {
        val t = TextView(this)
        t.text = s
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx.toFloat())
        t.setTextColor(color)
        t.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        t.includeFontPadding = false
        return t
    }

    private fun line(): View {
        val v = View(this)
        v.setBackgroundColor(Theme.BAR_LINE)
        return v
    }

    // ---------------------------------------------------------------- UI building

    private fun buildUi(): View {
        val root = FrameLayout(this)
        root.setBackgroundColor(Theme.BG)

        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL

        topBar = buildTopBar()
        topBar.visibility = if (Config.SHOW_TOP_BAR) View.VISIBLE else View.GONE
        column.addView(topBar, LinearLayout.LayoutParams(MATCH, u(56f)))

        val center = FrameLayout(this)
        center.background = radialBg()
        homeView = buildHome()
        appsView = buildAppsView()
        center.addView(homeView, FrameLayout.LayoutParams(MATCH, MATCH))
        center.addView(appsView, FrameLayout.LayoutParams(MATCH, MATCH))
        column.addView(center, LinearLayout.LayoutParams(MATCH, 0, 1f))

        column.addView(line(), LinearLayout.LayoutParams(MATCH, maxOf(1, u(1f))))
        column.addView(buildBottomBar(), LinearLayout.LayoutParams(MATCH, u(84f)))
        root.addView(column, FrameLayout.LayoutParams(MATCH, MATCH))

        blackout = View(this)
        blackout.setBackgroundColor(Color.BLACK)
        blackout.visibility = View.GONE
        blackout.isClickable = true
        blackout.setOnClickListener { blackout.visibility = View.GONE }
        root.addView(blackout, FrameLayout.LayoutParams(MATCH, MATCH))

        return root
    }

    private fun iconButton(path: String, color: Int, boxW: Float, boxH: Float, icon: Float, stroke: Float, onClick: () -> Unit): View {
        val frame = FrameLayout(this)
        val iv = IconView(this)
        iv.setIcon(path, color, stroke)
        frame.addView(iv, FrameLayout.LayoutParams(u(icon), u(icon), Gravity.CENTER))
        frame.background = pressBg(uf(12f))
        frame.isClickable = true
        frame.setOnClickListener { onClick() }
        frame.layoutParams = LinearLayout.LayoutParams(u(boxW), u(boxH))
        return frame
    }

    private fun buildTopBar(): View {
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(u(12f), 0, u(12f), 0)
        bar.background = grad(Theme.TOP_A, Theme.BG)

        bar.addView(iconButton(Icons.HOME, Theme.TEXT, 56f, 56f, 30f, 1.8f) { showHome(0) })

        val clock = TextClock(this)
        clock.format12Hour = "HH:mm"
        clock.format24Hour = "HH:mm"
        clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, uf(28f))
        clock.setTextColor(Theme.TEXT)
        clock.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val clockLp = LinearLayout.LayoutParams(WRAP, WRAP)
        clockLp.leftMargin = u(8f)
        bar.addView(clock, clockLp)

        titleText = label("All apps", u(22f), Theme.ACCENT)
        titleText.visibility = View.GONE
        val titleLp = LinearLayout.LayoutParams(WRAP, WRAP)
        titleLp.leftMargin = u(24f)
        bar.addView(titleText, titleLp)

        bar.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))

        backBtn = iconButton(Icons.BACK, Theme.TEXT, 56f, 56f, 28f, 1.8f) { showHome(page) }
        backBtn.visibility = View.GONE
        bar.addView(backBtn)

        return bar
    }

    private fun buildHome(): SwipeFrame {
        val frame = SwipeFrame(this) { dir -> showHome(page + dir) }

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL

        grid = LinearLayout(this)
        grid.orientation = LinearLayout.VERTICAL
        grid.setPadding(u(96f), u(16f), u(96f), 0)
        col.addView(grid, LinearLayout.LayoutParams(MATCH, 0, 1f))

        dotsRow = LinearLayout(this)
        dotsRow.orientation = LinearLayout.HORIZONTAL
        dotsRow.gravity = Gravity.CENTER
        col.addView(dotsRow, LinearLayout.LayoutParams(MATCH, u(40f)))

        frame.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))

        chevLeft = iconButton(Icons.CHEVRON_LEFT, Theme.CHEVRON, 64f, 96f, 34f, 2f) { showHome(page - 1) }
        val leftLp = FrameLayout.LayoutParams(u(64f), u(96f), Gravity.CENTER_VERTICAL or Gravity.START)
        leftLp.leftMargin = u(12f)
        frame.addView(chevLeft, leftLp)

        chevRight = iconButton(Icons.CHEVRON_RIGHT, Theme.CHEVRON, 64f, 96f, 34f, 2f) { showHome(page + 1) }
        val rightLp = FrameLayout.LayoutParams(u(64f), u(96f), Gravity.CENTER_VERTICAL or Gravity.END)
        rightLp.rightMargin = u(12f)
        frame.addView(chevRight, rightLp)

        return frame
    }

    private fun buildAppsView(): ScrollView {
        val sv = ScrollView(this)
        sv.isFillViewport = true
        sv.isVerticalScrollBarEnabled = false
        sv.overScrollMode = View.OVER_SCROLL_NEVER
        sv.clipToPadding = false
        sv.setPadding(u(32f), u(16f), u(32f), u(16f))
        sv.visibility = View.GONE

        appsGrid = LinearLayout(this)
        appsGrid.orientation = LinearLayout.VERTICAL
        sv.addView(appsGrid, FrameLayout.LayoutParams(MATCH, WRAP))
        return sv
    }

    private fun barButton(iv: IconView, onClick: () -> Unit): View {
        val frame = FrameLayout(this)
        frame.addView(iv, FrameLayout.LayoutParams(u(40f), u(40f), Gravity.CENTER))
        frame.background = pressBg(uf(12f))
        frame.isClickable = true
        frame.setOnClickListener { onClick() }
        return frame
    }

    private fun barButton(path: String, onClick: () -> Unit): View {
        val iv = IconView(this)
        iv.setIcon(path, Theme.BAR_ICON, 1.5f)
        return barButton(iv, onClick)
    }

    private fun buildBottomBar(): View {
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(u(24f), 0, u(24f), 0)
        bar.background = grad(Theme.BAR_A, Theme.BAR_B)

        playIcon = IconView(this)
        playIcon.setIcon(Icons.PLAY, Theme.BAR_ICON, 1.5f)

        val buttons = listOf(
            barButton(Icons.CAR) { launchTile(Tiles.car) },
            barButton(Icons.VOL_DOWN) { adjustVolume(AudioManager.ADJUST_LOWER) },
            barButton(Icons.VOL_UP) { adjustVolume(AudioManager.ADJUST_RAISE) },
            barButton(Icons.PREV) { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
            barButton(playIcon) {
                sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                handler.postDelayed({ updatePlayIcon() }, 500)
            },
            barButton(Icons.NEXT) { sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) },
            barButton(Icons.SCREEN) { blackout.visibility = View.VISIBLE }
        )
        for (b in buttons) {
            bar.addView(b, LinearLayout.LayoutParams(0, MATCH, 1f))
        }
        return bar
    }

    // ---------------------------------------------------------------- screens

    private fun showHome(p: Int) {
        showingApps = false
        page = p.coerceIn(0, Tiles.pages.size - 1)
        homeView.visibility = View.VISIBLE
        appsView.visibility = View.GONE
        titleText.visibility = View.GONE
        backBtn.visibility = View.GONE
        refreshHome()
    }

    private fun showApps() {
        showingApps = true
        homeView.visibility = View.GONE
        appsView.visibility = View.VISIBLE
        appsView.scrollTo(0, 0)
        titleText.visibility = View.VISIBLE
        backBtn.visibility = View.VISIBLE
    }

    private fun refreshHome() {
        grid.removeAllViews()
        val defs = Tiles.pages[page]
        for (r in 0 until 2) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            for (c in 0 until 4) {
                val def = defs[r * 4 + c]
                row.addView(tileCell(def), LinearLayout.LayoutParams(0, MATCH, 1f))
            }
            grid.addView(row, LinearLayout.LayoutParams(MATCH, 0, 1f))
        }

        val last = Tiles.pages.size - 1
        chevLeft.alpha = if (page == 0) 0.3f else 1f
        chevRight.alpha = if (page == last) 0.3f else 1f

        dotsRow.removeAllViews()
        for (i in 0..last) {
            val dot = View(this)
            val shape = GradientDrawable()
            shape.shape = GradientDrawable.OVAL
            shape.setColor(if (i == page) Theme.ACCENT else Theme.DOT_OFF)
            dot.background = shape
            val lp = LinearLayout.LayoutParams(u(10f), u(10f))
            lp.leftMargin = u(6f)
            lp.rightMargin = u(6f)
            dotsRow.addView(dot, lp)
        }
    }

    private fun tileCell(def: TileDef): View {
        val cell = LinearLayout(this)
        cell.orientation = LinearLayout.VERTICAL
        cell.gravity = Gravity.CENTER
        cell.isClickable = true

        val box = FrameLayout(this)
        box.background = tileBg(uf(22f))
        box.isDuplicateParentStateEnabled = true
        val iv = IconView(this)
        iv.setIcon(def.icon, Theme.ICON, 1.4f)
        box.addView(iv, FrameLayout.LayoutParams(u(64f), u(64f), Gravity.CENTER))
        cell.addView(box, LinearLayout.LayoutParams(u(120f), u(120f)))

        val text = label(def.label, u(22f), Theme.TEXT)
        val lp = LinearLayout.LayoutParams(WRAP, WRAP)
        lp.topMargin = u(12f)
        cell.addView(text, lp)

        cell.setOnClickListener { onTile(def) }
        if (def.id != "apps") {
            cell.setOnLongClickListener {
                chooseApp(def)
                true
            }
        }
        cell.alpha = if (def.id == "apps" || resolve(def) != null) 1f else 0.4f
        return cell
    }

    private fun appCell(a: AppEntry): View {
        val cell = LinearLayout(this)
        cell.orientation = LinearLayout.VERTICAL
        cell.gravity = Gravity.CENTER
        cell.isClickable = true

        val box = FrameLayout(this)
        box.background = tileBg(uf(18f))
        box.isDuplicateParentStateEnabled = true
        val iv = ImageView(this)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        iv.setImageDrawable(icons[a.component])
        box.addView(iv, FrameLayout.LayoutParams(u(56f), u(56f), Gravity.CENTER))
        cell.addView(box, LinearLayout.LayoutParams(u(88f), u(88f)))

        val text = label(a.label, u(20f), Theme.TEXT)
        text.maxLines = 1
        text.ellipsize = TextUtils.TruncateAt.END
        text.gravity = Gravity.CENTER
        text.setPadding(u(4f), 0, u(4f), 0)
        val lp = LinearLayout.LayoutParams(MATCH, WRAP)
        lp.topMargin = u(10f)
        cell.addView(text, lp)

        cell.setOnClickListener { launchComponent(a.component) }
        return cell
    }

    private fun rebuildAppsGrid() {
        appsGrid.removeAllViews()
        val cols = 6
        var i = 0
        while (i < apps.size) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            for (c in 0 until cols) {
                val a = apps.getOrNull(i + c)
                val cell: View = if (a != null) appCell(a) else View(this)
                row.addView(cell, LinearLayout.LayoutParams(0, u(144f), 1f))
            }
            appsGrid.addView(row, LinearLayout.LayoutParams(MATCH, u(144f)))
            i += cols
        }
    }

    // ---------------------------------------------------------------- apps and launching

    private fun queryApps(): List<AppEntry> {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pm = packageManager
        val result = ArrayList<AppEntry>()
        for (ri in pm.queryIntentActivities(query, 0)) {
            val ai = ri.activityInfo ?: continue
            if (ai.packageName == packageName) continue
            result.add(
                AppEntry(
                    ri.loadLabel(pm).toString(),
                    ComponentName(ai.packageName, ai.name),
                    ri
                )
            )
        }
        result.sortBy { it.label.lowercase() }
        return result
    }

    private fun reloadApps() {
        try {
            worker.execute {
                val list = queryApps()
                val map = HashMap<ComponentName, Drawable>()
                for (a in list) {
                    try {
                        map[a.component] = a.info.loadIcon(packageManager)
                    } catch (e: Exception) {
                        // skip this icon
                    }
                }
                runOnUiThread {
                    if (!isDestroyed) {
                        apps = list
                        icons = map
                        rebuildAppsGrid()
                        if (!showingApps) refreshHome()
                    }
                }
            }
        } catch (e: Exception) {
            // executor already shut down
        }
    }

    private fun launchIntent(cn: ComponentName): Intent {
        val i = Intent(Intent.ACTION_MAIN)
        i.addCategory(Intent.CATEGORY_LAUNCHER)
        i.component = cn
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return i
    }

    private fun launchComponent(cn: ComponentName) {
        try {
            startActivity(launchIntent(cn))
        } catch (e: Exception) {
            Toast.makeText(this, "Could not open this app", Toast.LENGTH_SHORT).show()
        }
    }

    /** Finds what a tile should open: the user's choice, else a label match, else a standard intent. */
    private fun resolve(def: TileDef): Intent? {
        val saved = prefs.getString("tile_" + def.id, null)
        if (saved != null) {
            val cn = ComponentName.unflattenFromString(saved)
            if (cn != null && apps.any { it.component == cn }) {
                return launchIntent(cn)
            }
        }
        for (kw in def.keywords) {
            for (a in apps) {
                val l = a.label.lowercase()
                if (l.contains(kw) && def.exclude.none { l.contains(it) }) {
                    return launchIntent(a.component)
                }
            }
        }
        val fb = def.fallback?.invoke()
        if (fb != null && fb.resolveActivity(packageManager) != null) {
            fb.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return fb
        }
        return null
    }

    private fun onTile(def: TileDef) {
        if (def.id == "apps") {
            showApps()
        } else {
            launchTile(def)
        }
    }

    private fun launchTile(def: TileDef) {
        val intent = resolve(def)
        if (intent == null) {
            Toast.makeText(
                this,
                "No app found for \"" + def.label + "\". Long-press the tile to choose one.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Could not open \"" + def.label + "\"", Toast.LENGTH_SHORT).show()
        }
    }

    private fun chooseApp(def: TileDef) {
        val snapshot = apps
        val names = ArrayList<String>()
        names.add("Automatic (default)")
        for (a in snapshot) names.add(a.label)
        AlertDialog.Builder(this)
            .setTitle("Open which app for \"" + def.label + "\"?")
            .setItems(names.toTypedArray()) { _, which ->
                val editor = prefs.edit()
                if (which == 0) {
                    editor.remove("tile_" + def.id)
                } else {
                    editor.putString("tile_" + def.id, snapshot[which - 1].component.flattenToString())
                }
                editor.apply()
                refreshHome()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ---------------------------------------------------------------- audio

    private fun adjustVolume(direction: Int) {
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
    }

    private fun sendMediaKey(code: Int) {
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private fun updatePlayIcon() {
        val playing = audio.isMusicActive
        if (lastPlaying != playing) {
            lastPlaying = playing
            if (playing) {
                playIcon.setIcon(Icons.PAUSE, Theme.ACCENT, 2f)
            } else {
                playIcon.setIcon(Icons.PLAY, Theme.BAR_ICON, 1.5f)
            }
        }
    }
}
