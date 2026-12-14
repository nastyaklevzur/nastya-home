package ru.nastya.home

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.leanback.widget.VerticalGridView
import java.util.concurrent.Executors

/** Полный список камер; «Назад» возвращает на прежнюю плитку главной. */
class CamsActivity : AppCompatActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private val adapter = CamAdapter(onClick = { startActivity(PlayerActivity.intent(this, it)) })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.page_cams)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        val grid = findViewById<VerticalGridView>(R.id.gridCams)
        grid.setNumColumns(6)
        grid.setHorizontalSpacing((8 * resources.displayMetrics.density).toInt())
        grid.setVerticalSpacing((12 * resources.displayMetrics.density).toInt())
        grid.adapter = adapter
        CamsRepository.loadLocal(this)?.let { adapter.submit(it.cams) }
        grid.post { grid.requestFocus() }
        if (System.currentTimeMillis() - CamsRepository.lastFetchAt(this) > 60L * 60L * 1000L) {
            executor.execute {
                val data = CamsRepository.fetchRemote(this)
                handler.post {
                    if (data != null && !isFinishing && !isDestroyed) adapter.submit(data.cams)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
    }
}
