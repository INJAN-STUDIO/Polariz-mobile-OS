package studio.injan.polariz.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import kotlin.math.abs

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

class AppEntry(val label: String, val pkg: String, val icon: Drawable)

class MainActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private var apps: List<AppEntry> = emptyList()

    private lateinit var homeGrid: LinearLayout
    private lateinit var dock: LinearLayout
    private lateinit var drawer: LinearLayout
    private lateinit var search: EditText
    private lateinit var drawerGrid: GridView
    private lateinit var gestures: GestureDetector
    private val adapter = DrawerAdapter()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            reload()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("polariz", MODE_PRIVATE)

        val root = FrameLayout(this)
        root.addView(AuroraView(this), FrameLayout.LayoutParams(MATCH, MATCH))
        root.addView(buildHome(), FrameLayout.LayoutParams(MATCH, MATCH))
        root.addView(buildDrawer(), FrameLayout.LayoutParams(MATCH, MATCH))
        setContentView(root)

        gestures = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (drawer.visibility != View.VISIBLE && velocityY < -1500f && abs(velocityY) > abs(velocityX)) {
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
        // Pressing the Home button while the drawer is open closes it.
        if (drawer.visibility == View.VISIBLE) closeDrawer()
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (drawer.visibility == View.VISIBLE) closeDrawer()
        // On the home screen, Back does nothing.
    }

    // ---------------------------------------------------------------- screens

    private fun buildHome(): View {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(14), dp(14), dp(14), dp(10))

        // Top glass pill: Polariz button + search
        val pill = LinearLayout(this)
        pill.orientation = LinearLayout.HORIZONTAL
        pill.gravity = Gravity.CENTER_VERTICAL
        pill.background = Style.glass(this, 24)
        pill.setPadding(dp(6), 0, dp(16), 0)
        pill.addView(LogoView(this), LinearLayout.LayoutParams(dp(36), dp(36)))
        val hint = TextView(this)
        hint.text = "Search apps"
        hint.textSize = 14f
        hint.setTextColor(Color.WHITE)
        hint.setPadding(dp(12), 0, 0, 0)
        pill.addView(hint)
        pill.setOnClickListener { openDrawer(true) }
        col.addView(pill, LinearLayout.LayoutParams(MATCH, dp(48)))

        // Clock card
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.background = Style.glass(this, 20)
        card.setPadding(dp(18), dp(12), dp(18), dp(14))
        val time = TextClock(this)
        time.format12Hour = "h:mm"
        time.format24Hour = "HH:mm"
        time.textSize = 44f
        time.setTextColor(Color.WHITE)
        time.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        val date = TextClock(this)
        date.format12Hour = "EEEE, d MMMM"
        date.format24Hour = "EEEE, d MMMM"
        date.textSize = 14f
        date.setTextColor(Color.parseColor("#DBE8FF"))
        card.addView(time)
        card.addView(date)
        val cardLp = LinearLayout.LayoutParams(MATCH, WRAP)
        cardLp.topMargin = dp(14)
        col.addView(card, cardLp)

        // Pinned apps
        homeGrid = LinearLayout(this)
        homeGrid.orientation = LinearLayout.VERTICAL
        val gridLp = LinearLayout.LayoutParams(MATCH, WRAP)
        gridLp.topMargin = dp(18)
        col.addView(homeGrid, gridLp)

        col.addView(View(this), LinearLayout.LayoutParams(MATCH, 0, 1f))

        // Floating glass dock
        dock = LinearLayout(this)
        dock.orientation = LinearLayout.HORIZONTAL
        dock.gravity = Gravity.CENTER
        dock.background = Style.glass(this, 34)
        dock.setPadding(dp(10), dp(8), dp(10), dp(8))
        col.addView(dock, LinearLayout.LayoutParams(MATCH, WRAP))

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
        search.setHintTextColor(Color.parseColor("#99FFFFFF"))
        search.setTextColor(Color.WHITE)
        search.textSize = 15f
        search.isSingleLine = true
        search.background = Style.glass(this, 24)
        search.setPadding(dp(18), 0, dp(18), 0)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim() ?: ""
                adapter.items = if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
                adapter.notifyDataSetChanged()
            }
        })
        drawer.addView(search, LinearLayout.LayoutParams(MATCH, dp(48)))

        drawerGrid = GridView(this)
        drawerGrid.numColumns = 4
        drawerGrid.verticalSpacing = dp(8)
        drawerGrid.setSelector(ColorDrawable(Color.TRANSPARENT))
        drawerGrid.setPadding(0, dp(16), 0, dp(16))
        drawerGrid.clipToPadding = false
        drawerGrid.adapter = adapter
        drawerGrid.setOnItemClickListener { _, _, position, _ -> launch(adapter.items[position]) }
        drawerGrid.setOnItemLongClickListener { _, _, position, _ ->
            drawerMenu(adapter.items[position])
            true
        }
        drawer.addView(drawerGrid, LinearLayout.LayoutParams(MATCH, 0, 1f))

        return drawer
    }

    private fun openDrawer(focusSearch: Boolean) {
        search.setText("")
        adapter.items = apps
        adapter.notifyDataSetChanged()
        drawerGrid.setSelection(0)
        drawer.animate().cancel()
        drawer.alpha = 0f
        drawer.visibility = View.VISIBLE
        drawer.animate().alpha(1f).setDuration(180).start()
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
        drawer.animate().alpha(0f).setDuration(140).withEndAction {
            drawer.visibility = View.GONE
        }.start()
    }

    // ------------------------------------------------------------------- apps

    private fun reload() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
        adapter.items = apps
        adapter.notifyDataSetChanged()
        refreshHome()
    }

    private fun refreshHome() {
        homeGrid.removeAllViews()
        val pinnedApps = pinned().mapNotNull { p -> apps.firstOrNull { it.pkg == p } }
        for (rowApps in pinnedApps.chunked(4)) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            for (i in 0 until 4) {
                val lp = LinearLayout.LayoutParams(0, WRAP, 1f)
                val a = rowApps.getOrNull(i)
                if (a != null) {
                    val cell = appCell(a, true)
                    cell.setOnClickListener { launch(a) }
                    cell.setOnLongClickListener {
                        homeMenu(a)
                        true
                    }
                    row.addView(cell, lp)
                } else {
                    row.addView(View(this), lp)
                }
            }
            homeGrid.addView(row)
        }

        dock.removeAllViews()
        val dockApps = dockPackages().mapNotNull { p -> apps.firstOrNull { it.pkg == p } }
        for (a in dockApps) {
            val cell = appCell(a, false)
            cell.setOnClickListener { launch(a) }
            dock.addView(cell, LinearLayout.LayoutParams(0, WRAP, 1f))
        }
    }

    private fun appCell(app: AppEntry, withLabel: Boolean): LinearLayout {
        val cell = LinearLayout(this)
        cell.orientation = LinearLayout.VERTICAL
        cell.gravity = Gravity.CENTER_HORIZONTAL
        cell.setPadding(0, dp(6), 0, dp(6))

        val tile = FrameLayout(this)
        tile.background = Style.tile(this)
        val img = ImageView(this)
        img.setImageDrawable(app.icon)
        tile.addView(img, FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER))
        cell.addView(tile, LinearLayout.LayoutParams(dp(58), dp(58)))

        if (withLabel) {
            val label = TextView(this)
            label.text = app.label
            label.textSize = 11f
            label.setTextColor(Color.WHITE)
            label.maxLines = 1
            label.ellipsize = TextUtils.TruncateAt.END
            label.gravity = Gravity.CENTER
            label.setShadowLayer(3f, 0f, 1f, Color.parseColor("#99000000"))
            val lp = LinearLayout.LayoutParams(MATCH, WRAP)
            lp.topMargin = dp(4)
            cell.addView(label, lp)
        }
        return cell
    }

    private fun launch(app: AppEntry) {
        val i = packageManager.getLaunchIntentForPackage(app.pkg)
        if (i != null) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(i)
        }
        if (drawer.visibility == View.VISIBLE) closeDrawer()
    }

    // ------------------------------------------------------------------ menus

    private fun drawerMenu(a: AppEntry) {
        AlertDialog.Builder(this)
            .setTitle(a.label)
            .setItems(arrayOf("Add to home", "App info", "Uninstall")) { _, which ->
                when (which) {
                    0 -> {
                        val list = pinned()
                        if (!list.contains(a.pkg)) list.add(a.pkg)
                        savePinned(list)
                        refreshHome()
                        closeDrawer()
                    }
                    1 -> startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.pkg)))
                    2 -> startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.pkg)))
                }
            }
            .show()
    }

    private fun homeMenu(a: AppEntry) {
        AlertDialog.Builder(this)
            .setTitle(a.label)
            .setItems(arrayOf("Remove from home", "App info")) { _, which ->
                when (which) {
                    0 -> {
                        val list = pinned()
                        list.remove(a.pkg)
                        savePinned(list)
                        refreshHome()
                    }
                    1 -> startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.pkg)))
                }
            }
            .show()
    }

    // ---------------------------------------------------------- pinned + dock

    private fun pinned(): MutableList<String> {
        val s = prefs.getString("pinned", null)
        if (s == null) {
            val d = defaultHome()
            savePinned(d)
            return d.toMutableList()
        }
        return s.split(",").filter { it.isNotEmpty() }.toMutableList()
    }

    private fun savePinned(list: List<String>) {
        prefs.edit().putString("pinned", list.joinToString(",")).apply()
    }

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
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View =
            appCell(items[position], true)
    }
}
