package ir.aghreza1080sub.avayekhatereh

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.ExecutionException

class MainActivity : AppCompatActivity() {
    private val bg = Color.rgb(13, 16, 24)
    private val panel = Color.rgb(23, 28, 40)
    private val card = Color.rgb(31, 38, 53)
    private val gold = Color.rgb(232, 189, 104)
    private val muted = Color.rgb(157, 166, 183)
    private val white = Color.rgb(246, 244, 238)

    private lateinit var content: LinearLayout
    private lateinit var nowTitle: TextView
    private lateinit var status: TextView
    private lateinit var playPause: Button
    private lateinit var search: EditText
    private lateinit var trackContainer: LinearLayout
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var selectedTitle = "آماده پخش"
    private lateinit var aiPrompt: EditText
    private lateinit var aiCategoryContainer: LinearLayout
    private var selectedAiCategory = "پاپ فارسی"
    private val aiCategories = listOf("پاپ فارسی", "سنتی ایرانی", "رپ", "شاد و مجلسی", "غمگین و احساسی", "عاشقانه", "ریمیکس", "بی‌کلام", "نوستالژیک", "موسیقی کودک")

    private data class Station(val english: String, val title: String, val id: String)
    private data class Track(val artist: String, val title: String, val file: String)

    private val stations = listOf(
        Station("Hayedeh", "هایده", "hayedeh"), Station("Moein", "معین", "moein"),
        Station("Ebi", "ابی", "ebi"), Station("Dariush", "داریوش", "dariush"),
        Station("Googoosh", "گوگوش", "googoosh"), Station("Khaterat", "خاطرات دهه ۸۰", "khaterat"),
        Station("Golden Era", "دوران طلایی موسیقی فارسی", "golden-era"),
        Station("Persian Hits", "گلچین آهنگ‌های فارسی", "persian-hits"),
        Station("Persian Pop", "پاپ فارسی", "persian-pop"),
        Station("Sofreh Khooneh", "موسیقی سنتی فارسی", "sofreh-khooneh"),
        Station("AtLaS Pick", "انتخاب اطلس", "atlas-pick"),
        Station("Persian Rap", "رپ فارسی", "persian-rap"),
        Station("Shooti", "شوتی و لات‌بیس", "shooti"),
        Station("Remix Bazaar", "ریمیکس فارسی", "remix-bazaar")
    )

