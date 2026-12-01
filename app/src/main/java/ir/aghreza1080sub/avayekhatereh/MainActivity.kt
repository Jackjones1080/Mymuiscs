package ir.aghreza1080sub.avayekhatereh

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

data class Station(val name: String, val subtitle: String, val streamUrl: String)

class MainActivity : AppCompatActivity() {
    private var controller: MediaController? = null
    private lateinit var nowPlaying: TextView
    private lateinit var playPause: Button

    // Direct HTTPS stream addresses gathered from station sites and radio directories.
    // Stations with expiring token URLs or HTTP-only endpoints are intentionally omitted.
    private val stations = listOf(
        Station("رادیو ناواهنگ", "پاپ و موسیقی سنتی", "https://navairan.com/;stream.nsv"),
        Station("رادیو سیمرغ – موسیقی و فرهنگی", "رادیو سیمرغ", "https://stream.zeno.fm/jl8n7thgcdftv"),
        Station("رادیو سیمرغ – موسیقی اصیل ایرانی", "موسیقی ایرانی", "https://stream.zeno.fm/9svfnobkrxrvv"),
        Station("رادیو گچساران", "موسیقی و برنامه‌های فارسی", "https://radio.gachsaran.org/gach"),
        Station("رادیو شادی", "موسیقی فارسی", "https://streamdb6web.securenetsystems.net/cirrusencore/SHADI"),
        Station("رادیو ملودی ایران", "موسیقی فارسی", "https://global.citrus3.com:8234/stream"),
        Station("رادیو گُدونیا", "موسیقی فارسی", "https://stream.zeno.fm/v5kxmagseg0uv"),
        Station("رادیو مژده", "موسیقی و گفتار فارسی", "https://ic2326.c1261.fastserv.com/rm128")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(17, 24, 39)
        window.navigationBarColor = Color.rgb(11, 16, 32)
        buildScreen()
        connectPlayer()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(16))
            setBackgroundColor(Color.rgb(11, 16, 32))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val title = TextView(this).apply {
            text = "آوای خاطره"
            textSize = 30f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        root.addView(title, matchWrap())

        val tagline = TextView(this).apply {
            text = "رادیوی ترانه‌های ماندگار"
            textSize = 14f
            setTextColor(Color.rgb(217, 164, 65))
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, dp(22))
        }
        root.addView(tagline, matchWrap())

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(18), dp(16), dp(18))
            background = rounded(Color.rgb(24, 32, 52), 22)
        }
        nowPlaying = TextView(this).apply {
            text = "یک ایستگاه را انتخاب کنید"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        panel.addView(nowPlaying, matchWrap())
        playPause = Button(this).apply {
            text = "توقف پخش"
            isEnabled = false
            setOnClickListener {
                controller?.let { if (it.isPlaying) it.pause() else it.play() }
                refreshPlayButton()
            }
        }
        panel.addView(playPause)
        root.addView(panel, matchWrap())

        val section = TextView(this).apply {
            text = "ایستگاه‌های رادیویی فارسی"
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, dp(24), 0, dp(10))
        }
        root.addView(section, matchWrap())

        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        stations.forEach { station ->
            val button = Button(this).apply {
                text = "♫  ${station.name}"
                textSize = 16f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = rounded(Color.rgb(35, 45, 68), 14)
                setOnClickListener { playStation(station) }
            }
            val params = matchWrap().apply { bottomMargin = dp(8) }
            list.addView(button, params)
        }

        val scroll = ScrollView(this).apply { addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = TextView(this).apply {
            text = "پخش مستقیم از سرور ایستگاه‌ها · در صورت قطعی، بعداً دوباره امتحان کنید"
            textSize = 11f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        }
        root.addView(footer, matchWrap())
        setContentView(root)
    }

    private fun connectPlayer() {
        val token = SessionToken(this, android.content.ComponentName(this, RadioPlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        future.addListener({
            try {
                controller = future.get()
                playPause.isEnabled = true
                refreshPlayButton()
            } catch (_: Exception) {
                nowPlaying.text = "اتصال به پخش‌کننده ناموفق بود"
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun playStation(station: Station) {
        val player = controller ?: run {
            nowPlaying.text = "پخش‌کننده در حال آماده‌سازی است…"
            return
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(station.name)
            .setArtist("آوای خاطره · رادیوی فارسی")
            .build()
        player.setMediaItem(MediaItem.Builder().setUri(station.streamUrl).setMediaMetadata(metadata).build())
        player.prepare()
        player.play()
        nowPlaying.text = "در حال اتصال به: ${station.name}"
        refreshPlayButton()
    }

    private fun refreshPlayButton() {
        playPause.text = if (controller?.isPlaying == true) "توقف پخش" else "ادامه پخش"
    }

    override fun onDestroy() {
        controller?.release()
        controller = null
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }
}
