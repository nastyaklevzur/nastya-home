package ru.nastya.home

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextSwitcher
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.leanback.widget.HorizontalGridView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private lateinit var rootFrame: FrameLayout
    private lateinit var scroll: ScrollView
    private lateinit var mainColumn: View
    private lateinit var tvFooter: TextView
    private lateinit var btnProfile: ImageView
    private lateinit var btnToCams: TextView
    private lateinit var camsHeader: View
    private lateinit var tvHello: TextView
    private lateinit var tvName: TextView
    private lateinit var tvGreeting: TextView
    private lateinit var tvClock: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvWeatherIcon: ImageView
    private lateinit var tvWeatherTemp: TextView
    private lateinit var tvWeatherDesc: TextView
    private lateinit var tvNewsLabel: TextView
    private lateinit var newsSwitcher: TextSwitcher
    private lateinit var tvCams: TextView
    private lateinit var rvCams: HorizontalGridView
    private lateinit var rvAppsMovies: HorizontalGridView
    private lateinit var rvAppsSystem: HorizontalGridView

    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newFixedThreadPool(2)
    private val ru = Locale("ru")
    private val fetching = HashSet<String>()
    private var news: List<String> = emptyList()
    private var newsIndex = 0
    private var splash: Splash? = null
    private val camAdapter = CamAdapter(onClick = { startActivity(PlayerActivity.intent(this, it)) }, home = true)
    private val movieAppsAdapter = AppAdapter(onClick = ::onAppClick, layoutRes = R.layout.item_app_large)
    private val systemAppsAdapter = AppAdapter(onClick = ::onAppClick, layoutRes = R.layout.item_app_compact)
    private val clockTick = object : Runnable {
        override fun run() {
            updateClockAndGreeting()
            handler.postDelayed(this, 20_000L)
        }
    }
    private val newsTick = object : Runnable {
        override fun run() {
            showNextNews()
            handler.postDelayed(this, NEWS_INTERVAL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        rootFrame = findViewById(R.id.rootFrame)
        scroll = findViewById(R.id.scroll)
        mainColumn = findViewById(R.id.mainColumn)
        tvFooter = findViewById(R.id.tvFooter)
        btnProfile = findViewById(R.id.btnProfile)
        btnToCams = findViewById(R.id.btnToCams)
        camsHeader = findViewById(R.id.camsHeader)
        tvHello = findViewById(R.id.tvHello)
        tvName = findViewById(R.id.tvName)
        tvGreeting = findViewById(R.id.tvGreeting)
        tvClock = findViewById(R.id.tvClock)
        tvDate = findViewById(R.id.tvDate)
        tvWeatherIcon = findViewById(R.id.tvWeatherIcon)
        tvWeatherTemp = findViewById(R.id.tvWeatherTemp)
        tvWeatherDesc = findViewById(R.id.tvWeatherDesc)
        tvNewsLabel = findViewById(R.id.tvNewsLabel)
        newsSwitcher = findViewById(R.id.newsSwitcher)
        tvCams = findViewById(R.id.tvCams)
        rvCams = findViewById(R.id.rvCams)
        rvAppsMovies = findViewById(R.id.rvAppsMovies)
        rvAppsSystem = findViewById(R.id.rvAppsSystem)

        for (row in listOf(rvCams, rvAppsMovies, rvAppsSystem)) {
            row.setNumRows(1)
            row.setHorizontalSpacing((7 * resources.displayMetrics.density).toInt())
            row.setItemViewCacheSize(12)
        }
        rvCams.adapter = camAdapter
        rvAppsMovies.adapter = movieAppsAdapter
        rvAppsSystem.adapter = systemAppsAdapter
        tvFooter.text = getString(
            R.string.footer, getString(R.string.app_name), BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE,
            Calendar.getInstance().get(Calendar.YEAR), getString(R.string.credits_author),
        )
        btnProfile.setOnClickListener { Profile.showNameDialog(this) { updateClockAndGreeting() } }
        btnToCams.setOnClickListener { startActivity(Intent(this, CamsActivity::class.java)) }
        setupNewsSwitcher()
        updateClockAndGreeting()
        showApps()
        CamsRepository.loadLocal(this)?.let(::showCams)
        showWeather(WeatherRepository.cached(this))
        showNews(NewsRepository.cached(this))
        rvAppsMovies.post { rvAppsMovies.requestFocus() }
        if (shouldShowSplash()) startSplash() else {
            SplashBackdrops.prefetchNext(this)
            askNameOnce()
        }
    }

    private var nameAsked = false

    /** Первый запуск: спросить имя (один раз за запуск, не поверх заставки). */
    private fun askNameOnce() {
        if (nameAsked || splash != null || !Profile.shouldAsk(this)) return
        nameAsked = true
        Profile.showNameDialog(this) { updateClockAndGreeting() }
    }

    // ----- Заставка -----

    private fun shouldShowSplash(): Boolean =
        System.currentTimeMillis() - lastShownAt > SPLASH_AFTER_MS

    private fun startSplash() {
        val view = LayoutInflater.from(this).inflate(R.layout.view_splash, rootFrame, false)
        rootFrame.addView(view)
        val backdrop = SplashBackdrops.peek(this)
        SplashBackdrops.advance(this)
        splash = Splash(view, mainColumn) {
            splash = null
            SplashBackdrops.prefetchNext(this)
            askNameOnce()
        }.also {
            it.setName(Profile.name(this))
            it.start()
            it.setBackdrop(backdrop)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val s = splash
        if (s != null && s.isShowing) {
            if (event.action == KeyEvent.ACTION_DOWN) s.dismiss()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(clockTick)
        handler.post(clockTick)
        handler.removeCallbacks(newsTick)
        handler.postDelayed(newsTick, NEWS_INTERVAL_MS)
        showApps()
        refreshAll()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(clockTick)
        handler.removeCallbacks(newsTick)
    }

    override fun onStop() {
        super.onStop()
        lastShownAt = System.currentTimeMillis()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        goHome()
        if (splash == null && shouldShowSplash()) startSplash()
    }

    @Deprecated("Домашний экран не закрывается кнопкой «Назад»")
    override fun onBackPressed() = goHome()

    private fun goHome() {
        rvAppsMovies.selectedPosition = 0
        rvAppsMovies.requestFocus()
        scroll.smoothScrollTo(0, 0)
    }

    private fun showApps() {
        movieAppsAdapter.submit(AppCatalog.movieApps(this))
        systemAppsAdapter.submit(AppCatalog.systemApps(this))
    }

    // ----- Шапка -----

    private fun updateClockAndGreeting() {
        val now = Calendar.getInstance()
        val g = Greetings.homeForHour(now.get(Calendar.HOUR_OF_DAY), Profile.name(this))
        tvHello.text = g.hello
        tvName.text = g.text
        tvName.visibility = if (g.text.isEmpty()) View.GONE else View.VISIBLE
        tvClock.text = SimpleDateFormat("HH:mm", ru).format(now.time)
        tvDate.text = SimpleDateFormat("EEEE, d MMMM", ru).format(now.time)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(ru) else it.toString() }
    }

    private fun showWeather(w: Weather?) {
        if (w == null) {
            tvWeatherIcon.setImageResource(R.drawable.weather_cloud)
            tvWeatherTemp.text = "—"
            tvWeatherDesc.text = getString(R.string.weather_loading)
            return
        }
        tvWeatherIcon.setImageResource(when {
            w.description.contains("снег", ignoreCase = true) -> R.drawable.weather_snow
            w.description.contains("дожд", ignoreCase = true) || w.description.contains("лив", ignoreCase = true) -> R.drawable.weather_rain
            w.emoji.contains("☀") -> R.drawable.weather_sun
            w.emoji.contains("🌙") -> R.drawable.weather_moon
            else -> R.drawable.weather_cloud
        })
        tvWeatherTemp.text = w.tempText
        tvWeatherDesc.text = getString(R.string.city)
        findViewById<View>(R.id.weatherBox).contentDescription = w.detailsText
    }

    // ----- Новости -----

    private fun setupNewsSwitcher() {
        newsSwitcher.setFactory {
            TextView(this).apply {
                setTextColor(getColor(R.color.cream))
                typeface = resources.getFont(R.font.prata)
                textSize = 13f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT,
                )
            }
        }
        newsSwitcher.inAnimation = AnimationUtils.loadAnimation(this, R.anim.news_in)
        newsSwitcher.outAnimation = AnimationUtils.loadAnimation(this, R.anim.news_out)
        tvNewsLabel.text = getString(R.string.news_label)
        tvNewsLabel.contentDescription = NewsRepository.FEEDS.first().name
    }

    private fun showNews(list: List<String>) {
        if (list.isEmpty()) {
            if (news.isEmpty()) newsSwitcher.setCurrentText(getString(R.string.news_loading))
            return
        }
        val changed = list != news
        news = list
        if (changed) {
            newsIndex = 0
            newsSwitcher.setCurrentText(news[0])
        }
    }

    private fun showNextNews() {
        if (news.size < 2) return
        newsIndex = (newsIndex + 1) % news.size
        newsSwitcher.setText(news[newsIndex])
    }

    private fun showCams(data: CamsData) {
        tvCams.setText(R.string.section_cams)
        camAdapter.submit(data.homeCams)
        val visible = if (data.cams.isEmpty()) View.GONE else View.VISIBLE
        camsHeader.visibility = visible
        rvCams.visibility = if (data.homeCams.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun refreshAll() {
        val now = System.currentTimeMillis()
        if (now - CamsRepository.lastFetchAt(this) > HOUR_MS) {
            fetch("cams", { CamsRepository.fetchRemote(this) }) { it?.let(::showCams) }
        }
        val w = WeatherRepository.cached(this)
        if (w == null || now - w.fetchedAt > WEATHER_INTERVAL_MS) {
            fetch("weather", { WeatherRepository.fetch(this) }) { it?.let(::showWeather) }
        }
        if (now - NewsRepository.lastFetchAt(this) > NEWS_REFRESH_MS) {
            fetch("news", { NewsRepository.fetch(this) }) { it?.let(::showNews) }
        }
    }

    private fun <T> fetch(key: String, work: () -> T?, onResult: (T?) -> Unit) {
        synchronized(fetching) { if (!fetching.add(key)) return }
        executor.execute {
            val result = try {
                work()
            } catch (e: Exception) {
                null
            } finally {
                synchronized(fetching) { fetching.remove(key) }
            }
            handler.post {
                if (isFinishing || isDestroyed) return@post
                onResult(result)
            }
        }
    }

    private fun onAppClick(s: AppShortcut) {
        val opened = if (s.id == AppCatalog.LAMPA_UC) Launcher.launchLampaUncensored(this)
        else Launcher.launchPackage(this, s.id)
        if (!opened) Toast.makeText(this, "Не удалось открыть ${s.label}", Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val HOUR_MS = 60L * 60L * 1000L
        private const val WEATHER_INTERVAL_MS = 30L * 60L * 1000L
        private const val NEWS_REFRESH_MS = 20L * 60L * 1000L
        private const val NEWS_INTERVAL_MS = 7_000L
        private const val SPLASH_AFTER_MS = 10L * 60L * 1000L
        private var lastShownAt = 0L
    }
}