    private val tracks = listOf(
        Track("داریوش", "دستای تو", "dariush-dastaye-to.mp3"),
        Track("گوگوش", "مرداب", "googoosh-mordab.mp3"),
        Track("هایده", "سوغاتی", "hayedeh-soghaati.mp3"),
        Track("فرامرز اصلانی", "اگه یه روز", "faramarz-age-ye-rooz.mp3"),
        Track("کوروش یغمایی", "گل یخ", "kourosh-gol-yakh.mp3"),
        Track("ابی", "پوست شیر", "ebi-poost-shir.mp3"),
        Track("فرهاد", "جمعه", "farhad-jomeh.mp3"),
        Track("مهستی", "بیا بنویسیم", "mahasti-bia-benevisim.mp3"),
        Track("سیاوش قمیشی", "نقاب", "siavash-negaab.mp3"),
        Track("ستار", "گل سنگم", "sattar-gol-sangam.mp3"),
        Track("ابی", "شب‌زده", "ebi-shabzadeh.mp3"),
        Track("داریوش", "بوی گندم", "dariush-booye-gandom.mp3"),
        Track("گوگوش", "دو پنجره", "googoosh-do-panjereh.mp3"),
        Track("هایده", "گل‌واژه", "hayedeh-golvazheh.mp3"),
        Track("ستار", "عادت", "sattar-adat.mp3"),
        Track("معین", "پروردگارا", "moein-parvardegara.mp3"),
        Track("شهرام شب‌پره", "پریا", "shahram-pariya.mp3"),
        Track("ویگن", "مهتاب", "viguen-mahtab.mp3"),
        Track("عارف", "سلطان قلب‌ها", "aref-soltane-ghalbha.mp3"),
        Track("سوسن", "دوست دارم عاشقتم", "susan-doost-daram.mp3"),
        Track("مهستی", "آشفته", "mahasti-ashofteh.mp3"),
        Track("کوروش یغمایی", "لیلا", "kourosh-leila.mp3"),
        Track("فرامرز اصلانی", "دل اسیره", "faramarz-del-asireh.mp3"),
        Track("ابی", "کی اشکاتو پاک می‌کنه", "ebi-key-ashkato.mp3"),
        Track("داریوش", "چشم من", "dariush-cheshme-man.mp3")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildScreen()
        connectPlaybackService()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(20))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(20))
            background = rounded(Color.rgb(38, 36, 31), gold, 22)
        }
        val heroText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        heroText.addView(label("یک گوشه دنج برای خاطره‌ها", 12, gold, false))
        heroText.addView(label("آوای خاطره", 29, gold, true).apply { setPadding(0, dp(5), 0, dp(4)) })
        heroText.addView(label("رادیوهای زنده و آهنگ‌های ماندگار ایرانی", 13, muted, false))
        hero.addView(heroText, LinearLayout.LayoutParams(0, -2, 1f))
        hero.addView(label("♫", 48, gold, true))
        content.addView(hero)

        content.addView(sectionTitle("رادیوهای آنلاین"))
        content.addView(label("یکی از ۱۴ کانال سایت را انتخاب کن و پخش زنده را شروع کن.", 12, muted, false))
        val stationRows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        stations.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
            pair.forEach { station ->
                val b = Button(this).apply {
                    text = "${station.title}\n${station.english} · پخش زنده"
                    isAllCaps = false
                    textSize = 12f
                    setTextColor(white)
                    background = rounded(card, Color.rgb(48, 57, 75), 14)
                    setPadding(dp(5), dp(8), dp(5), dp(8))
                    minHeight = dp(64)
                    setOnClickListener { playStation(station) }
                }
                val lp = LinearLayout.LayoutParams(0, -2, 1f)
                lp.setMargins(dp(4), dp(4), dp(4), dp(4))
                row.addView(b, lp)
            }
            if (pair.size == 1) row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            stationRows.addView(row)
        }
        content.addView(stationRows)

        content.addView(sectionTitle("آهنگ‌های خاطره‌انگیز"))
        content.addView(label("۲۵ آهنگ ثبت‌شده در فایل سایت", 12, muted, false))
        search = EditText(this).apply {
            hint = "جست‌وجوی نام خواننده یا آهنگ…"
            textSize = 14f
            setSingleLine(true)
            setTextColor(white)
            setHintTextColor(muted)
            setPadding(dp(14), 0, dp(14), 0)
            background = rounded(Color.rgb(15, 20, 32), Color.rgb(48, 57, 75), 12)
        }
        val searchLp = LinearLayout.LayoutParams(-1, dp(50)); searchLp.setMargins(0, dp(12), 0, dp(8))
        content.addView(search, searchLp)
        trackContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(trackContainer)
        renderTracks("")
        search.addTextChangedListener(SimpleTextWatcher { renderTracks(it) })

        // AI-generated music section
        content.addView(sectionTitle("آهنگ‌های هوش مصنوعی"))
        content.addView(label("سبک دلخواهت را انتخاب کن و ایده آهنگت را بنویس.", 12, muted, false))
        val aiPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(panel, Color.rgb(75, 62, 42), 16)
        }
        aiPanel.addView(label("دسته‌بندی موسیقی", 14, gold, true))
        aiCategoryContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        renderAiCategories()
        aiPanel.addView(aiCategoryContainer)
        aiPrompt = EditText(this).apply {
            hint = "مثلاً: یک آهنگ عاشقانه فارسی با پیانو و صدای مردانه…"
            textSize = 13f
            minLines = 3
            maxLines = 5
            gravity = Gravity.TOP or Gravity.RIGHT
            setTextColor(white)
            setHintTextColor(muted)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(Color.rgb(15, 20, 32), Color.rgb(70, 76, 91), 12)
        }
        val promptLp = LinearLayout.LayoutParams(-1, dp(104))
        promptLp.setMargins(0, dp(12), 0, dp(10))
        aiPanel.addView(aiPrompt, promptLp)
        val generateButton = Button(this).apply {
            text = "✨  تولید آهنگ با هوش مصنوعی"
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.rgb(25, 23, 18))
            background = rounded(gold, gold, 12)
            setOnClickListener {
                val prompt = aiPrompt.text.toString().trim()
                if (prompt.isEmpty()) {
                    aiPrompt.error = "ایده یا توضیح آهنگ را بنویس."
                } else {
                    Toast.makeText(this@MainActivity,
                        "بخش آماده رابط کاربری است؛ برای تولید واقعی باید API امن روی سرور تنظیم شود.",
                        Toast.LENGTH_LONG).show()
                }
            }
        }
        aiPanel.addView(generateButton, LinearLayout.LayoutParams(-1, dp(48)))
        aiPanel.addView(label("پس از اتصال سرویس تولید موسیقی، آهنگ‌های ساخته‌شده اینجا نمایش داده و قابل پخش و ذخیره می‌شوند.", 11, muted, false).apply {
            setPadding(0, dp(10), 0, 0)
        })
        val aiPanelLp = LinearLayout.LayoutParams(-1, -2)
        aiPanelLp.setMargins(0, dp(8), 0, dp(4))
        content.addView(aiPanel, aiPanelLp)

        val playerPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = rounded(panel, Color.rgb(54, 65, 83), 16)
        }
        nowTitle = label(selectedTitle, 15, gold, true)
        status = label("برای شروع، یک رادیو یا آهنگ انتخاب کن", 11, muted, false)
        playerPanel.addView(nowTitle)
        playerPanel.addView(status)
        playPause = Button(this).apply {
            text = "پخش / ادامه"
            isAllCaps = false
            setTextColor(Color.rgb(25, 23, 18))
            background = rounded(gold, gold, 12)
            setOnClickListener { togglePlayback() }
        }
        val buttonLp = LinearLayout.LayoutParams(-1, dp(44)); buttonLp.setMargins(0, dp(8), 0, 0)
        playerPanel.addView(playPause, buttonLp)
        root.addView(playerPanel, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(12), dp(6), dp(12), dp(10)) })
        setContentView(root)
    }

    private fun renderTracks(query: String) {
        if (!::trackContainer.isInitialized) return
        trackContainer.removeAllViews()
        val q = query.trim().lowercase()
        val filtered = tracks.filter { (it.artist + " " + it.title).lowercase().contains(q) }
        filtered.forEach { track ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(7), dp(8), dp(7))
                background = rounded(card, Color.rgb(42, 51, 68), 12)
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
            info.addView(label(track.title, 14, white, true))
            info.addView(label(track.artist, 11, muted, false).apply { setPadding(0, dp(3), 0, 0) })
            row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            val button = Button(this).apply {
                text = "تلاش برای پخش"
                textSize = 10f
                isAllCaps = false
                setTextColor(gold)
                background = rounded(Color.rgb(43, 38, 29), gold, 10)
                setOnClickListener { playTrack(track) }
            }
            row.addView(button, LinearLayout.LayoutParams(-2, dp(40)))
            val lp = LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, dp(4), 0, dp(4))
            trackContainer.addView(row, lp)
        }
        if (filtered.isEmpty()) trackContainer.addView(label("موردی پیدا نشد.", 13, muted, false))
    }

    private fun renderAiCategories() {
        aiCategoryContainer.removeAllViews()
        aiCategories.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            pair.forEach { category ->
                val selected = category == selectedAiCategory
                val button = Button(this).apply {
                    text = category
                    isAllCaps = false
                    textSize = 11f
                    setTextColor(if (selected) Color.rgb(25, 23, 18) else white)
                    background = rounded(
                        if (selected) gold else card,
                        if (selected) gold else Color.rgb(48, 57, 75),
                        12
                    )
                    setPadding(dp(3), dp(4), dp(3), dp(4))
                    minHeight = dp(42)
                    setOnClickListener {
                        selectedAiCategory = category
                        renderAiCategories()
                    }
                }
                val lp = LinearLayout.LayoutParams(0, dp(44), 1f)
                lp.setMargins(dp(3), dp(3), dp(3), dp(3))
                row.addView(button, lp)
            }
            if (pair.size == 1) row.addView(View(this), LinearLayout.LayoutParams(0, dp(44), 1f))
            aiCategoryContainer.addView(row)
        }
    }

    private fun connectPlaybackService() {
        val token = SessionToken(this, android.content.ComponentName(this, RadioPlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({
            try {
                controller = controllerFuture?.get()
                controller?.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        playPause.text = if (isPlaying) "توقف پخش" else "پخش / ادامه"
                        status.text = if (isPlaying) "در حال پخش" else "متوقف یا آماده پخش"
                    }
                    override fun onPlayerError(error: PlaybackException) {
                        status.text = "پخش انجام نشد؛ ممکن است فایل آهنگ روی هاست موجود نباشد."
                        Toast.makeText(this@MainActivity, "خطا در پخش: ${error.errorCodeName}", Toast.LENGTH_LONG).show()
                    }
                })
                status.text = "آماده پخش"
            } catch (_: ExecutionException) {
                status.text = "اتصال به سرویس پخش برقرار نشد"
            } catch (_: Exception) {
                status.text = "اتصال به سرویس پخش برقرار نشد"
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun playStation(station: Station) {
        val url = "https://atlasbeats.ir/radio/${station.id}.mp3"
        startMedia(url, station.title, "رادیوی زنده · ${station.english}")
    }

    private fun playTrack(track: Track) {
        val url = "https://plays130.mymuzics.rezasubjack.ir/music/${track.file}"
        startMedia(url, "${track.artist} – ${track.title}", "آهنگ خاطره‌انگیز")
    }

    private fun startMedia(url: String, title: String, subtitle: String) {
        val player = controller
        if (player == null) {
            Toast.makeText(this, "سرویس پخش هنوز آماده نیست؛ چند لحظه دیگر امتحان کن.", Toast.LENGTH_SHORT).show()
            return
        }
        selectedTitle = title
        nowTitle.text = title
        status.text = "در حال اتصال…"
        val item = MediaItem.Builder()
            .setUri(url)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(subtitle).build())
            .build()
        player.setMediaItem(item)
        player.prepare()
        player.play()
    }

    private fun togglePlayback() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else if (player.mediaItemCount > 0) player.play()
        else Toast.makeText(this, "ابتدا یک کانال یا آهنگ انتخاب کن.", Toast.LENGTH_SHORT).show()
    }

    private fun sectionTitle(text: String) = label(text, 20, gold, true).apply { setPadding(0, dp(24), 0, dp(6)) }
    private fun label(text: String, size: Int, color: Int, bold: Boolean): TextView = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(color)
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        gravity = Gravity.RIGHT
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }
    private fun rounded(color: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), stroke)
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        controllerFuture = null
        super.onDestroy()
    }
}

private class SimpleTextWatcher(private val onChanged: (String) -> Unit) : TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = onChanged(s?.toString().orEmpty())
    override fun afterTextChanged(s: Editable?) = Unit
}
