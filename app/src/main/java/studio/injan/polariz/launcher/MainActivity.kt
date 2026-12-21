package studio.injan.polariz.launcher

import android.app.Activity
import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
private const val COLS = 4
private const val CELL_H_DP = 84
private const val AUTHORITY = "studio.injan.polariz.launcher.apkshare"

class AppEntry(val label: String, val pkg: String, val icon: Drawable, val isSystem: Boolean)

class MainActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private var apps: List<AppEntry> = emptyList()
    private val factory by lazy { IconFactory(this) }

    private lateinit var root: FrameLayout
    private lateinit var homeArea: FrameLayout
    private lateinit var dock: LinearLayout
    private lateinit var drawer: LinearLayout
    private lateinit var search: EditText
    private lateinit var drawerGrid: GridView
    private lateinit var battery: TextView
    private lateinit var dragLayer: FrameLayout
    private lateinit var dropHint: View
    private lateinit var gestures: GestureDetector
    private val adapter = DrawerAdapter()

    private var menuLayer: FrameLayout? = null
    private var dragging = false
    private var dragView: ImageView? = null
    private var animateDrawerItems = false
    private var introPending = true

    private var areaW = 0
    private var areaH = 0
    private var cellW = 0
    private var rows = 0
    private val positions = LinkedHashMap<String, IntArray>()
    private val homeViews = HashMap<String, View>()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            reload()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("polariz", MODE_PRIVATE)
        loadPositions()

        root = FrameLayout(this)
        root.addView(AuroraView(this), FrameLayout.LayoutParams(MATCH, MATCH))
        root.addView(buildHome(), FrameLayout.LayoutParams(MATCH, MATCH))
        root.addView(buildDrawer(), FrameLayout.LayoutParams(MATCH, MATCH))
        dragLayer = FrameLayout(this)
        root.addView(dragLayer, FrameLayout.LayoutParams(MATCH, MATCH))
        setContentView(root)

        gestures = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (!dragging && menuLayer == null && drawer.visibility != View.VISIBLE &&
                    velocityY < -1500f && abs(velocityY) > abs(velocityX)
                ) {
                    openDrawer(false)
                    return true
                }
                return false
            }
        })

        val filter = IntentFilter()
        filter.addAction(Intent.ACTION_PACKAGE_ADDED)
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED)
        filter.addAction(Intent.ACTION_PACKAGE_REPLACED)
        filter.addDataScheme("package")
        registerReceiver(packageReceiver, filter)

        reload()
    }

    override fun onResume() {
        super.onResume()
        updateBattery()
    }

    override fun onDestroy() {
        unregisterReceiver(packageReceiver)
        super.onDestroy()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        gestures.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        dismissMenu()
        if (drawer.visibility == View.VISIBLE) closeDrawer()
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (menuLayer != null) dismissMenu()
        else if (drawer.visibility == View.VISIBLE) closeDrawer()
        // On the home screen, Back does nothing.
    }

    // ------------------------------------------------------------ build screens

    private fun buildHome(): View {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(14), dp(14), dp(14), dp(12))

        // Top glass pill: Polariz button + search
        val pill = LinearLayout(this)
        pill.orientation = LinearLayout.HORIZONTAL
        pill.gravity = Gravity.CENTER_VERTICAL
        pill.background = Style.glass(this, 26)
        pill.setPadding(dp(7), 0, dp(18), 0)
        pill.addView(LogoView(this), LinearLayout.LayoutParams(dp(38), dp(38)))
        val hint = TextView(this)
        hint.text = "Search apps"
        hint.textSize = 14f
        hint.setTextColor(Color.WHITE)
        hint.setPadding(dp(12), 0, 0, 0)
        pill.addView(hint)
        pill.setOnClickListener { openDrawer(true) }
        pressable(pill)
        col.addView(pill, LinearLayout.LayoutParams(MATCH, dp(52)))
        slideIn(pill, -dp(14).toFloat(), 0)

        // Clock card with battery
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.background = Style.glass(this, 26)
        card.setPadding(dp(20), dp(12), dp(20), dp(16))

        val topRow = LinearLayout(this)
        topRow.orientation = LinearLayout.HORIZONTAL
        val time = TextClock(this)
        time.format12Hour = "h:mm"
        time.format24Hour = "HH:mm"
        time.textSize = 54f
        time.setTextColor(Color.WHITE)
        time.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        topRow.addView(time, LinearLayout.LayoutParams(0, WRAP, 1f))
        battery = TextView(this)
        battery.textSize = 12f
        battery.setPadding(0, dp(10), 0, 0)
        val bLp = LinearLayout.LayoutParams(WRAP, WRAP)
        bLp.gravity = Gravity.TOP
        topRow.addView(battery, bLp)
        card.addView(topRow)

        val date = TextClock(this)
        date.format12Hour = "EEEE, d MMMM"
        date.format24Hour = "EEEE, d MMMM"
        date.textSize = 14f
        date.setTextColor(Color.parseColor("#E3EEFF"))
        card.addView(date)
        val cardLp = LinearLayout.LayoutParams(MATCH, WRAP)
        cardLp.topMargin = dp(14)
        col.addView(card, cardLp)
        slideIn(card, -dp(18).toFloat(), 90)

        // Free-placement area for apps
        homeArea = FrameLayout(this)
        dropHint = View(this)
        val hintBg = GradientDrawable()
        hintBg.cornerRadius = dp(20).toFloat()
        hintBg.setColor(Color.parseColor("#33FFFFFF"))
        hintBg.setStroke(maxOf(1, dp(1) / 2), Color.parseColor("#AAFFFFFF"))
        dropHint.background = hintBg
        val areaLp = LinearLayout.LayoutParams(MATCH, 0, 1f)
        areaLp.topMargin = dp(10)
        areaLp.bottomMargin = dp(8)
        col.addView(homeArea, areaLp)
        homeArea.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, orr, ob ->
            if (r - l != orr - ol || b - t != ob - ot) {
                areaW = r - l
                areaH = b - t
                cellW = areaW / COLS
                rows = maxOf(1, areaH / dp(CELL_H_DP))
                layoutHome()
            }
        }

        // Floating glass dock
        dock = LinearLayout(this)
        dock.orientation = LinearLayout.HORIZONTAL
        dock.gravity = Gravity.CENTER
        dock.background = Style.glass(this, 36)
        dock.setPadding(dp(10), dp(6), dp(10), dp(6))
        col.addView(dock, LinearLayout.LayoutParams(MATCH, WRAP))
        slideIn(dock, dp(40).toFloat(), 160)

        return col
    }

    private fun buildDrawer(): View {
        drawer = LinearLayout(this)
        drawer.orientation = LinearLayout.VERTICAL
        drawer.setBackgroundColor(Color.parseColor("#F2081C45"))
        drawer.setPadding(dp(14), dp(14), dp(14), 0)
        drawer.visibility = View.GONE

        search = EditText(this)
        search.hint = "Search apps"
        search.setHintTextColor(Color.parseColor("#B3FFFFFF"))
        search.setTextColor(Color.WHITE)
        search.textSize = 15f
        search.isSingleLine = true
        search.background = Style.glass(this, 26)
        search.setPadding(dp(20), 0, dp(20), 0)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim() ?: ""
                adapter.items = if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
                adapter.notifyDataSetChanged()
            }
        })
        drawer.addView(search, LinearLayout.LayoutParams(MATCH, dp(50)))

        drawerGrid = GridView(this)
        drawerGrid.numColumns = COLS
        drawerGrid.verticalSpacing = dp(6)
        drawerGrid.setSelector(ColorDrawable(Color.TRANSPARENT))
        drawerGrid.setPadding(0, dp(16), 0, dp(16))
        drawerGrid.clipToPadding = false
        drawerGrid.adapter = adapter
        drawerGrid.setOnItemClickListener { _, v, position, _ -> launch(adapter.items[position], v) }
        drawerGrid.setOnItemLongClickListener { _, v, position, _ ->
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            showAppMenu(adapter.items[position], v)
            true
        }
        drawer.addView(drawerGrid, LinearLayout.LayoutParams(MATCH, 0, 1f))
        return drawer
    }

    private fun openDrawer(focusSearch: Boolean) {
        search.setText("")
        adapter.items = apps
        animateDrawerItems = true
        adapter.notifyDataSetChanged()
        drawer.postDelayed({ animateDrawerItems = false }, 700)
        drawerGrid.setSelection(0)
        drawer.animate().cancel()
        drawer.alpha = 0f
        drawer.translationY = dp(60).toFloat()
        drawer.visibility = View.VISIBLE
        drawer.animate().alpha(1f).translationY(0f).setDuration(280)
            .setInterpolator(DecelerateInterpolator(1.6f)).start()
        if (focusSearch) {
            search.requestFocus()
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(search, 0)
        }
    }

    private fun closeDrawer() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(search.windowToken, 0)
        drawer.animate().cancel()
        drawer.animate().alpha(0f).translationY(dp(60).toFloat()).setDuration(200).withEndAction {
            drawer.visibility = View.GONE
            drawer.translationY = 0f
        }.start()
    }

    // ------------------------------------------------------------------- apps

    private fun reload() {
        Thread {
            val pm = packageManager
            val kinds = detectKinds()
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = pm.queryIntentActivities(intent, 0)
                .filter { it.activityInfo.packageName != packageName }
                .distinctBy { it.activityInfo.packageName }
            val built = list.map { ri ->
                val pkg = ri.activityInfo.packageName
                val flags = ri.activityInfo.applicationInfo.flags
                val system = (flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                AppEntry(ri.loadLabel(pm).toString(), pkg, factory.build(ri.loadIcon(pm), kinds[pkg]), system)
            }.sortedBy { it.label.lowercase() }
            runOnUiThread {
                apps = built
                adapter.items = built
                adapter.notifyDataSetChanged()
                layoutHome()
                refreshDock()
            }
        }.start()
    }

    private fun detectKinds(): Map<String, String> {
        val out = HashMap<String, String>()
        fun claim(i: Intent, kind: String) {
            val p = packageFor(i)
            if (p != null && !out.containsKey(p)) out[p] = kind
        }
        claim(Intent(Intent.ACTION_DIAL), "phone")
        claim(category(Intent.CATEGORY_APP_MESSAGING), "messages")
        claim(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER), "browser")
        claim(Intent(MediaStore.ACTION_IMAGE_CAPTURE), "camera")
        claim(category(Intent.CATEGORY_APP_GALLERY), "gallery")
        claim(category(Intent.CATEGORY_APP_EMAIL), "mail")
        claim(category(Intent.CATEGORY_APP_MUSIC), "music")
        claim(category(Intent.CATEGORY_APP_CALENDAR), "calendar")
        claim(category(Intent.CATEGORY_APP_CONTACTS), "contacts")
        claim(Intent(Settings.ACTION_SETTINGS), "settings")
        val fixed = mapOf(
            "com.termux" to "terminal",
            "com.android.vending" to "store",
            "org.fdroid.fdroid" to "store",
            "com.huawei.hidisk" to "files",
            "com.android.documentsui" to "files",
            "com.google.android.documentsui" to "files",
            "com.android.chrome" to "browser",
            "org.mozilla.fennec_fdroid" to "browser",
            "org.mozilla.firefox" to "browser"
        )
        for ((pkg, kind) in fixed) if (!out.containsKey(pkg)) out[pkg] = kind
        return out
    }

    private fun iconCell(app: AppEntry, press: Boolean): LinearLayout {
        val cell = LinearLayout(this)
        cell.orientation = LinearLayout.VERTICAL
        cell.gravity = Gravity.CENTER
        val img = ImageView(this)
        img.setImageDrawable(app.icon)
        cell.addView(img, LinearLayout.LayoutParams(dp(68), dp(68)))
        if (press) pressable(cell)
        return cell
    }

    private fun pressable(v: View) {
        v.setOnTouchListener { view, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN ->
                    scaleTo(view, 0.88f, 90, false)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    scaleTo(view, 1f, 240, true)
            }
            false
        }
    }

    private fun scaleTo(v: View, target: Float, dur: Long, bounce: Boolean) {
        v.animate().setStartDelay(0).scaleX(target).scaleY(target).setDuration(dur)
            .setInterpolator(if (bounce) OvershootInterpolator(3f) else DecelerateInterpolator()).start()
    }

    private fun enter(v: View, index: Int) {
        v.alpha = 0f
        v.scaleX = 0.6f
        v.scaleY = 0.6f
        v.translationY = dp(14).toFloat()
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
            .setStartDelay(index * 28L).setDuration(380)
            .setInterpolator(OvershootInterpolator(1.6f)).start()
    }

    private fun slideIn(v: View, fromY: Float, delay: Long) {
        v.alpha = 0f
        v.translationY = fromY
        v.animate().alpha(1f).translationY(0f).setStartDelay(delay).setDuration(450)
            .setInterpolator(DecelerateInterpolator()).start()
    }

    private fun launch(app: AppEntry, from: View?) {
        val i = packageManager.getLaunchIntentForPackage(app.pkg)
        if (i != null) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                if (from != null && from.width > 0) {
                    val opts = ActivityOptions.makeScaleUpAnimation(from, 0, 0, from.width, from.height)
                    startActivity(i, opts.toBundle())
                } else {
                    startActivity(i)
                }
            } catch (e: Exception) {
                Toast.makeText(this, "Could not open " + app.label, Toast.LENGTH_SHORT).show()
            }
        }
        if (drawer.visibility == View.VISIBLE) closeDrawer()
    }

    private fun updateBattery() {
        val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        battery.text = if (charging) "$pct% charging" else "$pct%"
        battery.setTextColor(Color.parseColor(if (pct <= 20 && !charging) "#FF9AA2" else "#8DF5B0"))
    }

    // ---------------------------------------------------- home placement + drag

    private fun loadPositions() {
        positions.clear()
        val s = prefs.getString("home_pos", null)
        if (s != null) {
            for (part in s.split(";")) {
                val f = part.split(",")
                if (f.size == 3) {
                    val c = f[1].toIntOrNull()
                    val r = f[2].toIntOrNull()
                    if (c != null && r != null) positions[f[0]] = intArrayOf(c, r)
                }
            }
        } else {
            val old = prefs.getString("pinned", null)
            val list = if (old != null) old.split(",").filter { it.isNotEmpty() } else defaultHome()
            for ((i, p) in list.withIndex()) positions[p] = intArrayOf(i % COLS, i / COLS)
            savePositions()
        }
    }

    private fun savePositions() {
        val text = positions.entries.joinToString(";") { it.key + "," + it.value[0] + "," + it.value[1] }
        prefs.edit().putString("home_pos", text).apply()
    }

    private fun takenCells(): MutableSet<Int> {
        val taken = HashSet<Int>()
        for (p in positions.values) taken.add(p[1] * COLS + p[0])
        return taken
    }

    private fun firstFree(taken: Set<Int>): IntArray? {
        for (r in 0 until rows) {
            for (c in 0 until COLS) {
                if (!taken.contains(r * COLS + c)) return intArrayOf(c, r)
            }
        }
        return null
    }

    private fun normalizePositions() {
        val installed = apps.map { it.pkg }.toSet()
        val iter = positions.entries.iterator()
        while (iter.hasNext()) {
            if (!installed.contains(iter.next().key)) iter.remove()
        }
        val taken = HashSet<Int>()
        val overflow = ArrayList<String>()
        for ((pkg, p) in positions) {
            val valid = p[0] in 0 until COLS && p[1] in 0 until rows
            if (!valid || !taken.add(p[1] * COLS + p[0])) overflow.add(pkg)
        }
        for (pkg in overflow) {
            val free = firstFree(taken)
            if (free == null) {
                positions.remove(pkg)
            } else {
                positions[pkg] = free
                taken.add(free[1] * COLS + free[0])
            }
        }
        savePositions()
    }

    private fun layoutHome() {
        if (cellW <= 0 || rows <= 0 || apps.isEmpty()) return
        normalizePositions()
        homeArea.removeAllViews()
        homeViews.clear()
        val ch = dp(CELL_H_DP)
        val hintLp = FrameLayout.LayoutParams(cellW - dp(8), ch - dp(8))
        homeArea.addView(dropHint, hintLp)
        dropHint.visibility = View.GONE

        val animate = introPending
        introPending = false
        var idx = 0
        for ((pkg, p) in positions) {
            val app = apps.firstOrNull { it.pkg == pkg } ?: continue
            val cell = iconCell(app, false)
            attachHomeTouch(cell, app)
            val lp = FrameLayout.LayoutParams(cellW, ch)
            lp.leftMargin = p[0] * cellW
            lp.topMargin = p[1] * ch
            homeArea.addView(cell, lp)
            homeViews[pkg] = cell
            if (animate) enter(cell, idx)
            idx++
        }
    }

    private fun refreshDock() {
        dock.removeAllViews()
        val dockApps = dockPackages().mapNotNull { p -> apps.firstOrNull { it.pkg == p } }
        for (a in dockApps) {
            val cell = iconCell(a, true)
            cell.setOnClickListener { launch(a, cell) }
            cell.setOnLongClickListener {
                cell.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                showAppMenu(a, cell)
                true
            }
            dock.addView(cell, LinearLayout.LayoutParams(0, WRAP, 1f))
        }
    }

    private fun attachHomeTouch(v: View, app: AppEntry) {
        var downX = 0f
        var downY = 0f
        var held = false
        var drag = false
        var moved = false
        val longRunnable = Runnable {
            held = true
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            scaleTo(v, 1.1f, 120, false)
            showAppMenu(app, v)
        }
        v.setOnTouchListener { view, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX
                    downY = ev.rawY
                    held = false
                    drag = false
                    moved = false
                    view.parent?.requestDisallowInterceptTouchEvent(true)
                    scaleTo(view, 0.88f, 90, false)
                    view.postDelayed(longRunnable, 380)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dist = hypot(ev.rawX - downX, ev.rawY - downY)
                    if (!held && dist > dp(10)) {
                        moved = true
                        view.removeCallbacks(longRunnable)
                        scaleTo(view, 1f, 120, false)
                    }
                    if (held && !drag && dist > dp(14)) {
                        drag = true
                        dismissMenu()
                        beginDrag(app, view, ev.rawX, ev.rawY)
                    }
                    if (drag) moveDrag(ev.rawX, ev.rawY)
                }
                MotionEvent.ACTION_UP -> {
                    view.removeCallbacks(longRunnable)
                    if (drag) {
                        val x = ev.rawX
                        val y = ev.rawY
                        root.post { endDrag(app, x, y, false) }
                    } else if (held) {
                        scaleTo(view, 1f, 160, false)
                    } else if (!moved) {
                        scaleTo(view, 1f, 240, true)
                        launch(app, view)
                    } else {
                        scaleTo(view, 1f, 160, false)
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    view.removeCallbacks(longRunnable)
                    if (drag) root.post { endDrag(app, 0f, 0f, true) }
                    scaleTo(view, 1f, 160, false)
                }
            }
            true
        }
    }

    private fun rootLocation(): IntArray {
        val l = IntArray(2)
        root.getLocationOnScreen(l)
        return l
    }

    private fun targetCell(rawX: Float, rawY: Float): IntArray? {
        val al = IntArray(2)
        homeArea.getLocationOnScreen(al)
        val lx = rawX - al[0]
        val ly = rawY - al[1]
        val ch = dp(CELL_H_DP)
        if (lx < -cellW / 2 || ly < -ch / 2 || lx > areaW + cellW / 2 || ly > areaH + ch / 2) return null
        val c = (lx / cellW).toInt().coerceIn(0, COLS - 1)
        val r = (ly / ch).toInt().coerceIn(0, rows - 1)
        return intArrayOf(c, r)
    }

    private fun beginDrag(app: AppEntry, src: View, rawX: Float, rawY: Float) {
        dragging = true
        src.alpha = 0f
        val size = dp(78)
        val iv = ImageView(this)
        iv.setImageDrawable(app.icon)
        dragLayer.addView(iv, FrameLayout.LayoutParams(size, size))
        dragView = iv
        iv.scaleX = 0.9f
        iv.scaleY = 0.9f
        iv.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
        moveDrag(rawX, rawY)
    }

    private fun moveDrag(rawX: Float, rawY: Float) {
        val iv = dragView ?: return
        val rl = rootLocation()
        iv.x = rawX - rl[0] - iv.layoutParams.width / 2f
        iv.y = rawY - rl[1] - iv.layoutParams.height / 2f
        val cell = targetCell(rawX, rawY)
        if (cell != null) {
            dropHint.visibility = View.VISIBLE
            dropHint.x = (cell[0] * cellW + dp(4)).toFloat()
            dropHint.y = (cell[1] * dp(CELL_H_DP) + dp(4)).toFloat()
        } else {
            dropHint.visibility = View.GONE
        }
    }

    private fun endDrag(app: AppEntry, rawX: Float, rawY: Float, cancel: Boolean) {
        val target = if (cancel) null else targetCell(rawX, rawY)
        dragging = false
        dragLayer.removeAllViews()
        dragView = null
        dropHint.visibility = View.GONE
        if (target != null) {
            val old = positions[app.pkg]
            val occupant = positions.entries.firstOrNull {
                it.key != app.pkg && it.value[0] == target[0] && it.value[1] == target[1]
            }
            if (occupant != null && old != null) {
                occupant.value[0] = old[0]
                occupant.value[1] = old[1]
            }
            positions[app.pkg] = target
            savePositions()
        }
        layoutHome()
        val v = homeViews[app.pkg]
        if (v != null) {
            v.scaleX = 1.25f
            v.scaleY = 1.25f
            scaleTo(v, 1f, 280, true)
        }
    }

    private fun addToHome(app: AppEntry) {
        if (positions.containsKey(app.pkg)) {
            Toast.makeText(this, "Already on the home screen", Toast.LENGTH_SHORT).show()
            return
        }
        val free = firstFree(takenCells())
        if (free == null) {
            Toast.makeText(this, "Home screen is full", Toast.LENGTH_SHORT).show()
            return
        }
        positions[app.pkg] = free
        savePositions()
        layoutHome()
        val v = homeViews[app.pkg]
        if (v != null) enter(v, 0)
        if (drawer.visibility == View.VISIBLE) closeDrawer()
    }

    private fun removeFromHome(app: AppEntry) {
        positions.remove(app.pkg)
        savePositions()
        layoutHome()
    }

    // ------------------------------------------------------------------- menu

    private fun showAppMenu(app: AppEntry, anchor: View) {
        dismissMenu()
        val layer = FrameLayout(this)
        layer.setBackgroundColor(Color.parseColor("#66000814"))
        layer.isClickable = true
        layer.setOnClickListener { dismissMenu() }
        layer.alpha = 0f

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.background = Style.glass(this, 26)
        card.setPadding(dp(16), dp(14), dp(16), dp(6))

        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        val img = ImageView(this)
        img.setImageDrawable(app.icon)
        head.addView(img, LinearLayout.LayoutParams(dp(52), dp(52)))
        val name = TextView(this)
        name.text = app.label
        name.textSize = 17f
        name.setTextColor(Color.WHITE)
        name.setTypeface(null, Typeface.BOLD)
        name.maxLines = 2
        name.setPadding(dp(10), 0, 0, 0)
        head.addView(name, LinearLayout.LayoutParams(0, WRAP, 1f))
        card.addView(head)
        val gap = View(this)
        card.addView(gap, LinearLayout.LayoutParams(MATCH, dp(8)))

        val onHome = positions.containsKey(app.pkg)
        if (onHome) menuRow(card, "Remove from home screen", Color.WHITE) { removeFromHome(app) }
        else menuRow(card, "Add to home screen", Color.WHITE) { addToHome(app) }
        menuRow(card, "Share app", Color.WHITE) { shareApk(app) }
        menuRow(card, "Share link", Color.WHITE) { shareLink(app) }
        menuRow(card, "App info", Color.WHITE) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + app.pkg)))
        }
        if (!app.isSystem) {
            menuRow(card, "Uninstall", Color.parseColor("#FFB3BA")) {
                startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:" + app.pkg)))
            }
        }

        val cardW = dp(250)
        card.measure(
            View.MeasureSpec.makeMeasureSpec(cardW, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val cardH = card.measuredHeight
        val loc = IntArray(2)
        anchor.getLocationOnScreen(loc)
        val rl = rootLocation()
        val ax = loc[0] - rl[0]
        val ay = loc[1] - rl[1]
        val rootW = root.width
        val rootH = root.height
        val left = (ax + anchor.width / 2 - cardW / 2).coerceIn(dp(10), maxOf(dp(10), rootW - cardW - dp(10)))
        var top = ay - cardH - dp(6)
        if (top < dp(10)) top = ay + anchor.height + dp(6)
        if (top + cardH > rootH - dp(10)) top = maxOf(dp(10), rootH - cardH - dp(10))

        val lp = FrameLayout.LayoutParams(cardW, WRAP)
        lp.leftMargin = left
        lp.topMargin = top
        layer.addView(card, lp)
        root.addView(layer, FrameLayout.LayoutParams(MATCH, MATCH))
        menuLayer = layer

        layer.animate().alpha(1f).setDuration(150).start()
        card.scaleX = 0.86f
        card.scaleY = 0.86f
        card.alpha = 0f
        card.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(240)
            .setInterpolator(OvershootInterpolator(1.8f)).start()
    }

    private fun menuRow(card: LinearLayout, text: String, color: Int, action: () -> Unit) {
        val div = View(this)
        div.setBackgroundColor(Color.parseColor("#40FFFFFF"))
        card.addView(div, LinearLayout.LayoutParams(MATCH, 1))
        val t = TextView(this)
        t.text = text
        t.textSize = 16f
        t.setTextColor(color)
        t.gravity = Gravity.CENTER_VERTICAL
        t.setPadding(dp(4), 0, dp(4), 0)
        val tv = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, tv, true)
        t.setBackgroundResource(tv.resourceId)
        t.setOnClickListener {
            dismissMenu()
            action()
        }
        card.addView(t, LinearLayout.LayoutParams(MATCH, dp(50)))
    }

    private fun dismissMenu() {
        val layer = menuLayer ?: return
        menuLayer = null
        layer.animate().alpha(0f).setDuration(120).withEndAction { root.removeView(layer) }.start()
        for (v in homeViews.values) {
            if (v.scaleX > 1.01f) scaleTo(v, 1f, 140, false)
        }
    }

    private fun shareApk(app: AppEntry) {
        Toast.makeText(this, "Preparing " + app.label + "...", Toast.LENGTH_SHORT).show()
        Thread {
            try {
                val src = File(packageManager.getApplicationInfo(app.pkg, 0).sourceDir)
                val dir = File(cacheDir, "shared")
                dir.mkdirs()
                dir.listFiles()?.forEach { it.delete() }
                val safe = app.label.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val out = File(dir, "$safe.apk")
                src.copyTo(out, overwrite = true)
                val uri = Uri.parse("content://$AUTHORITY/" + Uri.encode(out.name))
                runOnUiThread {
                    val send = Intent(Intent.ACTION_SEND)
                    send.type = "application/vnd.android.package-archive"
                    send.putExtra(Intent.EXTRA_STREAM, uri)
                    send.clipData = ClipData.newRawUri(app.label, uri)
                    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    startActivity(Intent.createChooser(send, "Share " + app.label))
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Could not share this app", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun shareLink(app: AppEntry) {
        val send = Intent(Intent.ACTION_SEND)
        send.type = "text/plain"
        send.putExtra(Intent.EXTRA_TEXT, app.label + ": https://play.google.com/store/apps/details?id=" + app.pkg)
        startActivity(Intent.createChooser(send, "Share " + app.label))
    }

    // ---------------------------------------------------------- defaults + dock

    private fun dockPackages(): List<String> {
        val s = prefs.getString("dock", null)
        if (s == null) {
            val d = defaultDock()
            prefs.edit().putString("dock", d.joinToString(",")).apply()
            return d
        }
        return s.split(",").filter { it.isNotEmpty() }
    }

    private fun packageFor(i: Intent): String? {
        val ri = packageManager.resolveActivity(i, 0) ?: return null
        val p = ri.activityInfo?.packageName ?: return null
        return if (p == "android" || p == packageName) null else p
    }

    private fun category(c: String): Intent = Intent(Intent.ACTION_MAIN).addCategory(c)

    private fun defaultDock(): List<String> {
        val out = mutableListOf<String>()
        val candidates = listOf(
            Intent(Intent.ACTION_DIAL),
            category(Intent.CATEGORY_APP_MESSAGING),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER),
            Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        )
        for (c in candidates) {
            val p = packageFor(c)
            if (p != null && !out.contains(p)) out.add(p)
        }
        return out
    }

    private fun defaultHome(): List<String> {
        val dockSet = defaultDock()
        val out = mutableListOf<String>()
        val candidates = listOf(
            category(Intent.CATEGORY_APP_GALLERY),
            category(Intent.CATEGORY_APP_EMAIL),
            category(Intent.CATEGORY_APP_MUSIC),
            category(Intent.CATEGORY_APP_CALENDAR),
            category(Intent.CATEGORY_APP_CONTACTS),
            category(Intent.CATEGORY_APP_MAPS),
            category(Intent.CATEGORY_APP_CALCULATOR),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (c in candidates) {
            val p = packageFor(c)
            if (p != null && !out.contains(p) && !dockSet.contains(p)) out.add(p)
        }
        return out
    }

    // ---------------------------------------------------------------- adapter

    inner class DrawerAdapter : BaseAdapter() {
        var items: List<AppEntry> = emptyList()

        override fun getCount(): Int = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val cell = iconCell(items[position], true)
            if (animateDrawerItems && position < 28) enter(cell, position)
            return cell
        }
    }
}
